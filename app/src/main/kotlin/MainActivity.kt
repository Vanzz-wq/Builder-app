package dev.builderapp

import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val model by viewModels<Studio>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { StudioApp(model) }
    }
}

enum class Page(val icon: Glyph, val en: String, val id: String) {
    Home(Glyph.Home, "Home", "Beranda"), Projects(Glyph.Folder, "Projects", "Proyek"),
    Build(Glyph.Build, "Build", "Build"), Tools(Glyph.Box, "Tools", "Alat"),
    Settings(Glyph.Settings, "Settings", "Setelan"),
    Project(Glyph.Folder, "Project", "Proyek"), History(Glyph.History, "History", "Riwayat"),
    Result(Glyph.Box, "Build details", "Detail kompilasi"), Console(Glyph.Console, "Console", "Konsol"),
    Setup(Glyph.Device, "Setup", "Persiapan"), Privacy(Glyph.Lock, "Privacy", "Privasi"),
    Intro(Glyph.Info, "BuilderApp", "BuilderApp");

    @Composable fun title() = tr(en, id)
}
private val tabs = Page.entries.take(5)

@Composable private fun Navigation(current: Page, rail: Boolean, go: (Page) -> Unit) {
    if (rail) NavigationRail(containerColor = ink.surface) {
        tabs.forEach { tab ->
            val active = tab == current
            val scale by animateFloatAsState(if (active) 1.1f else 1f, tween(180), label = "tab")
            val icon: @Composable () -> Unit = {
                Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
                    Mark(tab.icon, color = if (active) ink.primary else ink.onSurfaceVariant)
                }
            }
            val label: @Composable () -> Unit = {
                Text(tab.title(), style = type.labelSmall, color = if (active) ink.primary else ink.onSurfaceVariant)
            }
            NavigationRailItem(active, { go(tab) }, icon, label = label)
        }
    }
    else NavigationBar(containerColor = ink.surface, windowInsets = WindowInsets(0)) {
        tabs.forEach { tab ->
            val active = tab == current
            val scale by animateFloatAsState(if (active) 1.1f else 1f, tween(180), label = "tab")
            NavigationBarItem(active, { go(tab) }, {
                Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
                    Mark(tab.icon, color = if (active) ink.primary else ink.onSurfaceVariant)
                }
            }, label = { Text(tab.title(), style = type.labelSmall, color = if (active) ink.primary else ink.onSurfaceVariant) })
        }
    }
}

@Composable fun StudioApp(vm: Studio) {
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
    val activity = androidx.activity.compose.LocalActivity.current as? ComponentActivity
    LaunchedEffect(dark) {
        val bars = if (dark) SystemBarStyle.dark(0) else SystemBarStyle.light(0, 0x66000000)
        activity?.enableEdgeToEdge(bars, bars)
    }
    CompositionLocalProvider(LocalIndonesian provides id) {
        MaterialTheme(if (dark) night else day, typography = fonts) {
            val device by vm.hardware.collectAsStateWithLifecycle()
            val projects by vm.projects.collectAsStateWithLifecycle(emptyList())
            val history by vm.history.collectAsStateWithLifecycle(emptyList())
            val online = pref("online") == "yes"
            val reserve = pref("reserve")?.toIntOrNull() ?: 64
            val busy by vm.busy.collectAsStateWithLifecycle()
            val message by vm.message.collectAsStateWithLifecycle()
            var stack by rememberSaveable { mutableStateOf(listOf(if (pref("intro") == null) Page.Intro else Page.Home)) }
            val page = stack.last()
            val go: (Page) -> Unit = { target ->
                stack = when {
                    target == Page.Home -> listOf(Page.Home)
                    target in tabs -> listOf(Page.Home, target)
                    target in stack -> stack.take(stack.indexOf(target) + 1)
                    else -> stack + target
                }
            }
            val back = { stack = stack.dropLast(1).ifEmpty { listOf(Page.Home) } }
            BackHandler(stack.size > 1) { back() }
            var runId by rememberSaveable { mutableStateOf("") }
            val detail: (Run) -> Unit = { runId = it.id; go(Page.Result) }
            val run = history.find { it.id == runId }
            val completed by vm.result.collectAsStateWithLifecycle()
            LaunchedEffect(completed, history) {
                if (page == Page.Build && completed.isNotEmpty()) {
                    history.find { it.id == completed }?.let {
                        vm.result.value = ""
                        detail(it)
                    }
                }
            }
            val state = rememberSaveableStateHolder()
            val full = page == Page.Console || page == Page.Intro
            Surface(Modifier.fillMaxSize(), color = ink.background) {
                BoxWithConstraints(Modifier.safeDrawingPadding().imePadding()) {
                    val wide = maxWidth >= 720.dp
                    val tab = stack.lastOrNull { it in tabs } ?: Page.Home
                    Row {
                        if (wide && !full) Navigation(tab, true, go)
                        Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                            Column(Modifier.weight(1f).widthIn(max = 800.dp).fillMaxWidth()
                                .padding(horizontal = if (wide) 32.dp else 18.dp)) {
                                Row(Modifier.fillMaxWidth().heightIn(min = 66.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    if (stack.size > 1 && page !in tabs) IconButton(back) {
                                        Mark(Glyph.Back, tr("Back","Kembali"))
                                    } else Image(painterResource(R.drawable.launcher), null, Modifier.size(34.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (page == Page.Home) "BuilderApp" else page.title(), style = type.headlineSmall,
                                        modifier = Modifier.weight(1f))
                                    if (page == Page.Home) {
                                        Spacer(Modifier.width(10.dp))
                                        Hint("Alpha 3")
                                    }
                                    if (page == Page.Home || page == Page.Build)
                                        IconButton({ go(Page.History) }) { Mark(Glyph.History, Page.History.title()) }
                                    if (page == Page.Tools) IconButton({ go(Page.Setup) }) { Mark(Glyph.Info, Page.Setup.title()) }
                                }
                                if (busy) Busy(vm)
                                if (message.isNotBlank()) Entry(Glyph.Info, message, color = ink.error) {
                                    IconButton({ vm.message.value = "" }) { Mark(Glyph.Close, tr("Dismiss","Tutup")) }
                                }
                                AnimatedContent(page, Modifier.weight(1f), transitionSpec = {
                                    (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 40 }) togetherWith fadeOut(tween(150))
                                }, label = "screen") { screen ->
                                    state.SaveableStateProvider(screen.name) {
                                        when (screen) {
                                            Page.Projects -> Projects(vm, projects, go)
                                            Page.History -> History(vm, history, detail)
                                            Page.Console -> Console(vm, run)
                                            else -> Stack {
                                                when (screen) {
                                                    Page.Home -> Home(vm, device, projects, history, reserve, go, detail)
                                                    Page.Intro -> Intro(vm, device, reserve, go)
                                                    Page.Project -> ProjectDetails(vm, go)
                                                    Page.Build -> Workspace(vm, device, reserve, history, detail, go) { runId = ""; go(Page.Console) }
                                                    Page.Result -> run?.let { Result(vm, it, go, back) }
                                                    Page.Tools -> Tools(vm, online, go)
                                                    Page.Setup -> Setup(vm, device, reserve)
                                                    Page.Privacy -> Privacy()
                                                    Page.Settings -> Settings(vm, online, reserve, pref("theme"), pref("language"), go)
                                                    else -> Unit
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (!wide && !full) Navigation(tab, false, go)
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun Busy(vm: Studio) {
    val fraction by vm.progress.collectAsStateWithLifecycle()
    val start by vm.started.collectAsStateWithLifecycle()
    val download by vm.downloading.collectAsStateWithLifecycle()
    if (fraction > 0) LinearProgressIndicator({ fraction }, Modifier.fillMaxWidth())
    else LinearProgressIndicator(Modifier.fillMaxWidth())
    if (start > 0 || download) {
        var seconds by remember(start) { mutableLongStateOf(0) }
        LaunchedEffect(start) {
            while (start > 0) {
                seconds = (android.os.SystemClock.elapsedRealtime() - start) / 1000
                kotlinx.coroutines.delay(500)
            }
        }
        Section(if (download) "R8 · ${(fraction * 100).toInt()}%" else "APK · ${seconds}s",
            tr("Cancel","Batal")) { vm.cancel() }
    }
}
