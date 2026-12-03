package com.example.engine

import com.example.model.CalculationResult
import com.example.model.ToolCatalog
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object ScienceFinanceProgEngine {

    // ─── ENGINEERING & UNIT CONVERTER ────────────────────────────────────────────

    fun calculateOhmsLaw(
        voltage: Double?,
        current: Double?,
        resistance: Double?,
        precision: Int
    ): Result<CalculationResult> {
        val fmt = { v: Double -> ExpressionEvaluator.formatNumber(v, precision, false) }
        return when {
            voltage == null && current != null && resistance != null -> {
                val v = current * resistance
                val p = v * current
                Result.success(
                    CalculationResult(
                        toolId = ToolCatalog.ENGINEERING,
                        toolTitle = "Engineering — Ohm's Law",
                        finalAnswer = "V = ${fmt(v)} V",
                        formulaUsed = "V = I × R,  P = V × I",
                        inputValues = "I = ${fmt(current)} A,  R = ${fmt(resistance)} Ω",
                        units = "Volts (V)",
                        steps = listOf(
                            "Voltage: V = ${fmt(current)} × ${fmt(resistance)} = ${fmt(v)} V",
                            "Electrical Power: P = V × I = ${fmt(p)} W"
                        )
                    )
                )
            }
            current == null && voltage != null && resistance != null -> {
                if (resistance == 0.0) return Result.failure(IllegalArgumentException("Resistance cannot be 0 Ω."))
                val i = voltage / resistance
                val p = voltage * i
                Result.success(
                    CalculationResult(
                        toolId = ToolCatalog.ENGINEERING,
                        toolTitle = "Engineering — Ohm's Law",
                        finalAnswer = "I = ${fmt(i)} A",
                        formulaUsed = "I = V / R,  P = V × I",
                        inputValues = "V = ${fmt(voltage)} V,  R = ${fmt(resistance)} Ω",
                        units = "Amperes (A)",
                        steps = listOf(
                            "Current: I = ${fmt(voltage)} / ${fmt(resistance)} = ${fmt(i)} A",
                            "Electrical Power: P = ${fmt(p)} W"
                        )
                    )
                )
            }
            resistance == null && voltage != null && current != null -> {
                if (current == 0.0) return Result.failure(IllegalArgumentException("Current cannot be 0 A."))
                val r = voltage / current
                val p = voltage * current
                Result.success(
                    CalculationResult(
                        toolId = ToolCatalog.ENGINEERING,
                        toolTitle = "Engineering — Ohm's Law",
                        finalAnswer = "R = ${fmt(r)} Ω",
                        formulaUsed = "R = V / I,  P = V × I",
                        inputValues = "V = ${fmt(voltage)} V,  I = ${fmt(current)} A",
                        units = "Ohms (Ω)",
                        steps = listOf(
                            "Resistance: R = ${fmt(voltage)} / ${fmt(current)} = ${fmt(r)} Ω",
                            "Electrical Power: P = ${fmt(p)} W"
                        )
                    )
                )
            }
            else -> Result.failure(IllegalArgumentException("Leave exactly ONE field blank to solve for it."))
        }
    }

    enum class UnitGroup(val label: String, val units: List<Pair<String, Double>>) {
        LENGTH("Length", listOf("m" to 1.0, "km" to 1000.0, "cm" to 0.01, "mm" to 0.001, "ft" to 0.3048, "in" to 0.0254, "mi" to 1609.344)),
        MASS("Mass", listOf("kg" to 1.0, "g" to 0.001, "mg" to 1e-6, "lb" to 0.45359237, "oz" to 0.02834952)),
        PRESSURE("Pressure", listOf("Pa" to 1.0, "kPa" to 1000.0, "MPa" to 1e6, "bar" to 1e5, "psi" to 6894.757, "atm" to 101325.0)),
        ENERGY("Energy", listOf("J" to 1.0, "kJ" to 1000.0, "Wh" to 3600.0, "kWh" to 3.6e6, "cal" to 4.184, "BTU" to 1055.056)),
        SPEED("Speed", listOf("m/s" to 1.0, "km/h" to 0.27777778, "mph" to 0.44704, "knot" to 0.514444))
    }

    fun convertUnit(
        value: Double,
        group: UnitGroup,
        fromIndex: Int,
        toIndex: Int,
        precision: Int
    ): CalculationResult {
        val from = group.units[fromIndex]
        val to = group.units[toIndex]
        val baseValue = value * from.second
        val converted = baseValue / to.second
        val fmt = { v: Double -> ExpressionEvaluator.formatNumber(v, precision, true) }
        return CalculationResult(
            toolId = ToolCatalog.ENGINEERING,
            toolTitle = "Engineering — ${group.label} Conversion",
            finalAnswer = "${fmt(converted)} ${to.first}",
            formulaUsed = "value × (${from.first} → SI) / (${to.first} → SI)",
            inputValues = "${fmt(value)} ${from.first} → ${to.first}",
            units = to.first,
            steps = listOf(
                "Convert ${fmt(value)} ${from.first} to SI base: ${fmt(baseValue)} ${group.units.first().first}",
                "Convert SI base to ${to.first}: ${fmt(converted)} ${to.first}"
            )
        )
    }

    // ─── PHYSICS ─────────────────────────────────────────────────────────────────

    fun calculateKinematics(u: Double, a: Double, t: Double, precision: Int): CalculationResult {
        val v = u + a * t
        val s = u * t + 0.5 * a * t * t
        val fmt = { x: Double -> ExpressionEvaluator.formatNumber(x, precision, false) }
        return CalculationResult(
            toolId = ToolCatalog.PHYSICS,
            toolTitle = "Physics — Kinematics",
            finalAnswer = "v = ${fmt(v)} m/s  |  s = ${fmt(s)} m",
            formulaUsed = "v = u + at,   s = ut + ½at²",
            inputValues = "u = ${fmt(u)} m/s, a = ${fmt(a)} m/s², t = ${fmt(t)} s",
            units = "m/s, m",
            steps = listOf(
                "Final velocity: v = ${fmt(u)} + (${fmt(a)})(${fmt(t)}) = ${fmt(v)} m/s",
                "Displacement: s = (${fmt(u)})(${fmt(t)}) + 0.5(${fmt(a)})(${fmt(t)})² = ${fmt(s)} m"
            )
        )
    }

    fun calculateEnergy(mass: Double, velocity: Double, height: Double, gravity: Double, precision: Int): CalculationResult {
        val ke = 0.5 * mass * velocity * velocity
        val pe = mass * gravity * height
        val total = ke + pe
        val fmt = { x: Double -> ExpressionEvaluator.formatNumber(x, precision, true) }
        return CalculationResult(
            toolId = ToolCatalog.PHYSICS,
            toolTitle = "Physics — Mechanical Energy",
            finalAnswer = "E = ${fmt(total)} J",
            formulaUsed = "KE = ½mv²,  PE = mgh,  E = KE + PE",
            inputValues = "m = ${fmt(mass)} kg, v = ${fmt(velocity)} m/s, h = ${fmt(height)} m, g = ${fmt(gravity)} m/s²",
            units = "Joules (J)",
            steps = listOf(
                "Kinetic Energy: KE = 0.5 × ${fmt(mass)} × ${fmt(velocity)}² = ${fmt(ke)} J",
                "Potential Energy: PE = ${fmt(mass)} × ${fmt(gravity)} × ${fmt(height)} = ${fmt(pe)} J",
                "Total Mechanical Energy: E = ${fmt(ke)} + ${fmt(pe)} = ${fmt(total)} J"
            )
        )
    }

    fun calculateWave(frequency: Double, wavelength: Double, precision: Int): CalculationResult {
        val speed = frequency * wavelength
        val period = if (frequency > 0) 1.0 / frequency else 0.0
        val fmt = { x: Double -> ExpressionEvaluator.formatNumber(x, precision, true) }
        return CalculationResult(
            toolId = ToolCatalog.PHYSICS,
            toolTitle = "Physics — Wave Mechanics",
            finalAnswer = "v = ${fmt(speed)} m/s",
            formulaUsed = "v = f × λ,   T = 1 / f",
            inputValues = "f = ${fmt(frequency)} Hz,  λ = ${fmt(wavelength)} m",
            units = "m/s",
            steps = listOf(
                "Wave speed: v = ${fmt(frequency)} × ${fmt(wavelength)} = ${fmt(speed)} m/s",
                "Wave period: T = 1 / ${fmt(frequency)} = ${fmt(period)} s"
            )
        )
    }

    // ─── REAL-WORLD SIMULATOR (PROJECTILE MOTION) ────────────────────────────────

    data class ProjectileSimulation(
        val points: List<Pair<Double, Double>>,
        val maxHeight: Double,
        val range: Double,
        val timeOfFlight: Double,
        val result: CalculationResult
    )

    fun simulateProjectile(
        initialVelocity: Double,
        angleDeg: Double,
        gravity: Double,
        initialHeight: Double,
        precision: Int
    ): ProjectileSimulation {
        val rad = Math.toRadians(angleDeg)
        val vx = initialVelocity * cos(rad)
        val vy = initialVelocity * sin(rad)
        val g = gravity.coerceAtLeast(0.1)
        val disc = (vy * vy + 2 * g * initialHeight).coerceAtLeast(0.0)
        val totalTime = (vy + sqrt(disc)) / g
        val peakTime = (vy / g).coerceAtLeast(0.0)
        val maxHeight = initialHeight + vy * peakTime - 0.5 * g * peakTime * peakTime
        val range = vx * totalTime

        val sampleCount = 60
        val points = (0..sampleCount).map { i ->
            val t = totalTime * i / sampleCount
            val x = vx * t
            val y = (initialHeight + vy * t - 0.5 * g * t * t).coerceAtLeast(0.0)
            x to y
        }

        val fmt = { x: Double -> ExpressionEvaluator.formatNumber(x, precision, false) }
        val calcResult = CalculationResult(
            toolId = ToolCatalog.SIMULATOR,
            toolTitle = "Simulator — Projectile Motion",
            finalAnswer = "Range = ${fmt(range)} m  |  Peak = ${fmt(maxHeight)} m",
            formulaUsed = "x(t) = v₀cos(θ)·t,  y(t) = h₀ + v₀sin(θ)·t − ½gt²",
            inputValues = "v₀ = ${fmt(initialVelocity)} m/s, θ = ${fmt(angleDeg)}°, h₀ = ${fmt(initialHeight)} m, g = ${fmt(g)} m/s²",
            units = "meters (m), seconds (s)",
            steps = listOf(
                "Horizontal velocity vx = ${fmt(vx)} m/s, Vertical velocity vy = ${fmt(vy)} m/s",
                "Time of flight T = ${fmt(totalTime)} s",
                "Maximum altitude H = ${fmt(maxHeight)} m (at t = ${fmt(peakTime)} s)",
                "Horizontal range R = ${fmt(range)} m"
            )
        )
        return ProjectileSimulation(points, maxHeight, range, totalTime, calcResult)
    }

    // ─── FINANCE, INVESTMENT & LOAN ──────────────────────────────────────────────

    fun calculateCompoundInterest(
        principal: Double,
        annualRatePercent: Double,
        years: Double,
        compoundsPerYear: Int,
        precision: Int
    ): CalculationResult {
        val r = annualRatePercent / 100.0
        val n = compoundsPerYear.coerceAtLeast(1)
        val amount = principal * (1.0 + r / n).pow(n * years)
        val interest = amount - principal
        val fmt = { x: Double -> ExpressionEvaluator.formatNumber(x, precision.coerceAtMost(2), true) }
        return CalculationResult(
            toolId = ToolCatalog.FINANCIAL,
            toolTitle = "Finance — Compound Interest",
            finalAnswer = "$${fmt(amount)}",
            formulaUsed = "A = P(1 + r/n)^(nt)",
            inputValues = "P = $${fmt(principal)}, r = $annualRatePercent%, t = $years yrs, n = $n/yr",
            units = "USD ($)",
            steps = listOf(
                "Periodic interest rate: r/n = ${ExpressionEvaluator.formatNumber(r / n * 100, 4, false)}%",
                "Total compounding periods: n × t = ${ExpressionEvaluator.formatNumber(n * years, 2, false)}",
                "Final Balance: $${fmt(amount)}",
                "Total Interest Earned: $${fmt(interest)}"
            )
        )
    }

    data class InvestmentAnalysis(
        val yearlyBalances: List<Pair<Int, Double>>,
        val yearlyContributions: List<Pair<Int, Double>>,
        val totalInvested: Double,
        val totalGain: Double,
        val finalValue: Double,
        val result: CalculationResult
    )

    fun calculateInvestment(
        initialDeposit: Double,
        monthlyContribution: Double,
        annualReturnPercent: Double,
        years: Int
    ): InvestmentAnalysis {
        val safeYears = years.coerceIn(1, 50)
        val monthlyRate = (annualReturnPercent / 100.0) / 12.0
        val balances = mutableListOf(0 to initialDeposit)
        val contributions = mutableListOf(0 to initialDeposit)

        var balance = initialDeposit
        var contributed = initialDeposit
        for (yr in 1..safeYears) {
            for (m in 1..12) {
                balance = balance * (1.0 + monthlyRate) + monthlyContribution
                contributed += monthlyContribution
            }
            balances.add(yr to balance)
            contributions.add(yr to contributed)
        }
        val gain = balance - contributed
        val fmt = { x: Double -> ExpressionEvaluator.formatNumber(x, 2, true) }

        val calcResult = CalculationResult(
            toolId = ToolCatalog.INVESTMENT,
            toolTitle = "Investment — Portfolio Projection",
            finalAnswer = "$${fmt(balance)}",
            formulaUsed = "FV = P(1+r/12)^(12t) + PMT × [((1+r/12)^(12t) − 1) / (r/12)]",
            inputValues = "Initial $${fmt(initialDeposit)}, Monthly $${fmt(monthlyContribution)}, Rate $annualReturnPercent%, $safeYears yrs",
            units = "USD ($)",
            steps = listOf(
                "Total Contributed: $${fmt(contributed)}",
                "Total Compound Gains: $${fmt(gain)}",
                "Projected Final Value: $${fmt(balance)}",
                "Return Multiple: ${ExpressionEvaluator.formatNumber(if (contributed > 0) balance / contributed else 1.0, 2, false)}×"
            )
        )
        return InvestmentAnalysis(balances, contributions, contributed, gain, balance, calcResult)
    }

    data class LoanAnalysis(
        val monthlyPayment: Double,
        val totalInterest: Double,
        val totalPayment: Double,
        val principalRatio: Float,
        val result: CalculationResult
    )

    fun calculateLoan(
        loanAmount: Double,
        annualRatePercent: Double,
        termMonths: Int
    ): Result<LoanAnalysis> {
        if (loanAmount <= 0 || termMonths <= 0) {
            return Result.failure(IllegalArgumentException("Loan amount and term must be greater than zero."))
        }
        val r = (annualRatePercent / 100.0) / 12.0
        val emi = if (r == 0.0) {
            loanAmount / termMonths
        } else {
            val factor = (1.0 + r).pow(termMonths)
            loanAmount * r * factor / (factor - 1.0)
        }
        val totalPayment = emi * termMonths
        val totalInterest = (totalPayment - loanAmount).coerceAtLeast(0.0)
        val ratio = (loanAmount / totalPayment).toFloat().coerceIn(0f, 1f)
        val fmt = { x: Double -> ExpressionEvaluator.formatNumber(x, 2, true) }

        val calcResult = CalculationResult(
            toolId = ToolCatalog.LOAN,
            toolTitle = "Loan — Monthly EMI Summary",
            finalAnswer = "$${fmt(emi)} / mo",
            formulaUsed = "EMI = P·r·(1+r)ⁿ / ((1+r)ⁿ − 1)",
            inputValues = "Loan $${fmt(loanAmount)}, APR $annualRatePercent%, Term $termMonths months",
            units = "USD / month",
            steps = listOf(
                "Monthly interest rate r = ${ExpressionEvaluator.formatNumber(r * 100, 4, false)}%",
                "Monthly Payment (EMI) = $${fmt(emi)}",
                "Total Interest Paid = $${fmt(totalInterest)}",
                "Total Repayment = $${fmt(totalPayment)}"
            )
        )
        return Result.success(LoanAnalysis(emi, totalInterest, totalPayment, ratio, calcResult))
    }

    // ─── PROGRAMMING, BINARY & LOGIC GATES ───────────────────────────────────────

    enum class BitwiseOp(val label: String) {
        AND("AND (&)"),
        OR("OR (|)"),
        XOR("XOR (^)"),
        NAND("NAND"),
        SHL("LSHIFT (<<)"),
        SHR("RSHIFT (>>)")
    }

    fun evaluateBitwise(a: Long, b: Long, op: BitwiseOp): CalculationResult {
        val resultVal = when (op) {
            BitwiseOp.AND -> a and b
            BitwiseOp.OR -> a or b
            BitwiseOp.XOR -> a xor b
            BitwiseOp.NAND -> (a and b).inv()
            BitwiseOp.SHL -> a shl (b.toInt().coerceIn(0, 63))
            BitwiseOp.SHR -> a shr (b.toInt().coerceIn(0, 63))
        }
        return CalculationResult(
            toolId = ToolCatalog.PROGRAMMER,
            toolTitle = "Programmer — ${op.label}",
            finalAnswer = "$resultVal  (0x${resultVal.toString(16).uppercase()})",
            formulaUsed = "A ${op.label} B",
            inputValues = "A = $a (0x${a.toString(16).uppercase()}), B = $b (0x${b.toString(16).uppercase()})",
            units = "64-bit integer",
            steps = listOf(
                "Decimal: $resultVal",
                "Hexadecimal: 0x${resultVal.toString(16).uppercase()}",
                "Octal: 0o${resultVal.toString(8)}",
                "Binary: ${java.lang.Long.toBinaryString(resultVal)}"
            )
        )
    }

    enum class LogicGate(val label: String, val expression: String, val isUnary: Boolean = false) {
        AND("AND", "Y = A · B"),
        OR("OR", "Y = A + B"),
        XOR("XOR", "Y = A ⊕ B"),
        NAND("NAND", "Y = ¬(A · B)"),
        NOR("NOR", "Y = ¬(A + B)"),
        XNOR("XNOR", "Y = ¬(A ⊕ B)"),
        NOT("NOT", "Y = ¬A", isUnary = true);

        fun evaluate(a: Boolean, b: Boolean): Boolean = when (this) {
            AND -> a && b
            OR -> a || b
            XOR -> a xor b
            NAND -> !(a && b)
            NOR -> !(a || b)
            XNOR -> !(a xor b)
            NOT -> !a
        }
    }

    fun formatPaddedBinary(value: Long, bits: Int): String {
        val mask = if (bits >= 64) -1L else (1L shl bits) - 1L
        val raw = java.lang.Long.toBinaryString(value and mask)
        val padded = raw.padStart(bits, '0').takeLast(bits)
        return padded.chunked(4).joinToString(" ")
    }

    fun pendulumPeriod(lengthMeters: Double, gravity: Double): Double =
        2.0 * PI * sqrt((lengthMeters / gravity.coerceAtLeast(0.1)).coerceAtLeast(0.0))
}
