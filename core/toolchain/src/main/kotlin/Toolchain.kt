package dev.builderapp.tools

import java.io.File
import java.net.URL
import java.security.MessageDigest
import java.nio.file.Files
import java.nio.file.StandardCopyOption.*
import javax.net.ssl.HttpsURLConnection

// Store as inert data only. Never load dex or run a downloaded executable.
class Toolchain(private val directory: File) {
    val version = "8.9.35"
    val size = 18012736L
    val digest = "204b2fc2b0f4e888dc0ef748b58090def1bf4185068d36abbb94841dbc7107a8"
    val file = File(directory, "r8-$version.jar")
    fun verified(candidate: File = file): Boolean {
        if (candidate.length() != size) return false
        val hash = MessageDigest.getInstance("SHA-256")
        candidate.inputStream().use {
            val buffer = ByteArray(65536)
            while (true) {
                val n = it.read(buffer)
                if (n < 0) break
                hash.update(buffer, 0, n)
            }
        }
        return hash.digest().joinToString("") { "%02x".format(it) } == digest
    }

    fun install(offline: Boolean, progress: (Float) -> Unit) {
        check(!offline)
        val url = "https://dl.google.com/dl/android/maven2/com/android/tools/r8/$version/r8-$version.jar"
        val connection = URL(url).openConnection() as HttpsURLConnection
        connection.connectTimeout = 15000
        connection.readTimeout = 20000
        connection.instanceFollowRedirects = false
        directory.mkdirs()
        val temp = File.createTempFile("r8-", ".part", directory)
        try {
            check(connection.responseCode == 200)
            connection.inputStream.use { input ->
                temp.outputStream().use { output ->
                    val bytes = ByteArray(65536)
                    var received = 0L
                    while (true) {
                        val n = input.read(bytes)
                        if (n < 0) break
                        received += n
                        check(received <= size)
                        output.write(bytes, 0, n)
                        progress(received.toFloat() / size)
                    }
                }
            }
            check(verified(temp)) { "SHA-256 mismatch" }
            Files.move(temp.toPath(), file.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
        } finally {
            connection.disconnect()
            temp.delete()
        }
    }

    fun remove() {
        directory.listFiles()?.filter { it.name.startsWith("r8-") }?.forEach { check(it.delete()) }
    }
}
