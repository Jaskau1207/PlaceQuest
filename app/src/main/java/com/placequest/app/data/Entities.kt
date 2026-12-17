package com.placequest.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

class Converters {
    @TypeConverter fun fromList(v: List<String>): String = v.joinToString(SEP)
    @TypeConverter fun toList(s: String): List<String> = if (s.isEmpty()) emptyList() else s.split(SEP)

    private companion object { const val SEP = "\u001F" }
}

@Entity(tableName = "topics")
data class TopicEntity(
    @PrimaryKey val id: String,
    val subject: String,
    val title: String,
    val emoji: String,
    val intro: String,
    val keyPoints: List<String>,
    val complexity: List<String>,   // "Name|O(...)"
    val code: String,
    val orderIndex: Int,
    val questionCount: Int
)

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey val id: String,
    val topicId: String,
    val text: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

@Entity(tableName = "progress")
data class ProgressEntity(
    @PrimaryKey val topicId: String,
    val introSeen: Boolean = false,
    val bestScore: Int = 0,
    val attempts: Int = 0,
    val perfectRuns: Int = 0,
    val totalCorrect: Int = 0,
    val totalAnswered: Int = 0,
    val completed: Boolean = false,
    val lastStudied: Long = 0
) {
    val accuracy: Int get() = if (totalAnswered == 0) 0 else totalCorrect * 100 / totalAnswered
}

@Entity(tableName = "question_stats")
data class QuestionStatEntity(
    @PrimaryKey val questionId: String,
    val correct: Int = 0,
    val wrong: Int = 0
)

@Entity(tableName = "user_stats")
data class UserEntity(
    @PrimaryKey val id: Int = 0,
    val xp: Int = 0,
    val lastDailyDay: Long = -1,
    val bestStreak: Int = 0,
    val dailyCount: Int = 0,
    val mockCount: Int = 0,
    val bestMock: Int = 0
)

@Entity(tableName = "study_days")
data class StudyDayEntity(@PrimaryKey val epochDay: Long)
