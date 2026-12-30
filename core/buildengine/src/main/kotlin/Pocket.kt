package dev.builderapp.engine

import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

object Pocket {
    const val SOURCE = "src/main/kotlin/MainActivity.kt"
    const val MAX_APK = 16 * 1024 * 1024
    val fixed = listOf("settings.gradle", "build.gradle", "gradle/verification-metadata.xml",
        "src/main/AndroidManifest.xml", "src/main/res/values/strings.xml")

    // No files from the import other than Kotlin source ever reach Termux.
    fun source(module: File, template: (String) -> ByteArray): ByteArray {
        for (name in fixed) {
            val file = File(module, name)
            val expected = template(name)
            require(file.isFile && file.length() == expected.size.toLong() &&
                file.readBytes().contentEquals(expected)) {
                "Unsupported Gradle recipe. Restore Pocket's $name or import sample-projects/pocket."
            }
        }
        val extra = module.resolve("src").walkTopDown().filter { it.isFile }
            .map { it.relativeTo(module).invariantSeparatorsPath }.firstOrNull { it !in fixed && it != SOURCE }
        require(extra == null) { "Unsupported input $extra. Pocket accepts one Kotlin file." }
        val file = File(module, SOURCE)
        require(file.isFile && file.length() in 1..65536) { "Expected $SOURCE (1–65536 bytes)." }
        return file.readBytes()
    }

    fun verify(file: File, expectedHash: String) {
        require(file.length() in 1..MAX_APK.toLong()) { "Missing or oversized APK" }
        val hash = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { stream ->
            val bytes = ByteArray(65536)
            while (true) {
                val count = stream.read(bytes)
                if (count < 0) break
                hash.update(bytes, 0, count)
            }
        }
        check(hash.digest().joinToString("") { "%02x".format(it) } == expectedHash) {
            "APK transfer checksum mismatch. Restart the local worker."
        }
        ZipFile(file).use { zip ->
            val required = mutableSetOf("AndroidManifest.xml", "classes.dex", "resources.arsc")
            for (entry in zip.entries()) {
                require(required.remove(entry.name) && entry.method == ZipEntry.STORED &&
                    entry.size in 1..MAX_APK.toLong()) { "Unexpected APK entry: ${entry.name}" }
            }
            require(required.isEmpty()) { "Missing APK entries: $required" }
        }
    }
}
