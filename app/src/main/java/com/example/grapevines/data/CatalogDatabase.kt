package com.example.grapevines.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "catalog_sections")
internal data class CatalogSection(
    @PrimaryKey val category: String,
    val pages: Int,
    val nextPage: Int?,
    val updatedAt: Long
)

@Entity(tableName = "catalog_wines", primaryKeys = ["category", "id"])
internal data class CachedWine(
    val category: String,
    val id: Int,
    val position: Int,
    val name: String,
    val winery: String,
    val region: String,
    val rating: String?,
    val reviews: String?,
    val imageUrl: String?
)

internal data class CatalogSnapshot(
    @Embedded val section: CatalogSection,
    @Relation(parentColumn = "category", entityColumn = "category") val wines: List<CachedWine>
)

@Dao
internal interface CatalogDao {
    @Transaction
    @Query("SELECT * FROM catalog_sections WHERE category = :category")
    fun observe(category: String): Flow<CatalogSnapshot?>

    @Query("SELECT * FROM catalog_sections WHERE category = :category")
    suspend fun section(category: String): CatalogSection?

    @Query("SELECT * FROM catalog_wines WHERE category = :category AND id = :id")
    suspend fun wine(category: String, id: Int): CachedWine?

    @Query("DELETE FROM catalog_wines WHERE category = :category")
    suspend fun clearSection(category: String)

    @Insert
    suspend fun insert(wines: List<CachedWine>)

    @Upsert
    suspend fun saveSection(section: CatalogSection)

    @Transaction
    suspend fun replace(section: CatalogSection, wines: List<CachedWine>) {
        clearSection(section.category)
        insert(wines)
        saveSection(section)
    }
}

@Database(entities = [CatalogSection::class, CachedWine::class], version = 1, exportSchema = false)
internal abstract class CatalogDatabase : RoomDatabase() {
    abstract fun catalog(): CatalogDao

    companion object {
        private var instance: CatalogDatabase? = null

        @Synchronized
        fun get(context: Context): CatalogDatabase =
            instance ?: Room.databaseBuilder(
                context.applicationContext, CatalogDatabase::class.java, "catalog.db"
            ).build().also { instance = it }
    }
}
