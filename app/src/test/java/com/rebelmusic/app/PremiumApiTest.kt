package com.rebelmusic.app
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test
class PremiumApiTest {
 @Test fun fullLibraryPagination()=runBlocking{MockWebServer().use{s->s.start();fun page(start:Int,count:Int):String{val rows=JSONArray();repeat(count){i->rows.put(JSONObject().put("id","${start+i}").put("title","Track ${start+i}").put("genre",if(start+i==100)"Jazz" else "Rock"))};return JSONObject().put("subsonic-response",JSONObject().put("status","ok").put("searchResult3",JSONObject().put("song",rows))).toString()};s.enqueue(MockResponse().setBody(page(0,100)));s.enqueue(MockResponse().setBody(page(100,1)));val api=NavidromeApi(ServerConfig(s.url("/").toString(),"",false,"u","p",failover=false));val found=smartCandidates(api,SmartRule("s","S",genre="Jazz"));assertEquals(listOf("100"),found.map{it.id});assertEquals("",s.takeRequest().requestUrl!!.queryParameter("query"));assertEquals("100",s.takeRequest().requestUrl!!.queryParameter("songOffset"))}}
}
