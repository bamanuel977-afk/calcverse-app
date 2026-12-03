package com.example

import com.example.engine.ExpressionEvaluator
import com.example.engine.MathModulesEngine
import com.example.engine.ScienceFinanceProgEngine
import com.example.model.AngleUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalcverseEngineTest {

    @Test
    fun expressionEvaluator_handlesScientificAndImplicitMultiplication() {
        val r1 = ExpressionEvaluator.evaluate("2*(3+4)^2 - 8", AngleUnit.DEG).getOrThrow()
        assertEquals(90.0, r1, 1e-9)

        val r2 = ExpressionEvaluator.evaluate("sin(30) + cos(60)", AngleUnit.DEG).getOrThrow()
        assertEquals(1.0, r2, 1e-9)

        val r3 = ExpressionEvaluator.evaluate("5! + sqrt(16)", AngleUnit.DEG).getOrThrow()
        assertEquals(124.0, r3, 1e-9)

        val r4 = ExpressionEvaluator.evaluate("2x + 3", AngleUnit.RAD, mapOf("x" to 4.5)).getOrThrow()
        assertEquals(12.0, r4, 1e-9)
    }

    @Test
    fun mathModules_quadraticCalculusMatricesAndStats() {
        val quad = MathModulesEngine.solveQuadratic(1.0, -5.0, 6.0, 4).getOrThrow()
        assertTrue(quad.finalAnswer.contains("3") && quad.finalAnswer.contains("2"))

        // d/dx (x^2) at x=3 is 6
        val deriv = MathModulesEngine.numericalDerivative("x^2", 3.0, AngleUnit.RAD, 4).getOrThrow()
        assertTrue(deriv.finalAnswer.contains("6"))

        // Integral of x^2 from 0 to 3 is 9
        val integral = MathModulesEngine.definiteIntegral("x^2", 0.0, 3.0, AngleUnit.RAD, 4).getOrThrow()
        assertTrue(integral.finalAnswer.contains("9"))

        // det([[2,1],[3,4]]) = 5
        val det = MathModulesEngine.computeMatrix(
            2, listOf(2.0, 1.0, 3.0, 4.0), emptyList(), MathModulesEngine.MatrixOp.DET_A, 4
        ).getOrThrow()
        assertTrue(det.finalAnswer.contains("5"))

        val stats = MathModulesEngine.analyzeDataset("10, 20, 30", 4).getOrThrow()
        assertTrue(stats.finalAnswer.contains("20"))
    }

    @Test
    fun scienceFinanceProg_loanOhmsAndLogicGates() {
        val loan = ScienceFinanceProgEngine.calculateLoan(12000.0, 0.0, 12).getOrThrow()
        assertEquals(1000.0, loan.monthlyPayment, 1e-6)

        val ohm = ScienceFinanceProgEngine.calculateOhmsLaw(12.0, null, 4.0, 4).getOrThrow()
        assertTrue(ohm.finalAnswer.contains("3"))

        assertEquals(true, ScienceFinanceProgEngine.LogicGate.XOR.evaluate(true, false))
        assertEquals(false, ScienceFinanceProgEngine.LogicGate.XOR.evaluate(true, true))
    }

    @Test
    fun expressionEvaluator_chainedOperationsFormattingAndZeroSafety() {
        // 25 + 15 = 40, then 40 * 2 = 80, then 80 / 2 = 40, then 40 + 5 = 45
        val s1 = ExpressionEvaluator.evaluate("25+15", AngleUnit.DEG).getOrThrow()
        assertEquals("40", ExpressionEvaluator.formatNumber(s1, 6, true))

        val s2 = ExpressionEvaluator.evaluate("${ExpressionEvaluator.formatNumber(s1, 6, false)}×2", AngleUnit.DEG).getOrThrow()
        assertEquals("80", ExpressionEvaluator.formatNumber(s2, 6, true))

        val s3 = ExpressionEvaluator.evaluate("${ExpressionEvaluator.formatNumber(s2, 6, false)}÷2", AngleUnit.DEG).getOrThrow()
        assertEquals("40", ExpressionEvaluator.formatNumber(s3, 6, true))

        val s4 = ExpressionEvaluator.evaluate("${ExpressionEvaluator.formatNumber(s3, 6, false)}+5", AngleUnit.DEG).getOrThrow()
        assertEquals("45", ExpressionEvaluator.formatNumber(s4, 6, true))

        // Zero and trailing zero formatting
        assertEquals("0", ExpressionEvaluator.formatNumber(0.0, 6, true))
        assertEquals("2.5", ExpressionEvaluator.formatNumber(2.500000, 6, true))

        // Division by zero safely fails
        assertTrue(ExpressionEvaluator.evaluate("10÷0", AngleUnit.DEG).isFailure)
    }
}
