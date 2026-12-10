package com.rebelmusic.app
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*
class AudioCoreTest {
    @Test fun presets(){assertTrue(audioPresets.size>=15);assertTrue(audioPresets.values.all{it.size==10 && it.all{v->v in -12..12}})}
    @Test fun gainAndHeadroom(){assertEquals(1.995262,dbGain(6.0),0.00001);assertEquals(-4.0,selectedGain("Album",-4.0,null),0.0);assertEquals(0.0,selectedGain("Track",Double.NaN,null),0.0);assertTrue(safeGain(AudioSettings(bands=List(10){3}),4.0)<=dbGain(-30.0))}
    @Test fun clippingAndBalance(){assertEquals(32767.toShort(),pcm16(2.0));assertEquals((-32768).toShort(),pcm16(-2.0));assertEquals(0.0,balanceGain(100,0),0.0);assertEquals(0.0,balanceGain(-100,1),0.0)}
    @Test fun peakingFilter(){val f=PeakFilter(48000,1000,6);var input=0.0;var output=0.0;repeat(48000){i->val x=.1*sin(2*PI*1000*i/48000);val y=f.process(x);assertTrue(y.isFinite());if(i>24000){input+=x*x;output+=y*y}};assertEquals(dbGain(6.0),sqrt(output/input),0.01)}
    @Test fun flatFilter(){val f=PeakFilter(44100,1000,0);repeat(512){val x=sin(it.toDouble());assertEquals(x,f.process(x),1e-10)}}
    @Test fun lyrics(){assertEquals(listOf(LyricLine(1000,"A"),LyricLine(2500,"B"),LyricLine(60030,"B")),parseLrc("[00:02.5][01:00.03]B\n[00:01]A"));assertTrue(parseLrc("plain text").isEmpty())}
    @Test fun bufferOrdering(){listOf("Low latency","Balanced","Maximum stability").forEach{val b=bufferPreset(it);assertTrue(b[0]<=b[1] && b[2]<=b[0] && b[3]<=b[0])}}
}
