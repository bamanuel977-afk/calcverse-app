package com.example.engine

import com.example.model.AngleUnit
import com.example.model.CalculationResult
import com.example.model.ToolCatalog
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.pow
import kotlin.math.sqrt

object MathModulesEngine {

    // ─── ALGEBRA ─────────────────────────────────────────────────────────────────

    fun solveLinear(a: Double, b: Double, c: Double, precision: Int): Result<CalculationResult> {
        if (abs(a) < 1e-12) {
            return Result.failure(IllegalArgumentException("Coefficient 'a' must be non-zero."))
        }
        val x = (c - b) / a
        val fmt = { v: Double -> ExpressionEvaluator.formatNumber(v, precision, false) }
        return Result.success(
            CalculationResult(
                toolId = ToolCatalog.ALGEBRA,
                toolTitle = "Algebra — Linear Equation",
                finalAnswer = "x = ${fmt(x)}",
                formulaUsed = "ax + b = c  ⇒  x = (c − b) / a",
                inputValues = "a = ${fmt(a)}, b = ${fmt(b)}, c = ${fmt(c)}",
                steps = listOf(
                    "Start with ${fmt(a)}x + (${fmt(b)}) = ${fmt(c)}",
                    "Subtract b from both sides: ${fmt(a)}x = ${fmt(c - b)}",
                    "Divide both sides by a (${fmt(a)}): x = ${fmt(x)}"
                )
            )
        )
    }

    fun solveQuadratic(a: Double, b: Double, c: Double, precision: Int): Result<CalculationResult> {
        if (abs(a) < 1e-12) {
            return solveLinear(b, c, 0.0, precision)
        }
        val d = b * b - 4 * a * c
        val fmt = { v: Double -> ExpressionEvaluator.formatNumber(v, precision, false) }
        val steps = mutableListOf(
            "Equation: ${fmt(a)}x² + (${fmt(b)})x + (${fmt(c)}) = 0",
            "Compute discriminant: Δ = b² − 4ac = (${fmt(b)})² − 4(${fmt(a)})(${fmt(c)}) = ${fmt(d)}"
        )
        val answer = when {
            d > 1e-12 -> {
                val sqrtD = sqrt(d)
                val x1 = (-b + sqrtD) / (2 * a)
                val x2 = (-b - sqrtD) / (2 * a)
                steps.add("Δ > 0 → Two distinct real roots.")
                steps.add("x₁ = (−b + √Δ) / 2a = ${fmt(x1)}")
                steps.add("x₂ = (−b − √Δ) / 2a = ${fmt(x2)}")
                "x₁ = ${fmt(x1)},  x₂ = ${fmt(x2)}"
            }
            abs(d) <= 1e-12 -> {
                val x = -b / (2 * a)
                steps.add("Δ = 0 → One repeated real root.")
                steps.add("x = −b / 2a = ${fmt(x)}")
                "x = ${fmt(x)} (double root)"
            }
            else -> {
                val real = -b / (2 * a)
                val imag = sqrt(-d) / (2 * a)
                steps.add("Δ < 0 → Two complex conjugate roots.")
                steps.add("Real part = −b / 2a = ${fmt(real)}")
                steps.add("Imaginary part = √|Δ| / 2a = ${fmt(imag)}")
                "x = ${fmt(real)} ± ${fmt(abs(imag))}i"
            }
        }
        return Result.success(
            CalculationResult(
                toolId = ToolCatalog.ALGEBRA,
                toolTitle = "Algebra — Quadratic Equation",
                finalAnswer = answer,
                formulaUsed = "x = (−b ± √(b² − 4ac)) / 2a",
                inputValues = "a = ${fmt(a)}, b = ${fmt(b)}, c = ${fmt(c)}",
                steps = steps
            )
        )
    }

    fun solveSystem2x2(
        a1: Double, b1: Double, c1: Double,
        a2: Double, b2: Double, c2: Double,
        precision: Int
    ): Result<CalculationResult> {
        val det = a1 * b2 - a2 * b1
        if (abs(det) < 1e-12) {
            return Result.failure(IllegalArgumentException("Determinant is 0 (no unique solution)."))
        }
        val x = (c1 * b2 - c2 * b1) / det
        val y = (a1 * c2 - a2 * c1) / det
        val fmt = { v: Double -> ExpressionEvaluator.formatNumber(v, precision, false) }
        return Result.success(
            CalculationResult(
                toolId = ToolCatalog.ALGEBRA,
                toolTitle = "Algebra — 2×2 Linear System",
                finalAnswer = "x = ${fmt(x)},  y = ${fmt(y)}",
                formulaUsed = "Cramer's Rule: D = a₁b₂ − a₂b₁",
                inputValues = "${fmt(a1)}x + ${fmt(b1)}y = ${fmt(c1)};  ${fmt(a2)}x + ${fmt(b2)}y = ${fmt(c2)}",
                steps = listOf(
                    "Main determinant D = (${fmt(a1)})(${fmt(b2)}) − (${fmt(a2)})(${fmt(b1)}) = ${fmt(det)}",
                    "Dx = (${fmt(c1)})(${fmt(b2)}) − (${fmt(c2)})(${fmt(b1)}) = ${fmt(c1 * b2 - c2 * b1)}",
                    "Dy = (${fmt(a1)})(${fmt(c2)}) − (${fmt(a2)})(${fmt(c1)}) = ${fmt(a1 * c2 - a2 * c1)}",
                    "x = Dx / D = ${fmt(x)},  y = Dy / D = ${fmt(y)}"
                )
            )
        )
    }

    // ─── CALCULUS ────────────────────────────────────────────────────────────────

    fun numericalDerivative(
        expression: String,
        x0: Double,
        angleUnit: AngleUnit,
        precision: Int
    ): Result<CalculationResult> {
        val h = 1e-5
        val fPlus = ExpressionEvaluator.evaluate(expression, angleUnit, mapOf("x" to (x0 + h)))
            .getOrElse { return Result.failure(it) }
        val fMinus = ExpressionEvaluator.evaluate(expression, angleUnit, mapOf("x" to (x0 - h)))
            .getOrElse { return Result.failure(it) }
        val fCenter = ExpressionEvaluator.evaluate(expression, angleUnit, mapOf("x" to x0))
            .getOrElse { return Result.failure(it) }
        val derivative = (fPlus - fMinus) / (2 * h)
        val fmt = { v: Double -> ExpressionEvaluator.formatNumber(v, precision, false) }
        return Result.success(
            CalculationResult(
                toolId = ToolCatalog.CALCULUS,
                toolTitle = "Calculus — Derivative",
                finalAnswer = "f'(${fmt(x0)}) ≈ ${fmt(derivative)}",
                formulaUsed = "f'(x) ≈ [f(x + h) − f(x − h)] / (2h)",
                inputValues = "f(x) = $expression,  x = ${fmt(x0)}",
                steps = listOf(
                    "Evaluate function at x = ${fmt(x0)}: f(${fmt(x0)}) = ${fmt(fCenter)}",
                    "Use central difference step h = 10⁻⁵",
                    "f(x + h) = ${fmt(fPlus)},  f(x − h) = ${fmt(fMinus)}",
                    "Slope f'(${fmt(x0)}) = (${fmt(fPlus)} − ${fmt(fMinus)}) / (2 × 10⁻⁵) ≈ ${fmt(derivative)}"
                )
            )
        )
    }

    fun definiteIntegral(
        expression: String,
        a: Double,
        b: Double,
        angleUnit: AngleUnit,
        precision: Int
    ): Result<CalculationResult> {
        val n = 400 // even number of Simpson intervals
        val h = (b - a) / n
        var sum = 0.0
        for (i in 0..n) {
            val x = a + i * h
            val y = ExpressionEvaluator.evaluate(expression, angleUnit, mapOf("x" to x))
                .getOrElse { return Result.failure(it) }
            val coeff = when {
                i == 0 || i == n -> 1.0
                i % 2 == 1 -> 4.0
                else -> 2.0
            }
            sum += coeff * y
        }
        val integral = sum * h / 3.0
        val fmt = { v: Double -> ExpressionEvaluator.formatNumber(v, precision, false) }
        return Result.success(
            CalculationResult(
                toolId = ToolCatalog.CALCULUS,
                toolTitle = "Calculus — Definite Integral",
                finalAnswer = "∫ f(x) dx ≈ ${fmt(integral)}",
                formulaUsed = "Composite Simpson's Rule (n = $n)",
                inputValues = "f(x) = $expression,  bounds [${fmt(a)}, ${fmt(b)}]",
                steps = listOf(
                    "Divide interval [${fmt(a)}, ${fmt(b)}] into n = $n equal subintervals (h = ${fmt(h)})",
                    "Evaluate weighted samples: f(x₀) + 4f(x₁) + 2f(x₂) + … + f(xₙ)",
                    "Multiply weighted sum by h/3 to obtain ≈ ${fmt(integral)}"
                )
            )
        )
    }

    fun evaluateLimit(
        expression: String,
        target: Double,
        angleUnit: AngleUnit,
        precision: Int
    ): Result<CalculationResult> {
        val eps = 1e-6
        val leftVal = ExpressionEvaluator.evaluate(expression, angleUnit, mapOf("x" to (target - eps)))
            .getOrElse { return Result.failure(it) }
        val rightVal = ExpressionEvaluator.evaluate(expression, angleUnit, mapOf("x" to (target + eps)))
            .getOrElse { return Result.failure(it) }
        val fmt = { v: Double -> ExpressionEvaluator.formatNumber(v, precision, false) }
        val exists = abs(leftVal - rightVal) < 1e-2
        val answer = if (exists) {
            "lim ≈ ${fmt((leftVal + rightVal) / 2.0)}"
        } else {
            "Does not exist (L⁻ ≠ L⁺)"
        }
        return Result.success(
            CalculationResult(
                toolId = ToolCatalog.CALCULUS,
                toolTitle = "Calculus — Limit",
                finalAnswer = answer,
                formulaUsed = "lim(x → a) f(x)  comparing x = a ± 10⁻⁶",
                inputValues = "f(x) = $expression,  x → ${fmt(target)}",
                steps = listOf(
                    "Left-hand approach (x = a − 10⁻⁶): ${fmt(leftVal)}",
                    "Right-hand approach (x = a + 10⁻⁶): ${fmt(rightVal)}",
                    if (exists) "Both sides converge to ${fmt((leftVal + rightVal) / 2.0)}"
                    else "Left and right limits diverge, so the two-sided limit does not exist."
                )
            )
        )
    }

    // ─── STATISTICS ──────────────────────────────────────────────────────────────

    fun analyzeDataset(rawInput: String, precision: Int): Result<CalculationResult> {
        val values = rawInput
            .split(',', ' ', '\n', ';')
            .mapNotNull { it.trim().toDoubleOrNull() }
        if (values.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter at least one valid number separated by commas or spaces."))
        }
        val sorted = values.sorted()
        val n = sorted.size
        val sum = sorted.sum()
        val mean = sum / n
        val median = percentile(sorted, 50.0)
        val q1 = percentile(sorted, 25.0)
        val q3 = percentile(sorted, 75.0)
        val iqr = q3 - q1

        val freq = sorted.groupingBy { it }.eachCount()
        val maxFreq = freq.values.maxOrNull() ?: 1
        val modes = if (maxFreq > 1) freq.filterValues { it == maxFreq }.keys.sorted() else emptyList()

        val sqDiffSum = sorted.sumOf { (it - mean).pow(2) }
        val popVariance = sqDiffSum / n
        val popStdDev = sqrt(popVariance)
        val sampleVariance = if (n > 1) sqDiffSum / (n - 1) else 0.0
        val sampleStdDev = sqrt(sampleVariance)

        val fmt = { v: Double -> ExpressionEvaluator.formatNumber(v, precision, true) }
        val modeText = if (modes.isEmpty()) "None (all unique)" else modes.joinToString(", ") { fmt(it) }

        return Result.success(
            CalculationResult(
                toolId = ToolCatalog.STATISTICS,
                toolTitle = "Statistics — Descriptive Summary",
                finalAnswer = "Mean = ${fmt(mean)}  |  σ = ${fmt(popStdDev)}",
                formulaUsed = "μ = (∑xᵢ)/n,  σ = √[∑(xᵢ − μ)² / n]",
                inputValues = "$n values: [${sorted.take(8).joinToString(", ") { fmt(it) }}${if (n > 8) ", …" else ""}]",
                steps = listOf(
                    "Count (n): $n   •   Sum (∑x): ${fmt(sum)}",
                    "Mean (μ): ${fmt(mean)}   •   Median: ${fmt(median)}",
                    "Mode: $modeText",
                    "Min: ${fmt(sorted.first())}   •   Max: ${fmt(sorted.last())}   •   Range: ${fmt(sorted.last() - sorted.first())}",
                    "Quartiles: Q1 = ${fmt(q1)}, Q3 = ${fmt(q3)}, IQR = ${fmt(iqr)}",
                    "Population Variance (σ²): ${fmt(popVariance)}   •   Pop Std Dev (σ): ${fmt(popStdDev)}",
                    if (n > 1) "Sample Variance (s²): ${fmt(sampleVariance)}   •   Sample Std Dev (s): ${fmt(sampleStdDev)}"
                    else "Sample variance requires n ≥ 2."
                )
            )
        )
    }

    private fun percentile(sorted: List<Double>, p: Double): Double {
        if (sorted.size == 1) return sorted[0]
        val rank = (p / 100.0) * (sorted.size - 1)
        val low = rank.toInt()
        val high = (low + 1).coerceAtMost(sorted.lastIndex)
        val frac = rank - low
        return sorted[low] + frac * (sorted[high] - sorted[low])
    }

    // ─── MATRICES (2x2 & 3x3) ────────────────────────────────────────────────────

    enum class MatrixOp(val label: String) {
        ADD("A + B"),
        SUBTRACT("A − B"),
        MULTIPLY("A × B"),
        DET_A("det(A)"),
        TRANSPOSE_A("Aᵀ"),
        INVERSE_A("A⁻¹")
    }

    fun computeMatrix(
        size: Int,
        a: List<Double>,
        b: List<Double>,
        op: MatrixOp,
        precision: Int
    ): Result<CalculationResult> {
        val fmt = { v: Double -> ExpressionEvaluator.formatNumber(v, precision, false) }
        fun formatMatrix(m: List<Double>, n: Int): String =
            (0 until n).joinToString("\n") { r ->
                "[ " + (0 until n).joinToString("   ") { c -> fmt(m[r * n + c]) } + " ]"
            }

        return when (op) {
            MatrixOp.ADD -> {
                val res = List(size * size) { i -> a[i] + b[i] }
                Result.success(
                    CalculationResult(
                        toolId = ToolCatalog.MATRICES,
                        toolTitle = "Matrices — Addition (${size}×${size})",
                        finalAnswer = formatMatrix(res, size),
                        formulaUsed = "(A + B)ᵢⱼ = Aᵢⱼ + Bᵢⱼ",
                        inputValues = "${size}×${size} matrices A and B",
                        steps = listOf("Add each corresponding entry Aᵢⱼ + Bᵢⱼ across all ${size * size} cells.")
                    )
                )
            }
            MatrixOp.SUBTRACT -> {
                val res = List(size * size) { i -> a[i] - b[i] }
                Result.success(
                    CalculationResult(
                        toolId = ToolCatalog.MATRICES,
                        toolTitle = "Matrices — Subtraction (${size}×${size})",
                        finalAnswer = formatMatrix(res, size),
                        formulaUsed = "(A − B)ᵢⱼ = Aᵢⱼ − Bᵢⱼ",
                        inputValues = "${size}×${size} matrices A and B",
                        steps = listOf("Subtract each corresponding entry Aᵢⱼ − Bᵢⱼ across all ${size * size} cells.")
                    )
                )
            }
            MatrixOp.MULTIPLY -> {
                val res = MutableList(size * size) { 0.0 }
                for (r in 0 until size) {
                    for (c in 0 until size) {
                        var s = 0.0
                        for (k in 0 until size) {
                            s += a[r * size + k] * b[k * size + c]
                        }
                        res[r * size + c] = s
                    }
                }
                Result.success(
                    CalculationResult(
                        toolId = ToolCatalog.MATRICES,
                        toolTitle = "Matrices — Multiplication (${size}×${size})",
                        finalAnswer = formatMatrix(res, size),
                        formulaUsed = "(A × B)ᵢⱼ = ∑ₖ Aᵢₖ · Bₖⱼ",
                        inputValues = "${size}×${size} matrices A and B",
                        steps = listOf("Compute dot product of each row of A with each column of B.")
                    )
                )
            }
            MatrixOp.TRANSPOSE_A -> {
                val res = MutableList(size * size) { 0.0 }
                for (r in 0 until size) {
                    for (c in 0 until size) {
                        res[c * size + r] = a[r * size + c]
                    }
                }
                Result.success(
                    CalculationResult(
                        toolId = ToolCatalog.MATRICES,
                        toolTitle = "Matrices — Transpose Aᵀ",
                        finalAnswer = formatMatrix(res, size),
                        formulaUsed = "(Aᵀ)ᵢⱼ = Aⱼᵢ",
                        inputValues = "${size}×${size} matrix A",
                        steps = listOf("Swap rows and columns of matrix A.")
                    )
                )
            }
            MatrixOp.DET_A -> {
                val det = determinant(a, size)
                val step = if (size == 2) {
                    "det(A) = (${fmt(a[0])})(${fmt(a[3])}) − (${fmt(a[1])})(${fmt(a[2])}) = ${fmt(det)}"
                } else {
                    "Cofactor expansion along row 1 yields det(A) = ${fmt(det)}"
                }
                Result.success(
                    CalculationResult(
                        toolId = ToolCatalog.MATRICES,
                        toolTitle = "Matrices — Determinant",
                        finalAnswer = "det(A) = ${fmt(det)}",
                        formulaUsed = if (size == 2) "ad − bc" else "3×3 Cofactor Expansion",
                        inputValues = "${size}×${size} matrix A",
                        steps = listOf(step)
                    )
                )
            }
            MatrixOp.INVERSE_A -> {
                val det = determinant(a, size)
                if (abs(det) < 1e-12) {
                    return Result.failure(IllegalArgumentException("Matrix A is singular (det = 0) and has no inverse."))
                }
                val inv = if (size == 2) {
                    listOf(a[3] / det, -a[1] / det, -a[2] / det, a[0] / det)
                } else {
                    inverse3x3(a, det)
                }
                Result.success(
                    CalculationResult(
                        toolId = ToolCatalog.MATRICES,
                        toolTitle = "Matrices — Inverse A⁻¹",
                        finalAnswer = formatMatrix(inv, size),
                        formulaUsed = "A⁻¹ = adj(A) / det(A)",
                        inputValues = "${size}×${size} matrix A",
                        steps = listOf(
                            "Compute det(A) = ${fmt(det)} (non-zero, invertible)",
                            "Compute adjugate matrix adj(A) and divide every entry by ${fmt(det)}"
                        )
                    )
                )
            }
        }
    }

    private fun determinant(m: List<Double>, n: Int): Double {
        return if (n == 2) {
            m[0] * m[3] - m[1] * m[2]
        } else {
            m[0] * (m[4] * m[8] - m[5] * m[7]) -
                m[1] * (m[3] * m[8] - m[5] * m[6]) +
                m[2] * (m[3] * m[7] - m[4] * m[6])
        }
    }

    private fun inverse3x3(m: List<Double>, det: Double): List<Double> {
        val c00 = (m[4] * m[8] - m[5] * m[7]) / det
        val c01 = -(m[3] * m[8] - m[5] * m[6]) / det
        val c02 = (m[3] * m[7] - m[4] * m[6]) / det
        val c10 = -(m[1] * m[8] - m[2] * m[7]) / det
        val c11 = (m[0] * m[8] - m[2] * m[6]) / det
        val c12 = -(m[0] * m[7] - m[1] * m[6]) / det
        val c20 = (m[1] * m[5] - m[2] * m[4]) / det
        val c21 = -(m[0] * m[5] - m[2] * m[3]) / det
        val c22 = (m[0] * m[4] - m[1] * m[3]) / det
        // Transpose of cofactor matrix
        return listOf(c00, c10, c20, c01, c11, c21, c02, c12, c22)
    }

    // ─── VECTORS (3D) ────────────────────────────────────────────────────────────

    fun analyzeVectors(
        ax: Double, ay: Double, az: Double,
        bx: Double, by: Double, bz: Double,
        precision: Int
    ): CalculationResult {
        val magA = sqrt(ax * ax + ay * ay + az * az)
        val magB = sqrt(bx * bx + by * by + bz * bz)
        val dot = ax * bx + ay * by + az * bz
        val cx = ay * bz - az * by
        val cy = az * bx - ax * bz
        val cz = ax * by - ay * bx
        val angleDeg = if (magA > 1e-12 && magB > 1e-12) {
            val cosTheta = (dot / (magA * magB)).coerceIn(-1.0, 1.0)
            acos(cosTheta) * 180.0 / PI
        } else {
            Double.NaN
        }

        val fmt = { v: Double -> ExpressionEvaluator.formatNumber(v, precision, false) }
        val unitA = if (magA > 1e-12) {
            "(${fmt(ax / magA)}, ${fmt(ay / magA)}, ${fmt(az / magA)})"
        } else "Undefined (zero vector)"

        return CalculationResult(
            toolId = ToolCatalog.VECTORS,
            toolTitle = "Vectors — 3D Analysis",
            finalAnswer = "A·B = ${fmt(dot)}  |  A×B = (${fmt(cx)}, ${fmt(cy)}, ${fmt(cz)})",
            formulaUsed = "A·B = ∑AᵢBᵢ,  θ = arccos[(A·B) / (|A||B|)]",
            inputValues = "A = (${fmt(ax)}, ${fmt(ay)}, ${fmt(az)}),  B = (${fmt(bx)}, ${fmt(by)}, ${fmt(bz)})",
            steps = listOf(
                "Magnitude |A| = √(x²+y²+z²) = ${fmt(magA)},  |B| = ${fmt(magB)}",
                "Vector Sum A + B = (${fmt(ax + bx)}, ${fmt(ay + by)}, ${fmt(az + bz)})",
                "Dot Product A·B = ${fmt(dot)}",
                "Cross Product A×B = (${fmt(cx)}, ${fmt(cy)}, ${fmt(cz)})",
                if (!angleDeg.isNaN()) "Angle between A & B: θ = ${fmt(angleDeg)}°" else "Angle undefined for zero vector",
                "Unit Vector Â = $unitA"
            )
        )
    }
}
