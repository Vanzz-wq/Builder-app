import dev.builderapp.io.Limits
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.TemporaryFolder

class LimitsTest {
    @get:Rule val dir = TemporaryFolder()

    @Test fun rejectsDuplicatesAndDepth() {
        val limits = Limits(dir.root)
        limits.entry("src/Main.kt", false) { "original".byteInputStream() }
        assertThrows(IllegalArgumentException::class.java) {
            limits.entry("src/Main.kt", false) { "replacement".byteInputStream() }
        }
        assertEquals("original", dir.root.resolve("src/Main.kt").readText())
        assertThrows(IllegalArgumentException::class.java) {
            limits.entry("a/".repeat(32) + "x", false) { error("must not read") }
        }
    }
}
