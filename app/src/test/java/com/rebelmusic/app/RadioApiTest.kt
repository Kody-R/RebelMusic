package com.rebelmusic.app
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test
class RadioApiTest {
    private fun api(s:MockWebServer)=NavidromeApi(ServerConfig(s.url("/").toString(),"",false,"user","secret",failover=false))
    @Test fun randomFiltered()=runBlocking { MockWebServer().use{s->s.start();s.enqueue(MockResponse().setBody("""{"subsonic-response":{"status":"ok","randomSongs":{"song":[{"id":"t","title":"Track","year":1996,"genre":"Rock","playCount":0}]}}}"""));val tracks=api(s).randomSongs("Rock",1990);assertEquals(1,tracks.size);assertEquals(0,tracks[0].playCount!!);val url=s.takeRequest().requestUrl!!;assertTrue(url.encodedPath.endsWith("getRandomSongs.view"));assertEquals("Rock",url.queryParameter("genre"));assertEquals("1990",url.queryParameter("fromYear"));assertEquals("1999",url.queryParameter("toYear"))} }
    @Test fun internetStationsRejectInvalidUrl()=runBlocking { MockWebServer().use{s->s.start();s.enqueue(MockResponse().setBody("""{"subsonic-response":{"status":"ok","internetRadioStations":{"internetRadioStation":[{"id":"r","name":"FM","streamUrl":"https://example.org/live"},{"id":"bad","name":"Bad","streamUrl":"file:///tmp/a"}]}}}"""));assertEquals(listOf(InternetStation("r","FM","https://example.org/live")),api(s).internetStations());assertTrue(s.takeRequest().path!!.contains("getInternetRadioStations.view"))} }
}
