package com.placequest.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.placequest.app.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

const val QUESTION_SECONDS = 20
const val MOCK_SECONDS = 45

class MainViewModel(private val repo: Repository) : ViewModel() {
    private val eager = SharingStarted.WhileSubscribed(5000)

    val topics: StateFlow<List<TopicItem>> = combine(repo.topics, repo.progress) { t, p ->
        val byId = p.associateBy { it.topicId }
        t.map { TopicItem(it, byId[it.id]) }
    }.stateIn(viewModelScope, eager, emptyList())

    val streak: StateFlow<Int> = repo.studyDays.map { computeStreak(it) }.stateIn(viewModelScope, eager, 0)
    val user: StateFlow<UserEntity> = repo.user.stateIn(viewModelScope, eager, UserEntity())
    val dailyDone: StateFlow<Boolean> = repo.user.map { it.lastDailyDay == LocalDate.now().toEpochDay() }
        .stateIn(viewModelScope, eager, false)
    val badges: StateFlow<List<Badge>> = combine(topics, user, streak) { t, u, s -> computeBadges(t, u, s) }
        .stateIn(viewModelScope, eager, emptyList())

    fun resetAll() { viewModelScope.launch { repo.resetAll() } }
}

class TopicViewModel(private val repo: Repository, private val id: String) : ViewModel() {
    var topic by mutableStateOf<TopicEntity?>(null); private set
    var cards by mutableStateOf<List<QuestionEntity>>(emptyList()); private set
    val progress: StateFlow<ProgressEntity?> = repo.progress
        .map { list -> list.firstOrNull { it.topicId == id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch {
            topic = repo.topic(id)
            cards = repo.questions(id)
            repo.markIntroSeen(id)
        }
    }
}

data class QuizQ(
    val id: String,
    val topicTitle: String,
    val subject: String,
    val text: String,
    val options: List<String>,
    val correct: Int,
    val explanation: String
)

data class QuizUi(
    val title: String = "",
    val daily: Boolean = false,
    val mock: Boolean = false,
    val questions: List<QuizQ> = emptyList(),
    val index: Int = 0,
    val selected: Int? = null,          // -1 means the timer ran out
    val hidden: Set<Int> = emptySet(),  // options removed by 50/50
    val lifelineUsed: Boolean = false,
    val score: Int = 0,
    val wrong: List<QuizQ> = emptyList(),
    val tally: List<Pair<String, Boolean>> = emptyList(),   // (subject, correct) per answered question
    val finished: Boolean = false,
    val xpEarned: Int? = null,
    val loading: Boolean = true
) {
    val current: QuizQ? get() = questions.getOrNull(index)
    val percent: Int get() = if (questions.isEmpty()) 0 else score * 100 / questions.size
    val timed: Boolean get() = daily || mock
    val seconds: Int get() = if (mock) MOCK_SECONDS else QUESTION_SECONDS
}

class QuizViewModel(private val repo: Repository, private val id: String) : ViewModel() {
    private val daily = id == DAILY_ID
    private val mock = id == MOCK_ID
    private val answers = mutableListOf<Pair<String, Boolean>>()
    private val _ui = MutableStateFlow(QuizUi(daily = daily, mock = mock))
    val ui: StateFlow<QuizUi> = _ui.asStateFlow()

    init { load() }

    private fun load() {
        viewModelScope.launch {
            val titles = repo.topicTitles()
            val subjects = repo.topicSubjects()
            val source = when {
                daily -> repo.dailyQuestions()
                mock -> repo.mockQuestions()
                else -> repo.questions(id).shuffled()
            }
            val qs = source.map { q ->
                val order = q.options.indices.shuffled()
                QuizQ(
                    q.id, titles[q.topicId].orEmpty(), subjects[q.topicId].orEmpty(), q.text,
                    order.map { q.options[it] }, order.indexOf(q.correctIndex), q.explanation
                )
            }
            _ui.value = QuizUi(
                title = when {
                    daily -> "Daily challenge"
                    mock -> "Mock interview"
                    else -> titles[id].orEmpty()
                },
                daily = daily, mock = mock, questions = qs, loading = false
            )
        }
    }

    fun select(option: Int) {
        val s = _ui.value
        val q = s.current ?: return
        if (s.selected != null) return
        val ok = option == q.correct
        answers += q.id to ok
        _ui.value = s.copy(
            selected = option,
            score = s.score + if (ok) 1 else 0,
            wrong = if (ok) s.wrong else s.wrong + q,
            tally = s.tally + (q.subject to ok)
        )
    }

    /** Removes two wrong options. Once per quiz, not available in the mock interview. */
    fun fifty() {
        val s = _ui.value
        val q = s.current ?: return
        if (mock || s.lifelineUsed || s.selected != null) return
        val remove = q.options.indices.filter { it != q.correct }.shuffled().take(2)
        _ui.value = s.copy(hidden = remove.toSet(), lifelineUsed = true)
    }

    fun next() {
        val s = _ui.value
        if (s.selected == null) return
        if (s.index + 1 < s.questions.size) {
            _ui.value = s.copy(index = s.index + 1, selected = null, hidden = emptySet())
        } else {
            _ui.value = s.copy(finished = true)
            viewModelScope.launch {
                val xp = when {
                    daily -> repo.recordDaily(s.score, s.questions.size, answers)
                    mock -> repo.recordMock(s.score, s.questions.size, answers)
                    else -> repo.recordAttempt(id, s.score, s.questions.size, answers)
                }
                _ui.value = _ui.value.copy(xpEarned = xp)
            }
        }
    }

    fun retry() {
        answers.clear()
        _ui.value = QuizUi(daily = daily, mock = mock)
        load()
    }
}
