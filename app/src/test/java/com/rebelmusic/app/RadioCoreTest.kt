package com.rebelmusic.app
import org.junit.Assert.*
import org.junit.Test
class RadioCoreTest {
    private val song=Song("a","A","Artist","Album",null,180,"flac",1000,1,year=1990,genre="Rock",starred=true,rating=5,playCount=1)
    @Test fun filtersAndDedup(){val s=Station("x","X",RadioKind.CUSTOM,genre="Rock",decade=1990,minRating=4,favoritesOnly=true);assertEquals(listOf(song),radioSelection(s,listOf(song,song,song.copy(id="b",year=2000)),emptySet(),emptySet()));assertTrue(radioSelection(s,listOf(song),setOf("a"),emptySet()).isEmpty())}
    @Test fun forgottenHistory(){val s=defaultStations.first{it.kind==RadioKind.FORGOTTEN};assertTrue(radioSelection(s,listOf(song),emptySet(),setOf("a")).isEmpty())}
    @Test fun wholeAlbum(){assertEquals(listOf("a","b"),albumSelection(listOf(song.copy(id="b",disc=2),song),emptySet()).map{it.id})}
}
