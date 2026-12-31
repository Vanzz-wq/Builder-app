package dev.builderapp

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.*
import java.security.MessageDigest

private const val APK = "application/vnd.android.package-archive"
private val Run.pocket get() = log.startsWith("Pocket · ")
private val Run.title get() = if (pocket) log.substringBefore('\n').removePrefix("Pocket · ").substringBeforeLast(" / ") else "Hello"
private val Run.cancelled get() = log.trimEnd().endsWith("Cancelled") || log.contains("JobCancellationException")

@Composable fun ActivityRow(vm: Studio, run: Run, detail: (Run) -> Unit) {
    val size by produceState(0L, run.id) { value = withContext(Dispatchers.IO) { vm.apk(run.id).length() } }
    var menu by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    if (deleting) DeleteResult(vm, run, { deleting = false }) {}
    val status = when {
        run.artifact -> tr("Verified","Terverifikasi")
        run.cancelled -> tr("Cancelled","Dibatalkan")
        else -> tr("Failed","Gagal")
    }
    Entry(if (run.pocket) Glyph.Code else Glyph.Box, run.title,
        "Debug · $status · ${run.elapsed} ms" + (if (size > 0) " · " + bytes(size) else "") + "\n" + date(run.time),
        { detail(run) }, if (run.artifact) ink.primary else if (run.cancelled) amber else ink.error) {
        Box {
            IconButton({ menu = true }) { Mark(Glyph.More, tr("Actions","Tindakan")) }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem({ Text(Page.Result.title()) }, { menu = false; detail(run) })
                DropdownMenuItem({ Text(tr("Delete result","Hapus hasil")) }, { menu = false; deleting = true })
            }
        }
    }
}

@Composable fun History(vm: Studio, history: List<Run>, detail: (Run) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(bottom = 104.dp)) {
        if (history.isEmpty()) item { Entry(Glyph.History, tr("No builds yet","Belum ada kompilasi")) }
        items(history, key = { it.id }) { run ->
            Column(Modifier.animateItem()) {
                ActivityRow(vm, run, detail)
                HorizontalDivider()
            }
        }
    }
}

@Composable fun Result(vm: Studio, run: Run, go: (Page) -> Unit, back: () -> Unit) {
    val context = LocalContext.current
    val name = if (run.pocket) "Pocket" else "Hello"
    val save = picker(Intent.ACTION_CREATE_DOCUMENT, APK) { vm.exportTo(it, run.id, true) }
    val file = vm.apk(run.id)
    val size by produceState(-1L, run.id) { value = withContext(Dispatchers.IO) { file.length() } }
    Section(run.title)
    Hint("Debug · " + date(run.time) + " · ${run.elapsed} ms")
    if (run.artifact && size > 0) {
        AnimatedVisibility(remember { androidx.compose.animation.core.MutableTransitionState(false).apply { targetState = true } },
            enter = scaleIn(androidx.compose.animation.core.tween(200), initialScale = .94f) + fadeIn()) {
            Entry(Glyph.Check, tr("Signature verified","Tanda tangan terverifikasi"),
                "dev.builderapp." + name.lowercase() + " · " + bytes(size), color = ink.primary)
        }
        Group {
            Expand(Glyph.Lock, tr("Signing & integrity","Tanda tangan dan integritas"), "RSA · APK v2") {
                val hash by produceState("", run.id) {
                    value = withContext(Dispatchers.IO) {
                        runCatching {
                            MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
                        }.getOrElse { it.toString() }
                    }
                }
                SelectionContainer { Text("SHA-256\n$hash", style = code) }
            }
        }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
        Primary(tr("Install APK","Pasang APK"), Glyph.Import) {
            val intent = if (context.packageManager.canRequestPackageInstalls())
                Intent(Intent.ACTION_VIEW).setDataAndType(uri, APK).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            else Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, ("package:" + context.packageName).toUri())
            runCatching { context.startActivity(intent) }.onFailure { vm.message.value = it.toString() }
        }
        Actions {
            OutlinedButton({ save("$name.apk") }) { Text(tr("Export APK","Ekspor APK")) }
            TextButton({
                val send = Intent(Intent.ACTION_SEND).setType(APK).putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(Intent.createChooser(send, null))
            }) { Text(tr("Share","Bagikan")) }
        }
        Hint(tr("Sharing gives another app a copy.","Berbagi memberikan salinan ke aplikasi lain."))
    } else if (!run.artifact) {
        Hint(if (run.cancelled) tr("Cancelled","Dibatalkan") else tr("Build failed","Kompilasi gagal"), ink.error)
        Text(run.log.trimEnd().substringAfterLast('\n'), style = code)
    } else if (size == 0L) Hint(tr("APK missing","APK tidak ditemukan"), ink.error)
    Entry(Glyph.Console, tr("View logs","Lihat log"), action = { go(Page.Console) })
    var deleting by remember { mutableStateOf(false) }
    if (deleting) DeleteResult(vm, run, { deleting = false }, back)
    TextButton({ deleting = true }) { Text(tr("Delete result","Hapus hasil"), color = ink.error) }
}

@Composable private fun DeleteResult(vm: Studio, run: Run, dismiss: () -> Unit, done: () -> Unit) {
    val busy by vm.busy.collectAsStateWithLifecycle()
    GlassDialog(dismiss, title = {
        Text(tr("Delete this build?","Hapus hasil ini?"), style = type.titleMedium)
    }, text = {
        Text(tr("This removes the log and any private APK. Your project stays intact.",
            "Log dan APK pribadi akan dihapus. Proyek tetap tersimpan."))
    }, confirmButton = {
        TextButton({ dismiss(); vm.remove(run); done() }, enabled = !busy) {
            Text(tr("Delete","Hapus"), color = ink.error)
        }
    }, dismissButton = { TextButton(dismiss) { Text(tr("Cancel","Batal")) } })
}

@Composable fun Console(vm: Studio, run: Run?) {
    val live by vm.console.collectAsStateWithLifecycle()
    val text = run?.log ?: live
    val clipboard = LocalClipboardManager.current
    val export = picker(Intent.ACTION_CREATE_DOCUMENT, "text/plain") { vm.saveLog(it, text) }
    var query by rememberSaveable { mutableStateOf("") }
    var follow by rememberSaveable { mutableStateOf(true) }
    val list = rememberLazyListState()
    val lines = remember(text, query) { text.lines().filter { it.contains(query, true) } }
    LaunchedEffect(text, follow, query) { if (follow && lines.isNotEmpty()) list.scrollToItem(lines.lastIndex) }
    Column {
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text(tr("Find in log","Cari di log")) }, leadingIcon = { Mark(Glyph.Search) })
        Actions {
            TextButton({ clipboard.setText(AnnotatedString(text)) }) { Text(tr("Copy","Salin")) }
            TextButton({ export("build.log") }, enabled = !vm.busy.collectAsStateWithLifecycle().value) { Text(tr("Export","Ekspor")) }
            FilterChip(follow, { follow = !follow }, { Text(tr("Auto-scroll","Gulir otomatis")) })
        }
        LazyColumn(Modifier.fillMaxSize().padding(vertical = 8.dp).clip(MaterialTheme.shapes.medium).background(ink.background.copy(.83f)).border(edge(), MaterialTheme.shapes.medium), state = list, contentPadding = PaddingValues(14.dp)) {
            items(lines) { line ->
                val color = when {
                    "App error:" in line -> ink.error
                    "error" in line.lowercase() || "FAILED" in line || "] e:" in line -> ink.error
                    "warn" in line.lowercase() || "] w:" in line -> amber
                    else -> ink.onSurface
                }
                Text(line, style = code, color = color)
            }
        }
    }
}
