package dev.builderapp

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val model by viewModels<Studio>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StudioApp(model) }
    }
}

private val LocalIndonesian = staticCompositionLocalOf { false }
@Composable fun tr(en: String, id: String) = if (LocalIndonesian.current) id else en

@Composable fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun Actions(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

enum class Page { Home, Projects, Workspace, Tools, History, Settings }

@Composable
fun StudioApp(vm: Studio) {
    val prefs by vm.settings.collectAsStateWithLifecycle(null)
    if (prefs == null) return
    fun pref(key: String) = prefs?.get(stringPreferencesKey(key))
    val dark = when (pref("theme")) {
        "Light" -> false
        "Dark" -> true
        else -> isSystemInDarkTheme()
    }
    val id = when (pref("language")) {
        "ID" -> true
        "EN" -> false
        else -> Locale.getDefault().language in listOf("in", "id")
    }
    val colors = if (dark) darkColorScheme(primary = Color(0xFF67EDB8), onPrimary = Color(0xFF003827),
        background = Color(0xFF0D1113), surface = Color(0xFF141A1C), surfaceTint = Color(0xFF55CAA3),
        secondaryContainer = Color(0xFF164639), onSecondaryContainer = Color(0xFFB6FFDE))
    else lightColorScheme(primary = Color(0xFF00694B), background = Color(0xFFF5FAF7),
        surface = Color.White, surfaceTint = Color(0xFF208661),
        secondaryContainer = Color(0xFFC3F6E3), onSecondaryContainer = Color(0xFF003928))
    CompositionLocalProvider(LocalIndonesian provides id) {
        MaterialTheme(colorScheme = colors) {
            val onboarding = pref("intro") == null
            var page by rememberSaveable { mutableStateOf(Page.Home) }
            val go: (Page) -> Unit = { page = it }
            val device by vm.hardware.collectAsStateWithLifecycle()
            val projects by vm.projects.collectAsStateWithLifecycle(emptyList())
            val online = pref("online") == "yes"
            val reserve = pref("reserve")?.toIntOrNull() ?: 64
            val busy by vm.busy.collectAsStateWithLifecycle()
            val message by vm.message.collectAsStateWithLifecycle()
            val labels = listOf(tr("Home","Beranda"), tr("Projects","Proyek"), tr("Build","Kompilasi"),
                tr("Tools","Alat"), tr("History","Riwayat"), tr("Settings","Setelan"))
            BackHandler(!onboarding && page != Page.Home) { go(Page.Home) }
            Surface(color = colors.background, modifier = Modifier.fillMaxSize()) {
                BoxWithConstraints(Modifier.safeDrawingPadding()) {
                    val wide = maxWidth >= 720.dp
                    val navigation: @Composable () -> Unit = {
                        Page.entries.forEach { item ->
                            FilterChip(page == item, { go(item) }, { Text(labels[item.ordinal]) })
                        }
                    }
                    Row(Modifier.fillMaxSize()) {
                        if (wide && !onboarding) Column(Modifier.padding(24.dp).verticalScroll(rememberScrollState())) {
                            navigation()
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(painterResource(R.drawable.launcher), null, Modifier.size(40.dp))
                                Text("BuilderApp", Modifier.padding(12.dp), style = MaterialTheme.typography.titleLarge)
                                Text("α 01", color = colors.primary, fontFamily = FontFamily.Monospace)
                            }
                            if (!wide && !onboarding) Row(Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) { navigation() }
                            if (busy) {
                                val fraction by vm.progress.collectAsStateWithLifecycle()
                                val start by vm.started.collectAsStateWithLifecycle()
                                var elapsed by remember { mutableLongStateOf(0) }
                                LaunchedEffect(start) {
                                    while (start > 0) {
                                        elapsed = SystemClock.elapsedRealtime() - start
                                        delay(200)
                                    }
                                }
                                if (fraction > 0) LinearProgressIndicator({ fraction }, Modifier.fillMaxWidth())
                                else LinearProgressIndicator(Modifier.fillMaxWidth())
                                if (start > 0 || fraction > 0) TextButton({ vm.cancel() }) {
                                    Text(tr("Cancel","Batal") + if (start > 0) " · ${elapsed / 1000}s" else "")
                                }
                            }
                            AnimatedContent(page, label = "page") { current ->
                                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    if (message.isNotBlank()) Text(message, fontFamily = FontFamily.Monospace)
                                    Text(if (onboarding) tr("Your device. Your code. Your builds.",
                                        "Perangkatmu. Kodemu. Hasil kompilasimu.") else labels[current.ordinal],
                                        style = MaterialTheme.typography.headlineMedium)
                                    when (current) {
                                        Page.Home -> Home(vm, device, projects, onboarding, reserve, go)
                                        Page.Projects -> Projects(vm, projects, go)
                                        Page.Workspace -> Workspace(vm, device, reserve)
                                        Page.Tools -> Tools(vm, online)
                                        Page.History -> History(vm)
                                        Page.Settings -> Settings(vm, online, reserve, pref("theme"), pref("language"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
