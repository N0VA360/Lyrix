package com.lyrix.app

import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun Home(vm: MainViewModel, onAdd: () -> Unit, onOpen: (Long) -> Unit) {
    val projects by vm.projects.collectAsStateWithLifecycle(emptyList())
    var toDelete by remember { mutableStateOf<Project?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("LYRIX", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
        Button(onAdd, Modifier.fillMaxWidth()) { Text("Agregar canción") }
        Text(if (projects.isEmpty()) "Agrega una canción para crear tu primer proyecto." else "Proyectos recientes")
        LazyColumn {
            items(projects, key = { it.id }) { p ->
                ListItem(
                    headlineContent = { Text(p.title) },
                    supportingContent = { Text("${p.artist}  ${time(p.durationMs)}") },
                    trailingContent = { TextButton({ toDelete = p }) { Text("Eliminar") } },
                    modifier = Modifier.clickable { onOpen(p.id) })
            }
        }
    }
    toDelete?.let { p ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("¿Eliminar «${p.title}»?") },
            text = { Text("Se borran la letra y los tiempos. El archivo de audio se conserva.") },
            confirmButton = { TextButton({ vm.delete(p); toDelete = null }) { Text("Eliminar") } },
            dismissButton = { TextButton({ toDelete = null }) { Text("Cancelar") } })
    }
}

@Composable
fun Import(vm: MainViewModel, done: (Long) -> Unit) {
    val context = LocalContext.current
    var uri by rememberSaveable { mutableStateOf("") }
    var title by rememberSaveable { mutableStateOf("") }
    var artist by rememberSaveable { mutableStateOf("") }
    var album by rememberSaveable { mutableStateOf("") }
    var lyrics by rememberSaveable { mutableStateOf("") }
    var duration by rememberSaveable { mutableLongStateOf(0L) }
    var error by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked: Uri? ->
        if (picked == null) return@rememberLauncherForActivityResult
        val meta = MediaMetadataRetriever()
        try {
            context.contentResolver.takePersistableUriPermission(picked, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            meta.setDataSource(context, picked)
            fun read(k: Int) = meta.extractMetadata(k).orEmpty()
            duration = read(MediaMetadataRetriever.METADATA_KEY_DURATION).toLong()
            title = read(MediaMetadataRetriever.METADATA_KEY_TITLE)
            artist = read(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            album = read(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            uri = picked.toString()
            error = ""
        } catch (e: Exception) {
            uri = ""
            error = "No se pudo leer el audio. Prueba con otro archivo."
        } finally {
            meta.release()
        }
    }

    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button({ picker.launch(arrayOf("audio/*")) }, Modifier.fillMaxWidth()) { Text("Seleccionar audio") }
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        if (uri.isNotEmpty()) Text("Duración: ${time(duration)}")
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Título") })
        OutlinedTextField(artist, { artist = it }, Modifier.fillMaxWidth(), label = { Text("Artista") })
        OutlinedTextField(album, { album = it }, Modifier.fillMaxWidth(), label = { Text("Álbum (opcional)") })
        OutlinedTextField(lyrics, { lyrics = it }, Modifier.fillMaxWidth(), label = { Text("Letra (opcional)") }, minLines = 4)
        Button(
            {
                saving = true
                vm.create(Project(title = title.trim(), artist = artist.trim(), album = album.trim(),
                    audioUri = uri, durationMs = duration), lyrics, done)
            },
            Modifier.fillMaxWidth(), enabled = !saving && uri.isNotEmpty() && title.isNotBlank()
        ) { Text("Crear proyecto") }
    }
}
