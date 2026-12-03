package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppSettings
import com.example.model.CalculationResult
import com.example.ui.components.CalcKeyStyle
import com.example.ui.components.CalculatorButton
import com.example.ui.components.CalculatorDisplay
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyState
import com.example.ui.components.copyToClipboard
import com.example.ui.components.shareCalculationText
import com.example.ui.theme.LocalCalcverseColors
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.CalculatorUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    state: CalculatorUiState,
    settings: AppSettings,
    history: List<CalculationResult>,
    onToggleAngleUnit: () -> Unit,
    onToggleScientific: () -> Unit,
    onInput: (String) -> Unit,
    onFunction: (String) -> Unit,
    onToggleSign: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEvaluate: () -> Unit,
    onMemoryClear: () -> Unit,
    onMemoryRecall: () -> Unit,
    onMemoryAdd: () -> Unit,
    onMemorySubtract: () -> Unit,
    onMemoryStore: () -> Unit,
    onLoadFromHistory: (String) -> Unit,
    onSaveLastResult: (CalculationResult) -> Unit,
    onClearHistory: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showHistorySheet by remember { mutableStateOf(false) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    // Non-scrolling single-screen responsive layout adapting to small, medium & large phones
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("calculator_screen")
    ) {
        val isCompactScreen = maxHeight < 560.dp
        val keyGap = if (isCompactScreen) 6.dp else 8.dp
        val sectionGap = if (isCompactScreen) 6.dp else 8.dp
        val horizontalPad = if (isCompactScreen) 10.dp else 14.dp
        val verticalPad = if (isCompactScreen) 6.dp else 8.dp
        val memoryRowHeight = if (isCompactScreen) 34.dp else 38.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPad, vertical = verticalPad),
            verticalArrangement = Arrangement.spacedBy(sectionGap)
        ) {
            // 1. Slim Top Control Bar: DEG/RAD, Sci toggle, History, compact Overflow Menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = true,
                    onClick = onToggleAngleUnit,
                    label = { Text(settings.angleUnit.label, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("calc_angle_toggle"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )

                FilterChip(
                    selected = state.isScientificExpanded,
                    onClick = onToggleScientific,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Functions,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.calc_scientific), style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("calc_sci_toggle")
                )

                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = { showHistorySheet = true },
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("calc_history_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = stringResource(R.string.calc_history),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("calc_overflow_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More calculator actions",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Copy Result") },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                val toCopy = state.lastResult?.finalAnswer ?: state.displayResult
                                copyToClipboard(context, "Calcverse result", toCopy)
                                onShowMessage(context.getString(R.string.calc_copied))
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Save to Workspace") },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (state.lastResult?.isSaved == true) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = null
                                )
                            },
                            enabled = state.lastResult != null,
                            onClick = {
                                showOverflowMenu = false
                                state.lastResult?.let { res ->
                                    onSaveLastResult(res)
                                    onShowMessage(context.getString(R.string.calc_saved_msg))
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Share Result") },
                            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                            enabled = state.lastResult != null,
                            onClick = {
                                showOverflowMenu = false
                                state.lastResult?.let { res ->
                                    shareCalculationText(context, res)
                                }
                            }
                        )
                    }
                }
            }

            // 2. Responsive Display Area (proportional weight so entire calculator fits 1 screen)
            CalculatorDisplay(
                previousExpression = state.previousExpression,
                primaryText = state.displayResult,
                livePreview = state.livePreview,
                errorMessage = state.errorMessage,
                angleUnit = settings.angleUnit,
                hasMemory = state.hasMemory,
                isFinalResult = state.justEvaluated,
                modifier = Modifier.weight(if (state.isScientificExpanded) 0.95f else 1.25f)
            )

            // 3. Slim Memory Row (MC, MR, M+, M-, MS)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(memoryRowHeight),
                horizontalArrangement = Arrangement.spacedBy(keyGap)
            ) {
                CalculatorButton(
                    label = "MC",
                    onClick = onMemoryClear,
                    style = CalcKeyStyle.FUNCTION,
                    compactText = true,
                    enableHaptics = settings.hapticFeedback,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    testTagName = "calc_mem_MC"
                )
                CalculatorButton(
                    label = "MR",
                    onClick = onMemoryRecall,
                    style = CalcKeyStyle.FUNCTION,
                    compactText = true,
                    enableHaptics = settings.hapticFeedback,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    testTagName = "calc_mem_MR"
                )
                CalculatorButton(
                    label = "M+",
                    onClick = onMemoryAdd,
                    style = CalcKeyStyle.FUNCTION,
                    compactText = true,
                    enableHaptics = settings.hapticFeedback,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    testTagName = "calc_mem_M+"
                )
                CalculatorButton(
                    label = "M−",
                    onClick = onMemorySubtract,
                    style = CalcKeyStyle.FUNCTION,
                    compactText = true,
                    enableHaptics = settings.hapticFeedback,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    testTagName = "calc_mem_M-"
                )
                CalculatorButton(
                    label = "MS",
                    onClick = onMemoryStore,
                    style = CalcKeyStyle.FUNCTION,
                    compactText = true,
                    enableHaptics = settings.hapticFeedback,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    testTagName = "calc_mem_MS"
                )
            }

            // 4. Expandable Scientific Function Keypad (fits on-screen via proportional weight)
            if (state.isScientificExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.25f),
                    verticalArrangement = Arrangement.spacedBy(keyGap)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(keyGap)
                    ) {
                        ScientificKey("sin", settings.hapticFeedback, Modifier.weight(1f)) { onFunction("sin(") }
                        ScientificKey("cos", settings.hapticFeedback, Modifier.weight(1f)) { onFunction("cos(") }
                        ScientificKey("tan", settings.hapticFeedback, Modifier.weight(1f)) { onFunction("tan(") }
                        ScientificKey("ln", settings.hapticFeedback, Modifier.weight(1f)) { onFunction("ln(") }
                        ScientificKey("log", settings.hapticFeedback, Modifier.weight(1f)) { onFunction("log(") }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(keyGap)
                    ) {
                        ScientificKey("√", settings.hapticFeedback, Modifier.weight(1f)) { onFunction("√(") }
                        ScientificKey("x²", settings.hapticFeedback, Modifier.weight(1f)) { onInput("^2") }
                        ScientificKey("xʸ", settings.hapticFeedback, Modifier.weight(1f)) { onInput("^") }
                        ScientificKey("π", settings.hapticFeedback, Modifier.weight(1f)) { onInput("π") }
                        ScientificKey("e", settings.hapticFeedback, Modifier.weight(1f)) { onInput("e") }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(keyGap)
                    ) {
                        ScientificKey("(", settings.hapticFeedback, Modifier.weight(1f)) { onInput("(") }
                        ScientificKey(")", settings.hapticFeedback, Modifier.weight(1f)) { onInput(")") }
                        ScientificKey("n!", settings.hapticFeedback, Modifier.weight(1f)) { onInput("!") }
                        ScientificKey("1/x", settings.hapticFeedback, Modifier.weight(1f)) { onFunction("1/(") }
                        ScientificKey("Ans", settings.hapticFeedback, Modifier.weight(1f)) { onInput("Ans") }
                    }
                }
            }

            // 5. Primary 4×5 Numeric & Operator Keypad (fills remaining screen space cleanly)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(if (state.isScientificExpanded) 2.55f else 3.35f),
                verticalArrangement = Arrangement.spacedBy(keyGap)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(keyGap)
                ) {
                    KeypadKey("AC", CalcKeyStyle.CLEAR, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f), onClear)
                    KeypadKey("⌫", CalcKeyStyle.OPERATOR, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f), onBackspace)
                    KeypadKey("%", CalcKeyStyle.OPERATOR, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f)) { onInput("%") }
                    KeypadKey("÷", CalcKeyStyle.OPERATOR, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f)) { onInput("÷") }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(keyGap)
                ) {
                    KeypadKey("7", CalcKeyStyle.NUMBER, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f)) { onInput("7") }
                    KeypadKey("8", CalcKeyStyle.NUMBER, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f)) { onInput("8") }
                    KeypadKey("9", CalcKeyStyle.NUMBER, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f)) { onInput("9") }
                    KeypadKey("×", CalcKeyStyle.OPERATOR, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f)) { onInput("×") }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(keyGap)
                ) {
                    KeypadKey("4", CalcKeyStyle.NUMBER, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f)) { onInput("4") }
                    KeypadKey("5", CalcKeyStyle.NUMBER, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f)) { onInput("5") }
                    KeypadKey("6", CalcKeyStyle.NUMBER, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f)) { onInput("6") }
                    KeypadKey("−", CalcKeyStyle.OPERATOR, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f)) { onInput("−") }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(keyGap)
                ) {
                    KeypadKey("1", CalcKeyStyle.NUMBER, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f)) { onInput("1") }
                    KeypadKey("2", CalcKeyStyle.NUMBER, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f)) { onInput("2") }
                    KeypadKey("3", CalcKeyStyle.NUMBER, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f)) { onInput("3") }
                    KeypadKey("+", CalcKeyStyle.OPERATOR, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f)) { onInput("+") }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(keyGap)
                ) {
                    KeypadKey("±", CalcKeyStyle.NUMBER, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f), onToggleSign)
                    KeypadKey("0", CalcKeyStyle.NUMBER, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f)) { onInput("0") }
                    KeypadKey(".", CalcKeyStyle.NUMBER, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f)) { onInput(".") }
                    KeypadKey("=", CalcKeyStyle.EQUALS, isCompactScreen, settings.hapticFeedback, Modifier.weight(1f), onEvaluate)
                }
            }
        }
    }

    // History Bottom Sheet (includes Load, Copy, Save to Workspace, and Share)
    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.calc_history),
                        style = MaterialTheme.typography.titleLarge
                    )
                    if (history.isNotEmpty()) {
                        TextButton(
                            onClick = { showClearHistoryConfirm = true },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.action_clear))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (history.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.History,
                        title = stringResource(R.string.workspace_empty_history_title),
                        message = stringResource(R.string.workspace_empty_history_msg)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(history, key = { "hist_${it.id}" }) { item ->
                            Card(
                                onClick = {
                                    onLoadFromHistory(item.formulaUsed.ifBlank { item.finalAnswer })
                                    showHistorySheet = false
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                border = BorderStroke(1.dp, LocalCalcverseColors.current.cardBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.formulaUsed.ifBlank { item.toolTitle },
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "= ${item.finalAnswer}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onSaveLastResult(item)
                                            onShowMessage(context.getString(R.string.calc_saved_msg))
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (item.isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = stringResource(R.string.action_save),
                                            tint = if (item.isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            copyToClipboard(context, item.toolTitle, item.finalAnswer)
                                            onShowMessage(context.getString(R.string.calc_copied))
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = stringResource(R.string.action_copy),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearHistoryConfirm) {
        ConfirmationDialog(
            title = stringResource(R.string.calc_clear_history),
            message = stringResource(R.string.calc_clear_history_msg),
            confirmLabel = stringResource(R.string.action_clear),
            isDestructive = true,
            onConfirm = {
                onClearHistory()
                showClearHistoryConfirm = false
            },
            onDismiss = { showClearHistoryConfirm = false }
        )
    }
}

@Composable
private fun ScientificKey(
    label: String,
    haptics: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    CalculatorButton(
        label = label,
        onClick = onClick,
        style = CalcKeyStyle.FUNCTION,
        compactText = true,
        enableHaptics = haptics,
        modifier = modifier.fillMaxHeight()
    )
}

@Composable
private fun KeypadKey(
    label: String,
    style: CalcKeyStyle,
    compactText: Boolean,
    haptics: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    CalculatorButton(
        label = label,
        onClick = onClick,
        style = style,
        compactText = compactText,
        enableHaptics = haptics,
        modifier = modifier.fillMaxHeight()
    )
}
