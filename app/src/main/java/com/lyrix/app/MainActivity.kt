package com.lyrix.app

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class MainViewModel(app: Application) : AndroidViewModel(app) {
    val dao = AppDb.get(app).dao()
    val projects = dao.all()
    private val lock = Mutex()

    fun create(p: Project, lyrics: String, done: (Long) -> Unit) = viewModelScope.launch {
        val id = dao.insert(p)
        dao.replaceLines(id, lyrics.lines().filter { it.isNotBlank() }
            .map { Line(projectId = id, position = 0, text = it.trim()) })
        done(id)
    }
    fun save(id: Long, lines: List<Line>) = viewModelScope.launch {
        lock.withLock { dao.replaceLines(id, lines) }
    }
    fun delete(p: Project) = viewModelScope.launch { dao.delete(p) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val colors = darkColorScheme(
                primary = Color(0xFFA78BFA), secondary = Color(0xFF60A5FA),
                background = Color(0xFF100E1A), surface = Color(0xFF100E1A))
            MaterialTheme(colorScheme = colors) {
                Surface(Modifier.fillMaxSize()) {
                    val nav = rememberNavController()
                    val vm: MainViewModel = viewModel()
                    Box(Modifier.safeDrawingPadding().padding(16.dp)) {
                        NavHost(nav, startDestination = "home") {
                            composable("home") {
                                Home(vm, onAdd = { nav.navigate("import") }, onOpen = { nav.navigate("editor/$it") })
                            }
                            composable("import") {
                                Import(vm) { nav.navigate("editor/$it") { popUpTo("home") } }
                            }
                            composable("editor/{id}") {
                                Editor(vm, it.arguments!!.getString("id")!!.toLong()) { nav.popBackStack() }
                            }
                        }
                    }
                }
            }
        }
    }
}
