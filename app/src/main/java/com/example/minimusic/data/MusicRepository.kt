package com.example.minimusic.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.flow.map

data class Song(
    val mediaId: String, val uri: Uri, val title: String,
    val artist: String, val album: String, val durationMs: Long
) {
    fun toEntity() = SongEntity(mediaId, uri.toString(), title, artist, album, durationMs)
}
fun SongEntity.toSong() = Song(mediaId, Uri.parse(uri), title, artist, album, durationMs)

class MusicRepository(private val context: Context, private val dao: MusicDao) {
    val songs = dao.observeSongs().map { list -> list.map(SongEntity::toSong) }

    suspend fun scan(): Int {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val columns = arrayOf(
            MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION, MediaStore.Audio.Media.MIME_TYPE
        )
        val rows = mutableListOf<SongEntity>()
        context.contentResolver.query(
            collection, columns, "${MediaStore.Audio.Media.IS_MUSIC} != 0",
            null, "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        )?.use { c ->
            val id = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val title = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val album = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val duration = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val mime = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            while (c.moveToNext()) {
                if (c.getString(mime) !in SUPPORTED) continue
                val mediaId = c.getLong(id)
                rows += SongEntity(
                    mediaId.toString(), ContentUris.withAppendedId(collection, mediaId).toString(),
                    c.getString(title)?.takeIf(String::isNotBlank) ?: "未知歌曲",
                    c.getString(artist)?.takeIf(String::isNotBlank) ?: "未知艺术家",
                    c.getString(album).orEmpty(), c.getLong(duration)
                )
            }
        }
        dao.saveSongs(rows)
        return rows.size
    }
    companion object {
        private val SUPPORTED = setOf("audio/mpeg","audio/flac","audio/mp4","audio/x-m4a","audio/wav","audio/x-wav","audio/ogg","application/ogg")
    }
}
