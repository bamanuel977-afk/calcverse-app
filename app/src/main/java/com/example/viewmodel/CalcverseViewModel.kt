package com.example.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CalcverseDatabase
import com.example.data.CalcverseRepository
import com.example.data.CustomFormulaEntity
import com.example.data.SettingsRepository
import com.example.engine.ExpressionEvaluator
import com.example.model.AngleUnit
import com.example.model.AppSettings
import com.example.model.CalculationResult
import com.example.model.ToolCatalog
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class CalculatorUiState(
    val expression: String = "",
    val previousExpression: String = "",
    val livePreview: String = "",
    val displayResult: String = "0",
    val errorMessage: String? = null,
    val memoryValue: Double = 0.0,
    val hasMemory: Boolean = false,
    val lastAnswerValue: Double = 0.0,
    val lastBinarySuffix: String? = null,
    val isScientificExpanded: Boolean = false,
    val justEvaluated: Boolean = false,
    val lastResult: CalculationResult? = null
)

class CalcverseViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val database = CalcverseDatabase.getInstance(application)
    private val repository = CalcverseRepository(database, settingsRepository)

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings()
    )

    val recentCalculations: StateFlow<List<CalculationResult>> =
        repository.recentCalculations.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val savedCalculations: StateFlow<List<CalculationResult>> =
        repository.savedCalculations.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val customFormulas: StateFlow<List<CustomFormulaEntity>> =
        repository.customFormulas.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val favoriteToolIds: StateFlow<Set<String>> =
        repository.favoriteToolIds.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ToolCatalog.defaultFavoriteIds.toSet()
        )

    private val _calcState = MutableStateFlow(CalculatorUiState())
    val calcState: StateFlow<CalculatorUiState> = _calcState.asStateFlow()

    // Avoid recalculating identical preview expressions
    private var lastPreviewCacheKey: String = ""
    private var lastPreviewCacheValue: String = ""

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureDefaultsSeeded()
        }
    }

    // ─── MAIN CALCULATOR ACTIONS (INSTANT SYNCHRONOUS STATE UPDATES) ────────────

    fun toggleScientificPanel() {
        _calcState.update { it.copy(isScientificExpanded = !it.isScientificExpanded) }
    }

    fun setScientificExpanded(expanded: Boolean) {
        _calcState.update { it.copy(isScientificExpanded = expanded) }
    }

    fun onCalcInput(token: String) {
        _calcState.update { state ->
            val isBinaryOp = token in BINARY_OPERATORS
            val isPostfixOp = token == "^2" || token == "!" || token == "%"
            val isContinuation = isBinaryOp || isPostfixOp

            val currentResultRaw = formatRawNumber(state.lastAnswerValue)

            val baseExpr: String
            val nextPrevExpr: String

            if (state.justEvaluated) {
                if (isContinuation) {
                    // Continue calculating directly from the previous result (e.g., 40 -> 40×)
                    baseExpr = currentResultRaw
                    nextPrevExpr = "Ans = ${formatDisplayNumber(state.lastAnswerValue)}"
                } else {
                    // Starting a fresh calculation when entering a digit, decimal, constant, or '('
                    baseExpr = ""
                    nextPrevExpr = ""
                }
            } else {
                baseExpr = state.expression
                nextPrevExpr = state.previousExpression
            }

            // Prevent multiple decimal points inside the same numeric literal
            if (token == ".") {
                val currentSegment = baseExpr.takeLastWhile { it.isDigit() || it == '.' }
                if (currentSegment.contains('.')) {
                    return@update state
                }
            }

            val tokenToAppend = if (token == "." && (baseExpr.isEmpty() || !baseExpr.last().isDigit())) {
                "0."
            } else {
                token
            }

            // Replace consecutive binary operators cleanly (e.g., 40+ followed by × becomes 40×)
            val updatedExpr = if (isBinaryOp && baseExpr.isNotEmpty() &&
                baseExpr.last().toString() in BINARY_OPERATORS
            ) {
                baseExpr.dropLast(1) + tokenToAppend
            } else if (isBinaryOp && baseExpr.isEmpty() && tokenToAppend != "−") {
                "0$tokenToAppend"
            } else {
                baseExpr + tokenToAppend
            }

            val preview = computeLivePreview(updatedExpr, state.lastAnswerValue)
            state.copy(
                expression = updatedExpr,
                previousExpression = nextPrevExpr,
                livePreview = preview,
                displayResult = updatedExpr.ifEmpty { "0" },
                errorMessage = null,
                justEvaluated = false
            )
        }
    }

    fun onCalcFunction(funcPrefix: String) {
        _calcState.update { state ->
            val baseExpr = if (state.justEvaluated) "" else state.expression
            val nextPrev = if (state.justEvaluated) "" else state.previousExpression
            val updatedExpr = baseExpr + funcPrefix
            val preview = computeLivePreview(updatedExpr, state.lastAnswerValue)
            state.copy(
                expression = updatedExpr,
                previousExpression = nextPrev,
                livePreview = preview,
                displayResult = updatedExpr,
                errorMessage = null,
                justEvaluated = false
            )
        }
    }

    fun onCalcToggleSign() {
        _calcState.update { state ->
            if (state.justEvaluated) {
                val negated = -state.lastAnswerValue
                val formattedDisplay = formatDisplayNumber(negated)
                val formattedRaw = formatRawNumber(negated)
                return@update state.copy(
                    expression = formattedRaw,
                    previousExpression = "−(${formatDisplayNumber(state.lastAnswerValue)})",
                    displayResult = formattedDisplay,
                    livePreview = "",
                    lastAnswerValue = negated,
                    errorMessage = null,
                    justEvaluated = true
                )
            }
            val expr = state.expression
            val updated = when {
                expr.isEmpty() -> "−"
                expr.startsWith("−") -> expr.removePrefix("−")
                expr.startsWith("-") -> expr.removePrefix("-")
                else -> "−($expr)"
            }
            val preview = computeLivePreview(updated, state.lastAnswerValue)
            state.copy(
                expression = updated,
                livePreview = preview,
                displayResult = updated.ifEmpty { "0" },
                errorMessage = null,
                justEvaluated = false
            )
        }
    }

    fun onCalcBackspace() {
        _calcState.update { state ->
            if (state.justEvaluated) {
                val raw = formatRawNumber(state.lastAnswerValue)
                val trimmed = raw.dropLast(1)
                val preview = computeLivePreview(trimmed, state.lastAnswerValue)
                return@update state.copy(
                    expression = trimmed,
                    previousExpression = "",
                    livePreview = preview,
                    displayResult = trimmed.ifEmpty { "0" },
                    errorMessage = null,
                    justEvaluated = false
                )
            }
            if (state.expression.isEmpty()) {
                return@update state.copy(
                    displayResult = "0",
                    livePreview = "",
                    previousExpression = "",
                    errorMessage = null
                )
            }
            val updated = state.expression.dropLast(1)
            val preview = computeLivePreview(updated, state.lastAnswerValue)
            state.copy(
                expression = updated,
                livePreview = preview,
                displayResult = updated.ifEmpty { "0" },
                errorMessage = null,
                justEvaluated = false
            )
        }
    }

    fun onCalcClear() {
        _calcState.update {
            it.copy(
                expression = "",
                previousExpression = "",
                livePreview = "",
                displayResult = "0",
                errorMessage = null,
                lastBinarySuffix = null,
                justEvaluated = false,
                lastResult = null
            )
        }
    }

    fun onCalcEvaluate() {
        val state = _calcState.value
        val appSettings = settings.value

        // Support repeated '=' presses (e.g. 25+15 = 40, press = again -> 55)
        val raw = if (state.justEvaluated) {
            val suffix = state.lastBinarySuffix ?: return
            formatRawNumber(state.lastAnswerValue) + suffix
        } else {
            state.expression.trim()
        }
        if (raw.isEmpty()) return

        // Auto-close unmatched parentheses for smoother mobile typing
        val openCount = raw.count { it == '(' }
        val closeCount = raw.count { it == ')' }
        val balanced = if (openCount > closeCount) raw + ")".repeat(openCount - closeCount) else raw

        val eval = ExpressionEvaluator.evaluate(
            rawExpression = balanced,
            angleUnit = appSettings.angleUnit,
            lastAnswer = state.lastAnswerValue
        )

        eval.fold(
            onSuccess = { numericValue ->
                val formatted = ExpressionEvaluator.formatNumber(
                    value = numericValue,
                    precision = appSettings.decimalPrecision,
                    useThousandSeparators = appSettings.useThousandSeparators
                )
                val rawClean = formatRawNumber(numericValue)
                val binarySuffix = extractTrailingBinarySuffix(balanced)
                val timestamp = System.currentTimeMillis()
                val calcResult = CalculationResult(
                    toolId = ToolCatalog.SCIENTIFIC,
                    toolTitle = "Scientific Calculator",
                    finalAnswer = formatted,
                    formulaUsed = balanced,
                    inputValues = "$balanced  (${appSettings.angleUnit.label})",
                    steps = listOf(
                        "Evaluate expression using ${appSettings.angleUnit.label} angle mode",
                        "$balanced = $formatted"
                    ),
                    timestamp = timestamp
                )

                // SYNCHRONOUS instant UI update — zero wait on Room disk I/O!
                _calcState.update {
                    it.copy(
                        expression = rawClean,
                        previousExpression = "$balanced =",
                        displayResult = formatted,
                        livePreview = "",
                        errorMessage = null,
                        lastAnswerValue = numericValue,
                        lastBinarySuffix = binarySuffix ?: it.lastBinarySuffix,
                        justEvaluated = true,
                        lastResult = calcResult
                    )
                }

                // Persist history off the main thread
                viewModelScope.launch(Dispatchers.IO) {
                    val insertedId = repository.logCalculation(calcResult, saveToWorkspace = false)
                    _calcState.update { current ->
                        if (current.lastResult?.timestamp == timestamp) {
                            current.copy(lastResult = current.lastResult.copy(id = insertedId))
                        } else {
                            current
                        }
                    }
                }
            },
            onFailure = { err ->
                _calcState.update {
                    it.copy(
                        errorMessage = err.message ?: "Invalid expression",
                        justEvaluated = false
                    )
                }
            }
        )
    }

    fun onMemoryClear() {
        _calcState.update { it.copy(memoryValue = 0.0, hasMemory = false) }
    }

    fun onMemoryRecall() {
        val state = _calcState.value
        if (!state.hasMemory) return
        onCalcInput(formatRawNumber(state.memoryValue))
    }

    fun onMemoryAdd() {
        val current = resolveCurrentNumericValue() ?: return
        _calcState.update { it.copy(memoryValue = it.memoryValue + current, hasMemory = true) }
    }

    fun onMemorySubtract() {
        val current = resolveCurrentNumericValue() ?: return
        _calcState.update { it.copy(memoryValue = it.memoryValue - current, hasMemory = true) }
    }

    fun onMemoryStore() {
        val current = resolveCurrentNumericValue() ?: return
        _calcState.update { it.copy(memoryValue = current, hasMemory = true) }
    }

    fun loadExpressionIntoCalculator(expr: String) {
        val clean = expr.removeSuffix("=").trim()
        val preview = computeLivePreview(clean, _calcState.value.lastAnswerValue)
        _calcState.update {
            it.copy(
                expression = clean,
                previousExpression = "",
                livePreview = preview,
                displayResult = clean.ifEmpty { "0" },
                errorMessage = null,
                justEvaluated = false
            )
        }
    }

    private fun formatRawNumber(value: Double): String =
        ExpressionEvaluator.formatNumber(value, settings.value.decimalPrecision, false)

    private fun formatDisplayNumber(value: Double): String =
        ExpressionEvaluator.formatNumber(
            value,
            settings.value.decimalPrecision,
            settings.value.useThousandSeparators
        )

    private fun resolveCurrentNumericValue(): Double? {
        val state = _calcState.value
        if (state.justEvaluated) return state.lastAnswerValue
        if (state.expression.isBlank()) return state.lastAnswerValue
        return ExpressionEvaluator.evaluate(
            rawExpression = state.expression,
            angleUnit = settings.value.angleUnit,
            lastAnswer = state.lastAnswerValue
        ).getOrNull()
    }

    private fun computeLivePreview(expr: String, lastAns: Double): String {
        if (expr.isBlank()) return ""
        // Skip preview for plain single numbers (no operator or function yet)
        if (expr.all { it.isDigit() || it == '.' || it == '−' || it == '-' }) return ""

        val appSettings = settings.value
        val key = "$expr|${appSettings.angleUnit}|$lastAns|${appSettings.decimalPrecision}|${appSettings.useThousandSeparators}"
        if (key == lastPreviewCacheKey) return lastPreviewCacheValue

        val openCount = expr.count { it == '(' }
        val closeCount = expr.count { it == ')' }
        val balanced = if (openCount > closeCount) expr + ")".repeat(openCount - closeCount) else expr
        val result = ExpressionEvaluator.evaluate(
            rawExpression = balanced,
            angleUnit = appSettings.angleUnit,
            lastAnswer = lastAns
        ).map { value ->
            ExpressionEvaluator.formatNumber(
                value = value,
                precision = appSettings.decimalPrecision,
                useThousandSeparators = appSettings.useThousandSeparators
            )
        }.getOrDefault("")

        lastPreviewCacheKey = key
        lastPreviewCacheValue = result
        return result
    }

    private fun extractTrailingBinarySuffix(expr: String): String? {
        // Finds a simple trailing binary operation like "+15", "×2", "÷2" outside parentheses
        var depth = 0
        for (i in expr.lastIndex downTo 1) {
            val ch = expr[i]
            when (ch) {
                ')' -> depth++
                '(' -> depth--
                else -> if (depth == 0 && ch.toString() in BINARY_OPERATORS) {
                    val rhs = expr.substring(i + 1)
                    if (rhs.isNotBlank() && rhs.none { it.toString() in BINARY_OPERATORS }) {
                        return expr.substring(i)
                    }
                    return null
                }
            }
        }
        return null
    }

    // ─── WORKSPACE & PERSISTENCE ────────────────────────────────────────────────

    fun logToolResult(result: CalculationResult, onLogged: ((Long) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val id = repository.logCalculation(result, saveToWorkspace = result.isSaved)
            onLogged?.invoke(id)
        }
    }

    fun saveResultToWorkspace(result: CalculationResult, onSaved: ((Long) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val id = if (result.id > 0L) {
                repository.setSavedStatus(result.id, true)
                result.id
            } else {
                repository.logCalculation(result.copy(isSaved = true), saveToWorkspace = true)
            }
            _calcState.update { st ->
                if (st.lastResult?.timestamp == result.timestamp || st.lastResult?.id == id) {
                    st.copy(lastResult = st.lastResult?.copy(id = id, isSaved = true))
                } else {
                    st
                }
            }
            onSaved?.invoke(id)
        }
    }

    fun removeSavedFlag(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setSavedStatus(id, false)
        }
    }

    fun deleteCalculation(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteCalculation(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearHistory()
        }
    }

    fun saveCustomFormula(
        name: String,
        expression: String,
        variables: List<String>,
        units: String,
        description: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveCustomFormula(name, expression, variables, units, description)
        }
    }

    fun deleteCustomFormula(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteCustomFormula(id)
        }
    }

    fun toggleFavorite(toolId: String) {
        val isFav = favoriteToolIds.value.contains(toolId)
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleFavorite(toolId, isFav)
        }
    }

    fun resetDefaultFavorites() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.resetDefaultFavorites()
        }
    }

    // ─── SETTINGS ───────────────────────────────────────────────────────────────

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setAngleUnit(unit: AngleUnit) {
        viewModelScope.launch { settingsRepository.setAngleUnit(unit) }
    }

    fun toggleAngleUnit() {
        val next = if (settings.value.angleUnit == AngleUnit.DEG) AngleUnit.RAD else AngleUnit.DEG
        setAngleUnit(next)
    }

    fun setDecimalPrecision(precision: Int) {
        viewModelScope.launch { settingsRepository.setDecimalPrecision(precision) }
    }

    fun setThousandSeparators(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setThousandSeparators(enabled) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticFeedback(enabled) }
    }

    companion object {
        private val BINARY_OPERATORS = setOf("+", "−", "×", "÷", "^")
    }
}
