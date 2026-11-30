package au.edu.jcu.weatherfolio.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "preferences")
data class PreferenceRow(@PrimaryKey val id: Int = 1, val city: String = "SINGAPORE", val hints: Boolean = true)

@Entity(tableName = "forecasts")
data class ForecastRow(
    @PrimaryKey val city: String, val date: String,
    val midnight: Int, val morning: Int, val noon: Int, val evening: Int
)

@Entity(tableName = "study_sessions", indices = [Index("endedAt")])
data class SessionRow(@PrimaryKey val id: String, val endedAt: Long, val city: String, val source: String)

@Entity(
    tableName = "answers",
    primaryKeys = ["sessionId", "skill"],
    foreignKeys = [ForeignKey(
        entity = SessionRow::class, parentColumns = ["id"], childColumns = ["sessionId"],
        onDelete = ForeignKey.CASCADE
    )]
)
data class AnswerRow(val sessionId: String, val skill: String, val correct: Boolean)

data class SessionWithAnswers(
    @Embedded val session: SessionRow,
    @Relation(parentColumn = "id", entityColumn = "sessionId") val answers: List<AnswerRow>
)

data class SkillTotals(val skill: String, val correct: Int, val total: Int)

@Dao
interface FolioDao {
    @Query("SELECT * FROM preferences WHERE id = 1")
    fun observePreferences(): Flow<PreferenceRow?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPreferences(row: PreferenceRow): Long

    @Query("UPDATE preferences SET city = :city WHERE id = 1")
    suspend fun updateCity(city: String)

    @Query("UPDATE preferences SET hints = :enabled WHERE id = 1")
    suspend fun updateHints(enabled: Boolean)

    @Query("SELECT * FROM forecasts WHERE city = :city")
    fun observeForecast(city: String): Flow<ForecastRow?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putForecast(row: ForecastRow)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSession(row: SessionRow): Long

    @Insert
    suspend fun insertAnswers(rows: List<AnswerRow>)

    @Query("SELECT COUNT(*) FROM study_sessions")
    fun observeSessionCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM study_sessions")
    suspend fun sessionCount(): Int

    @Query("SELECT skill, SUM(correct) AS correct, COUNT(*) AS total FROM answers GROUP BY skill")
    suspend fun skillTotals(): List<SkillTotals>

    @Transaction
    @Query("SELECT * FROM study_sessions ORDER BY endedAt DESC, id ASC LIMIT 5")
    suspend fun recentSessions(): List<SessionWithAnswers>

    @Query("DELETE FROM study_sessions")
    suspend fun clearSessions()
}

@Database(
    entities = [PreferenceRow::class, ForecastRow::class, SessionRow::class, AnswerRow::class],
    version = 1, exportSchema = true
)
abstract class FolioDatabase : RoomDatabase() {
    abstract fun folioDao(): FolioDao

    companion object {
        fun create(context: Context): FolioDatabase =
            Room.databaseBuilder(context.applicationContext, FolioDatabase::class.java, "weather-folio.db").build()
    }
}
