package dev.builderapp.io

import java.io.File
import java.io.InputStream

class Limits(private val root: File, private val maxBytes: Long = 128L shl 20) {
    private val seen = mutableSetOf<String>()
    private var remaining = maxBytes

    fun entry(path: String, directory: Boolean, read: () -> InputStream) {
        val name = if (directory) path.removeSuffix("/") else path
        val parts = name.split('/')
        require(parts.size <= 32 && name.length <= 512 && parts.none {
            it.isBlank() || it == ".." || it == "." || '\\' in it || ':' in it || it.any(Char::isISOControl)
        }) { "Unsafe path" }
        require(seen.size < 4096 && seen.add(name)) { "Duplicate or excessive entries" }
        val dest = File(root, name)
        require(dest.canonicalPath.startsWith(root.canonicalPath + File.separator))
        if (directory) {
            check(dest.mkdirs() || dest.isDirectory)
            return
        }
        dest.parentFile!!.mkdirs()
        check(dest.createNewFile())
        dest.outputStream().buffered().use { out ->
            val source = read()
            val buffer = ByteArray(16384)
            while (true) {
                val count = source.read(buffer)
                if (count < 0) break
                remaining -= count
                require(remaining >= 0) { "Project exceeds limit" }
                out.write(buffer, 0, count)
            }
        }
    }
}
