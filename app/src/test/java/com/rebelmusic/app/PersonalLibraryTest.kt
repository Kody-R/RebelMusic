package com.rebelmusic.app

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files

class PersonalLibraryTest {
    private fun api(s:MockWebServer, cache:MetadataCache?=null)=NavidromeApi(ServerConfig(s.url("/").toString(),"",false,"user","password",failover=false),cache=cache)
    private fun reply(json:String="")=MockResponse().setBody("""{"subsonic-response":{"status":"ok"$json}}""")
    @Test fun playlistCRUD()=runBlocking { MockWebServer().use { s->s.start();repeat(5){s.enqueue(reply())};val a=api(s);a.createPlaylist("Road & Trip");a.renamePlaylist("p","New");a.addToPlaylist("p","s");a.removeFromPlaylist("p",2);a.deletePlaylist("p");val q=(1..5).map{s.takeRequest().requestUrl!!};assertEquals("Road & Trip",q[0].queryParameter("name"));assertEquals("p",q[1].queryParameter("playlistId"));assertEquals("s",q[2].queryParameter("songIdToAdd"));assertEquals("2",q[3].queryParameter("songIndexToRemove"));assertEquals("p",q[4].queryParameter("id")) } }
    @Test fun starredAndRating()=runBlocking { MockWebServer().use { s->s.start();repeat(3){s.enqueue(reply())};val a=api(s);a.star("a","album",true);a.star("s","song",false);a.rate("a",5);assertEquals("a",s.takeRequest().requestUrl!!.queryParameter("albumId"));assertTrue(s.takeRequest().path!!.contains("unstar.view"));assertEquals("5",s.takeRequest().requestUrl!!.queryParameter("rating")) } }
    @Test fun decadeAndMultidisc()=runBlocking {MockWebServer().use{s->s.start();s.enqueue(reply(",\"albumList2\":{\"album\":[]}"));s.enqueue(reply(",\"album\":{\"id\":\"a\",\"song\":[{\"id\":\"s\",\"discNumber\":2,\"track\":1,\"userRating\":4,\"starred\":\"2025-01-01\"}]}"));val a=api(s);a.decade(1990,48);val q=s.takeRequest().requestUrl!!;assertEquals("1990",q.queryParameter("fromYear"));assertEquals("1999",q.queryParameter("toYear"));assertEquals("48",q.queryParameter("offset"));val song=a.album("a").songs.single();assertEquals(2,song.disc);assertEquals(4,song.rating);assertTrue(song.starred)}}
    @Test fun metadataCacheRoundtrip(){val dir=Files.createTempDirectory("rm-cache").toFile();try{val c=MetadataCache(dir);c.put("key",JSONObject().put("status","ok"));assertEquals("ok",c.get("key")!!.getString("status"));assertNull(c.get("other"));c.clear();assertNull(c.get("key"))}finally{dir.deleteRecursively()}}
    @Test fun playlistEntriesPreserveDuplicates()=runBlocking{MockWebServer().use{s->s.start();s.enqueue(reply(",\"playlist\":{\"entry\":[{\"id\":\"s\"},{\"id\":\"s\"}]}"));assertEquals(listOf("s","s"),api(s).playlist("p").songs.map{it.id})}}
}
