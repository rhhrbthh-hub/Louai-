package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.NamaaRepository
import com.example.data.model.CuratedTipsCatalog
import com.example.data.model.DailyTip
import com.example.data.model.Habit
import com.example.data.model.JournalEntry
import com.example.data.model.MoodType
import com.example.data.model.PillarCategory
import com.example.data.model.StudySession
import com.example.data.model.StudyTechnique
import com.example.data.model.TipUserState
import com.example.data.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class FocusTimerState(
    val selectedMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val subject: String = "المراجعة والتركيز",
    val technique: StudyTechnique = StudyTechnique.POMODORO
) {
    val progress: Float
        get() {
            val total = (selectedMinutes * 60).coerceAtLeast(1)
            return 1f - (remainingSeconds.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }
}

class NamaaViewModel(
    private val repository: NamaaRepository,
    private val currentUserId: String,
    private val displayName: String
) : ViewModel() {

    val todayDate: String = repository.todayIsoDate()

    val tipOfDay: DailyTip = CuratedTipsCatalog.tipOfTheDay(
        Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    )

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _timerState = MutableStateFlow(FocusTimerState())
    val timerState: StateFlow<FocusTimerState> = _timerState.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, displayName).onFailure {
                _events.tryEmit("تعذر مزامنة الملف الشخصي، يرجى المحاولة لاحقاً")
            }
        }
    }

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            emit(UiState.Error(unwrapFirestoreError(error, "تعذر تحميل الملف الشخصي")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val habitsState: StateFlow<UiState<List<Habit>>> = repository.observeHabits(currentUserId)
        .map<List<Habit>, UiState<List<Habit>>> { UiState.Success(it) }
        .catch { error ->
            emit(UiState.Error(unwrapFirestoreError(error, "تعذر تحميل العادات اليومية")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val journalState: StateFlow<UiState<List<JournalEntry>>> = repository.observeJournalEntries(currentUserId)
        .map<List<JournalEntry>, UiState<List<JournalEntry>>> { UiState.Success(it) }
        .catch { error ->
            emit(UiState.Error(unwrapFirestoreError(error, "تعذر تحميل سجل المشاعر")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val studySessionsState: StateFlow<UiState<List<StudySession>>> = repository.observeStudySessions(currentUserId)
        .map<List<StudySession>, UiState<List<StudySession>>> { UiState.Success(it) }
        .catch { error ->
            emit(UiState.Error(unwrapFirestoreError(error, "تعذر تحميل جلسات الدراسة")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val tipStatesMap: StateFlow<Map<String, TipUserState>> = repository.observeTipStates(currentUserId)
        .map { list -> list.associateBy { it.tipId } }
        .catch { error ->
            unwrapFirestoreError(error, "تعذر تحميل حالة النصائح")
            emit(emptyMap())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyMap()
        )

    fun adjustWater(currentCups: Int, delta: Int) {
        val next = (currentCups + delta).coerceIn(0, 20)
        viewModelScope.launch {
            repository.updateWaterCups(currentUserId, next).onFailure {
                _events.tryEmit("تعذر تحديث أكواب الماء")
            }
        }
    }

    fun addHabit(title: String, category: PillarCategory, targetNote: String) {
        viewModelScope.launch {
            repository.addHabit(currentUserId, title, category, targetNote)
                .onSuccess { _events.tryEmit("تمت إضافة العادة بنجاح") }
                .onFailure { _events.tryEmit("تعذر حفظ العادة، تأكد من الحقول") }
        }
    }

    fun toggleHabitToday(habit: Habit) {
        viewModelScope.launch {
            repository.toggleHabitToday(currentUserId, habit).onFailure {
                _events.tryEmit("تعذر تحديث حالة العادة")
            }
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            repository.deleteHabit(currentUserId, habitId)
                .onSuccess { _events.tryEmit("تم حذف العادة") }
                .onFailure { _events.tryEmit("تعذر حذف العادة") }
        }
    }

    fun addJournalEntry(mood: MoodType, note: String, gratitude: String, sleepHours: Int) {
        viewModelScope.launch {
            repository.addJournalEntry(currentUserId, mood, note, gratitude, sleepHours)
                .onSuccess { _events.tryEmit("تم حفظ تدوينك اليومي بنجاح") }
                .onFailure { _events.tryEmit("يرجى كتابة ملاحظة صالحة") }
        }
    }

    fun deleteJournalEntry(entryId: String) {
        viewModelScope.launch {
            repository.deleteJournalEntry(currentUserId, entryId)
                .onSuccess { _events.tryEmit("تم حذف التدوينة") }
                .onFailure { _events.tryEmit("تعذر حذف التدوينة") }
        }
    }

    fun deleteStudySession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteStudySession(currentUserId, sessionId)
                .onFailure { _events.tryEmit("تعذر حذف الجلسة") }
        }
    }

    fun toggleTipBookmark(tipId: String, current: TipUserState?) {
        viewModelScope.launch {
            repository.toggleTipBookmark(currentUserId, tipId, current).onFailure {
                _events.tryEmit("تعذر حفظ النصيحة")
            }
        }
    }

    fun toggleTipCompleted(tipId: String, current: TipUserState?) {
        viewModelScope.launch {
            repository.toggleTipCompleted(currentUserId, tipId, current).onFailure {
                _events.tryEmit("تعذر تحديث حالة التطبيق")
            }
        }
    }

    fun updateTimerSubject(subject: String) {
        _timerState.update { it.copy(subject = subject.take(100)) }
    }

    fun selectTimerTechnique(technique: StudyTechnique) {
        _timerState.update { it.copy(technique = technique) }
    }

    fun selectTimerDuration(minutes: Int) {
        if (_timerState.value.isRunning) return
        val safeMinutes = minutes.coerceIn(5, 120)
        _timerState.update {
            it.copy(selectedMinutes = safeMinutes, remainingSeconds = safeMinutes * 60)
        }
    }

    fun toggleTimer() {
        val current = _timerState.value
        if (current.isRunning) {
            timerJob?.cancel()
            _timerState.update { it.copy(isRunning = false) }
        } else {
            _timerState.update { it.copy(isRunning = true) }
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (_timerState.value.remainingSeconds > 0 && _timerState.value.isRunning) {
                    delay(1000L)
                    _timerState.update { state ->
                        if (state.remainingSeconds > 1) {
                            state.copy(remainingSeconds = state.remainingSeconds - 1)
                        } else {
                            state.copy(remainingSeconds = 0, isRunning = false)
                        }
                    }
                }
                if (_timerState.value.remainingSeconds == 0) {
                    saveCompletedTimerSession()
                }
            }
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        _timerState.update {
            it.copy(isRunning = false, remainingSeconds = it.selectedMinutes * 60)
        }
    }

    fun logCurrentSessionEarly() {
        val state = _timerState.value
        val elapsedMinutes = ((state.selectedMinutes * 60 - state.remainingSeconds) / 60)
            .coerceAtLeast(1)
        timerJob?.cancel()
        _timerState.update {
            it.copy(isRunning = false, remainingSeconds = it.selectedMinutes * 60)
        }
        viewModelScope.launch {
            repository.recordStudySession(
                userId = currentUserId,
                subject = state.subject,
                durationMinutes = elapsedMinutes,
                technique = state.technique
            ).onSuccess {
                _events.tryEmit("رائع! تم تسجيل جلسة دراسة ($elapsedMinutes دقيقة)")
            }.onFailure {
                _events.tryEmit("تعذر تسجيل جلسة الدراسة")
            }
        }
    }

    private fun saveCompletedTimerSession() {
        val state = _timerState.value
        viewModelScope.launch {
            repository.recordStudySession(
                userId = currentUserId,
                subject = state.subject,
                durationMinutes = state.selectedMinutes,
                technique = state.technique
            ).onSuccess {
                _events.tryEmit("أحسنت! اكتملت جلسة ${state.selectedMinutes} دقيقة بنجاح")
            }.onFailure {
                _events.tryEmit("تعذر حفظ جلسة الدراسة")
            }
            _timerState.update { it.copy(remainingSeconds = it.selectedMinutes * 60, isRunning = false) }
        }
    }

    private fun unwrapFirestoreError(error: Throwable, fallback: String): String {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Firestore stream error", rootError)
        return rootError.localizedMessage ?: fallback
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    private companion object {
        const val TAG = "NamaaVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
