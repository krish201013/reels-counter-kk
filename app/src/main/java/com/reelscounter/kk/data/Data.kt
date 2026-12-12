package com.reelscounter.kk.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity
data class ReelEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ts: Long,
    val day: Long,   // epoch day
    val app: String,
    val ms: Long     // time spent since previous counted reel (0 if unknown)
)

@Dao
interface ReelDao {
    @Insert suspend fun insert(e: ReelEvent)
    @Query("SELECT * FROM ReelEvent WHERE day >= :from ORDER BY ts DESC") fun since(from: Long): Flow<List<ReelEvent>>
    @Query("SELECT COUNT(*) FROM ReelEvent WHERE day = :day") suspend fun countDay(day: Long): Int
    @Query("SELECT COUNT(*) FROM ReelEvent") fun total(): Flow<Int>
    @Query("DELETE FROM ReelEvent WHERE day = :day") suspend fun clearDay(day: Long)
    @Query("DELETE FROM ReelEvent") suspend fun clearAll()
    @Query("DELETE FROM ReelEvent WHERE id = (SELECT id FROM ReelEvent WHERE day = :day ORDER BY ts DESC LIMIT 1)")
    suspend fun undoOne(day: Long)
}

@Database(entities = [ReelEvent::class], version = 1, exportSchema = false)
abstract class Db : RoomDatabase() { abstract fun dao(): ReelDao }

object DbProvider {
    @Volatile private var inst: Db? = null
    fun get(c: Context): Db = inst ?: synchronized(this) {
        inst ?: Room.databaseBuilder(c.applicationContext, Db::class.java, "reels.db").build().also { inst = it }
    }
}

data class ReelApp(val pkg: String, val name: String, val keys: List<String>, val color: Long)

object Apps {
    val all = listOf(
        ReelApp("com.instagram.android", "Instagram Reels", listOf("clips", "reel"), 0xFFFF4F9AL),
        ReelApp("com.google.android.youtube", "YouTube Shorts", listOf("reel", "shorts"), 0xFFFF5252L),
        ReelApp("com.zhiliaoapp.musically", "TikTok", emptyList(), 0xFF3DDCFFL),
        ReelApp("com.ss.android.ugc.trill", "TikTok", emptyList(), 0xFF3DDCFFL),
        ReelApp("com.facebook.katana", "Facebook Reels", listOf("reel"), 0xFF6C7BFFL)
    )
    val byPkg: Map<String, ReelApp> = all.associateBy { it.pkg }
    fun colorOf(name: String): Long = all.firstOrNull { it.name == name }?.color ?: 0xFFA06BFFL
}
