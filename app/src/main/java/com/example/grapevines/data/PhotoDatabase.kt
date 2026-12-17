package com.example.grapevines.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Delete
import androidx.room.Insert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "wine_photos")
internal data class WinePhotoRecord(
    val wineKey: String,
    val relativePath: String,
    @PrimaryKey(autoGenerate = true) val id: Long = 0
)

@Dao
internal interface PhotoDao {
    @Query("SELECT * FROM wine_photos WHERE wineKey = :key ORDER BY id")
    fun observe(key: String): Flow<List<WinePhotoRecord>>

    @Insert
    suspend fun add(photo: WinePhotoRecord): Long

    @Delete
    suspend fun remove(photo: WinePhotoRecord)
}

@Database(entities = [WinePhotoRecord::class], version = 2, exportSchema = false)
internal abstract class PhotoDatabase : RoomDatabase() {
    abstract fun photos(): PhotoDao

    companion object {
        private var instance: PhotoDatabase? = null

        @Synchronized
        fun get(context: Context): PhotoDatabase =
            instance ?: Room.databaseBuilder(
                context.applicationContext, PhotoDatabase::class.java, "wine-photos.db"
            ).fallbackToDestructiveMigrationFrom(true, 1).build().also { instance = it }
    }
}
