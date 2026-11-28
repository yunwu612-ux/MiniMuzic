package com.example.minimusic
import android.app.Application
import com.example.minimusic.data.MusicDatabase
class MiniMusicApp : Application() {
    val database by lazy { MusicDatabase.getInstance(this) }
}
