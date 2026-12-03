package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DataArray
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.ThemeMode

enum class AngleUnit(val label: String) {
    DEG("DEG"),
    RAD("RAD")
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val angleUnit: AngleUnit = AngleUnit.DEG,
    val decimalPrecision: Int = 6,
    val useThousandSeparators: Boolean = true,
    val hapticFeedback: Boolean = true
)

enum class ToolCategory(
    val id: String,
    val title: String,
    val shortTitle: String,
    val icon: ImageVector,
    val description: String
) {
    MATHEMATICS(
        id = "mathematics",
        title = "Mathematics",
        shortTitle = "Math",
        icon = Icons.Rounded.Functions,
        description = "Scientific, algebra, calculus, stats & graphs"
    ),
    ENGINEERING_SCIENCE(
        id = "engineering_science",
        title = "Engineering & Science",
        shortTitle = "Science",
        icon = Icons.Rounded.Engineering,
        description = "Engineering units, physics & motion simulator"
    ),
    FINANCE(
        id = "finance",
        title = "Finance",
        shortTitle = "Finance",
        icon = Icons.Rounded.AccountBalance,
        description = "Compound growth, investments & loans"
    ),
    PROGRAMMING(
        id = "programming",
        title = "Programming",
        shortTitle = "Code",
        icon = Icons.Rounded.Code,
        description = "Hex/bin bases, bitwise & logic gates"
    ),
    INTELLIGENCE_TOOLS(
        id = "intelligence_tools",
        title = "Intelligence & Tools",
        shortTitle = "AI & Lab",
        icon = Icons.Rounded.AutoAwesome,
        description = "AI tutor, scan & solve, formula builder"
    )
}

data class ToolItem(
    val id: String,
    val name: String,
    val shortDescription: String,
    val category: ToolCategory,
    val icon: ImageVector,
    val keywords: List<String> = emptyList()
)

data class CalculationResult(
    val id: Long = 0L,
    val toolId: String,
    val toolTitle: String,
    val finalAnswer: String,
    val formulaUsed: String,
    val inputValues: String,
    val units: String = "",
    val steps: List<String> = emptyList(),
    val timestamp: Long = System.currentTimeMillis(),
    val isSaved: Boolean = false
)

data class ChatMessage(
    val id: String,
    val text: String,
    val isFromUser: Boolean,
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

object ToolCatalog {
    const val SCIENTIFIC = "scientific"
    const val ALGEBRA = "algebra"
    const val CALCULUS = "calculus"
    const val STATISTICS = "statistics"
    const val MATRICES = "matrices"
    const val VECTORS = "vectors"
    const val GRAPH_STUDIO = "graph_studio"

    const val ENGINEERING = "engineering"
    const val PHYSICS = "physics"
    const val SIMULATOR = "simulator"

    const val FINANCIAL = "financial"
    const val INVESTMENT = "investment"
    const val LOAN = "loan"

    const val PROGRAMMER = "programmer"
    const val BINARY = "binary"
    const val LOGIC_GATES = "logic_gates"

    const val AI_TUTOR = "ai_tutor"
    const val SCAN_SOLVE = "scan_solve"
    const val FORMULA_BUILDER = "formula_builder"
    const val EXPERIMENT_LAB = "experiment_lab"

    val defaultFavoriteIds = listOf(SCIENTIFIC, GRAPH_STUDIO, LOAN, AI_TUTOR)

    val allTools: List<ToolItem> = listOf(
        // Mathematics (7)
        ToolItem(
            id = SCIENTIFIC,
            name = "Scientific Calculator",
            shortDescription = "Trig, logs, powers, memory & live expressions",
            category = ToolCategory.MATHEMATICS,
            icon = Icons.Rounded.Calculate,
            keywords = listOf("sin", "cos", "tan", "log", "sqrt", "main")
        ),
        ToolItem(
            id = ALGEBRA,
            name = "Algebra",
            shortDescription = "Linear, quadratic & 2x2 equation solver",
            category = ToolCategory.MATHEMATICS,
            icon = Icons.Rounded.Functions,
            keywords = listOf("roots", "quadratic", "linear", "equations", "x")
        ),
        ToolItem(
            id = CALCULUS,
            name = "Calculus",
            shortDescription = "Derivatives, definite integrals & limits",
            category = ToolCategory.MATHEMATICS,
            icon = Icons.Rounded.ShowChart,
            keywords = listOf("derivative", "integral", "limit", "dx", "slope")
        ),
        ToolItem(
            id = STATISTICS,
            name = "Statistics",
            shortDescription = "Mean, median, variance, std dev & quartiles",
            category = ToolCategory.MATHEMATICS,
            icon = Icons.Rounded.BarChart,
            keywords = listOf("average", "data", "sigma", "mean", "iqr")
        ),
        ToolItem(
            id = MATRICES,
            name = "Matrices",
            shortDescription = "2x2 & 3x3 add, multiply, determinant & inverse",
            category = ToolCategory.MATHEMATICS,
            icon = Icons.Rounded.GridOn,
            keywords = listOf("matrix", "det", "transpose", "inverse", "linear algebra")
        ),
        ToolItem(
            id = VECTORS,
            name = "Vectors",
            shortDescription = "Magnitude, dot, cross product & angle",
            category = ToolCategory.MATHEMATICS,
            icon = Icons.Rounded.NorthEast,
            keywords = listOf("3d", "dot", "cross", "unit", "magnitude")
        ),
        ToolItem(
            id = GRAPH_STUDIO,
            name = "Graph Studio",
            shortDescription = "Interactive 2D function plotter with zoom & trace",
            category = ToolCategory.MATHEMATICS,
            icon = Icons.Rounded.ShowChart,
            keywords = listOf("plot", "chart", "curve", "f(x)", "graph")
        ),

        // Engineering & Science (3)
        ToolItem(
            id = ENGINEERING,
            name = "Engineering Calculator",
            shortDescription = "Ohm's law, stress, power & unit conversions",
            category = ToolCategory.ENGINEERING_SCIENCE,
            icon = Icons.Rounded.Engineering,
            keywords = listOf("ohm", "voltage", "current", "units", "stress")
        ),
        ToolItem(
            id = PHYSICS,
            name = "Physics Calculator",
            shortDescription = "Kinematics, force, energy, gravity & waves",
            category = ToolCategory.ENGINEERING_SCIENCE,
            icon = Icons.Rounded.Bolt,
            keywords = listOf("velocity", "mass", "kinetic", "momentum", "wave")
        ),
        ToolItem(
            id = SIMULATOR,
            name = "Real-World Simulator",
            shortDescription = "Projectile trajectory & pendulum physics lab",
            category = ToolCategory.ENGINEERING_SCIENCE,
            icon = Icons.Rounded.Speed,
            keywords = listOf("projectile", "trajectory", "gravity", "motion", "pendulum")
        ),

        // Finance (3)
        ToolItem(
            id = FINANCIAL,
            name = "Financial Calculator",
            shortDescription = "Compound interest, margin, markup & break-even",
            category = ToolCategory.FINANCE,
            icon = Icons.Rounded.AccountBalance,
            keywords = listOf("interest", "profit", "margin", "tax", "compound")
        ),
        ToolItem(
            id = INVESTMENT,
            name = "Investment Calculator",
            shortDescription = "SIP recurring growth, CAGR & return breakdown",
            category = ToolCategory.FINANCE,
            icon = Icons.Rounded.TrendingUp,
            keywords = listOf("sip", "cagr", "portfolio", "savings", "future value")
        ),
        ToolItem(
            id = LOAN,
            name = "Loan Calculator",
            shortDescription = "Monthly EMI, total interest & payoff summary",
            category = ToolCategory.FINANCE,
            icon = Icons.Rounded.Payments,
            keywords = listOf("emi", "mortgage", "apr", "amortization", "payment")
        ),

        // Programming (3)
        ToolItem(
            id = PROGRAMMER,
            name = "Programmer Calculator",
            shortDescription = "DEC, HEX, OCT, BIN & bitwise operations",
            category = ToolCategory.PROGRAMMING,
            icon = Icons.Rounded.Code,
            keywords = listOf("hex", "bitwise", "and", "xor", "shift", "octal")
        ),
        ToolItem(
            id = BINARY,
            name = "Binary Converter",
            shortDescription = "Base conversions, bit-width & ASCII encoding",
            category = ToolCategory.PROGRAMMING,
            icon = Icons.Rounded.DataArray,
            keywords = listOf("bits", "ascii", "base2", "base16", "convert")
        ),
        ToolItem(
            id = LOGIC_GATES,
            name = "Logic Gates",
            shortDescription = "Interactive Boolean gates & live truth tables",
            category = ToolCategory.PROGRAMMING,
            icon = Icons.Rounded.Memory,
            keywords = listOf("boolean", "nand", "nor", "xor", "truth table")
        ),

        // Intelligence & Tools (4)
        ToolItem(
            id = AI_TUTOR,
            name = "AI Math Tutor",
            shortDescription = "Step-by-step explanations & interactive coaching",
            category = ToolCategory.INTELLIGENCE_TOOLS,
            icon = Icons.Rounded.AutoAwesome,
            keywords = listOf("ai", "tutor", "explain", "help", "chat", "gemini")
        ),
        ToolItem(
            id = SCAN_SOLVE,
            name = "Scan & Solve",
            shortDescription = "Analyze equation photos for structured solutions",
            category = ToolCategory.INTELLIGENCE_TOOLS,
            icon = Icons.Rounded.DocumentScanner,
            keywords = listOf("camera", "photo", "image", "ocr", "scan")
        ),
        ToolItem(
            id = FORMULA_BUILDER,
            name = "Formula Builder",
            shortDescription = "Create, save & evaluate reusable custom formulas",
            category = ToolCategory.INTELLIGENCE_TOOLS,
            icon = Icons.Rounded.Tune,
            keywords = listOf("custom", "variables", "save", "template", "builder")
        ),
        ToolItem(
            id = EXPERIMENT_LAB,
            name = "Experiment Lab",
            shortDescription = "Interactive live sliders for math & science models",
            category = ToolCategory.INTELLIGENCE_TOOLS,
            icon = Icons.Rounded.Science,
            keywords = listOf("sliders", "oscillator", "decay", "gas", "sandbox")
        )
    )

    fun findById(id: String): ToolItem? = allTools.find { it.id == id }

    fun toolsByCategory(category: ToolCategory): List<ToolItem> =
        allTools.filter { it.category == category }

    fun search(query: String, category: ToolCategory? = null): List<ToolItem> {
        val trimmed = query.trim().lowercase()
        return allTools.filter { tool ->
            val matchesCategory = category == null || tool.category == category
            val matchesQuery = trimmed.isEmpty() ||
                tool.name.lowercase().contains(trimmed) ||
                tool.shortDescription.lowercase().contains(trimmed) ||
                tool.category.title.lowercase().contains(trimmed) ||
                tool.keywords.any { it.lowercase().contains(trimmed) }
            matchesCategory && matchesQuery
        }
    }
}
