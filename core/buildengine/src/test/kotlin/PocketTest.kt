import dev.builderapp.engine.Pocket
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class PocketTest {
    @get:Rule val temp = TemporaryFolder()
    private val recipe = File("../../sample-projects/pocket")

    private fun template(path: String) = recipe.resolve(path).readBytes()

    private fun project(): File {
        val root = temp.newFolder()
        (Pocket.fixed + Pocket.SOURCE).forEach { recipe.resolve(it).copyTo(root.resolve(it)) }
        return root
    }

    @Test fun archiveImportFindsPocket() {
        val zip = java.io.ByteArrayOutputStream()
        dev.builderapp.io.export(project(), zip)
        val imported = temp.newFolder()
        dev.builderapp.io.unpack(zip.toByteArray().inputStream(), imported)
        val module = dev.builderapp.io.inspect(imported).single()
        assertEquals("dev.builderapp.pocket", module.namespace)
        assertArrayEquals(template(Pocket.SOURCE), Pocket.source(imported.resolve(module.path), ::template))
    }

    @Test fun changedSourceIsForwarded() {
        val root = project()
        val changed = "package dev.builderapp.pocket\nclass Replacement"
        root.resolve(Pocket.SOURCE).writeText(changed)
        assertEquals(changed, Pocket.source(root, ::template).decodeToString())
    }

    @Test fun changedRecipeOrExtraSourceIsBlocked() {
        for (path in Pocket.fixed + "src/main/kotlin/Other.kt") {
            val root = project()
            root.resolve(path).appendText("unexpected")
            assertThrows(IllegalArgumentException::class.java) { Pocket.source(root, ::template) }
        }
    }

    @Test fun rejectsOversizedSource() {
        val root = project()
        root.resolve(Pocket.SOURCE).writeText("a".repeat(65537))
        assertThrows(IllegalArgumentException::class.java) { Pocket.source(root, ::template) }
    }

    @Test fun rejectsAlteredOrUnexpectedArtifact() {
        val apk = temp.newFile()
        ZipOutputStream(apk.outputStream()).use {
            it.putNextEntry(ZipEntry("unexpected"))
            it.write(0)
        }
        assertThrows(IllegalStateException::class.java) { Pocket.verify(apk, "bad") }
        val hash = MessageDigest.getInstance("SHA-256").digest(apk.readBytes()).joinToString("") { "%02x".format(it) }
        assertThrows(IllegalArgumentException::class.java) { Pocket.verify(apk, hash) }
    }
}
