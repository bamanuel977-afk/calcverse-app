package com.example.ui.tools

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CustomFormulaEntity
import com.example.engine.ExpressionEvaluator
import com.example.model.AppSettings
import com.example.model.CalculationResult
import com.example.model.ToolCatalog
import com.example.ui.components.CustomTextField
import com.example.ui.components.LabeledCheckbox
import com.example.ui.components.LoadingIndicator
import com.example.ui.components.ResultCard
import com.example.ui.components.copyToClipboard
import com.example.ui.components.shareCalculationText
import com.example.ui.theme.LocalCalcverseColors
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.AiViewModel
import com.example.viewmodel.ScanSolveUiState
import kotlin.math.cos
import kotlin.math.exp

// ─── AI MATH TUTOR (Firebase AI Logic Streaming Chat) ───────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiTutorToolScreen(
    aiViewModel: AiViewModel,
    modifier: Modifier = Modifier
) {
    val messages by aiViewModel.messages.collectAsStateWithLifecycle()
    val isStreaming by aiViewModel.isTutorStreaming.collectAsStateWithLifecycle()
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .testTag("ai_tutor_screen")
    ) {
        // Starter suggestion chips when chat is fresh
        if (messages.size <= 1) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "Solve 2x² − 7x + 3 = 0",
                    "Explain chain rule with example",
                    "How does compound interest work?"
                ).forEach { prompt ->
                    FilterChip(
                        selected = false,
                        onClick = { aiViewModel.sendTutorPrompt(prompt) },
                        label = { Text(prompt, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = { aiViewModel.resetTutorChat() },
                    enabled = !isStreaming,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Topic")
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isFromUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        modifier = Modifier.widthIn(max = 310.dp),
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (msg.isFromUser) 18.dp else 4.dp,
                            bottomEnd = if (msg.isFromUser) 4.dp else 18.dp
                        ),
                        color = when {
                            msg.isError -> MaterialTheme.colorScheme.errorContainer
                            msg.isFromUser -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.surface
                        },
                        border = if (!msg.isFromUser && !msg.isError) {
                            BorderStroke(1.dp, LocalCalcverseColors.current.cardBorder)
                        } else null
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            if (msg.isStreaming && msg.text.isBlank()) {
                                LoadingIndicator(message = "Thinking…")
                            } else {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = when {
                                        msg.isError -> MaterialTheme.colorScheme.onErrorContainer
                                        msg.isFromUser -> MaterialTheme.colorScheme.onPrimary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom composer bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            border = BorderStroke(1.dp, LocalCalcverseColors.current.cardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(stringResource(R.string.ai_tutor_placeholder)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_tutor_input"),
                    shape = RoundedCornerShape(16.dp),
                    maxLines = 3
                )
                IconButton(
                    onClick = {
                        val toSend = inputText.trim()
                        if (toSend.isNotEmpty() && !isStreaming) {
                            inputText = ""
                            aiViewModel.sendTutorPrompt(toSend)
                        }
                    },
                    enabled = inputText.isNotBlank() && !isStreaming,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (inputText.isNotBlank() && !isStreaming) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                        .testTag("ai_tutor_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send question",
                        tint = if (inputText.isNotBlank() && !isStreaming) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

// ─── SCAN & SOLVE (Photo Picker + Camera Preview + Firebase AI Logic) ───────────

@Composable
fun ScanSolveToolContent(
    aiViewModel: AiViewModel,
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scanState by aiViewModel.scanState.collectAsStateWithLifecycle()
    val selectedBitmap by aiViewModel.selectedBitmap.collectAsStateWithLifecycle()
    var extraPrompt by remember { mutableStateOf("") }
    var isSaved by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val bitmap = decodeScaledBitmap(context, uri, 1280)
            if (bitmap != null) {
                aiViewModel.setScannedBitmap(bitmap)
            } else {
                onShowMessage("Could not load selected photo.")
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            aiViewModel.setScannedBitmap(bitmap)
        }
    }

    Text(
        text = "Select a photo of a handwritten or printed equation, take a quick snapshot, or type a problem below.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 50.dp)
                .testTag("scan_pick_photo_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.ai_scan_pick_photo))
        }

        OutlinedButton(
            onClick = { cameraLauncher.launch(null) },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 50.dp)
                .testTag("scan_take_photo_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.ai_scan_take_photo))
        }
    }

    selectedBitmap?.let { bmp ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Selected math problem image",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            IconButton(
                onClick = { aiViewModel.setScannedBitmap(null) },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .minimumInteractiveComponentSize()
            ) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove photo",
                        modifier = Modifier.padding(6.dp)
                    )
                }
            }
        }
    }

    CustomTextField(
        value = extraPrompt,
        onValueChange = { extraPrompt = it },
        label = "Problem text or instructions (optional if photo selected)",
        placeholder = "e.g. Solve for x: 3x + 5 = 20",
        singleLine = false,
        keyboardType = KeyboardType.Text,
        imeAction = ImeAction.Done
    )

    Button(
        onClick = {
            isSaved = false
            aiViewModel.solveScannedProblem(extraPrompt) { res ->
                onResultComputed(res)
            }
        },
        enabled = scanState !is ScanSolveUiState.Loading,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag("scan_solve_button"),
        shape = RoundedCornerShape(14.dp)
    ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.ai_scan_solve_btn))
    }

    when (val st = scanState) {
        is ScanSolveUiState.Idle -> Unit
        is ScanSolveUiState.Loading -> LoadingIndicator(message = "Analyzing problem & building step-by-step solution…")
        is ScanSolveUiState.Error -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = st.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
        is ScanSolveUiState.Success -> {
            ResultCard(
                result = st.result,
                isSavedOverride = isSaved,
                onCopy = {
                    copyToClipboard(context, st.result.toolTitle, st.result.finalAnswer)
                    onShowMessage(context.getString(R.string.calc_copied))
                },
                onSave = {
                    onSaveResult(st.result)
                    isSaved = true
                    onShowMessage(context.getString(R.string.calc_saved_msg))
                },
                onShare = { shareCalculationText(context, st.result) }
            )
        }
    }
}

private fun decodeScaledBitmap(context: android.content.Context, uri: Uri, maxDim: Int): Bitmap? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val original = BitmapFactory.decodeStream(stream) ?: return null
            val w = original.width
            val h = original.height
            if (w <= maxDim && h <= maxDim) return original
            val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
            Bitmap.createScaledBitmap(original, (w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1), true)
        }
    }.getOrNull()
}

// ─── FORMULA BUILDER ────────────────────────────────────────────────────────────

@Composable
fun FormulaBuilderToolContent(
    settings: AppSettings,
    savedFormulas: List<CustomFormulaEntity>,
    onSaveFormula: (name: String, expr: String, vars: List<String>, units: String, desc: String) -> Unit,
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableIntStateOf(0) } // 0=Evaluate Saved, 1=Create New
    var selectedFormula by remember(savedFormulas) { mutableStateOf(savedFormulas.firstOrNull()) }
    val varInputs = remember(selectedFormula?.id) { mutableStateMapOf<String, String>() }
    var evalError by remember { mutableStateOf<String?>(null) }
    var evalResult by remember { mutableStateOf<CalculationResult?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    // New formula fields
    var newName by remember { mutableStateOf("") }
    var newExpr by remember { mutableStateOf("0.5 * b * h") }
    var newVars by remember { mutableStateOf("b, h") }
    var newUnits by remember { mutableStateOf("units²") }
    var newDesc by remember { mutableStateOf("Area of a triangle") }
    var createError by remember { mutableStateOf<String?>(null) }

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        listOf("Evaluate Formulas", "Create Formula").forEachIndexed { idx, label ->
            SegmentedButton(
                selected = mode == idx,
                onClick = { mode = idx },
                shape = SegmentedButtonDefaults.itemShape(idx, 2)
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    if (mode == 0) {
        if (savedFormulas.isEmpty()) {
            Text(
                text = "No saved formulas yet. Switch to Create Formula to define your first reusable formula.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text("Choose Formula", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                savedFormulas.forEach { formula ->
                    val selected = selectedFormula?.id == formula.id
                    Card(
                        onClick = {
                            selectedFormula = formula
                            evalResult = null
                            evalError = null
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else LocalCalcverseColors.current.cardBorder
                        )
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(formula.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                formula.expression,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            selectedFormula?.let { formula ->
                val vars = formula.variablesCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                vars.forEach { v ->
                    CustomTextField(
                        value = varInputs[v] ?: "1",
                        onValueChange = { varInputs[v] = it },
                        label = "Variable $v"
                    )
                }

                evalError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

                Button(
                    onClick = {
                        val map = mutableMapOf<String, Double>()
                        for (v in vars) {
                            val num = (varInputs[v] ?: "1").toDoubleOrNull()
                            if (num == null) {
                                evalError = "Enter a valid numeric value for '$v'."
                                return@Button
                            }
                            map[v] = num
                        }
                        ExpressionEvaluator.evaluate(formula.expression, settings.angleUnit, map).fold(
                            onSuccess = { value ->
                                val formatted = ExpressionEvaluator.formatNumber(value, settings.decimalPrecision, settings.useThousandSeparators)
                                val res = CalculationResult(
                                    toolId = ToolCatalog.FORMULA_BUILDER,
                                    toolTitle = "Formula — ${formula.name}",
                                    finalAnswer = if (formula.units.isNotBlank()) "$formatted ${formula.units}" else formatted,
                                    formulaUsed = formula.expression,
                                    inputValues = map.entries.joinToString(", ") { "${it.key} = ${it.value}" },
                                    units = formula.units,
                                    steps = listOf(
                                        "Formula: ${formula.name} = ${formula.expression}",
                                        "Substitute values: ${map.entries.joinToString(", ") { "${it.key}=${it.value}" }}",
                                        "Result = $formatted ${formula.units}".trim()
                                    )
                                )
                                evalError = null
                                evalResult = res
                                isSaved = false
                                onResultComputed(res)
                            },
                            onFailure = { evalError = it.message }
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("formula_eval_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Evaluate ${formula.name}")
                }
            }

            evalResult?.let { res ->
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
    } else {
        CustomTextField(value = newName, onValueChange = { newName = it }, label = "Formula Name", placeholder = "e.g. Triangle Area", keyboardType = KeyboardType.Text)
        CustomTextField(value = newExpr, onValueChange = { newExpr = it }, label = "Mathematical Expression", placeholder = "e.g. 0.5 * b * h", keyboardType = KeyboardType.Text)
        CustomTextField(value = newVars, onValueChange = { newVars = it }, label = "Variables (comma separated)", placeholder = "e.g. b, h", keyboardType = KeyboardType.Text)
        CustomTextField(value = newUnits, onValueChange = { newUnits = it }, label = "Output Units (optional)", placeholder = "e.g. m², J, USD", keyboardType = KeyboardType.Text)
        CustomTextField(value = newDesc, onValueChange = { newDesc = it }, label = "Short Description", keyboardType = KeyboardType.Text)

        createError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

        Button(
            onClick = {
                val vars = newVars.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                if (newName.isBlank() || newExpr.isBlank()) {
                    createError = "Provide both a formula name and an expression."
                    return@Button
                }
                val testVars = vars.associateWith { 1.0 }
                ExpressionEvaluator.evaluate(newExpr, settings.angleUnit, testVars).fold(
                    onSuccess = {
                        onSaveFormula(newName, newExpr, vars, newUnits, newDesc)
                        createError = null
                        newName = ""
                        mode = 0
                        onShowMessage("Custom formula saved to Workspace")
                    },
                    onFailure = { createError = "Invalid expression: ${it.message}" }
                )
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("formula_save_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Save Formula")
        }
    }
}

// ─── EXPERIMENT LAB ─────────────────────────────────────────────────────────────

@Composable
fun ExperimentLabToolContent(
    settings: AppSettings,
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var modelIdx by remember { mutableIntStateOf(0) } // 0=Damped Wave, 1=Exponential Decay
    var amplitude by remember { mutableFloatStateOf(5f) }
    var damping by remember { mutableFloatStateOf(0.25f) }
    var frequency by remember { mutableFloatStateOf(2.0f) }
    var showEnvelope by remember { mutableStateOf(true) }
    var isSaved by remember { mutableStateOf(false) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val borderColor = LocalCalcverseColors.current.cardBorder

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        listOf("Damped Oscillator", "Exponential Decay").forEachIndexed { idx, label ->
            SegmentedButton(
                selected = modelIdx == idx,
                onClick = { modelIdx = idx; isSaved = false },
                shape = SegmentedButtonDefaults.itemShape(idx, 2)
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }

    // Real-time Lab Canvas
    Surface(
        modifier = Modifier.fillMaxWidth().height(210.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(210.dp).padding(16.dp)) {
            val w = size.width
            val h = size.height
            val midY = if (modelIdx == 0) h / 2f else h
            val maxT = 10.0
            val maxAmp = 10.0

            drawLine(borderColor, Offset(0f, midY), Offset(w, midY), strokeWidth = 2f)

            val wavePath = Path()
            val envPath = Path()
            val samples = 140
            for (i in 0..samples) {
                val t = maxT * i / samples
                val env = amplitude * exp(-damping * t)
                val yVal = if (modelIdx == 0) env * cos(frequency * t) else env
                val sx = ((t / maxT) * w).toFloat()
                val sy = if (modelIdx == 0) {
                    (midY - (yVal / maxAmp) * (h / 2f)).toFloat()
                } else {
                    (h - (yVal / maxAmp) * h).toFloat()
                }
                val esy = if (modelIdx == 0) {
                    (midY - (env / maxAmp) * (h / 2f)).toFloat()
                } else sy

                if (i == 0) {
                    wavePath.moveTo(sx, sy)
                    envPath.moveTo(sx, esy)
                } else {
                    wavePath.lineTo(sx, sy)
                    envPath.lineTo(sx, esy)
                }
            }

            if (showEnvelope && modelIdx == 0) {
                drawPath(envPath, color = secondaryColor.copy(alpha = 0.7f), style = Stroke(width = 3f))
            }
            drawPath(wavePath, color = primaryColor, style = Stroke(width = 6f, cap = StrokeCap.Round))
        }
    }

    SliderControlRow("Initial Amplitude (A)", ExpressionEvaluator.formatNumber(amplitude.toDouble(), 2, false), amplitude, 1f..10f) {
        amplitude = it; isSaved = false
    }
    SliderControlRow("Decay Rate (λ)", ExpressionEvaluator.formatNumber(damping.toDouble(), 2, false), damping, 0.05f..1.2f) {
        damping = it; isSaved = false
    }
    if (modelIdx == 0) {
        SliderControlRow("Angular Freq (ω)", "${ExpressionEvaluator.formatNumber(frequency.toDouble(), 2, false)} rad/s", frequency, 0.5f..6f) {
            frequency = it; isSaved = false
        }
        LabeledCheckbox(
            checked = showEnvelope,
            onCheckedChange = { showEnvelope = it },
            label = "Show exponential decay envelope"
        )
    }

    val halfLife = kotlin.math.ln(2.0) / damping.toDouble().coerceAtLeast(0.01)
    val valAtT5 = amplitude * exp(-damping * 5.0) * if (modelIdx == 0) cos(frequency * 5.0) else 1.0
    val fmt = { v: Double -> ExpressionEvaluator.formatNumber(v, settings.decimalPrecision, false) }

    val labResult = remember(modelIdx, amplitude, damping, frequency, settings.decimalPrecision) {
        CalculationResult(
            toolId = ToolCatalog.EXPERIMENT_LAB,
            toolTitle = if (modelIdx == 0) "Experiment Lab — Damped Oscillator" else "Experiment Lab — Decay",
            finalAnswer = "y(5) = ${fmt(valAtT5)}  |  t½ = ${fmt(halfLife)} s",
            formulaUsed = if (modelIdx == 0) "y(t) = A·e^(−λt)·cos(ωt)" else "y(t) = A·e^(−λt)",
            inputValues = "A = ${fmt(amplitude.toDouble())}, λ = ${fmt(damping.toDouble())}" +
                if (modelIdx == 0) ", ω = ${fmt(frequency.toDouble())}" else "",
            steps = listOf(
                "Envelope half-life t½ = ln(2) / λ = ${fmt(halfLife)} s",
                "Value at t = 5s: y(5) = ${fmt(valAtT5)}"
            )
        )
    }

    ResultCard(
        result = labResult,
        isSavedOverride = isSaved,
        onCopy = {
            copyToClipboard(context, labResult.toolTitle, labResult.finalAnswer)
            onShowMessage(context.getString(R.string.calc_copied))
        },
        onSave = {
            onResultComputed(labResult)
            onSaveResult(labResult)
            isSaved = true
            onShowMessage(context.getString(R.string.calc_saved_msg))
        },
        onShare = { shareCalculationText(context, labResult) }
    )
}
