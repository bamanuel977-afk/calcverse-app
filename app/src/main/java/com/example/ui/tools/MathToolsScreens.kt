package com.example.ui.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.ExpressionEvaluator
import com.example.engine.MathModulesEngine
import com.example.model.AppSettings
import com.example.model.CalculationResult
import com.example.ui.components.CustomTextField
import com.example.ui.components.LabeledCheckbox
import com.example.ui.components.ResultCard
import com.example.ui.components.copyToClipboard
import com.example.ui.components.shareCalculationText
import com.example.ui.theme.LocalCalcverseColors
import com.example.ui.theme.MonoFontFamily

// ─── ALGEBRA ────────────────────────────────────────────────────────────────────

@Composable
fun AlgebraToolContent(
    settings: AppSettings,
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableIntStateOf(0) } // 0=Quadratic, 1=Linear, 2=2x2 System
    var a by remember { mutableStateOf("1") }
    var b by remember { mutableStateOf("-5") }
    var c by remember { mutableStateOf("6") }
    var a2 by remember { mutableStateOf("2") }
    var b2 by remember { mutableStateOf("1") }
    var c2 by remember { mutableStateOf("7") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<CalculationResult?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    val modes = listOf("Quadratic", "Linear", "2×2 System")

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        modes.forEachIndexed { idx, label ->
            SegmentedButton(
                selected = mode == idx,
                onClick = {
                    mode = idx
                    errorMsg = null
                },
                shape = SegmentedButtonDefaults.itemShape(idx, modes.size)
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    Text(
        text = when (mode) {
            0 -> "Solve ax² + bx + c = 0"
            1 -> "Solve ax + b = c"
            else -> "Solve a₁x + b₁y = c₁  and  a₂x + b₂y = c₂"
        },
        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
        color = MaterialTheme.colorScheme.primary
    )

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        CustomTextField(value = a, onValueChange = { a = it }, label = if (mode == 2) "a₁" else "a", modifier = Modifier.weight(1f))
        CustomTextField(value = b, onValueChange = { b = it }, label = if (mode == 2) "b₁" else "b", modifier = Modifier.weight(1f))
        CustomTextField(value = c, onValueChange = { c = it }, label = if (mode == 2) "c₁" else "c", modifier = Modifier.weight(1f))
    }

    if (mode == 2) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            CustomTextField(value = a2, onValueChange = { a2 = it }, label = "a₂", modifier = Modifier.weight(1f))
            CustomTextField(value = b2, onValueChange = { b2 = it }, label = "b₂", modifier = Modifier.weight(1f))
            CustomTextField(value = c2, onValueChange = { c2 = it }, label = "c₂", modifier = Modifier.weight(1f))
        }
    }

    errorMsg?.let {
        Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }

    Button(
        onClick = {
            val av = a.toDoubleOrNull()
            val bv = b.toDoubleOrNull()
            val cv = c.toDoubleOrNull()
            if (av == null || bv == null || cv == null) {
                errorMsg = "Please enter valid numeric coefficients."
                return@Button
            }
            val computed = when (mode) {
                0 -> MathModulesEngine.solveQuadratic(av, bv, cv, settings.decimalPrecision)
                1 -> MathModulesEngine.solveLinear(av, bv, cv, settings.decimalPrecision)
                else -> {
                    val a2v = a2.toDoubleOrNull()
                    val b2v = b2.toDoubleOrNull()
                    val c2v = c2.toDoubleOrNull()
                    if (a2v == null || b2v == null || c2v == null) {
                        errorMsg = "Please enter valid numeric coefficients for equation 2."
                        return@Button
                    }
                    MathModulesEngine.solveSystem2x2(av, bv, cv, a2v, b2v, c2v, settings.decimalPrecision)
                }
            }
            computed.fold(
                onSuccess = {
                    errorMsg = null
                    result = it
                    isSaved = false
                    onResultComputed(it)
                },
                onFailure = { errorMsg = it.message }
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag("algebra_solve_button"),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(stringResource(R.string.action_solve))
    }

    result?.let { res ->
        ResultCard(
            result = res,
            isSavedOverride = isSaved,
            onCopy = {
                copyToClipboard(context, res.toolTitle, res.finalAnswer)
                onShowMessage(context.getString(R.string.calc_copied))
            },
            onSave = {
                onSaveResult(res)
                isSaved = true
                onShowMessage(context.getString(R.string.calc_saved_msg))
            },
            onShare = { shareCalculationText(context, res) }
        )
    }
}

// ─── CALCULUS ───────────────────────────────────────────────────────────────────

@Composable
fun CalculusToolContent(
    settings: AppSettings,
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableIntStateOf(0) } // 0=Derivative, 1=Integral, 2=Limit
    var expression by remember { mutableStateOf("x^3 - 2*x + 1") }
    var xPoint by remember { mutableStateOf("2") }
    var upperBound by remember { mutableStateOf("4") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<CalculationResult?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    val modes = listOf("Derivative", "Integral", "Limit")
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        modes.forEachIndexed { idx, label ->
            SegmentedButton(
                selected = mode == idx,
                onClick = { mode = idx; errorMsg = null },
                shape = SegmentedButtonDefaults.itemShape(idx, modes.size)
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    CustomTextField(
        value = expression,
        onValueChange = { expression = it },
        label = "Function f(x)",
        placeholder = "e.g. sin(x) + x^2",
        keyboardType = KeyboardType.Text
    )

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        CustomTextField(
            value = xPoint,
            onValueChange = { xPoint = it },
            label = when (mode) {
                0 -> "Evaluate at x"
                1 -> "Lower bound a"
                else -> "Approach x →"
            },
            modifier = Modifier.weight(1f)
        )
        if (mode == 1) {
            CustomTextField(
                value = upperBound,
                onValueChange = { upperBound = it },
                label = "Upper bound b",
                modifier = Modifier.weight(1f)
            )
        }
    }

    errorMsg?.let {
        Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }

    Button(
        onClick = {
            val xVal = xPoint.toDoubleOrNull()
            if (xVal == null) {
                errorMsg = "Enter a valid numeric value for x."
                return@Button
            }
            val computed = when (mode) {
                0 -> MathModulesEngine.numericalDerivative(expression, xVal, settings.angleUnit, settings.decimalPrecision)
                1 -> {
                    val bVal = upperBound.toDoubleOrNull()
                    if (bVal == null) {
                        errorMsg = "Enter a valid upper bound b."
                        return@Button
                    }
                    MathModulesEngine.definiteIntegral(expression, xVal, bVal, settings.angleUnit, settings.decimalPrecision)
                }
                else -> MathModulesEngine.evaluateLimit(expression, xVal, settings.angleUnit, settings.decimalPrecision)
            }
            computed.fold(
                onSuccess = {
                    errorMsg = null
                    result = it
                    isSaved = false
                    onResultComputed(it)
                },
                onFailure = { errorMsg = it.message }
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag("calculus_compute_button"),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(stringResource(R.string.action_calculate))
    }

    result?.let { res ->
        ResultCard(
            result = res,
            isSavedOverride = isSaved,
            onCopy = {
                copyToClipboard(context, res.toolTitle, res.finalAnswer)
                onShowMessage(context.getString(R.string.calc_copied))
            },
            onSave = {
                onSaveResult(res)
                isSaved = true
                onShowMessage(context.getString(R.string.calc_saved_msg))
            },
            onShare = { shareCalculationText(context, res) }
        )
    }
}

// ─── STATISTICS ─────────────────────────────────────────────────────────────────

@Composable
fun StatisticsToolContent(
    settings: AppSettings,
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var rawData by remember { mutableStateOf("12, 15, 18, 22, 22, 27, 31, 35") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<CalculationResult?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    CustomTextField(
        value = rawData,
        onValueChange = { rawData = it },
        label = "Dataset (comma or space separated)",
        placeholder = "10, 20, 30, 40",
        singleLine = false,
        keyboardType = KeyboardType.Text,
        imeAction = ImeAction.Done
    )

    errorMsg?.let {
        Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }

    Button(
        onClick = {
            MathModulesEngine.analyzeDataset(rawData, settings.decimalPrecision).fold(
                onSuccess = {
                    errorMsg = null
                    result = it
                    isSaved = false
                    onResultComputed(it)
                },
                onFailure = { errorMsg = it.message }
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag("stats_analyze_button"),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text("Analyze Dataset")
    }

    result?.let { res ->
        ResultCard(
            result = res,
            isSavedOverride = isSaved,
            onCopy = {
                copyToClipboard(context, res.toolTitle, res.finalAnswer)
                onShowMessage(context.getString(R.string.calc_copied))
            },
            onSave = {
                onSaveResult(res)
                isSaved = true
                onShowMessage(context.getString(R.string.calc_saved_msg))
            },
            onShare = { shareCalculationText(context, res) }
        )
    }
}

// ─── MATRICES ───────────────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatricesToolContent(
    settings: AppSettings,
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var size by remember { mutableIntStateOf(2) }
    var selectedOp by remember { mutableStateOf(MathModulesEngine.MatrixOp.MULTIPLY) }
    val matrixA = remember { mutableStateListOf("2", "1", "3", "4", "1", "0", "2", "1", "5") }
    val matrixB = remember { mutableStateListOf("1", "0", "2", "3", "4", "1", "0", "2", "1") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<CalculationResult?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        listOf(2 to "2 × 2 Matrix", 3 to "3 × 3 Matrix").forEachIndexed { idx, (dim, label) ->
            SegmentedButton(
                selected = size == dim,
                onClick = { size = dim; errorMsg = null },
                shape = SegmentedButtonDefaults.itemShape(idx, 2)
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        MathModulesEngine.MatrixOp.entries.forEach { op ->
            FilterChip(
                selected = selectedOp == op,
                onClick = { selectedOp = op },
                label = { Text(op.label) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }

    MatrixGridInput(title = "Matrix A", size = size, values = matrixA)

    if (selectedOp in setOf(
            MathModulesEngine.MatrixOp.ADD,
            MathModulesEngine.MatrixOp.SUBTRACT,
            MathModulesEngine.MatrixOp.MULTIPLY
        )
    ) {
        MatrixGridInput(title = "Matrix B", size = size, values = matrixB)
    }

    errorMsg?.let {
        Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }

    Button(
        onClick = {
            val count = size * size
            val aVals = (0 until count).map { matrixA[it].toDoubleOrNull() }
            val bVals = (0 until count).map { matrixB[it].toDoubleOrNull() }
            if (aVals.any { it == null } || bVals.any { it == null }) {
                errorMsg = "All matrix entries must be valid numbers."
                return@Button
            }
            MathModulesEngine.computeMatrix(
                size = size,
                a = aVals.filterNotNull(),
                b = bVals.filterNotNull(),
                op = selectedOp,
                precision = settings.decimalPrecision
            ).fold(
                onSuccess = {
                    errorMsg = null
                    result = it
                    isSaved = false
                    onResultComputed(it)
                },
                onFailure = { errorMsg = it.message }
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag("matrix_compute_button"),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text("Compute ${selectedOp.label}")
    }

    result?.let { res ->
        ResultCard(
            result = res,
            isSavedOverride = isSaved,
            onCopy = {
                copyToClipboard(context, res.toolTitle, res.finalAnswer)
                onShowMessage(context.getString(R.string.calc_copied))
            },
            onSave = {
                onSaveResult(res)
                isSaved = true
                onShowMessage(context.getString(R.string.calc_saved_msg))
            },
            onShare = { shareCalculationText(context, res) }
        )
    }
}

@Composable
private fun MatrixGridInput(
    title: String,
    size: Int,
    values: MutableList<String>
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        for (r in 0 until size) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                for (c in 0 until size) {
                    val idx = r * size + c
                    CustomTextField(
                        value = values[idx],
                        onValueChange = { values[idx] = it },
                        label = "${r + 1},${c + 1}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

// ─── VECTORS ────────────────────────────────────────────────────────────────────

@Composable
fun VectorsToolContent(
    settings: AppSettings,
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var ax by remember { mutableStateOf("3") }
    var ay by remember { mutableStateOf("4") }
    var az by remember { mutableStateOf("0") }
    var bx by remember { mutableStateOf("1") }
    var by by remember { mutableStateOf("2") }
    var bz by remember { mutableStateOf("2") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<CalculationResult?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    Text("Vector A (x, y, z)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        CustomTextField(value = ax, onValueChange = { ax = it }, label = "Ax", modifier = Modifier.weight(1f))
        CustomTextField(value = ay, onValueChange = { ay = it }, label = "Ay", modifier = Modifier.weight(1f))
        CustomTextField(value = az, onValueChange = { az = it }, label = "Az", modifier = Modifier.weight(1f))
    }

    Text("Vector B (x, y, z)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        CustomTextField(value = bx, onValueChange = { bx = it }, label = "Bx", modifier = Modifier.weight(1f))
        CustomTextField(value = by, onValueChange = { by = it }, label = "By", modifier = Modifier.weight(1f))
        CustomTextField(value = bz, onValueChange = { bz = it }, label = "Bz", modifier = Modifier.weight(1f))
    }

    errorMsg?.let {
        Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }

    Button(
        onClick = {
            val nums = listOf(ax, ay, az, bx, by, bz).map { it.toDoubleOrNull() }
            if (nums.any { it == null }) {
                errorMsg = "Please enter valid coordinates for all components."
                return@Button
            }
            val v = nums.filterNotNull()
            val computed = MathModulesEngine.analyzeVectors(
                v[0], v[1], v[2], v[3], v[4], v[5], settings.decimalPrecision
            )
            errorMsg = null
            result = computed
            isSaved = false
            onResultComputed(computed)
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag("vector_compute_button"),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text("Analyze Vectors")
    }

    result?.let { res ->
        ResultCard(
            result = res,
            isSavedOverride = isSaved,
            onCopy = {
                copyToClipboard(context, res.toolTitle, res.finalAnswer)
                onShowMessage(context.getString(R.string.calc_copied))
            },
            onSave = {
                onSaveResult(res)
                isSaved = true
                onShowMessage(context.getString(R.string.calc_saved_msg))
            },
            onShare = { shareCalculationText(context, res) }
        )
    }
}

// ─── GRAPH STUDIO ───────────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GraphStudioToolContent(
    settings: AppSettings,
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var exprF by remember { mutableStateOf("sin(x) * 2") }
    var exprG by remember { mutableStateOf("0.2 * x^2 - 2") }
    var showSecondCurve by remember { mutableStateOf(true) }
    var domainHalfSpan by remember { mutableFloatStateOf(10f) }
    var traceX by remember { mutableFloatStateOf(0f) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val gridColor = LocalCalcverseColors.current.cardBorder
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant

    CustomTextField(
        value = exprF,
        onValueChange = { exprF = it },
        label = "f(x) — Violet curve",
        placeholder = "e.g. sin(x), x^2 - 4",
        keyboardType = KeyboardType.Text
    )

    LabeledCheckbox(
        checked = showSecondCurve,
        onCheckedChange = { showSecondCurve = it },
        label = "Compare with second curve g(x)",
        testTagName = "graph_second_curve_checkbox"
    )

    if (showSecondCurve) {
        CustomTextField(
            value = exprG,
            onValueChange = { exprG = it },
            label = "g(x) — Cyan curve",
            placeholder = "e.g. cos(x)",
            keyboardType = KeyboardType.Text
        )
    }

    // Quick preset functions
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("sin(x)*2", "x^2 - 3", "cos(x) + 0.5*x", "ln(abs(x)+1)").forEach { preset ->
            FilterChip(
                selected = exprF == preset,
                onClick = { exprF = preset },
                label = { Text(preset, style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily)) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }

    val traceF = remember(exprF, traceX, settings.angleUnit) {
        ExpressionEvaluator.evaluate(exprF, settings.angleUnit, mapOf("x" to traceX.toDouble())).getOrNull()
    }

    // Interactive Canvas Plot
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, gridColor)
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(250.dp).padding(12.dp)) {
            val w = size.width
            val h = size.height
            val spanX = domainHalfSpan.toDouble()
            val spanY = spanX * (h / w.coerceAtLeast(1f))

            fun toScreenX(x: Double): Float = ((x + spanX) / (2 * spanX) * w).toFloat()
            fun toScreenY(y: Double): Float = ((spanY - y) / (2 * spanY) * h).toFloat()

            // Grid lines
            val step = if (spanX <= 6) 1.0 else if (spanX <= 15) 2.0 else 5.0
            var gx = -spanX
            while (gx <= spanX) {
                val sx = toScreenX(gx)
                drawLine(gridColor.copy(alpha = 0.45f), Offset(sx, 0f), Offset(sx, h), strokeWidth = 1f)
                gx += step
            }
            var gy = -spanY
            while (gy <= spanY) {
                val sy = toScreenY(gy)
                drawLine(gridColor.copy(alpha = 0.45f), Offset(0f, sy), Offset(w, sy), strokeWidth = 1f)
                gy += step
            }

            // Axes
            val zeroX = toScreenX(0.0)
            val zeroY = toScreenY(0.0)
            drawLine(axisColor.copy(alpha = 0.7f), Offset(0f, zeroY), Offset(w, zeroY), strokeWidth = 2f)
            drawLine(axisColor.copy(alpha = 0.7f), Offset(zeroX, 0f), Offset(zeroX, h), strokeWidth = 2f)

            fun plotExpression(expr: String, color: androidx.compose.ui.graphics.Color) {
                val samples = 180
                val path = Path()
                var started = false
                for (i in 0..samples) {
                    val x = -spanX + (2 * spanX) * i / samples
                    val y = ExpressionEvaluator.evaluate(expr, settings.angleUnit, mapOf("x" to x)).getOrNull()
                    if (y != null && y.isFinite() && y in (-spanY * 3)..(spanY * 3)) {
                        val sx = toScreenX(x)
                        val sy = toScreenY(y)
                        if (!started) {
                            path.moveTo(sx, sy)
                            started = true
                        } else {
                            path.lineTo(sx, sy)
                        }
                    } else {
                        started = false
                    }
                }
                drawPath(path, color = color, style = Stroke(width = 5f, cap = StrokeCap.Round))
            }

            plotExpression(exprF, primaryColor)
            if (showSecondCurve && exprG.isNotBlank()) {
                plotExpression(exprG, secondaryColor)
            }

            // Trace point on f(x)
            if (traceF != null && traceF.isFinite() && traceF in (-spanY)..(spanY)) {
                val tx = toScreenX(traceX.toDouble())
                val ty = toScreenY(traceF)
                drawLine(primaryColor.copy(alpha = 0.35f), Offset(tx, 0f), Offset(tx, h), strokeWidth = 2f)
                drawCircle(color = primaryColor, radius = 9f, center = Offset(tx, ty))
            }
        }
    }

    // Zoom & Trace Controls
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = { domainHalfSpan = (domainHalfSpan * 0.75f).coerceAtLeast(2f) },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Zoom In")
        }
        OutlinedButton(
            onClick = { domainHalfSpan = (domainHalfSpan * 1.35f).coerceAtMost(40f) },
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Zoom Out")
        }
    }

    Column {
        val fmt = { v: Double -> ExpressionEvaluator.formatNumber(v, 3, false) }
        Text(
            text = "Trace x = ${fmt(traceX.toDouble())}   →   f(x) = ${traceF?.let { fmt(it) } ?: "Undefined"}",
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface
        )
        Slider(
            value = traceX.coerceIn(-domainHalfSpan, domainHalfSpan),
            onValueChange = { traceX = it },
            valueRange = -domainHalfSpan..domainHalfSpan
        )
    }

    Button(
        onClick = {
            val fmt = { v: Double -> ExpressionEvaluator.formatNumber(v, settings.decimalPrecision, false) }
            val calcRes = CalculationResult(
                toolId = "graph_studio",
                toolTitle = "Graph Studio",
                finalAnswer = "f(${fmt(traceX.toDouble())}) = ${traceF?.let { fmt(it) } ?: "Undefined"}",
                formulaUsed = "f(x) = $exprF" + if (showSecondCurve) "  |  g(x) = $exprG" else "",
                inputValues = "Domain [−${fmt(domainHalfSpan.toDouble())}, ${fmt(domainHalfSpan.toDouble())}]",
                steps = listOf("Sampled f(x) over 180 points and traced x = ${fmt(traceX.toDouble())}")
            )
            onResultComputed(calcRes)
            onSaveResult(calcRes)
            onShowMessage(context.getString(R.string.calc_saved_msg))
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text("Save Snapshot to Workspace")
    }
}
