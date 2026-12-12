package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface LutDao {
    @Query("SELECT * FROM luts ORDER BY isBuiltIn DESC, isFavorite DESC, createdAt DESC")
    fun observeAllLuts(): Flow<List<LutEntity>>

    @Query("SELECT * FROM lut_categories ORDER BY name ASC")
    fun observeCategories(): Flow<List<LutCategoryEntity>>

    @Query("SELECT COUNT(*) FROM luts")
    suspend fun countLuts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLut(lut: LutEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllLuts(luts: List<LutEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBuiltInsIfMissing(luts: List<LutEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: LutCategoryEntity)

    @Query("UPDATE luts SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE luts SET category = :category WHERE id = :id")
    suspend fun updateCategory(id: String, category: String)

    @Query("UPDATE luts SET name = :name, category = :category, description = :description WHERE id = :id AND isBuiltIn = 1")
    suspend fun updateBuiltInMeta(id: String, name: String, category: String, description: String)

    @Query("DELETE FROM luts WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomLut(id: String)

    @Query("DELETE FROM lut_categories WHERE name = :name")
    suspend fun deleteCategory(name: String)
}

@Database(
    entities = [LutEntity::class, LutCategoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LmcDatabase : RoomDatabase() {
    abstract fun lutDao(): LutDao

    companion object {
        @Volatile
        private var INSTANCE: LmcDatabase? = null

        fun getInstance(context: Context): LmcDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LmcDatabase::class.java,
                    "lmc8_camera_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
