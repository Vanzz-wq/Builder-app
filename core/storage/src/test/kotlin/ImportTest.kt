import dev.builderapp.io.*
import java.io.*
import java.util.zip.*
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.TemporaryFolder

class ImportTest {
    @get:Rule val dir = TemporaryFolder()
    @Test fun unsafePaths() {
        for (name in listOf("../escape", "/root", "a/../b", "a\\b", "x//y")) {
            val bytes = ByteArrayOutputStream()
            ZipOutputStream(bytes).use { it.putNextEntry(ZipEntry(name)) }
            assertThrows(IllegalArgumentException::class.java) {
                unpack(bytes.toByteArray().inputStream(), dir.newFolder())
            }
        }
    }
    @Test fun limit() {
        assertThrows(IllegalArgumentException::class.java) {
            Limits(dir.newFolder(), 3).entry("test", false) { "1234".byteInputStream() }
        }
    }
    @Test fun roundTrip() {
        val root = dir.newFolder()
        File(root, "app").mkdir()
        File(root, "app/build.gradle.kts").writeText("id(\"com.android.application\")\nnamespace = \"dev.test\"")
        val bytes = ByteArrayOutputStream()
        export(root, bytes)
        val copy = dir.newFolder()
        unpack(bytes.toByteArray().inputStream(), copy)
        assertEquals("dev.test", inspect(copy).single().namespace)
    }
}
