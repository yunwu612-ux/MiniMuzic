package com.example.minimusic.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.minimusic.MiniMusicApp
import com.example.minimusic.data.*
import com.example.minimusic.media.MusicPlaybackService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class PlaybackState(
    val song: Song? = null, val playing: Boolean = false, val position: Long = 0,
    val duration: Long = 0, val repeat: Int = Player.REPEAT_MODE_OFF, val shuffle: Boolean = false
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = (app as MiniMusicApp).database.dao()
    private val repository = MusicRepository(app, dao)
    val songs = repository.songs
    val playlists = dao.observePlaylists()
    private val _playback = MutableStateFlow(PlaybackState())
    val playback = _playback.asStateFlow()
    private val _message = MutableStateFlow("等待音乐权限")
    val message = _message.asStateFlow()
    private val playbackPrefs = app.getSharedPreferences("playback_state", Context.MODE_PRIVATE)
    private var restored = false
    private var controller: MediaController? = null
    private var future: com.google.common.util.concurrent.ListenableFuture<MediaController>? = null

    init {
        val token = SessionToken(app, ComponentName(app, MusicPlaybackService::class.java))
        val f = MediaController.Builder(app, token).buildAsync()
        future = f
        f.addListener({
            runCatching { controller = f.get() }
            refresh()
        }, app.mainExecutor)
        viewModelScope.launch { while (true) { refresh(); delay(500) } }
    }
    fun scan() = viewModelScope.launch {
        runCatching { repository.scan() }
            .onSuccess { _message.value = "扫描完成：$it 首歌曲"; restoreLastPlayback() }
            .onFailure { _message.value = "扫描失败：${it.localizedMessage ?: "未知错误"}" }
    }
    fun play(song: Song, queue: List<Song>) {
        val p = controller ?: return
        val items = queue.map { s ->
            MediaItem.Builder().setMediaId(s.mediaId).setUri(s.uri)
                .setMediaMetadata(MediaMetadata.Builder().setTitle(s.title).setArtist(s.artist).setAlbumTitle(s.album).build())
                .build()
        }
        p.setMediaItems(items, queue.indexOfFirst { it.mediaId == song.mediaId }.coerceAtLeast(0), 0L)
        p.prepare()
        p.play()
        refresh()
    }
    fun toggle() { controller?.let { if (it.isPlaying) it.pause() else it.play() }; refresh() }
    fun next() { controller?.seekToNextMediaItem(); refresh() }
    fun previous() { controller?.let { if (it.currentPosition > 3000) it.seekTo(0) else it.seekToPreviousMediaItem() }; refresh() }
    fun seek(ms: Long) { controller?.seekTo(ms); refresh() }
    fun repeat() { controller?.let { it.repeatMode = when(it.repeatMode) { Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL; Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE; else -> Player.REPEAT_MODE_OFF } }; refresh() }
    fun shuffle() { controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }; refresh() }

    fun createPlaylist(name: String) = viewModelScope.launch {
        val clean = name.trim()
        if (clean.isNotEmpty()) dao.createPlaylist(PlaylistEntity(name=clean))
    }
    fun renamePlaylist(row: PlaylistEntity, name: String) = viewModelScope.launch {
        if (name.trim().isNotEmpty()) dao.renamePlaylist(row.id, name.trim())
    }
    fun deletePlaylist(row: PlaylistEntity) = viewModelScope.launch { dao.deletePlaylist(row.id) }
    fun addSong(row: PlaylistEntity, song: Song) = viewModelScope.launch {
        dao.addSong(PlaylistSongEntity(row.id, song.mediaId, 0))
    }

    private fun refresh() {
        val p = controller ?: return
        val item = p.currentMediaItem
        val uri = item?.localConfiguration?.uri
        val song = if (item != null && uri != null) Song(
            item.mediaId, uri, item.mediaMetadata.title?.toString() ?: "未知歌曲",
            item.mediaMetadata.artist?.toString() ?: "未知艺术家",
            item.mediaMetadata.albumTitle?.toString().orEmpty(), p.duration.coerceAtLeast(0)
        ) else null
        val position = p.currentPosition.coerceAtLeast(0)
        _playback.value = PlaybackState(song, p.isPlaying, position,
            p.duration.takeIf { it > 0 } ?: 0, p.repeatMode, p.shuffleModeEnabled)
        if (song != null) {
            playbackPrefs.edit()
                .putString("mediaId", song.mediaId)
                .putString("uri", song.uri.toString())
                .putString("title", song.title)
                .putString("artist", song.artist)
                .putString("album", song.album)
                .putLong("position", position)
                .apply()
        }
    }
    private fun restoreLastPlayback() {
        if (restored) return
        val savedId = playbackPrefs.getString("mediaId", null) ?: return
        viewModelScope.launch {
            val savedSong = songs.firstOrNull()?.firstOrNull { it.mediaId == savedId } ?: return@launch
            val p = controller ?: return@launch
            val item = MediaItem.Builder().setMediaId(savedSong.mediaId).setUri(savedSong.uri)
                .setMediaMetadata(MediaMetadata.Builder().setTitle(savedSong.title).setArtist(savedSong.artist).setAlbumTitle(savedSong.album).build())
                .build()
            p.setMediaItem(item)
            p.prepare()
            p.seekTo(playbackPrefs.getLong("position", 0L).coerceAtLeast(0L))
            p.pause()
            restored = true
            refresh()
        }
    }

    override fun onCleared() {
        future?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onCleared()
    }
}
