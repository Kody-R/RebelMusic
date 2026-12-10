package com.rebelmusic.app

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ApiException(message: String): IOException(message)
class NavidromeApi(val config: ServerConfig, private val http: OkHttpClient = client) {
    companion object { val client = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(25, TimeUnit.SECONDS).followRedirects(false).followSslRedirects(false).build() }
    private val base = config.address.toHttpUrl()
    private val salt = newSalt()
    private val token = authToken(config.password, salt)
    fun url(method: String, vararg params: Pair<String, String>): String {
        val b = base.newBuilder().addPathSegment("rest").addPathSegment("$method.view")
            .addQueryParameter("u", config.username).addQueryParameter("t", token).addQueryParameter("s", salt)
            .addQueryParameter("v", "1.16.1").addQueryParameter("c", "RebelMusic").addQueryParameter("f", "json")
        params.forEach { (k,v) -> b.addQueryParameter(k,v) }
        return b.build().toString()
    }
    fun stream(id: String): String = if (config.bitrate == 0) url("stream", "id" to id, "format" to "raw") else url("stream", "id" to id, "maxBitRate" to config.bitrate.toString())
    fun cover(id: String?, size: Int = 400): String? = id?.takeIf { it.isNotBlank() }?.let { url("getCoverArt", "id" to it, "size" to size.toString()) }
    private suspend fun request(method: String, vararg params: Pair<String,String>): JSONObject = withContext(Dispatchers.IO) {
        http.newCall(Request.Builder().url(url(method,*params)).build()).execute().use { r ->
            if (!r.isSuccessful) throw ApiException("Server returned HTTP ${r.code}. Check the server address and reverse proxy.")
            val raw = r.body?.string() ?: throw ApiException("Empty server response.")
            val root = try { JSONObject(raw).getJSONObject("subsonic-response") } catch (_: Exception) { throw ApiException("Response is not a Subsonic API result. Check the server URL.") }
            if (root.optString("status") != "ok") throw ApiException("Subsonic error ${root.optJSONObject("error")?.optInt("code") ?: 0}. Check login and server permissions.")
            root
        }
    }
    suspend fun ping() { request("ping") }
    suspend fun albums(type: String = "newest", offset: Int = 0, size: Int = 48): List<Album> = request("getAlbumList2", "type" to type, "size" to size.toString(), "offset" to offset.toString()).optJSONObject("albumList2").objects("album").map(::parseAlbum)
    suspend fun album(id: String): Mix { val a = request("getAlbum", "id" to id).getJSONObject("album"); return Mix(albums=listOf(parseAlbum(a)), songs=a.objects("song").map(::parseSong)) }
    suspend fun artists(): List<Artist> = request("getArtists").optJSONObject("artists").objects("index").flatMap { it.objects("artist") }.map(::parseArtist)
    suspend fun artist(id: String): Mix { val a = request("getArtist", "id" to id).getJSONObject("artist"); return Mix(artists=listOf(parseArtist(a)), albums=a.objects("album").map(::parseAlbum)) }
    suspend fun genres(): List<Genre> = request("getGenres").optJSONObject("genres").objects("genre").map { Genre(it.optString("value"), it.optInt("songCount")) }.filter { it.name.isNotBlank() }
    suspend fun genre(name: String, offset: Int = 0): List<Song> = request("getSongsByGenre", "genre" to name, "count" to "100", "offset" to offset.toString()).optJSONObject("songsByGenre").objects("song").map(::parseSong)
    suspend fun search(query: String, offset: Int = 0, songsOnly: Boolean = false): Mix {
        val r = request("search3", "query" to query, "artistCount" to if (songsOnly) "0" else "30", "albumCount" to if (songsOnly) "0" else "30", "songCount" to "100", "songOffset" to offset.toString()).optJSONObject("searchResult3")
        return Mix(r.objects("album").map(::parseAlbum), r.objects("artist").map(::parseArtist), r.objects("song").map(::parseSong))
    }
}
internal fun JSONObject?.objects(key: String): List<JSONObject> { val a = this?.optJSONArray(key) ?: return emptyList(); return (0 until a.length()).mapNotNull { a.optJSONObject(it) } }
private fun JSONObject.coverId() = optString("coverArt").takeIf { it.isNotBlank() && it != "null" }
internal fun parseAlbum(o: JSONObject) = Album(o.getString("id"), o.optString("name",o.optString("title","Unknown album")), o.optString("artist","Unknown artist"), o.coverId(), o.optInt("year"), o.optInt("songCount"))
internal fun parseArtist(o: JSONObject) = Artist(o.getString("id"),o.optString("name","Unknown artist"),o.coverId(),o.optInt("albumCount"))
internal fun parseSong(o: JSONObject) = Song(o.getString("id"),o.optString("title","Unknown track"),o.optString("artist","Unknown artist"),o.optString("album",""),o.coverId(),o.optInt("duration"),o.optString("suffix"),o.optInt("bitRate"),o.optInt("track"))
