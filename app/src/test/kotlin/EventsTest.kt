package dev.builderapp

import org.junit.Assert.*
import org.junit.Test

class EventsTest {
    @Test fun onlyKnownEventsChangePhase() {
        assertEquals(Phase.Compile, eventPhase("> Task :compileKotlin"))
        assertEquals(Phase.Package, eventPhase("AndroidManifest.xml"))
        assertEquals(Phase.Sign, eventPhase("APK Signature Scheme v2"))
        assertEquals(Phase.Verify, eventPhase("ApkVerifier"))
        assertNull(eventPhase("> Task :compileKotlin FAILED"))
        assertNull(eventPhase("BUILD SUCCESSFUL"))
    }

    @Test fun repeatedPollsDoNotDuplicateLines() {
        val stream = Transcript("Pocket")
        val first = stream.update("waiting")
        assertEquals(first, stream.update("waiting"))
        assertTrue(stream.update("waiting\ncompiling").startsWith(first + "\n"))
        val replacement = stream.update("gradle")
        assertFalse("waiting" in replacement)
        assertTrue(replacement.endsWith("gradle"))
    }
}
