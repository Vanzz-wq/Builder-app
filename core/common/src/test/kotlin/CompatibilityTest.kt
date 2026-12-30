import dev.builderapp.*
import org.junit.Test
import org.junit.Assert.*

class CompatibilityTest {
    @Test fun pocketAdmission() {
        val d = Device("arm64-v8a", 35, 2L shl 30, 2L shl 30)
        assertNull(d.pocketBlocker(false))
        assertEquals(Blocker.NO_RELEASE, d.pocketBlocker(true))
        assertEquals(Blocker.RESOURCES, d.copy(memory = 1L shl 30).pocketBlocker(false))
        assertEquals(Blocker.DEVICE, d.copy(abi = "x86_64").pocketBlocker(false))
    }
    @Test fun failClosed() {
        val d = Device("arm64-v8a", 26, 1L shl 30, 1L shl 30)
        assertNull(d.blocker(false, false, 64))
        assertEquals(Blocker.NO_SANDBOX, d.blocker(true, false, 64))
        assertEquals(Blocker.NO_RELEASE, d.blocker(false, true, 64))
        assertEquals(Blocker.DEVICE, d.copy(abi = "x86_64").blocker(false, false, 64))
        assertEquals(Blocker.RESOURCES, d.copy(memory = 1).blocker(false, false, 64))
    }
}
