package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.CalculationResult
import com.example.model.ToolCatalog
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiMathRepository"
private const val MODEL_NAME = "gemini-3.8-flash"

class AiMathRepository {

    private val tutorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            systemInstruction = content {
                text(
                    "You are Calcverse's Math, Science, Engineering & Finance Tutor. " +
                        "Provide clear, accurate, concise step-by-step explanations formatted in clean plain text " +
                        "(avoid complex LaTeX markup; use clean Unicode math symbols like ×, ÷, √, ², π, ∫, ∑). " +
                        "Always show the formula used, intermediate steps, and the final answer clearly."
                )
            }
        )
    }

    private val scanSolveSchema = Schema.obj(
        properties = mapOf(
            "finalAnswer" to Schema.string(description = "The concise final computed answer"),
            "formulaUsed" to Schema.string(description = "The core mathematical or scientific formula used"),
            "inputsIdentified" to Schema.string(description = "The problem statement or input values identified"),
            "units" to Schema.string(description = "Units of the answer, or empty string if dimensionless"),
            "steps" to Schema.array(
                items = Schema.string(),
                description = "Clear numbered step-by-step derivation leading to the final answer"
            )
        ),
        optionalProperties = listOf("units")
    )

    private val scanSolveModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = scanSolveSchema
            },
            systemInstruction = content {
                text(
                    "You are an expert mathematical and scientific problem solver. " +
                        "Inspect any provided photo or text problem, solve it accurately, " +
                        "and return a clean structured JSON response with plain Unicode symbols (no raw LaTeX backslashes)."
                )
            }
        )
    }

    fun streamTutorReply(
        historyPairs: List<Pair<Boolean, String>>,
        userPrompt: String
    ): Flow<String> = flow {
        val historyContent = historyPairs.map { (isUser, msg) ->
            content(if (isUser) "user" else "model") { text(msg) }
        }
        val chat = tutorModel.startChat(history = historyContent)
        val accumulated = StringBuilder()
        try {
            withTimeout(60_000L) {
                chat.sendMessageStream(userPrompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        accumulated.append(piece)
                        emit(accumulated.toString())
                    }
                }
            }
            if (accumulated.isBlank()) {
                throw IllegalStateException("The AI tutor returned an empty response.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI tutor stream timed out", e)
            throw IllegalStateException("Request timed out after 60 seconds. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI tutor stream failed", e)
            throw e
        }
    }

    suspend fun solveProblem(
        bitmap: Bitmap?,
        promptText: String
    ): CalculationResult {
        try {
            val response = withTimeout(60_000L) {
                scanSolveModel.generateContent(
                    content {
                        if (bitmap != null) {
                            image(bitmap)
                        }
                        val effectivePrompt = buildString {
                            if (bitmap != null) {
                                append("Read the mathematical or scientific problem in this image and solve it accurately. ")
                            }
                            if (promptText.isNotBlank()) {
                                append("Additional context or problem text: ")
                                append(promptText.trim())
                            }
                        }
                        text(effectivePrompt.ifBlank { "Solve the mathematical expression shown." })
                    }
                )
            }

            val jsonText = response.text
                ?: throw IllegalStateException("The solver returned an empty response.")
            val json = JSONObject(jsonText)

            val finalAnswer = json.optString("finalAnswer", "").ifBlank { "Unable to determine" }
            val formulaUsed = json.optString("formulaUsed", "AI Multimodal Solver")
            val inputsIdentified = json.optString("inputsIdentified", promptText.ifBlank { "Scanned image" })
            val units = json.optString("units", "")
            val stepsArr = json.optJSONArray("steps")
            val steps = buildList {
                if (stepsArr != null) {
                    for (i in 0 until stepsArr.length()) {
                        val step = stepsArr.optString(i).trim()
                        if (step.isNotEmpty()) add(step)
                    }
                }
            }

            return CalculationResult(
                toolId = ToolCatalog.SCAN_SOLVE,
                toolTitle = "Scan & Solve",
                finalAnswer = finalAnswer,
                formulaUsed = formulaUsed,
                inputValues = inputsIdentified,
                units = units,
                steps = steps
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Scan & Solve timed out", e)
            throw IllegalStateException("Analysis timed out after 60 seconds. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Scan & Solve failed", e)
            throw e
        }
    }
}
