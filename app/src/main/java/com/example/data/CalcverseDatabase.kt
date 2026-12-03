package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "calculation_records")
data class CalculationRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val toolId: String,
    val toolTitle: String,
    val expression: String,
    val finalAnswer: String,
    val formulaUsed: String,
    val inputValues: String,
    val units: String,
    val stepsSerialized: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isSavedToWorkspace: Boolean = false
)

@Entity(tableName = "custom_formulas")
data class CustomFormulaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val expression: String,
    val variablesCsv: String,
    val units: String,
    val description: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_tools")
data class FavoriteToolEntity(
    @PrimaryKey val toolId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Dao
interface CalculationRecordDao {
    @Query("SELECT * FROM calculation_records ORDER BY timestamp DESC LIMIT 100")
    fun getRecentHistory(): Flow<List<CalculationRecordEntity>>

    @Query("SELECT * FROM calculation_records WHERE isSavedToWorkspace = 1 ORDER BY timestamp DESC")
    fun getSavedResults(): Flow<List<CalculationRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: CalculationRecordEntity): Long

    @Query("UPDATE calculation_records SET isSavedToWorkspace = :saved WHERE id = :id")
    suspend fun updateSavedStatus(id: Long, saved: Boolean)

    @Query("DELETE FROM calculation_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM calculation_records WHERE isSavedToWorkspace = 0")
    suspend fun clearUnsavedHistory()
}

@Dao
interface CustomFormulaDao {
    @Query("SELECT * FROM custom_formulas ORDER BY createdAt DESC")
    fun getAllFormulas(): Flow<List<CustomFormulaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFormula(formula: CustomFormulaEntity): Long

    @Query("DELETE FROM custom_formulas WHERE id = :id")
    suspend fun deleteFormulaById(id: Long)
}

@Dao
interface FavoriteToolDao {
    @Query("SELECT * FROM favorite_tools ORDER BY addedAt ASC")
    fun getFavoriteTools(): Flow<List<FavoriteToolEntity>>

    @Query("SELECT COUNT(*) FROM favorite_tools")
    suspend fun countFavorites(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteToolEntity)

    @Query("DELETE FROM favorite_tools WHERE toolId = :toolId")
    suspend fun removeFavorite(toolId: String)

    @Query("DELETE FROM favorite_tools")
    suspend fun clearAllFavorites()
}

@Database(
    entities = [
        CalculationRecordEntity::class,
        CustomFormulaEntity::class,
        FavoriteToolEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CalcverseDatabase : RoomDatabase() {
    abstract fun calculationRecordDao(): CalculationRecordDao
    abstract fun customFormulaDao(): CustomFormulaDao
    abstract fun favoriteToolDao(): FavoriteToolDao

    companion object {
        @Volatile
        private var INSTANCE: CalcverseDatabase? = null

        fun getInstance(context: Context): CalcverseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CalcverseDatabase::class.java,
                    "calcverse_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
