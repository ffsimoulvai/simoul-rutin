package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.RoutineAlarmScheduler
import com.example.data.model.QuizBank
import com.example.data.model.QuizCategory
import com.example.data.model.QuizQuestion
import com.example.data.model.QuizResult
import com.example.data.model.RoutineCategory
import com.example.data.model.RoutineItem
import com.example.data.model.UiState
import com.example.data.repository.ShimulRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class QuizUiState(
    val selectedCategory: QuizCategory = QuizCategory.ALL,
    val questions: List<QuizQuestion> = QuizBank.questionsFor(QuizCategory.ALL),
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val score: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val isFinished: Boolean = false,
    val isSavingResult: Boolean = false,
) {
    val currentQuestion: QuizQuestion?
        get() = questions.getOrNull(currentIndex)
}

class RoutineQuizViewModel(
    private val repository: ShimulRepository,
    private val currentUserId: String,
    private val appContext: Context,
) : ViewModel() {

    val routinesState: StateFlow<UiState<List<RoutineItem>>> = repository.observeRoutines(currentUserId)
        .map<List<RoutineItem>, UiState<List<RoutineItem>>> { list ->
            RoutineAlarmScheduler.syncAlarms(appContext, list)
            UiState.Success(list)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing routines", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "রুটিন লোড করতে সমস্যা হয়েছে"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val quizResultsState: StateFlow<UiState<List<QuizResult>>> = repository.observeQuizResults(currentUserId)
        .map<List<QuizResult>, UiState<List<QuizResult>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing quiz results", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "কুইজ ফলাফল লোড করতে সমস্যা হয়েছে"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _currentTimeMillis = MutableStateFlow(System.currentTimeMillis())
    val currentTimeMillis: StateFlow<Long> = _currentTimeMillis.asStateFlow()

    private val _activeAlarmRoutine = MutableStateFlow<RoutineItem?>(null)
    val activeAlarmRoutine: StateFlow<RoutineItem?> = _activeAlarmRoutine.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isMutatingRoutine = MutableStateFlow(false)
    val isMutatingRoutine: StateFlow<Boolean> = _isMutatingRoutine.asStateFlow()

    private val _quizUiState = MutableStateFlow(QuizUiState())
    val quizUiState: StateFlow<QuizUiState> = _quizUiState.asStateFlow()

    private val triggeredMinuteKeys = mutableSetOf<String>()

    init {
        startClockTicker()
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                _currentTimeMillis.value = now
                checkDueInAppAlarms(now)
                delay(1000L)
            }
        }
    }

    private fun checkDueInAppAlarms(nowMillis: Long) {
        val currentRoutines = (routinesState.value as? UiState.Success)?.data ?: return
        if (_activeAlarmRoutine.value != null) return

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val day = cal.get(Calendar.DAY_OF_YEAR)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val second = cal.get(Calendar.SECOND)

        if (second > 5) return

        val dueRoutine = currentRoutines.firstOrNull { routine ->
            routine.enabled &&
                routine.hour.toInt() == hour &&
                routine.minute.toInt() == minute &&
                !triggeredMinuteKeys.contains("${routine.id}:$day:$hour:$minute")
        }

        if (dueRoutine != null) {
            triggeredMinuteKeys.add("${dueRoutine.id}:$day:$hour:$minute")
            _activeAlarmRoutine.value = dueRoutine
        }
    }

    fun addRoutine(title: String, hour: Int, minute: Int, category: RoutineCategory) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            _statusMessage.value = "অনুগ্রহ করে কাজের নাম লিখুন"
            return
        }
        if (cleanTitle.length > 100) {
            _statusMessage.value = "কাজের নাম ১০০ অক্ষরের কম হতে হবে"
            return
        }
        viewModelScope.launch {
            _isMutatingRoutine.value = true
            val result = repository.addRoutine(cleanTitle, hour, minute, category)
            _isMutatingRoutine.value = false
            result.onSuccess {
                _statusMessage.value = "নতুন রুটিন ও অ্যালার্ম যোগ হয়েছে"
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "রুটিন সংরক্ষণ করা যায়নি"
            }
        }
    }

    fun updateRoutine(
        routineId: String,
        title: String,
        hour: Int,
        minute: Int,
        enabled: Boolean,
        category: RoutineCategory,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            _statusMessage.value = "অনুগ্রহ করে কাজের নাম লিখুন"
            return
        }
        viewModelScope.launch {
            _isMutatingRoutine.value = true
            val result = repository.updateRoutine(routineId, cleanTitle, hour, minute, enabled, category)
            _isMutatingRoutine.value = false
            result.onSuccess {
                _statusMessage.value = "রুটিন আপডেট হয়েছে"
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "আপডেট করা যায়নি"
            }
        }
    }

    fun toggleRoutine(routine: RoutineItem, enabled: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleRoutineEnabled(routine.id, enabled)
            result.onSuccess {
                if (!enabled) {
                    RoutineAlarmScheduler.cancelAlarm(appContext, routine.id)
                }
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "অ্যালার্ম পরিবর্তন করা যায়নি"
            }
        }
    }

    fun deleteRoutine(routine: RoutineItem) {
        viewModelScope.launch {
            val result = repository.deleteRoutine(routine.id)
            result.onSuccess {
                RoutineAlarmScheduler.cancelAlarm(appContext, routine.id)
                _statusMessage.value = "রুটিন মুছে ফেলা হয়েছে"
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "রুটিন মুছা যায়নি"
            }
        }
    }

    fun triggerTestAlarm() {
        val sample = (routinesState.value as? UiState.Success)?.data?.firstOrNull()
        val cal = Calendar.getInstance()
        _activeAlarmRoutine.value = sample ?: RoutineItem(
            id = "test_alarm",
            title = "শিমুল ভাই টেস্ট অ্যালার্ম",
            hour = cal.get(Calendar.HOUR_OF_DAY).toLong(),
            minute = cal.get(Calendar.MINUTE).toLong(),
            enabled = true,
            category = RoutineCategory.STUDY.name
        )
    }

    fun dismissAlarm() {
        _activeAlarmRoutine.value = null
    }

    fun snoozeAlarm() {
        val routine = _activeAlarmRoutine.value
        if (routine != null) {
            RoutineAlarmScheduler.scheduleSnoozeAlarm(appContext, routine.id, routine.title, minutes = 5)
            _statusMessage.value = "৫ মিনিট পর আবার অ্যালার্ম বাজবে"
        }
        _activeAlarmRoutine.value = null
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    // Quiz Operations
    fun selectQuizCategory(category: QuizCategory) {
        _quizUiState.value = QuizUiState(
            selectedCategory = category,
            questions = QuizBank.questionsFor(category)
        )
    }

    fun selectQuizOption(optionIndex: Int) {
        _quizUiState.update { state ->
            if (state.selectedOptionIndex != null || state.isFinished) return@update state
            val question = state.currentQuestion ?: return@update state
            val isCorrect = optionIndex == question.correctIndex
            val nextStreak = if (isCorrect) state.currentStreak + 1 else 0
            state.copy(
                selectedOptionIndex = optionIndex,
                score = if (isCorrect) state.score + 1 else state.score,
                currentStreak = nextStreak,
                bestStreak = maxOf(state.bestStreak, nextStreak)
            )
        }
    }

    fun nextQuizQuestion() {
        val current = _quizUiState.value
        if (current.currentIndex + 1 < current.questions.size) {
            _quizUiState.update {
                it.copy(
                    currentIndex = it.currentIndex + 1,
                    selectedOptionIndex = null
                )
            }
        } else {
            _quizUiState.update { it.copy(isFinished = true, isSavingResult = true) }
            viewModelScope.launch {
                val saveRes = repository.saveQuizResult(
                    category = current.selectedCategory,
                    score = current.score,
                    totalQuestions = current.questions.size.coerceAtLeast(1),
                    bestStreak = current.bestStreak
                )
                _quizUiState.update { it.copy(isSavingResult = false) }
                saveRes.onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "কুইজ স্কোর সংরক্ষণ করা যায়নি"
                }
            }
        }
    }

    fun restartQuiz() {
        val currentCat = _quizUiState.value.selectedCategory
        _quizUiState.value = QuizUiState(
            selectedCategory = currentCat,
            questions = QuizBank.questionsFor(currentCat)
        )
    }

    private companion object {
        const val TAG = "RoutineQuizVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
