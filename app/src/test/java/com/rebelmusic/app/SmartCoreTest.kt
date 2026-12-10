package com.rebelmusic.app
import org.junit.Test
import org.junit.Assert.*
class SmartCoreTest {
    private val track=Song("1","Track","Artist","Album",null,120,"flac",900,1,year=1995,genre="Rock",starred=true,rating=4,playCount=1)
    @Test fun combinedRules(){val r=SmartRule("a","A",query="artist",genre="Rock",fromYear=1990,toYear=1999,minRating=4,favoritesOnly=true,format="FLAC");assertTrue(smartMatches(r,track));assertFalse(smartMatches(r,track.copy(year=2000)));assertFalse(smartMatches(r,track.copy(starred=false)))}
    @Test fun deduplicateAndSort(){assertEquals(listOf("2"),smartResults(SmartRule("a","A",sort="Rating"),listOf(track,track,track.copy(id="2",rating=5)),1).map{it.id})}
    @Test fun periodAndRepeatCounts(){val e=ListenEvent("1","Track","Artist","Album",100);val s=listenSummary(listOf(e,e.copy(at=200),e.copy(id="2",at=50)),100);assertEquals(2,s.plays);assertEquals(1,s.uniqueTracks);assertEquals(listOf("Artist" to 2),s.topArtists)}
    @Test fun recommendations(){val e=ListenEvent("1","Track","Artist","Album",100);assertEquals(listOf("3","2"),recommendedSongs(listOf(track,track.copy(id="2",artist="Other"),track.copy(id="3")),listOf(e)).map{it.id})}
}
