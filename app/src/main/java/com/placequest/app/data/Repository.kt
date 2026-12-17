package com.placequest.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.time.LocalDate
import kotlin.random.Random

enum class Status(val label: String) {
    NOT_STARTED("Not started"), IN_PROGRESS("In progress"), COMPLETED("Completed")
}

data class TopicItem(val topic: TopicEntity, val progress: ProgressEntity?) {
    val status: Status
        get() = when {
            progress?.completed == true -> Status.COMPLETED
            (progress?.attempts ?: 0) > 0 || progress?.introSeen == true -> Status.IN_PROGRESS
            else -> Status.NOT_STARTED
        }
}

const val PASS_PERCENT = 70
const val DAILY_ID = "daily"
const val MOCK_ID = "mock"

class Repository(private val dao: AppDao, private val context: Context) {
    val topics: Flow<List<TopicEntity>> = dao.topics()
    val progress: Flow<List<ProgressEntity>> = dao.progress()
    val studyDays: Flow<List<Long>> = dao.studyDays()
    val user: Flow<UserEntity> = dao.user().map { it ?: UserEntity() }

    suspend fun topic(id: String) = dao.topic(id)
    suspend fun questions(id: String) = dao.questions(id)
    suspend fun topicTitles(): Map<String, String> = dao.allTopics().associate { it.id to it.title }
    suspend fun topicSubjects(): Map<String, String> = dao.allTopics().associate { it.id to it.subject }

    /** Reads assets/topics.json and upserts it. Progress is never touched, so content can be edited freely. */
    suspend fun seed() = withContext(Dispatchers.IO) {
        val json = context.assets.open("topics.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(json)
        val topics = mutableListOf<TopicEntity>()
        val questions = mutableListOf<QuestionEntity>()
        for (i in 0 until arr.length()) {
            val t = arr.getJSONObject(i)
            val id = t.getString("id")
            val qs = t.getJSONArray("questions")
            topics += TopicEntity(
                id = id, subject = t.optString("subject", "DSA"), title = t.getString("title"), emoji = t.getString("emoji"),
                intro = t.getString("intro"),
                keyPoints = t.getJSONArray("keyPoints").toStrings(),
                complexity = t.getJSONArray("complexity").toStrings(),
                code = t.getString("code"), orderIndex = i, questionCount = qs.length()
            )
            for (j in 0 until qs.length()) {
                val q = qs.getJSONObject(j)
                questions += QuestionEntity(
                    id = "${id}_$j", topicId = id, text = q.getString("q"),
                    options = q.getJSONArray("o").toStrings(),
                    correctIndex = q.getInt("a"), explanation = q.getString("e")
                )
            }
        }
        dao.putTopics(topics)
        dao.putQuestions(questions)
    }

    suspend fun markIntroSeen(id: String) {
        val p = dao.progressFor(id) ?: ProgressEntity(id)
        if (!p.introSeen) dao.upsertProgress(p.copy(introSeen = true))
    }

    /** Picks questions you get wrong most often first, topped up with random unseen ones. */
    suspend fun dailyQuestions(n: Int = 5): List<QuestionEntity> {
        val stats = dao.allStats().associateBy { it.questionId }
        return dao.allQuestions()
            .map { q ->
                val s = stats[q.id]
                q to ((s?.wrong ?: 0) * 3.0 - (s?.correct ?: 0) + Random.nextDouble() * 2.5)
            }
            .sortedByDescending { it.second }
            .take(n).map { it.first }
    }

    /** Returns the XP earned. */
    suspend fun recordAttempt(topicId: String, correct: Int, total: Int, answers: List<Pair<String, Boolean>>): Int {
        if (total == 0) return 0
        val p = dao.progressFor(topicId) ?: ProgressEntity(topicId)
        val percent = correct * 100 / total
        val firstCompletion = percent >= PASS_PERCENT && !p.completed
        dao.upsertProgress(
            p.copy(
                introSeen = true,
                bestScore = maxOf(p.bestScore, percent),
                attempts = p.attempts + 1,
                perfectRuns = p.perfectRuns + if (correct == total) 1 else 0,
                totalCorrect = p.totalCorrect + correct,
                totalAnswered = p.totalAnswered + total,
                completed = p.completed || percent >= PASS_PERCENT,
                lastStudied = System.currentTimeMillis()
            )
        )
        saveAnswers(answers)
        touchDay()
        val xp = correct * 10 + (if (correct == total) 20 else 0) + (if (firstCompletion) 50 else 0)
        updateUser { it.copy(xp = it.xp + xp) }
        return xp
    }

    /** Full XP the first time each day, small practice XP for replays. */
    suspend fun recordDaily(correct: Int, total: Int, answers: List<Pair<String, Boolean>>): Int {
        if (total == 0) return 0
        saveAnswers(answers)
        touchDay()
        val today = LocalDate.now().toEpochDay()
        val first = (dao.userOnce() ?: UserEntity()).lastDailyDay != today
        val xp = if (first) correct * 15 + 25 + (if (correct == total) 25 else 0) else correct * 5
        updateUser {
            it.copy(
                xp = it.xp + xp,
                lastDailyDay = today,
                dailyCount = it.dailyCount + if (first) 1 else 0
            )
        }
        return xp
    }

    /** 15 questions: three from each subject, shuffled together. */
    suspend fun mockQuestions(perSubject: Int = 3): List<QuestionEntity> {
        val subjectOf = topicSubjects()
        return dao.allQuestions()
            .groupBy { subjectOf[it.topicId] ?: "DSA" }
            .values.flatMap { it.shuffled().take(perSubject) }
            .shuffled()
    }

    suspend fun recordMock(correct: Int, total: Int, answers: List<Pair<String, Boolean>>): Int {
        if (total == 0) return 0
        saveAnswers(answers)
        touchDay()
        val xp = correct * 12 + 30
        val percent = correct * 100 / total
        updateUser { it.copy(xp = it.xp + xp, mockCount = it.mockCount + 1, bestMock = maxOf(it.bestMock, percent)) }
        return xp
    }

    suspend fun resetAll() {
        dao.clearProgress(); dao.clearStats(); dao.clearDays(); dao.clearUser()
    }

    private suspend fun saveAnswers(answers: List<Pair<String, Boolean>>) {
        for ((id, ok) in answers) {
            val s = dao.stat(id) ?: QuestionStatEntity(id)
            dao.upsertStat(if (ok) s.copy(correct = s.correct + 1) else s.copy(wrong = s.wrong + 1))
        }
    }

    private suspend fun touchDay() {
        dao.addDay(StudyDayEntity(LocalDate.now().toEpochDay()))
        val streak = computeStreak(dao.studyDaysOnce())
        updateUser { if (streak > it.bestStreak) it.copy(bestStreak = streak) else it }
    }

    private suspend fun updateUser(f: (UserEntity) -> UserEntity) =
        dao.upsertUser(f(dao.userOnce() ?: UserEntity()))
}

/** [days] must be sorted newest first. A streak survives until the end of the day after your last study day. */
fun computeStreak(days: List<Long>): Int {
    if (days.isEmpty()) return 0
    val today = LocalDate.now().toEpochDay()
    var expected = when (days.first()) {
        today -> today
        today - 1 -> today - 1
        else -> return 0
    }
    var streak = 0
    for (d in days) {
        if (d == expected) { streak++; expected-- } else if (d < expected) break
    }
    return streak
}

private fun JSONArray.toStrings(): List<String> = List(length()) { getString(it) }
