package com.tharindu.dlmanager.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

object DownloadType {
    const val HTTP = "HTTP"
    const val TORRENT = "TORRENT"
}

object Status {
    const val QUEUED = "QUEUED"
    const val ACTIVE = "ACTIVE"
    const val PAUSED = "PAUSED"
    const val DONE = "DONE"
    const val FAILED = "FAILED"
}

@Entity(tableName = "downloads")
data class Download(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val fileName: String,
    val threads: Int,
    val total: Long = -1,
    val downloaded: Long = 0,
    val status: String = Status.QUEUED,
    val resumable: Boolean = false,
    val etag: String? = null,
    val segments: String = "",
    val savedUri: String? = null,
    val error: String? = null,
    val headers: String = "",
    val scheduled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    /** Time spent downloading, in milliseconds. */
    val activeMs: Long = 0,
    /** Fastest one second sample, in bytes per second. */
    val peak: Long = 0,
    val finishedAt: Long = 0,
    /** [DownloadType.HTTP] for a normal link, [DownloadType.TORRENT] for a magnet or .torrent file. */
    val kind: String = DownloadType.HTTP,
    /** Torrent only: indices of the chosen files, like "0,2,5". */
    val files: String = "",
    /** Place in the queue the user dragged this download to; 0 means it was never moved. */
    val queueOrder: Int = 0
)

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY (queueOrder > 0), queueOrder, createdAt DESC")
    fun observe(): Flow<List<Download>>

    @Query("SELECT * FROM downloads WHERE id = :id")
    suspend fun get(id: Long): Download?

    @Query("SELECT * FROM downloads WHERE status = 'QUEUED' ORDER BY (queueOrder = 0), queueOrder, createdAt")
    suspend fun queued(): List<Download>

    @Insert
    suspend fun insert(download: Download): Long

    @Query("UPDATE downloads SET queueOrder = :order WHERE id = :id")
    suspend fun setOrder(id: Long, order: Int)

    @Query("SELECT COUNT(*) FROM downloads WHERE url = :url")
    suspend fun countUrl(url: String): Int

    @Query("DELETE FROM downloads WHERE status = 'DONE'")
    suspend fun deleteDone(): Int

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE downloads SET status = 'ACTIVE' WHERE id = :id AND status = 'QUEUED'")
    suspend fun activate(id: Long): Int

    @Query("UPDATE downloads SET status = 'QUEUED', error = NULL, scheduled = 0 WHERE id = :id AND status IN ('PAUSED','FAILED')")
    suspend fun queue(id: Long)

    @Query("UPDATE downloads SET status = 'QUEUED' WHERE id = :id AND status = 'PAUSED'")
    suspend fun startOne(id: Long)

    @Query("UPDATE downloads SET status = 'PAUSED' WHERE id = :id AND status IN ('QUEUED','ACTIVE')")
    suspend fun pause(id: Long)

    @Query("UPDATE downloads SET status = 'PAUSED' WHERE status IN ('QUEUED','ACTIVE')")
    suspend fun pauseAll()

    @Query("UPDATE downloads SET status = 'QUEUED' WHERE id = :id AND status = 'ACTIVE'")
    suspend fun requeue(id: Long)

    @Query("UPDATE downloads SET status = 'QUEUED', error = NULL WHERE scheduled = 1 AND status IN ('PAUSED','FAILED')")
    suspend fun startScheduled()

    @Query("UPDATE downloads SET status = 'PAUSED' WHERE scheduled = 1 AND status IN ('QUEUED','ACTIVE')")
    suspend fun stopScheduled()

    @Query("SELECT COUNT(*) FROM downloads WHERE scheduled = 1 AND status != 'DONE'")
    suspend fun scheduledCount(): Int

    @Query("UPDATE downloads SET status = 'QUEUED', error = NULL WHERE status = 'PAUSED' AND scheduled = 0")
    suspend fun resumeAll()

    @Query("UPDATE downloads SET activeMs = activeMs + :ms, peak = MAX(peak, :rate) WHERE id = :id")
    suspend fun addTime(id: Long, ms: Long, rate: Long)

    @Query("UPDATE downloads SET total = :total, resumable = :resumable, etag = :etag, segments = :segments WHERE id = :id")
    suspend fun setPlan(id: Long, total: Long, resumable: Boolean, etag: String?, segments: String)

    @Query("UPDATE downloads SET downloaded = :downloaded, segments = :segments WHERE id = :id")
    suspend fun progress(id: Long, downloaded: Long, segments: String)

    @Query("UPDATE downloads SET status = 'DONE', savedUri = :uri, total = :size, downloaded = :size, error = NULL, finishedAt = :at WHERE id = :id")
    suspend fun complete(id: Long, uri: String, size: Long, at: Long = System.currentTimeMillis())

    @Query("UPDATE downloads SET status = 'FAILED', error = :error WHERE id = :id AND status = 'ACTIVE'")
    suspend fun fail(id: Long, error: String)
}

@Database(entities = [Download::class], version = 6, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun downloads(): DownloadDao

    companion object {
        @Volatile private var instance: AppDatabase? = null
        private val ADD_HEADERS = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE downloads ADD COLUMN headers TEXT NOT NULL DEFAULT ''")
            }
        }

        private val ADD_SCHEDULED = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE downloads ADD COLUMN scheduled INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val ADD_STATS = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE downloads ADD COLUMN activeMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE downloads ADD COLUMN peak INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE downloads ADD COLUMN finishedAt INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val ADD_TORRENT = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE downloads ADD COLUMN kind TEXT NOT NULL DEFAULT 'HTTP'")
                db.execSQL("ALTER TABLE downloads ADD COLUMN files TEXT NOT NULL DEFAULT ''")
            }
        }

        private val ADD_ORDER = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE downloads ADD COLUMN queueOrder INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "downloads.db")
                .addMigrations(ADD_HEADERS, ADD_SCHEDULED, ADD_STATS, ADD_TORRENT, ADD_ORDER)
                .build().also { instance = it }
        }
    }
}
