package com.example.minimusic.data

import android.content.Context
import androidx.room.*

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey val mediaId: String,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long
)
@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)
@Entity(tableName = "playlist_songs", primaryKeys = ["playlistId", "mediaId"], indices = [Index("mediaId")])
data class PlaylistSongEntity(val playlistId: Long, val mediaId: String, val position: Int)

@Dao
interface MusicDao {
    @Query("SELECT * FROM songs ORDER BY title COLLATE NOCASE")
    fun observeSongs(): kotlinx.coroutines.flow.Flow<List<SongEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSongs(rows: List<SongEntity>)
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): kotlinx.coroutines.flow.Flow<List<PlaylistEntity>>
    @Insert
    suspend fun createPlaylist(row: PlaylistEntity): Long
    @Query("UPDATE playlists SET name=:name WHERE id=:id")
    suspend fun renamePlaylist(id: Long, name: String)
    @Query("DELETE FROM playlists WHERE id=:id")
    suspend fun deletePlaylist(id: Long)
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addSong(row: PlaylistSongEntity)
    @Query("DELETE FROM playlist_songs WHERE playlistId=:playlistId AND mediaId=:mediaId")
    suspend fun removeSong(playlistId: Long, mediaId: String)
    @Query("SELECT songs.* FROM songs INNER JOIN playlist_songs ON songs.mediaId=playlist_songs.mediaId WHERE playlist_songs.playlistId=:playlistId ORDER BY playlist_songs.position")
    fun observePlaylistSongs(playlistId: Long): kotlinx.coroutines.flow.Flow<List<SongEntity>>
}
@Database(entities=[SongEntity::class, PlaylistEntity::class, PlaylistSongEntity::class], version=1, exportSchema=false)
abstract class MusicDatabase : RoomDatabase() {
    abstract fun dao(): MusicDao
    companion object {
        @Volatile private var instance: MusicDatabase? = null
        fun getInstance(context: Context): MusicDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, MusicDatabase::class.java, "minimusic.db").build().also { instance = it }
        }
    }
}
