package dev.builderapp

import android.content.Intent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.font.FontFamily
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun Workspace(vm: Studio, device: Device, reserve: Int, history: List<Run>, detail: (Run) -> Unit,
              go: (Page) -> Unit, live: () -> Unit) {
    val selected by vm.selected.collectAsStateWithLifecycle()
    val modules by vm.modules.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    var literal by rememberSaveable { mutableStateOf("") }
    var release by rememberSaveable(selected?.id) { mutableStateOf(false) }
    var index by rememberSaveable(selected?.id) { mutableIntStateOf(0) }
    val failures by vm.failures.collectAsStateWithLifecycle()
    val invalid = selected != null && (modules.getOrNull(index)?.path in failures)
    val started by vm.started.collectAsStateWithLifecycle()
    val result by vm.result.collectAsStateWithLifecycle()
    val reason = if (invalid) Blocker.NO_SANDBOX else if (selected == null) device.blocker(false, release, reserve) else device.pocketBlocker(release)
    var consent by remember(selected, index) { mutableStateOf(false) }
    val folder = picker(Intent.ACTION_OPEN_DOCUMENT_TREE, null, localOnly = false) { uri ->
        modules.getOrNull(index)?.let { vm.buildPocket(uri, it) }
    }
    Section(selected?.name ?: "Hello", Page.Projects.title()) { go(Page.Projects) }
    Group {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (selected == null) {
                Text("activity Hello", fontFamily = FontFamily.Monospace)
                OutlinedTextField(literal, { literal = it.filterNot(Char::isISOControl).take(256) },
                    label = { Text(tr("Text literal", "Teks")) },
                    placeholder = { Text("Your device. Your code. Your builds.") }, singleLine = true)
                Text(tr("Hello uses a built-in assembler. Never build an unknown project without reviewing its code.",
                    "Hello memakai perakit bawaan. Tinjau kode proyek asing sebelum kompilasi."))
            } else {
                modules.forEachIndexed { i, module ->
                    val label = if (module.path == ".") tr("Root module","Modul utama") else module.path
                    if (modules.size == 1) Text(label, style = type.bodyLarge)
                    else FilterChip(i == index, { index = i }, { Text(label) }, enabled = !busy)
                }
                modules.getOrNull(index)?.let {
                    Hint(it.namespace + " · " + if (invalid) tr("Inspection only","Hanya inspeksi")
                        else tr("Experimental","Eksperimental"))
                }
                TextButton({ vm.open(null) }, enabled = !busy) { Text(tr("Switch to Hello","Pilih Hello")) }
            }
        }
    }
    Section(tr("Configuration","Konfigurasi"))
    Column {
        Actions {
            FilterChip(!release, { release = false }, { Text("Debug APK") })
            FilterChip(release, { release = true }, { Text("Release APK") })
        }
        Entry(Glyph.Lock, if (release) tr("Release unavailable","Rilis tidak tersedia") else "Android Keystore · RSA",
            if (reason != null) status(reason) else if (selected == null) "Hello · APK v2" else "Pocket · APK v2")
        if (selected == null) {
            Primary(tr("Build APK","Kompilasi APK"), Glyph.Build, !busy && reason == null) {
                vm.build(release, reserve, literal)
            }
        } else {
            Section("Termux", Page.Setup.title()) { go(Page.Setup) }
            Hint(tr("Start the offline worker, then choose Termux → BuilderApp.",
                "Jalankan pekerja luring, lalu pilih Termux → BuilderApp."))
            Spacer(Modifier.height(10.dp))
            Primary(tr("Build APK","Kompilasi APK"), Glyph.Build, !busy && reason == null && modules.getOrNull(index) != null) {
                consent = true
            }
            if (consent) AlertDialog(onDismissRequest = { consent = false },
                title = { Text(tr("Trust this source?", "Percayai kode ini?")) },
                text = { Text(tr("A copy of MainActivity.kt goes to Termux on this phone. Only the reviewed Pocket build recipe runs. Inspect the code before installing its APK.",
                    "Salinan MainActivity.kt dikirim ke Termux di ponsel ini. Hanya resep Pocket yang ditinjau akan berjalan. Periksa kode sebelum memasang APK.")) },
                confirmButton = { TextButton({ consent = false; folder("") }) { Text(tr("Choose folder","Pilih folder")) } },
                dismissButton = { TextButton({ consent = false }) { Text(tr("Cancel","Batal")) } })
        }
    }
    val phase by vm.phase.collectAsStateWithLifecycle()
    Section(tr("Pipeline","Tahapan"), if (started > 0) Page.Console.title() else null, live)
    Pipeline(if (started > 0) phase else null)
    if (started > 0) {
        val text by vm.console.collectAsStateWithLifecycle()
        Text(text.takeLast(360), style = code)
    } else {
        Section(tr("Last build","Kompilasi terakhir"), Page.History.title()) { go(Page.History) }
        val last = history.firstOrNull { it.id == result } ?: history.firstOrNull()
        if (last == null) Hint(tr("No builds yet","Belum ada kompilasi"))
        else ActivityRow(vm, last, detail)
    }
}

@Composable fun Pipeline(current: Phase?) {
    val names = listOf(tr("Preparing","Persiapan"), tr("Compiling","Kompilasi"), tr("Packaging","Pengemasan"),
        tr("Signing","Penandatanganan"), tr("Verifying","Verifikasi"))
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Phase.entries.forEach { step ->
            val tint by animateColorAsState(if (step == current) ink.primary else ink.outlineVariant, label = "stage")
            Surface(Modifier.weight(1f).height(4.dp), color = tint, shape = MaterialTheme.shapes.small) {}
        }
    }
    AnimatedContent(current, label = "phase") { stage ->
        if (stage == null) Hint(names.joinToString("  ›  "))
        else Text(names[stage.ordinal])
    }
}
