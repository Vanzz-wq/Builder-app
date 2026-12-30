package dev.builderapp

import android.content.Intent
import android.provider.Settings
import androidx.core.net.toUri
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Date

@Composable
fun Workspace(vm: Studio, device: Device, reserve: Int) {
    val selected by vm.selected.collectAsStateWithLifecycle()
    val modules by vm.modules.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    var literal by rememberSaveable { mutableStateOf("") }
    var release by remember(selected) { mutableStateOf(false) }
    var index by remember(modules) { mutableIntStateOf(0) }
    val reason = if (selected == null) device.blocker(false, release, reserve) else device.pocketBlocker(release)
    var consent by remember(selected, index) { mutableStateOf(false) }
    val folder = picker(Intent.ACTION_OPEN_DOCUMENT_TREE, null, localOnly = false) { uri ->
        modules.getOrNull(index)?.let { vm.buildPocket(uri, it) }
    }
    Panel(selected?.name ?: "Hello  /  main.builder") {
        if (selected == null) {
            Text("activity Hello", fontFamily = FontFamily.Monospace)
            OutlinedTextField(literal, { literal = it.filterNot(Char::isISOControl).take(256) },
                label = { Text(tr("Text literal", "Teks")) },
                placeholder = { Text("Your device. Your code. Your builds.") }, singleLine = true)
            Text(tr("Hello uses a built-in assembler. Never build an unknown project without reviewing its code.",
                "Hello memakai perakit bawaan. Tinjau kode proyek asing sebelum kompilasi."))
        } else {
            modules.forEachIndexed { i, module ->
                FilterChip(i == index, { index = i }, { Text(module.path) })
            }
            modules.getOrNull(index)?.let {
                Text(it.namespace + " · " + it.variants.joinToString().ifEmpty { tr("Custom variants","Varian khusus") })
            }
            TextButton({ vm.open(null) }, enabled = !busy) { Text(tr("Switch to Hello","Pilih Hello")) }
        }
        Actions {
            FilterChip(!release, { release = false }, { Text("Debug APK") })
            FilterChip(release, { release = true }, { Text("Release APK") })
        }
        if (selected == null) {
            Text(status(reason))
            Button({ vm.build(release, reserve, literal) }, enabled = !busy && reason == null) {
                Text(tr("Build sample APK","Kompilasi APK contoh"))
            }
        } else {
            Text(tr("Pocket projects only. Run the offline worker in Termux, then select Termux → BuilderApp.",
                "Khusus proyek Pocket. Jalankan pekerja luring di Termux, lalu pilih Termux → BuilderApp."))
            if (reason != null) Text(status(reason))
            Button({ consent = true }, enabled = !busy && reason == null && modules.getOrNull(index) != null) {
                Text(tr("Build with Termux", "Kompilasi dengan Termux"))
            }
            if (consent) AlertDialog(onDismissRequest = { consent = false },
                title = { Text(tr("Trust this source?", "Percayai kode ini?")) },
                text = { Text(tr("A copy of MainActivity.kt goes to Termux on this phone. Only the reviewed Pocket build recipe runs. Inspect the code before installing its APK.",
                    "Salinan MainActivity.kt dikirim ke Termux di ponsel ini. Hanya resep Pocket yang ditinjau akan berjalan. Periksa kode sebelum memasang APK.")) },
                confirmButton = { TextButton({ consent = false; folder("") }) { Text(tr("Choose folder","Pilih folder")) } },
                dismissButton = { TextButton({ consent = false }) { Text(tr("Cancel","Batal")) } })
        }
    }
    Text(tr("Open History for logs and verified outputs.", "Buka Riwayat untuk log dan hasil terverifikasi."))
}

private const val APK = "application/vnd.android.package-archive"

@Composable
fun History(vm: Studio) {
    val history by vm.history.collectAsStateWithLifecycle(emptyList())
    val context = LocalContext.current
    var exporting by rememberSaveable { mutableStateOf("") }
    val save = picker(Intent.ACTION_CREATE_DOCUMENT, APK) { vm.exportTo(it, exporting, true) }
    if (history.isEmpty()) Text(tr("No local attempts yet.", "Belum ada percobaan lokal."))
    history.forEach { run ->
        val name = if (run.log.startsWith("Pocket · ")) "Pocket" else "Hello"
        Panel("$name · " + if (run.artifact) tr("Verified","Terverifikasi") else tr("Stopped","Terhenti")) {
            Text("${Date(run.time)} · ${run.elapsed} ms")
            Text(run.log, fontFamily = FontFamily.Monospace)
            if (run.artifact && vm.apk(run.id).exists()) {
                val uri = FileProvider.getUriForFile(context, context.packageName + ".files", vm.apk(run.id))
                Text(tr("Share sends a copy to the app you choose.", "Bagikan mengirim salinan ke aplikasi pilihan Anda."))
                Actions {
                    TextButton({ exporting = run.id; save("$name.apk") }) { Text(tr("Export","Ekspor")) }
                    TextButton({
                        val send = Intent(Intent.ACTION_SEND).setType(APK).putExtra(Intent.EXTRA_STREAM, uri)
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        context.startActivity(Intent.createChooser(send, null))
                    }) { Text(tr("Share","Bagikan")) }
                    TextButton({
                        val intent = if (context.packageManager.canRequestPackageInstalls())
                            Intent(Intent.ACTION_VIEW).setDataAndType(uri, APK)
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        else Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, ("package:" + context.packageName).toUri())
                        runCatching { context.startActivity(intent) }.onFailure { vm.message.value = it.toString() }
                    }) { Text(tr("Install","Pasang")) }
                }
            }
            TextButton({ vm.remove(run) }) { Text(tr("Delete result","Hapus hasil")) }
        }
    }
}
