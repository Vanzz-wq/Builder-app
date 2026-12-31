package dev.builderapp

import org.junit.Assert.*
import org.junit.Test

class DockTest {
    @Test fun velocityChangesSnapButNeverLeavesDock() {
        assertEquals(1, snapIndex(1.25f, 0f))
        assertEquals(2, snapIndex(1.25f, 5f))
        assertEquals(1, snapIndex(1.75f, -5f))
        assertEquals(3, snapIndex(3.1f, 999f))
        assertEquals(0, snapIndex(-.1f, -999f))
    }

    @Test fun magneticPullAndElasticEdges() {
        assertTrue(magneticPosition(.2f) < .2f)
        assertTrue(magneticPosition(.8f) > .8f)
        assertTrue(magneticPosition(-10f) in -.14f..0f)
        assertTrue(magneticPosition(10f) in 3f..3.14f)
    }
}
