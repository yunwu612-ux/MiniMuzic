package com.example.minimusic

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.minimusic.data.Song
import com.example.minimusic.data.PlaylistEntity
import com.example.minimusic.ui.MainViewModel
import com.example.minimusic.ui.PlaybackState
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val scheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = scheme) { MusicApp() }
        }
    }
}

@Composable
private fun MusicApp(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val songs by vm.songs.collectAsState(initial = emptyList())
    val playlists by vm.playlists.collectAsState(initial = emptyList())
    val playback by vm.playback.collectAsState()
    val message by vm.message.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var createDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<PlaylistEntity?>(null) }
    var addTarget by remember { mutableStateOf<Song?>(null) }
    var playerOpen by remember { mutableStateOf(false) }

    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.scan()
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) vm.scan()
        else permissionLauncher.launch(permission)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(bottomBar = {
        Column {
            if (playback.song != null) {
                Row(
                    Modifier.fillMaxWidth().clickable { playerOpen = true }.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("♫", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(playback.song.title, maxLines = 1, fontWeight = FontWeight.SemiBold)
                        Text(playback.song.artist, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = vm::toggle) { Text(if (playback.playing) "Ⅱ" else "▶") }
                    IconButton(onClick = vm::next) { Text("≫") }
                }
                if (playback.duration > 0) LinearProgressIndicator(
                    progress = { (playback.position.toFloat()/playback.duration).coerceIn(0f,1f) },
                    modifier = Modifier.fillMaxWidth().height(2.dp)
                )
            }
            NavigationBar {
                NavigationBarItem(tab == 0, { tab = 0 }, icon = { Text("♫") }, label = { Text("音乐") })
                NavigationBarItem(tab == 1, { tab = 1 }, icon = { Text("▤") }, label = { Text("歌单") })
            }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(18.dp))
            Text("MiniMusic", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(if (tab == 0) "你的本地音乐" else "管理你的歌单", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            if (tab == 0) {
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text("搜索歌曲或歌手") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${songs.size} 首歌曲 · $message", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = {
                        if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) vm.scan()
                        else permissionLauncher.launch(permission)
                    }) { Text("扫描") }
                }
                val filtered = songs.filter { it.title.contains(query, true) || it.artist.contains(query, true) || it.album.contains(query, true) }
                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(if (songs.isEmpty()) "没有找到本地音乐\n请授予音乐权限并重新扫描" else "没有匹配的歌曲")
                    }
                } else LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                    items(filtered, key = { it.mediaId }) { song ->
                        Card(Modifier.fillMaxWidth().clickable { vm.play(song, filtered) }) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(Modifier.size(46.dp), color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.medium) {
                                    Box(contentAlignment = Alignment.Center) { Text("♫", style = MaterialTheme.typography.headlineSmall) }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(song.title, maxLines = 1, fontWeight = FontWeight.SemiBold)
                                    Text(song.artist, maxLines = 1, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(time(song.durationMs), style = MaterialTheme.typography.labelSmall)
                                TextButton(onClick = { addTarget = song }) { Text("+") }
                            }
                        }
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${playlists.size} 个歌单", Modifier.weight(1f))
                    Button(onClick = { createDialog = true }) { Text("新建歌单") }
                }
                if (playlists.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("还没有歌单，创建一个开始整理音乐") }
                else LazyColumn {
                    items(playlists, key = { it.id }) { row ->
                        var menu by remember { mutableStateOf(false) }
                        ListItem(
                            headlineContent = { Text(row.name) },
                            supportingContent = { Text("本地歌单") },
                            trailingContent = {
                                Box {
                                    TextButton(onClick = { menu = true }) { Text("管理") }
                                    DropdownMenu(menu, { menu = false }) {
                                        DropdownMenuItem(text = { Text("重命名") }, onClick = { menu = false; renameTarget = row })
                                        DropdownMenuItem(text = { Text("删除") }, onClick = { menu = false; vm.deletePlaylist(row) })
                                    }
                                }
                            }
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    if (createDialog) TextEntryDialog("新建歌单", "", { createDialog = false }) { vm.createPlaylist(it); createDialog = false }
    renameTarget?.let { row -> TextEntryDialog("重命名歌单", row.name, { renameTarget = null }) { vm.renamePlaylist(row, it); renameTarget = null } }
    addTarget?.let { song ->
        AlertDialog(
            onDismissRequest = { addTarget = null }, title = { Text("添加到歌单") },
            text = {
                if (playlists.isEmpty()) Text("请先创建歌单")
                else Column { playlists.forEach { row -> TextButton(onClick = { vm.addSong(row, song); addTarget = null }) { Text(row.name) } } }
            },
            confirmButton = { TextButton(onClick = { addTarget = null }) { Text("关闭") } }
        )
    }
    if (playerOpen) PlayerDialog(playback, vm) { playerOpen = false }
}

@Composable
private fun TextEntryDialog(title: String, initial: String, onCancel: () -> Unit, onSave: (String) -> Unit) {
    var value by remember(title, initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onCancel, title = { Text(title) },
        text = { OutlinedTextField(value, { value = it }, label = { Text("名称") }, singleLine = true) },
        confirmButton = { TextButton(onClick = { onSave(value) }) { Text("保存") } },
        dismissButton = { TextButton(onClick = onCancel) { Text("取消") } }
    )
}

@Composable
private fun PlayerDialog(state: PlaybackState, vm: MainViewModel, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("正在播放") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(Modifier.size(160.dp), color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.large) {
                    Box(contentAlignment = Alignment.Center) { Text("♫", style = MaterialTheme.typography.displayLarge) }
                }
                Spacer(Modifier.height(12.dp))
                Text(state.song?.title.orEmpty(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(state.song?.artist.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = if (state.duration > 0) state.position.toFloat().coerceIn(0f, state.duration.toFloat()) else 0f,
                    onValueChange = { vm.seek(it.toLong()) },
                    valueRange = 0f..state.duration.coerceAtLeast(1).toFloat()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(time(state.position)); Text(time(state.duration))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = vm::shuffle) { Text(if (state.shuffle) "随机开" else "随机关") }
                    IconButton(onClick = vm::previous) { Text("|◀") }
                    FilledIconButton(onClick = vm::toggle) { Text(if (state.playing) "Ⅱ" else "▶") }
                    IconButton(onClick = vm::next) { Text("▶|") }
                    TextButton(onClick = vm::repeat) { Text(when(state.repeat) { 1 -> "单曲"; 2 -> "列表"; else -> "循环" }) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("完成") } }
    )
}
private fun time(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return String.format(Locale.getDefault(), "%d:%02d", s / 60, s % 60)
}
