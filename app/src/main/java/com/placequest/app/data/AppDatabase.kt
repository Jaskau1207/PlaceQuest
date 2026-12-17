package com.placequest.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM topics ORDER BY orderIndex") fun topics(): Flow<List<TopicEntity>>
    @Query("SELECT * FROM topics") suspend fun allTopics(): List<TopicEntity>
    @Query("SELECT * FROM topics WHERE id = :id") suspend fun topic(id: String): TopicEntity?
    @Query("SELECT * FROM questions WHERE topicId = :id ORDER BY id") suspend fun questions(id: String): List<QuestionEntity>
    @Query("SELECT * FROM questions") suspend fun allQuestions(): List<QuestionEntity>

    @Query("SELECT * FROM progress") fun progress(): Flow<List<ProgressEntity>>
    @Query("SELECT * FROM progress WHERE topicId = :id") suspend fun progressFor(id: String): ProgressEntity?
    @Query("SELECT epochDay FROM study_days ORDER BY epochDay DESC") fun studyDays(): Flow<List<Long>>
    @Query("SELECT epochDay FROM study_days ORDER BY epochDay DESC") suspend fun studyDaysOnce(): List<Long>

    @Query("SELECT * FROM question_stats") suspend fun allStats(): List<QuestionStatEntity>
    @Query("SELECT * FROM question_stats WHERE questionId = :id") suspend fun stat(id: String): QuestionStatEntity?
    @Query("SELECT * FROM user_stats WHERE id = 0") fun user(): Flow<UserEntity?>
    @Query("SELECT * FROM user_stats WHERE id = 0") suspend fun userOnce(): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putTopics(t: List<TopicEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putQuestions(q: List<QuestionEntity>)
    @Upsert suspend fun upsertProgress(p: ProgressEntity)
    @Upsert suspend fun upsertStat(s: QuestionStatEntity)
    @Upsert suspend fun upsertUser(u: UserEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun addDay(d: StudyDayEntity)

    @Query("DELETE FROM progress") suspend fun clearProgress()
    @Query("DELETE FROM question_stats") suspend fun clearStats()
    @Query("DELETE FROM study_days") suspend fun clearDays()
    @Query("DELETE FROM user_stats") suspend fun clearUser()
}

@Database(
    entities = [
        TopicEntity::class, QuestionEntity::class, ProgressEntity::class,
        QuestionStatEntity::class, UserEntity::class, StudyDayEntity::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "placequest.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
