package dev.builderapp

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.datastore.preferences.core.*
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import dev.builderapp.engine.compileSample
import dev.builderapp.io.*
import dev.builderapp.tools.Toolchain
import java.io.File
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class Studio(private val app: Application) : AndroidViewModel(app) {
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
    private var job: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) { refreshUsage() }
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
            } catch (e: Exception) {
                message.value = e.javaClass.simpleName + " · " + (e.message ?: "")
            } finally {
                started.value = 0L
                hardware.value = app.device()
                busy.value = false
            }
        }
    }

    fun cancel() = job?.cancel()
    fun root(project: Project) = File(app.filesDir, "projects/" + project.id)
    fun apk(id: String) = File(app.filesDir, "artifacts/$id.apk")

    fun open(project: Project?) = work {
        val found = project?.let { inspect(root(it)) }.orEmpty()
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
            require(found.isNotEmpty()) { "Android module?" }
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

    fun install() = work {
        val context = currentCoroutineContext()
        tools.install(settings.first()[stringPreferencesKey("online")] != "yes") {
            context.ensureActive()
            progress.value = it
        }
        verified.value = tools.verified()
    }

    fun build(release: Boolean, reserve: Int, literal: String) = work {
        val device = app.device()
        check(device.blocker(selected.value != null, release, reserve) == null)
        val id = UUID.randomUUID().toString()
        val output = apk(id)
        output.parentFile!!.mkdirs()
        val start = SystemClock.elapsedRealtime()
        started.value = start
        val log = StringBuilder()
        var complete = false
        try {
            withTimeout(60000) {
                val source = app.assets.open("hello/main.builder").bufferedReader().use { it.readText() }
                val program = if (literal.isBlank()) source else source.substringBefore('\n') + "\ntext " + literal
                compileSample(program, output, sampleKey()) { stage ->
                    ensureActive()
                    log.appendLine(stage)
                    message.value = log.toString()
                }
                ensureActive()
                complete = true
            }
        } catch (e: LinkageError) {
            log.appendLine("Unsupported Android runtime: $e")
        } catch (e: Exception) {
            log.appendLine(e.toString())
        } finally {
            if (!complete) output.delete()
            message.value = log.toString()
            withContext(NonCancellable) {
                library.record(Run(id, System.currentTimeMillis(), SystemClock.elapsedRealtime() - start,
                    log.toString(), complete))
            }
        }
    }

    override fun onCleared() { db.close() }
}
