package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CustomFormulaEntity
import com.example.model.AppSettings
import com.example.model.CalculationResult
import com.example.model.ToolCatalog
import com.example.ui.components.AppTopBar
import com.example.ui.tools.AiTutorToolScreen
import com.example.ui.tools.AlgebraToolContent
import com.example.ui.tools.BinaryConverterToolContent
import com.example.ui.tools.CalculusToolContent
import com.example.ui.tools.EngineeringToolContent
import com.example.ui.tools.ExperimentLabToolContent
import com.example.ui.tools.FinancialToolContent
import com.example.ui.tools.FormulaBuilderToolContent
import com.example.ui.tools.GraphStudioToolContent
import com.example.ui.tools.InvestmentToolContent
import com.example.ui.tools.LoanToolContent
import com.example.ui.tools.LogicGatesToolContent
import com.example.ui.tools.MatricesToolContent
import com.example.ui.tools.PhysicsToolContent
import com.example.ui.tools.ProgrammerToolContent
import com.example.ui.tools.ScanSolveToolContent
import com.example.ui.tools.SimulatorToolContent
import com.example.ui.tools.StatisticsToolContent
import com.example.ui.tools.VectorsToolContent
import com.example.viewmodel.AiViewModel

@Composable
fun ToolDetailScreen(
    toolId: String,
    settings: AppSettings,
    isFavorite: Boolean,
    savedFormulas: List<CustomFormulaEntity>,
    aiViewModel: AiViewModel,
    onNavigateBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onSaveCustomFormula: (name: String, expr: String, vars: List<String>, units: String, desc: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val tool = ToolCatalog.findById(toolId)

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(
                title = tool?.name ?: "Tool",
                subtitle = tool?.category?.title,
                onNavigateBack = onNavigateBack,
                actions = {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                            contentDescription = stringResource(R.string.action_favorite),
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (toolId == ToolCatalog.AI_TUTOR) {
            AiTutorToolScreen(
                aiViewModel = aiViewModel,
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (toolId) {
                    ToolCatalog.ALGEBRA -> AlgebraToolContent(settings, onResultComputed, onSaveResult, onShowMessage)
                    ToolCatalog.CALCULUS -> CalculusToolContent(settings, onResultComputed, onSaveResult, onShowMessage)
                    ToolCatalog.STATISTICS -> StatisticsToolContent(settings, onResultComputed, onSaveResult, onShowMessage)
                    ToolCatalog.MATRICES -> MatricesToolContent(settings, onResultComputed, onSaveResult, onShowMessage)
                    ToolCatalog.VECTORS -> VectorsToolContent(settings, onResultComputed, onSaveResult, onShowMessage)
                    ToolCatalog.GRAPH_STUDIO -> GraphStudioToolContent(settings, onResultComputed, onSaveResult, onShowMessage)
                    ToolCatalog.ENGINEERING -> EngineeringToolContent(settings, onResultComputed, onSaveResult, onShowMessage)
                    ToolCatalog.PHYSICS -> PhysicsToolContent(settings, onResultComputed, onSaveResult, onShowMessage)
                    ToolCatalog.SIMULATOR -> SimulatorToolContent(settings, onResultComputed, onSaveResult, onShowMessage)
                    ToolCatalog.FINANCIAL -> FinancialToolContent(settings, onResultComputed, onSaveResult, onShowMessage)
                    ToolCatalog.INVESTMENT -> InvestmentToolContent(onResultComputed, onSaveResult, onShowMessage)
                    ToolCatalog.LOAN -> LoanToolContent(onResultComputed, onSaveResult, onShowMessage)
                    ToolCatalog.PROGRAMMER -> ProgrammerToolContent(onResultComputed, onSaveResult, onShowMessage)
                    ToolCatalog.BINARY -> BinaryConverterToolContent(onResultComputed, onSaveResult, onShowMessage)
                    ToolCatalog.LOGIC_GATES -> LogicGatesToolContent(onResultComputed, onSaveResult, onShowMessage)
                    ToolCatalog.SCAN_SOLVE -> ScanSolveToolContent(aiViewModel, onResultComputed, onSaveResult, onShowMessage)
                    ToolCatalog.FORMULA_BUILDER -> FormulaBuilderToolContent(
                        settings = settings,
                        savedFormulas = savedFormulas,
                        onSaveFormula = onSaveCustomFormula,
                        onResultComputed = onResultComputed,
                        onSaveResult = onSaveResult,
                        onShowMessage = onShowMessage
                    )
                    ToolCatalog.EXPERIMENT_LAB -> ExperimentLabToolContent(settings, onResultComputed, onSaveResult, onShowMessage)
                    else -> AlgebraToolContent(settings, onResultComputed, onSaveResult, onShowMessage)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
