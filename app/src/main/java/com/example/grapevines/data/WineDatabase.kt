package com.example.grapevines.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

// A catalog refresh can evict a bookmarked page. Keep the last known online card.
internal data class WineSnapshot(
    val name: String, val winery: String, val country: String?, val year: String?,
    val image: String?, val rating: String?, val reviews: String?
)

@Entity(tableName = "wine_opinions")
internal data class WineOpinion(
    @PrimaryKey val wineKey: String,
    @ColumnInfo(name = "liked") val favorite: Boolean = false,
    val score: Int? = null,
    @Embedded val snapshot: WineSnapshot? = null
) {
    init { require(score == null || score in 1..5) }
}

@Dao
internal interface WineOpinionDao {
    @Query("SELECT * FROM wine_opinions ORDER BY rowid DESC")
    fun observeAll(): Flow<List<WineOpinion>>

    @Query("SELECT * FROM wine_opinions WHERE wineKey = :key")
    suspend fun get(key: String): WineOpinion?

    @Upsert
    suspend fun save(opinion: WineOpinion)

    @Query("DELETE FROM wine_opinions WHERE wineKey = :key")
    suspend fun clear(key: String)

    @Transaction
    suspend fun toggleFavorite(key: String, snapshot: WineSnapshot?) {
        val old = get(key) ?: WineOpinion(key)
        if (old.favorite && old.score == null) clear(key)
        else save(old.copy(favorite = !old.favorite, snapshot = snapshot ?: old.snapshot))
    }

    @Transaction
    suspend fun rate(key: String, score: Int?) {
        val old = get(key) ?: WineOpinion(key)
        if (!old.favorite && score == null) clear(key)
        else save(old.copy(score = score))
    }

    @Transaction
    suspend fun attachSnapshot(key: String, snapshot: WineSnapshot) {
        val old = get(key) ?: return
        if (old.favorite && old.snapshot == null) save(old.copy(snapshot = snapshot))
    }
}

@Database(entities = [WineOpinion::class], version = 2, exportSchema = false)
internal abstract class WineDatabase : RoomDatabase() {
    abstract fun opinions(): WineOpinionDao

    companion object {
        private var instance: WineDatabase? = null
        val migration1To2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DELETE FROM wine_opinions WHERE liked = 0")
                db.execSQL("ALTER TABLE wine_opinions ADD COLUMN score INTEGER")
                for (column in listOf("name", "winery", "country", "year", "image", "rating", "reviews")) {
                    db.execSQL("ALTER TABLE wine_opinions ADD COLUMN `$column` TEXT")
                }
            }
        }

        @Synchronized
        fun get(context: Context): WineDatabase =
            instance ?: Room.databaseBuilder(
                context.applicationContext, WineDatabase::class.java, "grapevines.db"
            ).addMigrations(migration1To2).build().also { instance = it }
    }
}
