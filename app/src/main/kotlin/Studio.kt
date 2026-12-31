package dev.builderapp

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.datastore.preferences.core.*
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import dev.builderapp.engine.compileSample
import dev.builderapp.engine.Pocket
import dev.builderapp.io.*
import dev.builderapp.tools.Toolchain
import java.io.File
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class Studio(private val app: Application, private val saved: SavedStateHandle) : AndroidViewModel(app) {
    private val db = Room.databaseBuilder(app, LocalData::class.java, "local.db").build()
    private val library = db.library()
    val projects = library.projects()
    val history = library.history()
    val settings = app.preferences.data
    val tools = Toolchain(File(app.noBackupFilesDir, "tools"))
    val usage = MutableStateFlow(0L)
    val hardware = MutableStateFlow(app.device())
    val selected = MutableStateFlow<Project?>(null)
    val modules = MutableStateFlow(emptyList<Module>())
    val message = MutableStateFlow("")
    val progress = MutableStateFlow(0f)
    val started = MutableStateFlow(0L)
    val verified = MutableStateFlow<Boolean?>(null)
    val busy = MutableStateFlow(false)
    val failures = MutableStateFlow<Map<String, String>>(emptyMap())
    val console = MutableStateFlow("")
    val phase = MutableStateFlow(Phase.Prepare)
    val result = MutableStateFlow("")
    val worker = MutableStateFlow("")
    val downloading = MutableStateFlow(false)

    private fun inspectModules(project: Project, found: List<Module>) {
        failures.value = found.mapNotNull { module ->
            try {
                Pocket.source(root(project).resolve(module.path)) { path ->
                    app.assets.open("pocket/$path").use { it.readBytes() }
                }
                null
            } catch (error: IllegalArgumentException) {
                module.path to error.message.orEmpty()
            }
        }.toMap()
    }

    fun language(project: Project): String {
        val extensions = root(project).walkTopDown().filter { it.isFile }.map { it.extension }.toSet()
        return listOfNotNull("Kotlin".takeIf { "kt" in extensions },
            "Java".takeIf { "java" in extensions }).joinToString(" + ")
    }

    fun newPocket() = work {
        val project = Project(UUID.randomUUID().toString(), "Pocket", System.currentTimeMillis())
        val dir = root(project)
        try {
            for (file in Pocket.fixed + Pocket.SOURCE) {
                val target = dir.resolve(file)
                target.parentFile!!.mkdirs()
                app.assets.open("pocket/$file").use { input -> target.outputStream().use { input.copyTo(it) } }
            }
            val found = inspect(dir)
            inspectModules(project, found)
            library.save(project)
            modules.value = found
            selected.value = project
        } catch (e: Exception) {
            dir.deleteRecursively()
            throw e
        }
    }

    fun saveLog(uri: Uri, text: String) = work {
        requireNotNull(app.contentResolver.openOutputStream(uri, "wt")).bufferedWriter().use { it.write(text) }
    }

    private var job: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) { refreshUsage(); verified.value = tools.verified() }
        // Only retain the private row ID. Reinspect files after process recreation.
        saved.get<String>("project")?.let { id ->
            work { select(projects.first().find { it.id == id }) }
        }
        viewModelScope.launch {
            selected.dropWhile { it == null }.collect { saved["project"] = it?.id }
        }
    }

    private fun refreshUsage() {
        usage.value = listOf(app.filesDir, app.noBackupFilesDir).sumOf { dir ->
            dir.walk().filter { it.isFile }.sumOf { it.length() }
        }
    }

    fun set(key: String, value: String) {
        viewModelScope.launch { app.preferences.edit { it[stringPreferencesKey(key)] = value } }
    }

    fun work(task: suspend () -> Unit) {
        if (busy.value) return
        busy.value = true
        progress.value = 0f
        message.value = ""
        job = viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { task(); refreshUsage() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message.value = e.javaClass.simpleName + " · " + (e.message ?: "")
            } finally {
                started.value = 0L
                hardware.value = app.device()
                downloading.value = false
                busy.value = false
            }
        }
    }

    fun cancel() = job?.cancel()
    fun root(project: Project) = File(app.filesDir, "projects/" + project.id)
    fun apk(id: String) = File(app.filesDir, "artifacts/$id.apk")

    fun open(project: Project?) = work { select(project) }

    private fun select(project: Project?) {
        val found = project?.let { inspect(root(it)) }.orEmpty()
        if (project != null) inspectModules(project, found)
        modules.value = found
        selected.value = project
    }

    fun rename(project: Project, name: String) = work {
        require(name.isNotBlank() && name.length <= 80)
        val renamed = project.copy(name = name.trim(), updated = System.currentTimeMillis())
        library.save(renamed)
        if (selected.value?.id == project.id) selected.value = renamed
    }

    fun remove(project: Project) = work {
        check(root(project).deleteRecursively())
        library.delete(project)
        if (selected.value?.id == project.id) {
            selected.value = null
            modules.value = emptyList()
        }
    }

    fun remove(run: Run) = work {
        val file = apk(run.id)
        if (file.exists()) check(file.delete())
        library.delete(run)
    }

    private fun copyTree(tree: DocumentFile, limits: Limits, prefix: String = "") {
        for (child in tree.listFiles()) {
            val name = requireNotNull(child.name)
            require('/' !in name)
            val path = prefix + name
            if (child.isDirectory) {
                limits.entry(path, true) { error("Directory") }
                copyTree(child, limits, "$path/")
            } else {
                requireNotNull(app.contentResolver.openInputStream(child.uri)).use { input ->
                    limits.entry(path, false) { input }
                }
            }
        }
    }

    fun import(uri: Uri, folder: Boolean) = work {
        val doc = requireNotNull(if (folder) DocumentFile.fromTreeUri(app, uri)
            else DocumentFile.fromSingleUri(app, uri))
        val project = Project(UUID.randomUUID().toString(), (doc.name ?: "Android").take(80),
            System.currentTimeMillis())
        val dir = root(project)
        check(dir.mkdirs())
        try {
            if (folder) copyTree(doc, Limits(dir))
            else requireNotNull(app.contentResolver.openInputStream(uri)).use { unpack(it, dir) }
            val found = inspect(dir)
            require(found.isNotEmpty()) { "No Android Gradle module found." }
            inspectModules(project, found)
            library.save(project)
            selected.value = project
            modules.value = found
        } catch (e: Exception) {
            dir.deleteRecursively()
            throw e
        }
    }

    fun exportTo(uri: Uri, id: String, artifact: Boolean) = work {
        requireNotNull(app.contentResolver.openOutputStream(uri, "wt")).use { out ->
            if (artifact) apk(id).inputStream().use { it.copyTo(out) }
            else export(File(app.filesDir, "projects/$id"), out)
        }
    }

    fun clearCache() = work { tools.remove(); verified.value = false }

    fun install() = work {
        val context = currentCoroutineContext()
        downloading.value = true
        tools.install(settings.first()[stringPreferencesKey("online")] != "yes") {
            context.ensureActive()
            progress.value = it
        }
        verified.value = tools.verified()
    }

    fun exportPocket(uri: Uri) = work {
        val stream = requireNotNull(app.contentResolver.openOutputStream(uri, "wt"))
        java.util.zip.ZipOutputStream(stream.buffered()).use { zip ->
            for (file in Pocket.fixed + Pocket.SOURCE) {
                zip.putNextEntry(java.util.zip.ZipEntry(file))
                app.assets.open("pocket/$file").use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    fun diagnose(uri: Uri) = work {
        worker.value = ""
        worker.value = TermuxBridge(app, uri).diagnostics()
    }

    fun buildPocket(uri: Uri, module: Module) = work {
        val project = requireNotNull(selected.value)
        check(module in modules.value)
        val id = UUID.randomUUID().toString()
        val output = apk(id)
        output.parentFile!!.mkdirs()
        val start = SystemClock.elapsedRealtime()
        result.value = ""
        phase.value = Phase.Prepare
        console.value = ""
        started.value = start
        val title = "Pocket · " + project.name + " / " + module.path
        val events = Transcript(title)
        var snapshot = ""
        var complete = false
        try {
            check(app.device().pocketBlocker(false) == null) {
                "Requires ARM64, 1 GiB free storage and 1.5 GiB available RAM."
            }
            val source = Pocket.source(root(project).resolve(module.path)) { name ->
                app.assets.open("pocket/$name").use { it.readBytes() }
            }
            withTimeout(660000) {
                TermuxBridge(app, uri).compile(source, output) { update ->
                    snapshot = update
                    update.lineSequence().mapNotNull(::eventPhase).lastOrNull()?.let { phase.value = it }
                    console.value = events.update(update)
                }
            }
            complete = true
        } catch (e: Exception) {
            snapshot += "\n" + when (e) {
                is TimeoutCancellationException -> "Worker timed out. Check Termux for Android process termination."
                is CancellationException -> "Cancelled"
                else -> "App error: $e"
            }
        } catch (e: LinkageError) {
            snapshot += "\nUnsupported runtime: $e"
        } finally {
            if (!complete) output.delete()
            console.value = events.update(snapshot)
            withContext(NonCancellable) {
                library.record(Run(id, System.currentTimeMillis(), SystemClock.elapsedRealtime() - start,
                    console.value, complete))
                result.value = id
            }
        }
    }

    fun build(release: Boolean, reserve: Int, literal: String) = work {
        val device = app.device()
        check(device.blocker(selected.value != null, release, reserve) == null)
        val id = UUID.randomUUID().toString()
        val output = apk(id)
        output.parentFile!!.mkdirs()
        val start = SystemClock.elapsedRealtime()
        result.value = ""
        phase.value = Phase.Prepare
        console.value = ""
        started.value = start
        val events = Transcript("Hello")
        val log = StringBuilder()
        var complete = false
        try {
            withTimeout(60000) {
                val source = app.assets.open("hello/main.builder").bufferedReader().use { it.readText() }
                val program = if (literal.isBlank()) source else source.substringBefore('\n') + "\ntext " + literal
                compileSample(program, output, sampleKey()) { stage ->
                    ensureActive()
                    log.appendLine(stage)
                    eventPhase(stage)?.let { phase.value = it }
                    console.value = events.update(log.toString())
                }
                ensureActive()
                complete = true
            }
        } catch (e: LinkageError) {
            log.appendLine("Unsupported Android runtime: $e")
        } catch (e: Exception) {
            log.appendLine(if (e is CancellationException && e !is TimeoutCancellationException) "Cancelled" else "App error: $e")
        } finally {
            if (!complete) output.delete()
            console.value = events.update(log.toString())
            withContext(NonCancellable) {
                library.record(Run(id, System.currentTimeMillis(), SystemClock.elapsedRealtime() - start,
                    console.value, complete))
                result.value = id
            }
        }
    }

    override fun onCleared() { db.close() }
}
