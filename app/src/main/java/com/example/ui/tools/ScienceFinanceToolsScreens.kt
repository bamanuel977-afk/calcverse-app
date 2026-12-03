package com.example.ui.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.ExpressionEvaluator
import com.example.engine.ScienceFinanceProgEngine
import com.example.model.AppSettings
import com.example.model.CalculationResult
import com.example.ui.components.CustomTextField
import com.example.ui.components.ResultCard
import com.example.ui.components.copyToClipboard
import com.example.ui.components.shareCalculationText
import com.example.ui.theme.LocalCalcverseColors
import com.example.ui.theme.MonoFontFamily

// ─── ENGINEERING CALCULATOR ─────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EngineeringToolContent(
    settings: AppSettings,
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableIntStateOf(0) } // 0=Ohm's Law, 1=Unit Converter
    var voltage by remember { mutableStateOf("12") }
    var current by remember { mutableStateOf("") }
    var resistance by remember { mutableStateOf("470") }

    var unitGroup by remember { mutableStateOf(ScienceFinanceProgEngine.UnitGroup.LENGTH) }
    var unitInput by remember { mutableStateOf("100") }
    var fromIdx by remember { mutableIntStateOf(0) }
    var toIdx by remember { mutableIntStateOf(1) }

    var errorMsg by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<CalculationResult?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        listOf("Ohm's Law", "Unit Converter").forEachIndexed { idx, label ->
            SegmentedButton(
                selected = mode == idx,
                onClick = { mode = idx; errorMsg = null },
                shape = SegmentedButtonDefaults.itemShape(idx, 2)
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    if (mode == 0) {
        Text(
            text = "Enter any two values and leave one blank to solve (V = I × R).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CustomTextField(value = voltage, onValueChange = { voltage = it }, label = "Voltage V (Volts)")
        CustomTextField(value = current, onValueChange = { current = it }, label = "Current I (Amperes)")
        CustomTextField(value = resistance, onValueChange = { resistance = it }, label = "Resistance R (Ohms)")

        errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

        Button(
            onClick = {
                ScienceFinanceProgEngine.calculateOhmsLaw(
                    voltage = voltage.trim().toDoubleOrNull(),
                    current = current.trim().toDoubleOrNull(),
                    resistance = resistance.trim().toDoubleOrNull(),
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
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("engineering_solve_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Solve Circuit")
        }
    } else {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ScienceFinanceProgEngine.UnitGroup.entries.forEach { group ->
                FilterChip(
                    selected = unitGroup == group,
                    onClick = {
                        unitGroup = group
                        fromIdx = 0
                        toIdx = 1.coerceAtMost(group.units.lastIndex)
                    },
                    label = { Text(group.label) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        CustomTextField(value = unitInput, onValueChange = { unitInput = it }, label = "Value to convert")

        Text("From Unit", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            unitGroup.units.forEachIndexed { idx, (label, _) ->
                FilterChip(
                    selected = fromIdx == idx,
                    onClick = { fromIdx = idx },
                    label = { Text(label) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        Text("To Unit", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            unitGroup.units.forEachIndexed { idx, (label, _) ->
                FilterChip(
                    selected = toIdx == idx,
                    onClick = { toIdx = idx },
                    label = { Text(label) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

        Button(
            onClick = {
                val v = unitInput.toDoubleOrNull()
                if (v == null) {
                    errorMsg = "Enter a valid numeric value."
                    return@Button
                }
                val computed = ScienceFinanceProgEngine.convertUnit(v, unitGroup, fromIdx, toIdx, settings.decimalPrecision)
                errorMsg = null
                result = computed
                isSaved = false
                onResultComputed(computed)
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Convert Units")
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

// ─── PHYSICS CALCULATOR ─────────────────────────────────────────────────────────

@Composable
fun PhysicsToolContent(
    settings: AppSettings,
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableIntStateOf(0) } // 0=Kinematics, 1=Energy, 2=Waves
    var p1 by remember { mutableStateOf("10") }
    var p2 by remember { mutableStateOf("9.81") }
    var p3 by remember { mutableStateOf("5") }
    var p4 by remember { mutableStateOf("9.81") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<CalculationResult?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        listOf("Kinematics", "Energy", "Waves").forEachIndexed { idx, label ->
            SegmentedButton(
                selected = mode == idx,
                onClick = { mode = idx; errorMsg = null },
                shape = SegmentedButtonDefaults.itemShape(idx, 3)
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    when (mode) {
        0 -> {
            CustomTextField(value = p1, onValueChange = { p1 = it }, label = "Initial velocity u (m/s)")
            CustomTextField(value = p2, onValueChange = { p2 = it }, label = "Acceleration a (m/s²)")
            CustomTextField(value = p3, onValueChange = { p3 = it }, label = "Time t (s)")
        }
        1 -> {
            CustomTextField(value = p1, onValueChange = { p1 = it }, label = "Mass m (kg)")
            CustomTextField(value = p2, onValueChange = { p2 = it }, label = "Velocity v (m/s)")
            CustomTextField(value = p3, onValueChange = { p3 = it }, label = "Height h (m)")
            CustomTextField(value = p4, onValueChange = { p4 = it }, label = "Gravity g (m/s²)")
        }
        else -> {
            CustomTextField(value = p1, onValueChange = { p1 = it }, label = "Frequency f (Hz)")
            CustomTextField(value = p2, onValueChange = { p2 = it }, label = "Wavelength λ (m)")
        }
    }

    errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

    Button(
        onClick = {
            val v1 = p1.toDoubleOrNull()
            val v2 = p2.toDoubleOrNull()
            if (v1 == null || v2 == null) {
                errorMsg = "Enter valid numbers for all inputs."
                return@Button
            }
            val computed = when (mode) {
                0 -> {
                    val v3 = p3.toDoubleOrNull() ?: run { errorMsg = "Invalid time"; return@Button }
                    ScienceFinanceProgEngine.calculateKinematics(v1, v2, v3, settings.decimalPrecision)
                }
                1 -> {
                    val v3 = p3.toDoubleOrNull() ?: run { errorMsg = "Invalid height"; return@Button }
                    val v4 = p4.toDoubleOrNull() ?: 9.81
                    ScienceFinanceProgEngine.calculateEnergy(v1, v2, v3, v4, settings.decimalPrecision)
                }
                else -> ScienceFinanceProgEngine.calculateWave(v1, v2, settings.decimalPrecision)
            }
            errorMsg = null
            result = computed
            isSaved = false
            onResultComputed(computed)
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("physics_compute_button"),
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

// ─── REAL-WORLD SIMULATOR (PROJECTILE MOTION) ───────────────────────────────────

@Composable
fun SimulatorToolContent(
    settings: AppSettings,
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var velocity by remember { mutableFloatStateOf(28f) }
    var angle by remember { mutableFloatStateOf(45f) }
    var gravity by remember { mutableFloatStateOf(9.81f) }
    var height by remember { mutableFloatStateOf(0f) }
    var isSaved by remember { mutableStateOf(false) }

    val sim = remember(velocity, angle, gravity, height, settings.decimalPrecision) {
        ScienceFinanceProgEngine.simulateProjectile(
            initialVelocity = velocity.toDouble(),
            angleDeg = angle.toDouble(),
            gravity = gravity.toDouble(),
            initialHeight = height.toDouble(),
            precision = settings.decimalPrecision
        )
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val borderColor = LocalCalcverseColors.current.cardBorder

    // Trajectory Canvas
    Surface(
        modifier = Modifier.fillMaxWidth().height(210.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(210.dp).padding(16.dp)) {
            val w = size.width
            val h = size.height
            val maxX = sim.range.coerceAtLeast(1.0)
            val maxY = sim.maxHeight.coerceAtLeast(1.0) * 1.15

            // Ground line
            drawLine(borderColor, Offset(0f, h), Offset(w, h), strokeWidth = 3f)

            val path = Path()
            sim.points.forEachIndexed { idx, (x, y) ->
                val sx = ((x / maxX) * w).toFloat()
                val sy = (h - (y / maxY) * h).toFloat()
                if (idx == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
            }
            drawPath(path, color = primaryColor, style = Stroke(width = 6f, cap = StrokeCap.Round))

            // Peak marker
            val peakPt = sim.points.maxByOrNull { it.second }
            if (peakPt != null) {
                val px = ((peakPt.first / maxX) * w).toFloat()
                val py = (h - (peakPt.second / maxY) * h).toFloat()
                drawCircle(color = secondaryColor, radius = 9f, center = Offset(px, py))
            }
        }
    }

    SliderControlRow("Launch Velocity", "${velocity.toInt()} m/s", velocity, 5f..80f) { velocity = it; isSaved = false }
    SliderControlRow("Launch Angle", "${angle.toInt()}°", angle, 5f..85f) { angle = it; isSaved = false }
    SliderControlRow("Initial Height", "${height.toInt()} m", height, 0f..50f) { height = it; isSaved = false }
    SliderControlRow("Gravity (g)", "${ExpressionEvaluator.formatNumber(gravity.toDouble(), 2, false)} m/s²", gravity, 1.6f..25f) { gravity = it; isSaved = false }

    ResultCard(
        result = sim.result,
        isSavedOverride = isSaved,
        onCopy = {
            copyToClipboard(context, sim.result.toolTitle, sim.result.finalAnswer)
            onShowMessage(context.getString(R.string.calc_copied))
        },
        onSave = {
            onResultComputed(sim.result)
            onSaveResult(sim.result)
            isSaved = true
            onShowMessage(context.getString(R.string.calc_saved_msg))
        },
        onShare = { shareCalculationText(context, sim.result) }
    )
}

@Composable
fun SliderControlRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(valueLabel, style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}

// ─── FINANCIAL CALCULATOR ───────────────────────────────────────────────────────

@Composable
fun FinancialToolContent(
    settings: AppSettings,
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var principal by remember { mutableStateOf("10000") }
    var rate by remember { mutableStateOf("7.5") }
    var years by remember { mutableStateOf("10") }
    var compoundsPerYear by remember { mutableIntStateOf(12) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<CalculationResult?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    CustomTextField(value = principal, onValueChange = { principal = it }, label = "Principal Amount ($)")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        CustomTextField(value = rate, onValueChange = { rate = it }, label = "Annual Rate (%)", modifier = Modifier.weight(1f))
        CustomTextField(value = years, onValueChange = { years = it }, label = "Years", modifier = Modifier.weight(1f))
    }

    Text("Compounding Frequency", style = MaterialTheme.typography.titleSmall)
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        listOf(1 to "Yearly", 4 to "Quarterly", 12 to "Monthly").forEachIndexed { idx, (n, label) ->
            SegmentedButton(
                selected = compoundsPerYear == n,
                onClick = { compoundsPerYear = n },
                shape = SegmentedButtonDefaults.itemShape(idx, 3)
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }

    errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

    Button(
        onClick = {
            val p = principal.toDoubleOrNull()
            val r = rate.toDoubleOrNull()
            val t = years.toDoubleOrNull()
            if (p == null || r == null || t == null || p < 0 || t < 0) {
                errorMsg = "Enter valid non-negative financial values."
                return@Button
            }
            val computed = ScienceFinanceProgEngine.calculateCompoundInterest(p, r, t, compoundsPerYear, settings.decimalPrecision)
            errorMsg = null
            result = computed
            isSaved = false
            onResultComputed(computed)
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("financial_compute_button"),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text("Calculate Compound Growth")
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

// ─── INVESTMENT CALCULATOR ──────────────────────────────────────────────────────

@Composable
fun InvestmentToolContent(
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var initial by remember { mutableStateOf("5000") }
    var monthly by remember { mutableStateOf("300") }
    var annualRate by remember { mutableStateOf("8.5") }
    var years by remember { mutableStateOf("15") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var analysis by remember { mutableStateOf<ScienceFinanceProgEngine.InvestmentAnalysis?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val borderColor = LocalCalcverseColors.current.cardBorder

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        CustomTextField(value = initial, onValueChange = { initial = it }, label = "Initial ($)", modifier = Modifier.weight(1f))
        CustomTextField(value = monthly, onValueChange = { monthly = it }, label = "Monthly ($)", modifier = Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        CustomTextField(value = annualRate, onValueChange = { annualRate = it }, label = "Return (%/yr)", modifier = Modifier.weight(1f))
        CustomTextField(value = years, onValueChange = { years = it }, label = "Horizon (yrs)", modifier = Modifier.weight(1f))
    }

    errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

    Button(
        onClick = {
            val initVal = initial.toDoubleOrNull()
            val monVal = monthly.toDoubleOrNull()
            val rateVal = annualRate.toDoubleOrNull()
            val yrsVal = years.toIntOrNull()
            if (initVal == null || monVal == null || rateVal == null || yrsVal == null || yrsVal <= 0) {
                errorMsg = "Enter valid investment inputs (years ≥ 1)."
                return@Button
            }
            val computed = ScienceFinanceProgEngine.calculateInvestment(initVal, monVal, rateVal, yrsVal)
            errorMsg = null
            analysis = computed
            isSaved = false
            onResultComputed(computed.result)
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("investment_compute_button"),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text("Project Investment")
    }

    analysis?.let { data ->
        // Portfolio Growth Curve Canvas
        Surface(
            modifier = Modifier.fillMaxWidth().height(180.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(180.dp).padding(16.dp)) {
                val w = size.width
                val h = size.height
                val maxVal = data.finalValue.coerceAtLeast(1.0)
                val maxYr = data.yearlyBalances.last().first.coerceAtLeast(1)

                fun buildPath(pts: List<Pair<Int, Double>>): Path {
                    val p = Path()
                    pts.forEachIndexed { idx, (yr, value) ->
                        val sx = (yr.toFloat() / maxYr) * w
                        val sy = h - ((value / maxVal).toFloat() * h)
                        if (idx == 0) p.moveTo(sx, sy) else p.lineTo(sx, sy)
                    }
                    return p
                }

                drawLine(borderColor, Offset(0f, h), Offset(w, h), strokeWidth = 2f)
                drawPath(buildPath(data.yearlyContributions), color = secondaryColor, style = Stroke(width = 5f, cap = StrokeCap.Round))
                drawPath(buildPath(data.yearlyBalances), color = primaryColor, style = Stroke(width = 6f, cap = StrokeCap.Round))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("● Total Value", color = primaryColor, style = MaterialTheme.typography.labelMedium)
            Text("● Total Contributed", color = secondaryColor, style = MaterialTheme.typography.labelMedium)
        }

        ResultCard(
            result = data.result,
            isSavedOverride = isSaved,
            onCopy = {
                copyToClipboard(context, data.result.toolTitle, data.result.finalAnswer)
                onShowMessage(context.getString(R.string.calc_copied))
            },
            onSave = {
                onSaveResult(data.result)
                isSaved = true
                onShowMessage(context.getString(R.string.calc_saved_msg))
            },
            onShare = { shareCalculationText(context, data.result) }
        )
    }
}

// ─── LOAN CALCULATOR ────────────────────────────────────────────────────────────

@Composable
fun LoanToolContent(
    onResultComputed: (CalculationResult) -> Unit,
    onSaveResult: (CalculationResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var amount by remember { mutableStateOf("25000") }
    var apr by remember { mutableStateOf("6.5") }
    var months by remember { mutableStateOf("60") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var analysis by remember { mutableStateOf<ScienceFinanceProgEngine.LoanAnalysis?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    CustomTextField(value = amount, onValueChange = { amount = it }, label = "Loan Amount ($)")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        CustomTextField(value = apr, onValueChange = { apr = it }, label = "Interest APR (%)", modifier = Modifier.weight(1f))
        CustomTextField(value = months, onValueChange = { months = it }, label = "Term (Months)", modifier = Modifier.weight(1f))
    }

    errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

    Button(
        onClick = {
            val p = amount.toDoubleOrNull()
            val r = apr.toDoubleOrNull()
            val m = months.toIntOrNull()
            if (p == null || r == null || m == null) {
                errorMsg = "Enter valid loan parameters."
                return@Button
            }
            ScienceFinanceProgEngine.calculateLoan(p, r, m).fold(
                onSuccess = {
                    errorMsg = null
                    analysis = it
                    isSaved = false
                    onResultComputed(it.result)
                },
                onFailure = { errorMsg = it.message }
            )
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("loan_compute_button"),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text("Calculate Monthly Payment")
    }

    analysis?.let { loan ->
        // Principal vs Interest visual ratio bar
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "Principal ${(loan.principalRatio * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Interest ${((1f - loan.principalRatio) * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                Box(
                    modifier = Modifier
                        .weight(loan.principalRatio.coerceAtLeast(0.05f))
                        .height(14.dp)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Box(
                    modifier = Modifier
                        .weight((1f - loan.principalRatio).coerceAtLeast(0.05f))
                        .height(14.dp)
                        .background(MaterialTheme.colorScheme.secondary)
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        ResultCard(
            result = loan.result,
            isSavedOverride = isSaved,
            onCopy = {
                copyToClipboard(context, loan.result.toolTitle, loan.result.finalAnswer)
                onShowMessage(context.getString(R.string.calc_copied))
            },
            onSave = {
                onSaveResult(loan.result)
                isSaved = true
                onShowMessage(context.getString(R.string.calc_saved_msg))
            },
            onShare = { shareCalculationText(context, loan.result) }
        )
    }
}
