package com.rebelmusic.app
import org.junit.Test
import org.junit.Assert.*
class PremiumCoreTest {
 private val track=Song("1","Track","Artist","Album",null,120,"flac",900,1,year=1995,genre="Rock",rating=4)
 @Test fun spacing(){assertEquals(listOf("2","1"),spacedTracks(listOf(track,track.copy(id="2",artist="Other"),track.copy(id="3")),listOf("Artist"),1,3).map{it.id})}
 @Test fun strictRadio(){assertTrue(radioSelection(Station("s","S",RadioKind.CUSTOM,strictRecent=true),listOf(track),emptySet(),setOf("1")).isEmpty())}
 @Test fun rules(){val r=SmartRule("s","S",genre="Rock",minRating=5,matchAny=true);assertTrue(smartMatches(r,track));assertFalse(smartMatches(r.copy(matchAny=false),track))}
 @Test fun levels(){assertEquals(.5f,meterReading(2.0,.5,1.0,.5,2).rmsRight,0f);assertTrue(softLimit(5.0)<=1.0);assertEquals(60000L,scrobbleThreshold(120000))}
 @Test fun stationRoundTrip(){val s=Station("s","S",RadioKind.CUSTOM,"Rock, Jazz",artistSpacing=3,eqPreset="Rock",strictRecent=true);assertEquals(listOf(s),decodeStations(encodeStations(listOf(s))))}
}
