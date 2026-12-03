package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.configureAppCheck
import com.example.model.ToolCatalog
import com.example.model.ToolCategory
import com.example.ui.components.BottomNavigationBar
import com.example.ui.components.NavDestination
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolDetailScreen
import com.example.ui.screens.WorkspaceScreen
import com.example.ui.theme.CalcverseTheme
import com.example.viewmodel.AiViewModel
import com.example.viewmodel.CalcverseViewModel
import kotlinx.coroutines.launch

private const val ROUTE_TOOL_DETAIL = "tool/{toolId}"

class MainActivity : ComponentActivity() {

    private var returnToCalculatorSignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI or ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Enable modern edge-to-edge system bars
        enableEdgeToEdge()

        // If reopened after OS process death (not an in-process configuration change),
        // ensure the user lands back on the Main Calculator rather than an unrelated screen.
        if (savedInstanceState != null && !processActive) {
            returnToCalculatorSignal++
        }
        processActive = true

        setContent {
            CalcverseApp(returnToCalculatorSignal = returnToCalculatorSignal)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_MAIN || intent.hasCategory(Intent.CATEGORY_LAUNCHER)) {
            returnToCalculatorSignal++
        }
    }

    companion object {
        private var processActive = false
    }
}

@Composable
fun CalcverseApp(
    returnToCalculatorSignal: Int = 0,
    mainViewModel: CalcverseViewModel = viewModel(),
    aiViewModel: AiViewModel = viewModel()
) {
    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val calcState by mainViewModel.calcState.collectAsStateWithLifecycle()
    val recentCalculations by mainViewModel.recentCalculations.collectAsStateWithLifecycle()
    val savedCalculations by mainViewModel.savedCalculations.collectAsStateWithLifecycle()
    val customFormulas by mainViewModel.customFormulas.collectAsStateWithLifecycle()
    val favoriteToolIds by mainViewModel.favoriteToolIds.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var exploreSelectedCategory by remember { mutableStateOf<ToolCategory?>(null) }
    var workspaceInitialTab by remember { mutableIntStateOf(0) }

    // Return to Main Calculator whenever the app is reopened via launcher or after process death.
    var handledReturnSignal by remember { mutableIntStateOf(0) }
    LaunchedEffect(returnToCalculatorSignal, currentRoute) {
        if (returnToCalculatorSignal > handledReturnSignal && currentRoute != null) {
            handledReturnSignal = returnToCalculatorSignal
            if (currentRoute != NavDestination.CALCULATE.route) {
                navController.navigate(NavDestination.CALCULATE.route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        inclusive = false
                        saveState = false
                    }
                    launchSingleTop = true
                    restoreState = false
                }
            }
        }
    }

    val showMessage: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navigateToTab: (NavDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openTool: (String) -> Unit = { toolId ->
        if (toolId == ToolCatalog.SCIENTIFIC) {
            mainViewModel.setScientificExpanded(true)
            navigateToTab(NavDestination.CALCULATE)
        } else {
            navController.navigate("tool/$toolId")
        }
    }

    val showBottomBar = currentRoute in NavDestination.entries.map { it.route }

    CalcverseTheme(themeMode = settings.themeMode) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showBottomBar) {
                    BottomNavigationBar(
                        currentRoute = currentRoute,
                        onNavigate = navigateToTab
                    )
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = NavDestination.CALCULATE.route,
                modifier = if (showBottomBar) Modifier.padding(innerPadding) else Modifier.fillMaxSize()
            ) {
                composable(NavDestination.HOME.route) {
                    HomeScreen(
                        favoriteToolIds = favoriteToolIds,
                        recentCalculations = recentCalculations,
                        onOpenCalculator = { navigateToTab(NavDestination.CALCULATE) },
                        onOpenTool = openTool,
                        onOpenCategory = { cat ->
                            exploreSelectedCategory = cat
                            navigateToTab(NavDestination.EXPLORE)
                        },
                        onOpenWorkspaceHistory = {
                            workspaceInitialTab = 2
                            navigateToTab(NavDestination.WORKSPACE)
                        },
                        onToggleFavorite = mainViewModel::toggleFavorite,
                        onLoadRecentExpression = { record ->
                            if (record.toolId == ToolCatalog.SCIENTIFIC) {
                                mainViewModel.loadExpressionIntoCalculator(record.formulaUsed)
                                navigateToTab(NavDestination.CALCULATE)
                            } else {
                                openTool(record.toolId)
                            }
                        }
                    )
                }

                composable(NavDestination.CALCULATE.route) {
                    CalculatorScreen(
                        state = calcState,
                        settings = settings,
                        history = recentCalculations,
                        onToggleAngleUnit = mainViewModel::toggleAngleUnit,
                        onToggleScientific = mainViewModel::toggleScientificPanel,
                        onInput = mainViewModel::onCalcInput,
                        onFunction = mainViewModel::onCalcFunction,
                        onToggleSign = mainViewModel::onCalcToggleSign,
                        onBackspace = mainViewModel::onCalcBackspace,
                        onClear = mainViewModel::onCalcClear,
                        onEvaluate = mainViewModel::onCalcEvaluate,
                        onMemoryClear = mainViewModel::onMemoryClear,
                        onMemoryRecall = mainViewModel::onMemoryRecall,
                        onMemoryAdd = mainViewModel::onMemoryAdd,
                        onMemorySubtract = mainViewModel::onMemorySubtract,
                        onMemoryStore = mainViewModel::onMemoryStore,
                        onLoadFromHistory = mainViewModel::loadExpressionIntoCalculator,
                        onSaveLastResult = { res -> mainViewModel.saveResultToWorkspace(res) },
                        onClearHistory = mainViewModel::clearHistory,
                        onShowMessage = showMessage
                    )
                }

                composable(NavDestination.EXPLORE.route) {
                    ExploreScreen(
                        selectedCategory = exploreSelectedCategory,
                        favoriteToolIds = favoriteToolIds,
                        onSelectCategory = { exploreSelectedCategory = it },
                        onOpenTool = openTool,
                        onToggleFavorite = mainViewModel::toggleFavorite
                    )
                }

                composable(NavDestination.WORKSPACE.route) {
                    WorkspaceScreen(
                        initialTab = workspaceInitialTab,
                        savedCalculations = savedCalculations,
                        customFormulas = customFormulas,
                        history = recentCalculations,
                        onRemoveSaved = mainViewModel::removeSavedFlag,
                        onDeleteCalculation = mainViewModel::deleteCalculation,
                        onClearHistory = mainViewModel::clearHistory,
                        onOpenFormulaBuilder = { openTool(ToolCatalog.FORMULA_BUILDER) },
                        onDeleteFormula = mainViewModel::deleteCustomFormula,
                        onOpenCalculatorWith = { expr ->
                            mainViewModel.loadExpressionIntoCalculator(expr)
                            navigateToTab(NavDestination.CALCULATE)
                        },
                        onShowMessage = showMessage
                    )
                }

                composable(NavDestination.SETTINGS.route) {
                    SettingsScreen(
                        settings = settings,
                        onSetThemeMode = mainViewModel::setThemeMode,
                        onSetAngleUnit = mainViewModel::setAngleUnit,
                        onSetPrecision = mainViewModel::setDecimalPrecision,
                        onSetThousandSeparators = mainViewModel::setThousandSeparators,
                        onSetHapticFeedback = mainViewModel::setHapticFeedback,
                        onClearHistory = mainViewModel::clearHistory,
                        onResetFavorites = mainViewModel::resetDefaultFavorites,
                        onShowMessage = showMessage
                    )
                }

                composable(
                    route = ROUTE_TOOL_DETAIL,
                    arguments = listOf(navArgument("toolId") { type = NavType.StringType })
                ) { entry ->
                    val toolId = entry.arguments?.getString("toolId") ?: ToolCatalog.ALGEBRA
                    ToolDetailScreen(
                        toolId = toolId,
                        settings = settings,
                        isFavorite = toolId in favoriteToolIds,
                        savedFormulas = customFormulas,
                        aiViewModel = aiViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onToggleFavorite = { mainViewModel.toggleFavorite(toolId) },
                        onResultComputed = { res -> mainViewModel.logToolResult(res) },
                        onSaveResult = { res -> mainViewModel.saveResultToWorkspace(res) },
                        onSaveCustomFormula = mainViewModel::saveCustomFormula,
                        onShowMessage = showMessage
                    )
                }
            }
        }
    }
}
