package com.rebelmusic.app
import org.junit.Test
import org.junit.Assert.*
class PolishCoreTest {
    @Test fun dimensions(){assertTrue(PlayerFace.entries.all{polishSpec(it).radius in 10..28});assertEquals(7,PlayerFace.entries.count{polishSpec(it).equipment})}
    @Test fun progress(){assertEquals(0f,progressFraction(1,0),0f);assertEquals(1f,progressFraction(200,100),0f);assertEquals(.5f,progressFraction(50,100),0f)}
    @Test fun spectrum(){assertEquals(0f,spectrumLevel(Float.NaN),0f);assertEquals(1f,spectrumLevel(3f),0f);assertEquals(0f,spectrumLevel(-1f),0f)}
}
