import dev.builderapp.tools.Toolchain
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.TemporaryFolder

class ToolTest {
    @get:Rule val dir = TemporaryFolder()
    @Test fun offlineAndCorrupt() {
        val tool = Toolchain(dir.root)
        assertThrows(IllegalStateException::class.java) { tool.install(true) {} }
        tool.file.writeText("incomplete")
        assertFalse(tool.verified())
        tool.remove()
        assertFalse(tool.file.exists())
    }
}
