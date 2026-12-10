package com.rebelmusic.app
import org.junit.Assert.*
import org.junit.Test
class PlayerLayoutCoreTest {
    @Test fun durations(){assertEquals(18L,remainingSeconds(5000,2000,listOf(7,8)));assertNull(remainingSeconds(0,0,listOf(8)));assertNull(remainingSeconds(5000,2000,listOf(0)));assertEquals(0L,remainingSeconds(5000,9000,emptyList()))}
    @Test fun queueIndices(){assertEquals(listOf(3,4),nextTrackIndices(2,5));assertTrue(nextTrackIndices(4,5).isEmpty());assertEquals(listOf(0,1),nextTrackIndices(-1,5,2))}
    @Test fun tapeCounterWrap(){assertEquals("0042",tapeCounter(42000));assertEquals("0000",tapeCounter(-1));assertEquals("0000",tapeCounter(10000000))}
}
