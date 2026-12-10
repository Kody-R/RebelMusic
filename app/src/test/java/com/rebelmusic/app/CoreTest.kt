package com.rebelmusic.app
import org.junit.Test
import org.junit.Assert.*
class CoreTest {
    @Test fun tokenMatchesSubsonicExample() { assertEquals("26719a1196d2a940705a59634eb18eab",authToken("sesame","c19b2d")) }
    @Test fun validatesAddressAndPreservesProxyPath() { assertEquals("https://music.example.org/navidrome",normalizeAddress(" https://music.example.org/navidrome/ ")) }
    @Test fun rejectsUnsafeAddresses() { listOf("music.local","ftp://music.local","http://u:p@music.local","https://music.local?password=x","https://music.local/#x","http://music.local:70000").forEach { value -> assertTrue(runCatching{normalizeAddress(value)}.isFailure) } }
    @Test fun formatsTime() { assertEquals("0:00",timeLabel(-1)); assertEquals("3:05",timeLabel(185)); assertEquals("1:01:01",timeLabel(3661)) }
    @Test fun saltHasEntropy() { val a=newSalt(); assertEquals(32,a.length); assertNotEquals(a,newSalt()) }
    @Test fun choosesRemoteAddress() { assertEquals("https://remote.example",ServerConfig("http://lan:4533","https://remote.example/",true,"user","pw").address) }
    @Test fun qualityMatchesNetwork() { val c=ServerConfig("http://lan","https://remote",false,"u","p",0,128); assertEquals(0,qualityFor(c,false));assertEquals(128,qualityFor(c,true)) }
    @Test fun failoverRequiresSecureRemote() { val c=ServerConfig("http://lan","https://remote",false,"u","p");assertTrue(alternative(c)!!.useRemote);assertNull(alternative(c.copy(remote="http://remote")));assertNull(alternative(c.copy(failover=false))) }
    @Test fun cacheScopeIgnoresEndpointPreference() { val c=ServerConfig("http://lan","https://remote",false,"u","p");assertEquals(accountKey(c),accountKey(c.copy(useRemote=true)));assertNotEquals(accountKey(c),accountKey(c.copy(username="other"))) }
    @Test fun decadeAndRetryBounds() { assertEquals(1990 to 1999,decadeRange(1990));assertEquals(16000L,retryDelayMs(100));assertTrue(runCatching{decadeRange(1991)}.isFailure) }
}
