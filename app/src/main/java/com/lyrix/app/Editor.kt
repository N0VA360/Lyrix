package com.lyrix.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

fun time(ms: Long) = "%02d:%02d.%02d".format(ms / 60000, ms / 1000 % 60, ms % 1000 / 10)

@Composable
fun Editor(vm: MainViewModel, id: Long, back: () -> Unit) {
    val context = LocalContext.current
    val player = remember { ExoPlayer.Builder(context).build() }
    val lines = remember { mutableStateListOf<Line>() }
    var project by remember { mutableStateOf<Project?>(null) }
    var position by remember { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onPlayerError(e: PlaybackException) {
                error = "No se puede reproducir: el archivo se movió o su formato no es compatible."
            }
        })
        onDispose { player.release() }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { player.pause() }
    LaunchedEffect(id) {
        val p = vm.dao.get(id) ?: return@LaunchedEffect
        lines.clear(); lines.addAll(vm.dao.lines(id))
        project = p
        player.setMediaItem(MediaItem.fromUri(p.audioUri))
        player.prepare()
    }
    LaunchedEffect(Unit) { while (true) { position = player.currentPosition; delay(50) } }

    val p = project ?: return
    fun save() { vm.save(id, lines.toList()) }
    val current = lines.indices.filter { i -> lines[i].startMs.let { it != null && it <= position } }
        .maxByOrNull { lines[it].startMs!! }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(back) { Text("Volver") }
        Text(p.title, style = MaterialTheme.typography.headlineSmall)
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        Slider(position.coerceIn(0, p.durationMs).toFloat(), { player.seekTo(it.toLong()); position = it.toLong() },
            valueRange = 0f..p.durationMs.coerceAtLeast(1).toFloat())
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button({
                if (playing) player.pause() else {
                    if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
                    player.play()
                }
            }) { Text(if (playing) "Pausar" else "Reproducir") }
            Text(time(position))
        }
        LazyColumn(Modifier.weight(1f)) {
            itemsIndexed(lines) { i, line ->
                Column {
                    OutlinedTextField(line.text, { lines[i] = line.copy(text = it); save() }, Modifier.fillMaxWidth(),
                        label = { Text((line.startMs?.let(::time) ?: "Sin marcar") + if (i == current) "  (sonando)" else "") })
                    Row {
                        TextButton({ lines[i] = line.copy(startMs = player.currentPosition); save() }) { Text("Marcar") }
                        TextButton({ player.seekTo(line.startMs ?: 0); player.play() }, enabled = line.startMs != null) { Text("Oír") }
                        TextButton({ lines.removeAt(i); save() }) { Text("Quitar") }
                    }
                }
            }
        }
        Button({ lines.add(Line(projectId = id, position = lines.size, text = "")); save() }) { Text("Agregar línea") }
    }
}
