package dev.builderapp

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun picker(action: String, type: String?, localOnly: Boolean = true, onPicked: (Uri) -> Unit): (String) -> Unit {
    val launcher = rememberLauncherForActivityResult(StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) it.data?.data?.let(onPicked)
    }
    return { title ->
        launcher.launch(Intent(action).apply {
            if (localOnly) putExtra(Intent.EXTRA_LOCAL_ONLY, true)
            if (type != null) {
                addCategory(Intent.CATEGORY_OPENABLE)
                setType(type)
            }
            if (title.isNotBlank()) putExtra(Intent.EXTRA_TITLE, title)
        })
    }
}

@Composable
fun Projects(vm: Studio, projects: List<Project>, go: (Page) -> Unit) {
    val pocket = picker(Intent.ACTION_CREATE_DOCUMENT, "application/zip") { vm.exportPocket(it) }
    val zip = picker(Intent.ACTION_OPEN_DOCUMENT, "application/zip") { vm.import(it, false) }
    val folder = picker(Intent.ACTION_OPEN_DOCUMENT_TREE, null) { vm.import(it, true) }
    var exporting by rememberSaveable { mutableStateOf("") }
    val save = picker(Intent.ACTION_CREATE_DOCUMENT, "application/zip") { vm.exportTo(it, exporting, false) }
    val busy by vm.busy.collectAsStateWithLifecycle()
    Text(tr("Choose local storage. Imports copy up to 128 MiB and 4,096 entries. Exports include every copied file.",
        "Pilih penyimpanan lokal. Impor menyalin hingga 128 MiB dan 4.096 entri. Ekspor mencakup seluruh salinan."))
    Actions {
        Button({ zip("") }, enabled = !busy) { Text("ZIP") }
        OutlinedButton({ folder("") }, enabled = !busy) { Text(tr("Folder","Folder")) }
    }
    TextButton({ pocket("Pocket.zip") }, enabled = !busy) {
        Text(tr("Save Pocket Kotlin sample ZIP", "Simpan ZIP contoh Kotlin Pocket"))
    }
    projects.forEach { p ->
        key(p.id) {
            var editing by remember { mutableStateOf(false) }
            var name by remember(p.name) { mutableStateOf(p.name) }
            var deleting by remember { mutableStateOf(false) }
            Panel(p.name) {
                if (editing) {
                    OutlinedTextField(name, { name = it.take(80) }, singleLine = true)
                    Button({ vm.rename(p, name); editing = false }, enabled = name.isNotBlank() && !busy) {
                        Text(tr("Save","Simpan"))
                    }
                }
                Actions {
                    TextButton({ vm.open(p); go(Page.Workspace) }, enabled = !busy) { Text(tr("Details","Detail")) }
                    TextButton({ editing = !editing }) { Text(tr("Rename","Ubah nama")) }
                    TextButton({ exporting = p.id; save("project.zip") }, enabled = !busy) { Text(tr("Export","Ekspor")) }
                    TextButton({ deleting = true }, enabled = !busy) { Text(tr("Delete","Hapus")) }
                }
                if (deleting) AlertDialog(onDismissRequest = { deleting = false },
                    title = { Text(tr("Delete local copy?", "Hapus salinan lokal?")) },
                    confirmButton = { TextButton({ vm.remove(p); deleting = false }) { Text(tr("Delete","Hapus")) } },
                    dismissButton = { TextButton({ deleting = false }) { Text(tr("Cancel","Batal")) } })
            }
        }
    }
}
