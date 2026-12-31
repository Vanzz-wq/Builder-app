package dev.builderapp

import android.app.Activity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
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
fun ImportActions(vm: Studio, go: (Page) -> Unit) {
    val pocket = picker(Intent.ACTION_CREATE_DOCUMENT, "application/zip") { vm.exportPocket(it) }
    val zip = picker(Intent.ACTION_OPEN_DOCUMENT, "application/zip") { vm.import(it, false); go(Page.Projects) }
    val folder = picker(Intent.ACTION_OPEN_DOCUMENT_TREE, null) { vm.import(it, true); go(Page.Projects) }
    var dialog by rememberSaveable { mutableIntStateOf(0) }
    val busy by vm.busy.collectAsStateWithLifecycle()
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f)) {
            Primary(tr("Import project","Impor proyek"), Glyph.Import, !busy) { dialog = 1 }
        }
        OutlinedIconButton({ dialog = 2 }, Modifier.size(50.dp), enabled = !busy, border = edge(), colors = IconButtonDefaults.outlinedIconButtonColors(containerColor = ink.onSurface.copy(.09f))) {
            Mark(Glyph.Plus, tr("New project","Proyek baru"))
        }
    }
    if (dialog != 0) GlassDialog({ dialog = 0 }, title = {
        Text(if (dialog == 1) tr("Import project","Impor proyek") else tr("New project","Proyek baru"), style = type.titleMedium)
    }, text = {
        Column {
            if (dialog == 1) {
                Hint(tr("Copy up to 128 MiB and 4,096 entries from this device.",
                    "Salin hingga 128 MiB dan 4.096 entri dari perangkat ini."))
                Entry(Glyph.Box, tr("ZIP archive","Arsip ZIP"), action = { dialog = 0; zip("") })
                Entry(Glyph.Folder, tr("Local folder","Folder lokal"), action = { dialog = 0; folder("") })
            } else {
                Entry(Glyph.Code, "Hello", tr("Edit text · Built in","Edit teks · Bawaan"),
                    { dialog = 0; vm.open(null); go(Page.Build) })
                Entry(Glyph.Folder, "Pocket", tr("Kotlin · Requires Termux","Kotlin · Perlu Termux"),
                    { dialog = 0; vm.newPocket(); go(Page.Projects) })
                Entry(Glyph.Import, tr("Save Pocket ZIP","Simpan ZIP Pocket"), action = { dialog = 0; pocket("Pocket.zip") })
            }
        }
    }, confirmButton = { TextButton({ dialog = 0 }) { Text(tr("Cancel","Batal")) } })
}

@Composable fun ProjectRow(vm: Studio, project: Project, go: (Page) -> Unit) {
    val language by produceState("", project.id) { value = withContext(Dispatchers.IO) { vm.language(project) } }
    val busy by vm.busy.collectAsStateWithLifecycle()
    Entry(if (language.contains("Kotlin")) Glyph.Code else Glyph.Folder, project.name,
        listOf(language, "Gradle", date(project.updated)).filter { it.isNotEmpty() }.joinToString(" · "),
        { if (!busy) { vm.open(project); go(Page.Project) } })
}

@Composable fun Projects(vm: Studio, projects: List<Project>, go: (Page) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var alpha by rememberSaveable { mutableStateOf(false) }
    val filtered = remember(projects, query, alpha) {
        val matches = projects.filter { it.name.contains(query, true) }
        if (alpha) matches.sortedBy { it.name.lowercase() } else matches
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(top = 8.dp, bottom = 104.dp)) {
        item {
            ImportActions(vm, go)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                leadingIcon = { Mark(Glyph.Search) }, shape = MaterialTheme.shapes.medium,
                placeholder = { Text(tr("Search projects","Cari proyek")) })
            Section(tr("Library","Koleksi") + " · " + filtered.size, if (alpha) "A–Z" else tr("Recent","Terbaru")) { alpha = !alpha }
        }
        if (filtered.isEmpty()) item {
            Entry(Glyph.Folder, if (query.isBlank()) tr("No projects yet","Belum ada proyek") else tr("No matches","Tidak ada hasil"),
                tr("Use + to start from a template.","Gunakan + untuk membuat proyek dari templat."))
        }
        items(filtered, key = { it.id }) { project ->
            Column(Modifier.animateItem()) {
                ProjectRow(vm, project, go)
                HorizontalDivider()
            }
        }
    }
}

@Composable fun ProjectDetails(vm: Studio, go: (Page) -> Unit) {
    val selected by vm.selected.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    if (busy) return
    val p = selected ?: return Entry(Glyph.Folder, Page.Projects.title(), action = { go(Page.Projects) })
    val modules by vm.modules.collectAsStateWithLifecycle()
    val failures by vm.failures.collectAsStateWithLifecycle()
    var name by rememberSaveable(p.id) { mutableStateOf(p.name) }
    var dialog by rememberSaveable(p.id) { mutableStateOf("") }
    val save = picker(Intent.ACTION_CREATE_DOCUMENT, "application/zip") { vm.exportTo(it, p.id, false) }
    Section(p.name)
    Hint("Gradle · " + date(p.updated))
    Group {
        modules.forEach { module ->
            val problem = failures[module.path]
            Expand(Glyph.Code, module.namespace + " / " + module.path,
                if (problem == null) tr("Pocket · Experimental","Pocket · Eksperimental")
                else tr("Inspection only","Hanya inspeksi")) {
                Text(module.variants.joinToString().ifEmpty { tr("Custom variants","Varian khusus") })
                problem?.let { Hint(it, amber) }
            }
        }
    }
    if (modules.size > failures.size) Primary(Page.Build.title(), Glyph.Build) { go(Page.Build) }
    else Hint(status(Blocker.NO_SANDBOX), amber)
    Section(tr("Manage","Kelola"))
    Group {
        Entry(Glyph.Folder, Page.Files.title(), action = { go(Page.Files) })
        Entry(Glyph.Settings, tr("Rename","Ubah nama"), action = { dialog = "rename" })
        Entry(Glyph.Box, tr("Export ZIP","Ekspor ZIP"), tr("Includes all copied files","Termasuk semua berkas salinan"),
            { save("project.zip") })
        Entry(Glyph.Close, tr("Delete copy","Hapus salinan"), action = { dialog = "delete" }, color = ink.error)
    }
    if (dialog.isNotEmpty()) {
        val rename = dialog == "rename"
        GlassDialog({ dialog = "" }, title = {
            Text(if (rename) tr("Rename","Ubah nama") else tr("Delete local copy?","Hapus salinan lokal?"), style = type.titleMedium)
        }, text = {
            if (rename) OutlinedTextField(name, { name = it.take(80) }, singleLine = true) else Text(p.name)
        }, confirmButton = {
            TextButton({
                dialog = ""
                if (rename) vm.rename(p, name) else { vm.remove(p); go(Page.Projects) }
            }, enabled = !rename || name.isNotBlank()) { Text(if (rename) tr("Save","Simpan") else tr("Delete","Hapus")) }
        }, dismissButton = { TextButton({ dialog = "" }) { Text(tr("Cancel","Batal")) } })
    }
}
