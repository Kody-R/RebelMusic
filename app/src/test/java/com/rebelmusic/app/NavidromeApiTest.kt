package com.rebelmusic.app
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test
class NavidromeApiTest {
    private fun api(s: MockWebServer, bitrate: Int = 0) = NavidromeApi(ServerConfig(s.url("/music").toString(),"",false,"test user","secret",bitrate))
    private fun body(inner: String) = MockResponse().setHeader("Content-Type","application/json").setBody("""{"subsonic-response":{"status":"ok",$inner}}""")
    @Test fun authenticatesWithoutPlainPassword() = runBlocking { MockWebServer().use { s -> s.start();s.enqueue(body("\"version\":\"1.16.1\"")); api(s).ping();val u=s.takeRequest().requestUrl!!;assertEquals("/music/rest/ping.view",u.encodedPath);assertEquals("test user",u.queryParameter("u"));assertEquals(authToken("secret",u.queryParameter("s")!!),u.queryParameter("t"));assertNull(u.queryParameter("p"));assertFalse(u.toString().contains("secret")) } }
    @Test fun parsesSongsAndEmptySearch() = runBlocking { MockWebServer().use { s -> s.start();s.enqueue(body(""""searchResult3":{"song":[{"id":"s1","title":"Track","duration":185,"bitRate":320}]}"""));s.enqueue(body(""""searchResult3":{}"""));val a=api(s);val result=a.search("test & track");assertEquals("Track",result.songs.single().title);assertEquals(185,result.songs.single().duration);assertEquals("test & track",s.takeRequest().requestUrl!!.queryParameter("query"));assertTrue(a.search("none").songs.isEmpty()) } }
    @Test fun handlesApiFailure() = runBlocking { MockWebServer().use { s -> s.start();s.enqueue(MockResponse().setBody("""{"subsonic-response":{"status":"failed","error":{"code":40,"message":"Wrong username or password"}}}"""));val e=runCatching{api(s).ping()}.exceptionOrNull();assertTrue(e is ApiException);assertTrue(e!!.message!!.contains("40")) } }
    @Test fun encodesStreamingQualityAndIds() { MockWebServer().use { s -> s.start();val raw=api(s).stream("a/b?c").toHttpUrl();assertEquals("raw",raw.queryParameter("format"));assertEquals("a/b?c",raw.queryParameter("id"));val capped=api(s,128).stream("s").toHttpUrl();assertEquals("128",capped.queryParameter("maxBitRate"));assertNull(capped.queryParameter("format")) } }
    @Test fun parsesAlbumsAndGenres() = runBlocking { MockWebServer().use { s -> s.start();s.enqueue(body(""""albumList2":{"album":[{"id":"a1","name":"Album","artist":"Artist","songCount":10}]}"""));s.enqueue(body(""""genres":{"genre":[{"value":"Jazz","songCount":8}]}"""));val a=api(s);assertEquals("Album",a.albums().single().title);assertEquals("Jazz",a.genres().single().name) } }
}
