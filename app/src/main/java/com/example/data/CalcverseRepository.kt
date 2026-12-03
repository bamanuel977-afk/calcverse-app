package com.example.data

import com.example.model.CalculationResult
import com.example.model.ToolCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private const val STEP_DELIMITER = "\n|||\n"

class CalcverseRepository(
    private val database: CalcverseDatabase,
    private val settingsRepository: SettingsRepository
) {
    private val recordDao = database.calculationRecordDao()
    private val formulaDao = database.customFormulaDao()
    private val favoriteDao = database.favoriteToolDao()

    val recentCalculations: Flow<List<CalculationResult>> =
        recordDao.getRecentHistory().map { list -> list.map { it.toDomain() } }

    val savedCalculations: Flow<List<CalculationResult>> =
        recordDao.getSavedResults().map { list -> list.map { it.toDomain() } }

    val customFormulas: Flow<List<CustomFormulaEntity>> =
        formulaDao.getAllFormulas()

    val favoriteToolIds: Flow<Set<String>> =
        favoriteDao.getFavoriteTools().map { list -> list.map { it.toolId }.toSet() }

    suspend fun ensureDefaultsSeeded() {
        val alreadySeeded = settingsRepository.favoritesSeededFlow.first()
        if (!alreadySeeded) {
            if (favoriteDao.countFavorites() == 0) {
                ToolCatalog.defaultFavoriteIds.forEachIndexed { idx, id ->
                    favoriteDao.insertFavorite(
                        FavoriteToolEntity(
                            toolId = id,
                            addedAt = System.currentTimeMillis() + idx
                        )
                    )
                }
            }
            formulaDao.insertFormula(
                CustomFormulaEntity(
                    name = "Kinetic Energy",
                    expression = "0.5 * m * v^2",
                    variablesCsv = "m,v",
                    units = "J",
                    description = "Translational kinetic energy of mass m at speed v"
                )
            )
            formulaDao.insertFormula(
                CustomFormulaEntity(
                    name = "Circle Area",
                    expression = "pi * r^2",
                    variablesCsv = "r",
                    units = "units²",
                    description = "Area of a circle with radius r"
                )
            )
            settingsRepository.markFavoritesSeeded()
        }
    }

    suspend fun logCalculation(
        result: CalculationResult,
        saveToWorkspace: Boolean = false
    ): Long {
        return recordDao.insertRecord(
            CalculationRecordEntity(
                id = result.id,
                toolId = result.toolId,
                toolTitle = result.toolTitle,
                expression = result.inputValues.ifBlank { result.formulaUsed },
                finalAnswer = result.finalAnswer,
                formulaUsed = result.formulaUsed,
                inputValues = result.inputValues,
                units = result.units,
                stepsSerialized = result.steps.joinToString(STEP_DELIMITER),
                timestamp = result.timestamp,
                isSavedToWorkspace = saveToWorkspace || result.isSaved
            )
        )
    }

    suspend fun setSavedStatus(id: Long, saved: Boolean) {
        recordDao.updateSavedStatus(id, saved)
    }

    suspend fun deleteCalculation(id: Long) {
        recordDao.deleteById(id)
    }

    suspend fun clearHistory() {
        recordDao.clearUnsavedHistory()
    }

    suspend fun saveCustomFormula(
        name: String,
        expression: String,
        variables: List<String>,
        units: String,
        description: String
    ): Long {
        return formulaDao.insertFormula(
            CustomFormulaEntity(
                name = name.trim(),
                expression = expression.trim(),
                variablesCsv = variables.joinToString(","),
                units = units.trim(),
                description = description.trim()
            )
        )
    }

    suspend fun deleteCustomFormula(id: Long) {
        formulaDao.deleteFormulaById(id)
    }

    suspend fun toggleFavorite(toolId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            favoriteDao.removeFavorite(toolId)
        } else {
            favoriteDao.insertFavorite(FavoriteToolEntity(toolId = toolId))
        }
    }

    suspend fun resetDefaultFavorites() {
        favoriteDao.clearAllFavorites()
        ToolCatalog.defaultFavoriteIds.forEachIndexed { idx, id ->
            favoriteDao.insertFavorite(
                FavoriteToolEntity(
                    toolId = id,
                    addedAt = System.currentTimeMillis() + idx
                )
            )
        }
    }

    private fun CalculationRecordEntity.toDomain(): CalculationResult =
        CalculationResult(
            id = id,
            toolId = toolId,
            toolTitle = toolTitle,
            finalAnswer = finalAnswer,
            formulaUsed = formulaUsed,
            inputValues = inputValues,
            units = units,
            steps = if (stepsSerialized.isBlank()) emptyList() else stepsSerialized.split(STEP_DELIMITER),
            timestamp = timestamp,
            isSaved = isSavedToWorkspace
        )
}
