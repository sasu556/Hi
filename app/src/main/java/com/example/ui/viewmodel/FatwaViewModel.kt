package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.MalikiAiService
import com.example.data.local.FatwaRepository
import com.example.data.model.AnswerMode
import com.example.data.model.FatwaCategory
import com.example.data.model.FatwaRecord
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "FatwaViewModel"

sealed interface FatwaStatus {
    data object Idle : FatwaStatus
    data class Loading(val stage: Int) : FatwaStatus
    data class Error(val message: String, val failedQuestion: String) : FatwaStatus
}

data class FatwaScreenState(
    val inputText: String = "",
    val selectedCategory: FatwaCategory = FatwaCategory.ALL,
    val answerMode: AnswerMode = AnswerMode.DETAILED,
    val referenceContext: String? = null,
    val thread: List<FatwaRecord> = emptyList(),
    val status: FatwaStatus = FatwaStatus.Idle,
)

class FatwaViewModel(
    private val aiService: MalikiAiService,
    private val repository: FatwaRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(FatwaScreenState())
    val state: StateFlow<FatwaScreenState> = _state.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun onInputChanged(value: String) {
        _state.update { it.copy(inputText = value) }
    }

    fun onCategorySelected(category: FatwaCategory) {
        _state.update { it.copy(selectedCategory = category) }
    }

    fun onAnswerModeChanged(mode: AnswerMode) {
        _state.update { it.copy(answerMode = mode) }
    }

    fun clearReferenceContext() {
        _state.update { it.copy(referenceContext = null) }
    }

    fun startNewSession() {
        _state.update {
            it.copy(
                thread = emptyList(),
                status = FatwaStatus.Idle,
                referenceContext = null,
                inputText = "",
            )
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun askFromExternalContext(
        question: String,
        referenceContext: String,
        category: FatwaCategory = FatwaCategory.ALL,
    ) {
        _state.update {
            it.copy(
                selectedCategory = category,
                referenceContext = referenceContext,
                inputText = "",
                status = FatwaStatus.Idle,
                thread = emptyList(),
            )
        }
        submitQuestion(question = question, overrideContext = referenceContext)
    }

    fun openSavedFatwaInThread(record: FatwaRecord) {
        _state.update {
            it.copy(
                thread = listOf(record),
                referenceContext = record.referenceContext,
                status = FatwaStatus.Idle,
                inputText = "",
            )
        }
    }

    fun submitQuestion(
        question: String = _state.value.inputText,
        overrideContext: String? = _state.value.referenceContext,
    ) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isEmpty()) return
        if (_state.value.status is FatwaStatus.Loading) return

        val snapshot = _state.value
        val previousSummary = snapshot.thread.map { it.question to it.rulingSummary }

        _state.update {
            it.copy(
                inputText = "",
                status = FatwaStatus.Loading(stage = 1),
            )
        }

        viewModelScope.launch {
            try {
                val result = aiService.askFatwa(
                    question = cleanQuestion,
                    category = snapshot.selectedCategory,
                    mode = snapshot.answerMode,
                    referenceContext = overrideContext,
                    previousThreadSummary = previousSummary,
                    onStageChanged = { stage ->
                        _state.update { current ->
                            if (current.status is FatwaStatus.Loading) {
                                current.copy(status = FatwaStatus.Loading(stage = stage))
                            } else {
                                current
                            }
                        }
                    },
                )
                val insertedId = repository.save(result)
                val savedRecord = result.copy(id = insertedId)
                _state.update {
                    it.copy(
                        thread = it.thread + savedRecord,
                        status = FatwaStatus.Idle,
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Fatwa request timed out", e)
                _state.update {
                    it.copy(
                        status = FatwaStatus.Error(
                            message = "استغرق البحث وقتاً أطول من المعتاد. يرجى إعادة المحاولة.",
                            failedQuestion = cleanQuestion,
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Fatwa generation failed", e)
                val message = when {
                    e.message == "EMPTY_RESPONSE" ->
                        "لم يصل رد واضح من النموذج. جرّب إعادة صياغة السؤال."
                    e.message?.contains("app check", ignoreCase = true) == true ||
                        e.message?.contains("403") == true ->
                        "تعذّر التحقق من الخدمة (App Check / HTTP 403). تأكد من تفعيل Firebase AI Logic وإعادة تشغيل التطبيق."
                    else ->
                        e.localizedMessage?.takeIf { it.isNotBlank() }
                            ?: "تعذّر إتمام البحث الفقهي. يرجى التحقق من الاتصال والمحاولة مجدداً."
                }
                _state.update {
                    it.copy(
                        status = FatwaStatus.Error(
                            message = message,
                            failedQuestion = cleanQuestion,
                        ),
                    )
                }
            }
        }
    }

    fun toggleFavorite(record: FatwaRecord) {
        if (record.id == 0L) return
        val targetFavorite = !record.isFavorite
        viewModelScope.launch {
            repository.setFavorite(record.id, targetFavorite)
            _state.update { current ->
                current.copy(
                    thread = current.thread.map { item ->
                        if (item.id == record.id) item.copy(isFavorite = targetFavorite) else item
                    },
                )
            }
            _snackbarMessage.value = if (targetFavorite) {
                "حُفظت الفتوى في المفضلة"
            } else {
                "أُزيلت الفتوى من المفضلة"
            }
        }
    }

    fun syncFavoriteState(id: Long, isFavorite: Boolean) {
        _state.update { current ->
            current.copy(
                thread = current.thread.map { item ->
                    if (item.id == id) item.copy(isFavorite = isFavorite) else item
                },
            )
        }
    }

    fun removeFromThread(id: Long) {
        _state.update { current ->
            current.copy(thread = current.thread.filterNot { it.id == id })
        }
    }
}
