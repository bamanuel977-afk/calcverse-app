package com.example.ui.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.ScienceFinanceProgEngine
import com.example.model.CalculationResult
import com.example.model.ToolCatalog
import com.example.ui.components.CustomTextField
import com.example.ui.components.ResultCard
import com.example.ui.components.copyToClipboard
import com.example.ui.components.shareCalculationText
import com.example.ui.theme.LocalCalcverseColors
import com.example.ui.theme.MonoFontFamily

// ─── PROGRAMMER CALCULATOR ──────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgrammerToolContent(
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var inputA by remember { mutableStateOf("255") }
    var inputB by remember { mutableStateOf("15") }
    var radixA by remember { mutableIntStateOf(10) }
    var selectedOp by remember { mutableStateOf(ScienceFinanceProgEngine.BitwiseOp.AND) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<CalculationResult?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    val parsedA = remember(inputA, radixA) { inputA.trim().toLongOrNull(radixA) }

    Text("Input Base for A", style = MaterialTheme.typography.titleSmall)
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        listOf(10 to "DEC", 16 to "HEX", 8 to "OCT", 2 to "BIN").forEachIndexed { idx, (r, label) ->
            SegmentedButton(
                selected = radixA == r,
                onClick = {
                    val currentVal = parsedA
                    radixA = r
                    if (currentVal != null) {
                        inputA = currentVal.toString(r).uppercase()
                    }
                },
                shape = SegmentedButtonDefaults.itemShape(idx, 4)
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }

    CustomTextField(
        value = inputA,
        onValueChange = { inputA = it.uppercase() },
        label = "Value A (Base $radixA)",
        keyboardType = KeyboardType.Text
    )

    // Live synchronized base readout for A
    if (parsedA != null) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, LocalCalcverseColors.current.cardBorder)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BaseReadoutRow("DEC", parsedA.toString(10))
                BaseReadoutRow("HEX", "0x${parsedA.toString(16).uppercase()}")
                BaseReadoutRow("OCT", "0o${parsedA.toString(8)}")
                BaseReadoutRow("BIN", ScienceFinanceProgEngine.formatPaddedBinary(parsedA, 16))
            }
        }
    }

    Text("Bitwise Operation", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ScienceFinanceProgEngine.BitwiseOp.entries.forEach { op ->
            FilterChip(
                selected = selectedOp == op,
                onClick = { selectedOp = op },
                label = { Text(op.label) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }

    CustomTextField(
        value = inputB,
        onValueChange = { inputB = it },
        label = if (selectedOp in setOf(ScienceFinanceProgEngine.BitwiseOp.SHL, ScienceFinanceProgEngine.BitwiseOp.SHR)) {
            "Shift Count (bits)"
        } else {
            "Value B (Decimal)"
        },
        keyboardType = KeyboardType.Number
    )

    errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

    Button(
        onClick = {
            val aVal = parsedA
            val bVal = inputB.trim().toLongOrNull()
            if (aVal == null || bVal == null) {
                errorMsg = "Enter valid integer values for the selected base."
                return@Button
            }
            val computed = ScienceFinanceProgEngine.evaluateBitwise(aVal, bVal, selectedOp)
            errorMsg = null
            result = computed
            isSaved = false
            onResultComputed(computed)
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("programmer_eval_button"),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text("Evaluate ${selectedOp.label}")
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
private fun BaseReadoutRow(tag: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = tag,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

// ─── BINARY CONVERTER ───────────────────────────────────────────────────────────

@Composable
fun BinaryConverterToolContent(
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableIntStateOf(0) } // 0=Number Base, 1=Text <-> Binary
    var inputNum by remember { mutableStateOf("42") }
    var bitWidth by remember { mutableIntStateOf(8) }
    var textInput by remember { mutableStateOf("Hi") }
    var result by remember { mutableStateOf<CalculationResult?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        listOf("Number ↔ Binary", "ASCII Text → Binary").forEachIndexed { idx, label ->
            SegmentedButton(
                selected = mode == idx,
                onClick = { mode = idx; errorMsg = null },
                shape = SegmentedButtonDefaults.itemShape(idx, 2)
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }

    if (mode == 0) {
        CustomTextField(
            value = inputNum,
            onValueChange = { inputNum = it },
            label = "Decimal Integer",
            keyboardType = KeyboardType.Number
        )

        Text("Bit Width", style = MaterialTheme.typography.titleSmall)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf(8, 16, 32).forEachIndexed { idx, bits ->
                SegmentedButton(
                    selected = bitWidth == bits,
                    onClick = { bitWidth = bits },
                    shape = SegmentedButtonDefaults.itemShape(idx, 3)
                ) {
                    Text("$bits-bit", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

        Button(
            onClick = {
                val n = inputNum.trim().toLongOrNull()
                if (n == null) {
                    errorMsg = "Enter a valid integer."
                    return@Button
                }
                val bin = ScienceFinanceProgEngine.formatPaddedBinary(n, bitWidth)
                val computed = CalculationResult(
                    toolId = ToolCatalog.BINARY,
                    toolTitle = "Binary Converter ($bitWidth-bit)",
                    finalAnswer = bin,
                    formulaUsed = "Base-10 → Base-2 ($bitWidth-bit two's complement)",
                    inputValues = "Decimal $n",
                    units = "$bitWidth bits",
                    steps = listOf(
                        "Binary ($bitWidth-bit): $bin",
                        "Hexadecimal: 0x${n.toString(16).uppercase()}",
                        "Octal: 0o${n.toString(8)}"
                    )
                )
                errorMsg = null
                result = computed
                isSaved = false
                onResultComputed(computed)
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("binary_convert_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Convert to Binary")
        }
    } else {
        CustomTextField(
            value = textInput,
            onValueChange = { textInput = it },
            label = "ASCII Text",
            placeholder = "Type text to encode…",
            keyboardType = KeyboardType.Text
        )

        Button(
            onClick = {
                if (textInput.isEmpty()) {
                    errorMsg = "Enter text to encode."
                    return@Button
                }
                val bytes = textInput.toByteArray(Charsets.UTF_8)
                val binaryStr = bytes.joinToString(" ") { b ->
                    (b.toInt() and 0xFF).toString(2).padStart(8, '0')
                }
                val hexStr = bytes.joinToString(" ") { b ->
                    (b.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0')
                }
                val computed = CalculationResult(
                    toolId = ToolCatalog.BINARY,
                    toolTitle = "Binary Converter — ASCII",
                    finalAnswer = binaryStr,
                    formulaUsed = "UTF-8 / ASCII 8-bit encoding",
                    inputValues = "\"$textInput\"",
                    units = "${bytes.size * 8} bits",
                    steps = listOf(
                        "Character count: ${textInput.length}",
                        "Hex bytes: $hexStr",
                        "Binary stream: $binaryStr"
                    )
                )
                errorMsg = null
                result = computed
                isSaved = false
                onResultComputed(computed)
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Encode to Binary")
        }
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

// ─── LOGIC GATES ────────────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogicGatesToolContent(
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedGate by remember { mutableStateOf(ScienceFinanceProgEngine.LogicGate.XOR) }
    var inputA by remember { mutableStateOf(true) }
    var inputB by remember { mutableStateOf(false) }

    val output = selectedGate.evaluate(inputA, inputB)
    val ext = LocalCalcverseColors.current

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ScienceFinanceProgEngine.LogicGate.entries.forEach { gate ->
            FilterChip(
                selected = selectedGate == gate,
                onClick = { selectedGate = gate },
                label = { Text(gate.label) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }

    // Live Output Card
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${selectedGate.label} Gate",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = selectedGate.expression,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (output) ext.successContainer else MaterialTheme.colorScheme.errorContainer)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = if (output) "OUT = 1 (HIGH)" else "OUT = 0 (LOW)",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (output) ext.success else MaterialTheme.colorScheme.error
                    )
                }
            }

            HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Input A = ${if (inputA) "1 (TRUE)" else "0 (FALSE)"}", style = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily))
                Switch(checked = inputA, onCheckedChange = { inputA = it })
            }

            if (!selectedGate.isUnary) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Input B = ${if (inputB) "1 (TRUE)" else "0 (FALSE)"}", style = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily))
                    Switch(checked = inputB, onCheckedChange = { inputB = it })
                }
            }
        }
    }

    // Interactive Truth Table
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Truth Table", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(2.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Text("A", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                if (!selectedGate.isUnary) {
                    Text("B", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                }
                Text("Output Y", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
            }
            HorizontalDivider(color = ext.cardBorder)

            val rows = if (selectedGate.isUnary) {
                listOf(false to false, true to false)
            } else {
                listOf(false to false, false to true, true to false, true to true)
            }

            rows.forEach { (aVal, bVal) ->
                val yVal = selectedGate.evaluate(aVal, bVal)
                val isActive = aVal == inputA && (selectedGate.isUnary || bVal == inputB)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Text(if (aVal) "1" else "0", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily))
                    if (!selectedGate.isUnary) {
                        Text(if (bVal) "1" else "0", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily))
                    }
                    Text(
                        text = if (yVal) "1" else "0",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (yVal) ext.success else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    Button(
        onClick = {
            val res = CalculationResult(
                toolId = ToolCatalog.LOGIC_GATES,
                toolTitle = "Logic Gates — ${selectedGate.label}",
                finalAnswer = "Y = ${if (output) "1 (TRUE)" else "0 (FALSE)"}",
                formulaUsed = selectedGate.expression,
                inputValues = if (selectedGate.isUnary) "A = ${if (inputA) 1 else 0}" else "A = ${if (inputA) 1 else 0}, B = ${if (inputB) 1 else 0}",
                steps = listOf("Evaluated ${selectedGate.label} gate (${selectedGate.expression}) → ${if (output) "HIGH (1)" else "LOW (0)"}")
            )
            onResultComputed(res)
            onSaveResult(res)
            onShowMessage(context.getString(R.string.calc_saved_msg))
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text("Save Gate State to Workspace")
    }
}
