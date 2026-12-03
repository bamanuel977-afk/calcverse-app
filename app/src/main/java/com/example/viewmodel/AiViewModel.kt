package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiMathRepository
import com.example.model.CalculationResult
import com.example.model.ChatMessage
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "AiViewModel"

sealed interface ScanSolveUiState {
    data object Idle : ScanSolveUiState
    data object Loading : ScanSolveUiState
    data class Success(val result: CalculationResult) : ScanSolveUiState
    data class Error(val message: String) : ScanSolveUiState
}

class AiViewModel(
    private val aiRepository: AiMathRepository = AiMathRepository()
) : ViewModel() {

    private val _messages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome",
                text = "Hi! I'm your Calcverse AI Math Tutor. Ask me to solve equations, explain calculus concepts, verify physics derivations, or walk through financial formulas step by step.",
                isFromUser = false
            )
        )
    )
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isTutorStreaming = MutableStateFlow(false)
    val isTutorStreaming: StateFlow<Boolean> = _isTutorStreaming.asStateFlow()

    private val _scanState = MutableStateFlow<ScanSolveUiState>(ScanSolveUiState.Idle)
    val scanState: StateFlow<ScanSolveUiState> = _scanState.asStateFlow()

    private val _selectedBitmap = MutableStateFlow<Bitmap?>(null)
    val selectedBitmap: StateFlow<Bitmap?> = _selectedBitmap.asStateFlow()

    fun sendTutorPrompt(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _isTutorStreaming.value) return

        val priorHistory = _messages.value
            .filter { it.id != "welcome" && !it.isError && it.text.isNotBlank() }
            .map { it.isFromUser to it.text }

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            text = prompt,
            isFromUser = true
        )
        val assistantId = UUID.randomUUID().toString()
        val placeholderMsg = ChatMessage(
            id = assistantId,
            text = "",
            isFromUser = false,
            isStreaming = true
        )

        _messages.update { it + userMsg + placeholderMsg }
        _isTutorStreaming.value = true

        viewModelScope.launch {
            try {
                aiRepository.streamTutorReply(priorHistory, prompt).collect { partial ->
                    _messages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantId) {
                                msg.copy(text = partial, isStreaming = true)
                            } else {
                                msg
                            }
                        }
                    }
                }
                _messages.update { list ->
                    list.map { msg ->
                        if (msg.id == assistantId) msg.copy(isStreaming = false) else msg
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Tutor generation failed", e)
                val errorText = e.localizedMessage ?: "Unable to connect to AI Math Tutor. Please try again."
                _messages.update { list ->
                    list.map { msg ->
                        if (msg.id == assistantId) {
                            msg.copy(
                                text = errorText,
                                isStreaming = false,
                                isError = true
                            )
                        } else {
                            msg
                        }
                    }
                }
            } finally {
                _isTutorStreaming.value = false
            }
        }
    }

    fun resetTutorChat() {
        if (_isTutorStreaming.value) return
        _messages.value = listOf(
            ChatMessage(
                id = "welcome",
                text = "Conversation cleared. What math, science, or finance problem would you like to explore next?",
                isFromUser = false
            )
        )
    }

    fun setScannedBitmap(bitmap: Bitmap?) {
        _selectedBitmap.value = bitmap
        if (_scanState.value is ScanSolveUiState.Error) {
            _scanState.value = ScanSolveUiState.Idle
        }
    }

    fun solveScannedProblem(
        promptText: String,
        onResultReady: (CalculationResult) -> Unit
    ) {
        val bitmap = _selectedBitmap.value
        if (bitmap == null && promptText.isBlank()) {
            _scanState.value = ScanSolveUiState.Error("Select a photo or type a math problem to solve.")
            return
        }

        viewModelScope.launch {
            _scanState.value = ScanSolveUiState.Loading
            try {
                val result = aiRepository.solveProblem(bitmap, promptText)
                _scanState.value = ScanSolveUiState.Success(result)
                onResultReady(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Scan & Solve failed", e)
                _scanState.value = ScanSolveUiState.Error(
                    e.localizedMessage ?: "Could not analyze the problem. Please try again."
                )
            }
        }
    }

    fun resetScanState() {
        _selectedBitmap.value = null
        _scanState.value = ScanSolveUiState.Idle
    }
}
