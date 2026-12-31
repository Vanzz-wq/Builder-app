package dev.builderapp

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private data class Node(val name: String, val directory: Boolean, val size: Long)
private data class Listing(val nodes: List<Node> = emptyList(), val preview: String? = null, val limited: Boolean = false)

private fun readPath(root: File, path: String): Listing {
    val file = root.resolve(path).canonicalFile
    require(file.toPath().startsWith(root.canonicalFile.toPath()))
    if (file.isDirectory) return Listing(file.listFiles().orEmpty()
        .map { Node(it.name, it.isDirectory, it.length()) }
        .sortedWith(compareBy<Node> { !it.directory }.thenBy { it.name }))
    val preview = file.bufferedReader().use {
        val buffer = CharArray(32768)
        val n = it.read(buffer).coerceAtLeast(0)
        String(buffer, 0, n)
    }
    return Listing(preview = preview.takeUnless { '\u0000' in it }, limited = file.length() > 32768)
}

@Composable fun Files(vm: Studio) {
    val selected by vm.selected.collectAsStateWithLifecycle()
    val project = selected ?: return
    var path by rememberSaveable(project.id) { mutableStateOf("") }
    val listing by produceState<Listing?>(null, path, project.id) {
        value = null
        value = withContext(Dispatchers.IO) { runCatching { readPath(vm.root(project), path) }.getOrNull() }
    }
    val up = { path = path.substringBeforeLast('/', "") }
    BackHandler(path.isNotEmpty()) { up() }
    key(path) {
        LazyColumn(contentPadding = PaddingValues(bottom = 104.dp)) {
            item {
                Section(project.name, if (path.isEmpty()) null else tr("Up","Naik"), up)
                Text("/$path", style = code, modifier = Modifier.padding(bottom = 14.dp))
            }
            listing?.let { data ->
                val source = data.preview
                if (source != null) {
                    if (data.limited) item { Hint(tr("Limited preview","Pratinjau terbatas")) }
                    items(source.lines()) { SelectionContainer { Text(it, style = code) } }
                } else if (data.nodes.isEmpty()) item { Hint(tr("No preview","Tidak ada pratinjau")) }
                else items(data.nodes) { node ->
                    Entry(if (node.directory) Glyph.Folder else Glyph.Code, node.name,
                        if (node.directory) "" else bytes(node.size),
                        { path = if (path.isEmpty()) node.name else "$path/${node.name}" })
                }
            }
        }
    }
}
