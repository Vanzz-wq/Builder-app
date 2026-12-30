package dev.builderapp

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import dev.builderapp.engine.Pocket
import dev.builderapp.engine.signDebug
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.OutputStream
import java.util.UUID

/** A per-request SAF grant. No RUN_COMMAND permission, ports or shared storage. */
class TermuxBridge(private val app: Context, uri: Uri) {
    private val folder: DocumentFile

    init {
        require(uri.authority == "com.termux.documents" &&
            app.packageManager.resolveContentProvider("com.termux.documents", 0)?.packageName == "com.termux" &&
            DocumentsContract.getTreeDocumentId(uri).endsWith("/files/home/BuilderApp")) {
            "Select Termux → BuilderApp, not Downloads or the Termux home directory."
        }
        folder = requireNotNull(DocumentFile.fromTreeUri(app, uri))
    }

    private fun copy(doc: DocumentFile, out: OutputStream, limit: Int) {
        requireNotNull(app.contentResolver.openInputStream(doc.uri)).use { input ->
            val buffer = ByteArray(32768)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= limit) { "Worker response exceeds $limit bytes" }
                out.write(buffer, 0, count)
            }
        }
    }

    private fun text(doc: DocumentFile): String {
        val bytes = java.io.ByteArrayOutputStream()
        copy(doc, bytes, 32768)
        return bytes.toString("UTF-8")
    }

    fun diagnostics(): String {
        val ready = folder.findFile("ready")?.let { text(it) }.orEmpty()
        val stamp = ready.substringBefore('\n').toLongOrNull() ?: 0
        check(System.currentTimeMillis() / 1000 - stamp in 0..10 &&
            ready.substringAfter('\n').startsWith("ARM64 Android · Pocket v2")) {
            "Worker missing, busy or stale. In Termux run python tools/termux/worker.py serve and keep it open."
        }
        return ready.substringAfter('\n')
    }

    private fun create(name: String): DocumentFile {
        val doc = checkNotNull(folder.createFile("application/octet-stream", name)) {
            "Termux folder is not writable. Select it again."
        }
        check(doc.name == name)
        return doc
    }

    suspend fun compile(source: ByteArray, output: File, log: (String) -> Unit) {
        log(diagnostics())
        val job = UUID.randomUUID().toString()
        val unsigned = File.createTempFile("pocket", ".apk", app.cacheDir)
        var finished = false
        try {
            val input = create("$job.kt")
            requireNotNull(app.contentResolver.openOutputStream(input.uri, "wt")).use { it.write(source) }
            currentCoroutineContext().ensureActive()
            create("$job.request")
            log("Waiting for Termux…")
            var polls = 0
            while (true) {
                delay(1000)
                val docs = folder.listFiles().associateBy { it.name }
                docs["$job.log"]?.let { log(text(it)) }
                if (docs.containsKey("$job.error")) {
                    finished = true
                    error("Worker failed. See the Gradle output above.")
                }
                val result = docs["$job.ok"]
                if (result != null) {
                    finished = true
                    val apk = checkNotNull(folder.findFile("$job.apk")) { "Worker output disappeared" }
                    unsigned.outputStream().use { copy(apk, it, Pocket.MAX_APK) }
                    Pocket.verify(unsigned, text(result))
                    break
                }
                if (++polls > 20 && docs.containsKey("$job.request")) {
                    error("Worker did not accept the job. Restart Termux and check battery restrictions.")
                }
            }
            val info = app.packageManager.getPackageArchiveInfo(unsigned.path,
                PackageManager.GET_PERMISSIONS or PackageManager.GET_ACTIVITIES)
            check(info?.packageName == "dev.builderapp.pocket" &&
                info.requestedPermissions.isNullOrEmpty() &&
                info.activities?.singleOrNull()?.name == "dev.builderapp.pocket.MainActivity") {
                "Unexpected package, activity or permissions. Refusing to sign."
            }
            val context = currentCoroutineContext()
            val compilerLog = text(requireNotNull(folder.findFile("$job.log")))
            val stages = StringBuilder(compilerLog)
            context.ensureActive()
            signDebug(unsigned, output, sampleKey("builderapp-pocket")) {
                context.ensureActive()
                log(stages.append('\n').append(it).toString())
            }
        } finally {
            unsigned.delete()
            runCatching {
                if (!finished && folder.findFile("$job.running") != null) create("$job.cancel")
                for (suffix in listOf("request", "kt", "log", "ok", "error", "apk")) {
                    folder.findFile("$job.$suffix")?.delete()
                }
            }
        }
    }
}
