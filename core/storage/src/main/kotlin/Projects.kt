package dev.builderapp.io

import java.io.*
import java.util.zip.*

fun unpack(input: InputStream, root: File) {
    val limits = Limits(root)
    ZipInputStream(input.buffered()).use { zip ->
        while (true) {
            val entry = zip.nextEntry ?: break
            limits.entry(entry.name, entry.isDirectory) { zip }
            if (entry.isDirectory) require(zip.read() == -1)
        }
    }
}

fun export(root: File, output: OutputStream) {
    ZipOutputStream(output.buffered()).use { zip ->
        root.walkTopDown().filter { it.isFile }.forEach { file ->
            zip.putNextEntry(ZipEntry(file.relativeTo(root).invariantSeparatorsPath))
            file.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
        }
    }
}

data class Module(val path: String, val namespace: String, val variants: List<String>)

// Static hints only. Never evaluate Gradle or follow project-defined paths.
fun inspect(root: File): List<Module> {
    val modules = mutableListOf<Module>()
    val namespace = Regex("""(?:applicationId|namespace)\s*+(?:=|\()?\s*+["']([\w.]{1,255})["']""")
    val manifestId = Regex("""\bpackage\s*+=\s*+["']([\w.]{1,255})["']""")
    for (script in root.walkTopDown().filter { it.isFile && it.name in setOf("build.gradle", "build.gradle.kts") }) {
        require(script.length() <= 512 * 1024 && modules.size < 64)
        val text = script.readText()
        val dir = script.parentFile!!
        val manifest = File(dir, "src/main/AndroidManifest.xml")
        if (manifest.isFile || "android.application" in text || "android.library" in text) {
            val packageName = namespace.find(text)?.groupValues?.get(1)
                ?: manifest.takeIf { it.isFile && it.length() <= 512 * 1024 }
                    ?.let { manifestId.find(it.readText())?.groupValues?.get(1) }
            val variants = if ("productFlavors" in text) emptyList() else listOf("debug", "release")
            modules += Module(dir.relativeTo(root).invariantSeparatorsPath.ifEmpty { "." },
                packageName ?: "?", variants)
        }
    }
    return modules
}
