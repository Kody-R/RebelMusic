package com.rebelmusic.app
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
class AudioApiTest {
    private fun api(s:MockWebServer)=NavidromeApi(ServerConfig(s.url("/").toString(),"",false,"user","secret",failover=false))
    @Test fun optionalAudioMetadata(){val song=parseSong(JSONObject("""{"id":"s","samplingRate":96000,"bitDepth":24,"albumId":"a","replayGain":{"trackGain":-5.4,"albumGain":-3.2}}"""));assertEquals(96000,song.sampleRate);assertEquals(24,song.bitDepth);assertEquals(-5.4,song.trackGain!!,0.001);assertEquals(-3.2,song.albumGain!!,0.001);assertEquals("a",song.albumId);assertNull(parseSong(JSONObject("""{"id":"s"}""")).trackGain)}
    @Test fun structuredLyrics()=runBlocking{MockWebServer().use{s->s.start();s.enqueue(MockResponse().setBody("""{"subsonic-response":{"status":"ok","lyricsList":{"structuredLyrics":[{"synced":true,"line":[{"start":500,"value":"First"},{"start":2000,"value":"Second"}]}]}}}"""));assertEquals(listOf(LyricLine(500,"First"),LyricLine(2000,"Second")),api(s).lyrics("track","A","T"));assertEquals("track",s.takeRequest().requestUrl!!.queryParameter("id"))}}
    @Test fun legacyLyricsFallback()=runBlocking{MockWebServer().use{s->s.start();s.enqueue(MockResponse().setBody("""{"subsonic-response":{"status":"failed","error":{"code":0}}}"""));s.enqueue(MockResponse().setBody("""{"subsonic-response":{"status":"ok","lyrics":{"value":"Plain lyric"}}}"""));assertEquals(listOf(LyricLine(null,"Plain lyric")),api(s).lyrics("track","A","T"));s.takeRequest();assertTrue(s.takeRequest().path!!.contains("getLyrics.view"))}}
    @Test fun forcedMp3Request(){MockWebServer().use{s->s.start();val a=NavidromeApi(api(s).config.copy(bitrate=192,forceMp3=true));val url=a.stream("song").toHttpUrl();assertEquals("mp3",url.queryParameter("format"));assertEquals("192",url.queryParameter("maxBitRate"))}}
}
