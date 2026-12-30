package dev.builderapp.engine

import java.io.ByteArrayOutputStream

// Android binary XML subset for the fixed launcher activity. All strings are UTF-16LE.
private class Buffer : ByteArrayOutputStream() {
    fun short(n: Int) { write(n); write(n ushr 8) }
    fun ints(vararg values: Int) = values.forEach { short(it); short(it ushr 16) }
    fun chunk(type: Int, header: Int, block: Buffer.() -> Unit) {
        val content = Buffer().apply(block)
        short(type)
        short(header)
        ints(content.size() + 8)
        content.writeTo(this)
    }
}

internal const val PACKAGE = "dev.builderapp.hello"

internal fun manifest(activity: String): ByteArray {
    val pool = mutableListOf("label", "name", "exported", "minSdkVersion", "versionCode", "targetSdkVersion")
    fun id(value: String): Int {
        if (value !in pool) pool.add(value)
        return pool.indexOf(value)
    }
    val ns = id("http://schemas.android.com/apk/res/android")
    val prefix = id("android")
    val nodes = Buffer()
    fun node(type: Int, body: Buffer.() -> Unit) = nodes.chunk(type, 16) {
        ints(1, -1)
        body()
    }
    fun tag(name: String, vararg attrs: Pair<String, Any>, children: () -> Unit = {}) {
        node(0x102) {
            ints(-1, id(name))
            short(20); short(20); short(attrs.size); short(0); short(0); short(0)
            for ((key, value) in attrs) {
                ints(if (key == "package") -1 else ns, id(key))
                when (value) {
                    is String -> ints(id(value), 0x03000008, id(value))
                    is Int -> ints(-1, 0x10000008, value)
                    is Boolean -> ints(-1, 0x12000008, if (value) -1 else 0)
                }
            }
        }
        children()
        node(0x103) { ints(-1, id(name)) }
    }
    node(0x100) { ints(prefix, ns) }
    tag("manifest", "versionCode" to 1, "package" to PACKAGE) {
        tag("uses-sdk", "minSdkVersion" to 26, "targetSdkVersion" to 35)
        tag("application", "label" to activity) {
            tag("activity", "name" to "$PACKAGE.$activity", "exported" to true) {
                tag("intent-filter") {
                    tag("action", "name" to "android.intent.action.MAIN")
                    tag("category", "name" to "android.intent.category.LAUNCHER")
                }
            }
        }
    }
    node(0x101) { ints(prefix, ns) }
    return Buffer().apply {
        chunk(3, 8) {
            chunk(1, 28) {
                ints(pool.size, 0, 0, 28 + 4 * pool.size, 0)
                val strings = Buffer()
                for (s in pool) {
                    ints(strings.size())
                    strings.short(s.length)
                    strings.write(s.toByteArray(Charsets.UTF_16LE))
                    strings.short(0)
                }
                strings.writeTo(this)
                while (size() % 4 != 0) write(0)
            }
            chunk(0x180, 8) { ints(0x1010001, 0x1010003, 0x1010010, 0x101020c, 0x101021b, 0x1010270) }
            nodes.writeTo(this)
        }
    }.toByteArray()
}
