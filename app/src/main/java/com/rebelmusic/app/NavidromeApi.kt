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
class NavidromeApi(val config: ServerConfig, private val http: OkHttpClient = client, private val cache: MetadataCache? = null) {
    companion object { val client = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(25, TimeUnit.SECONDS).followRedirects(false).followSslRedirects(false).build() }
    @Volatile var servedCached = false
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
    fun stream(id: String): String = if(config.forceMp3) url("stream", "id" to id,"format" to "mp3","maxBitRate" to config.bitrate.coerceAtLeast(64).toString()) else if (config.bitrate == 0) url("stream", "id" to id, "format" to "raw") else url("stream", "id" to id, "maxBitRate" to config.bitrate.toString())
    fun cover(id: String?, size: Int = 400): String? = id?.takeIf { it.isNotBlank() }?.let { url("getCoverArt", "id" to it, "size" to size.toString()) }
    private suspend fun direct(method: String, vararg params: Pair<String,String>): JSONObject = withContext(Dispatchers.IO) {
        http.newCall(Request.Builder().url(url(method,*params)).build()).execute().use { r ->
            if (r.code in listOf(408,429,500,502,503,504)) throw IOException("Temporary server failure (HTTP ${r.code})")
            if (!r.isSuccessful) throw ApiException("Server returned HTTP ${r.code}. Check the server address and reverse proxy.")
            val raw = r.body?.string() ?: throw ApiException("Empty server response.")
            val root = try { JSONObject(raw).getJSONObject("subsonic-response") } catch (_: Exception) { throw ApiException("Response is not a Subsonic API result. Check the server URL.") }
            if (root.optString("status") != "ok") throw ApiException("Subsonic error ${root.optJSONObject("error")?.optInt("code") ?: 0}. Check login and server permissions.")
            root
        }
    }
    private suspend fun request(method: String, vararg params: Pair<String,String>): JSONObject {
        val read = method.startsWith("get") || method == "search3"
        val key = accountKey(config)+method+params.joinToString(""){"${it.first.length}:${it.first}${it.second.length}:${it.second}"}
        return withContext(Dispatchers.IO) {
            try {
                val result = try { direct(method,*params) } catch(e: IOException) {
                    if(e is ApiException || (!read && method != "ping")) throw e
                    val alt = alternative(config) ?: throw e
                    NavidromeApi(alt,http).direct(method,*params)
                }
                if(read && method!="getRandomSongs") cache?.put(key,result)
                else if(method!="ping" && method!="scrobble") cache?.clear()
                result
            } catch(e: IOException) {
                if(!read || e is ApiException || method=="getRandomSongs") throw e
                (cache?.get(key) ?: throw e).also{servedCached=true}
            }
        }
    }
    suspend fun playlists(): List<Playlist> = request("getPlaylists").optJSONObject("playlists").objects("playlist").map { Playlist(it.getString("id"),it.optString("name"),it.optInt("songCount"),it.optString("owner")) }
    suspend fun playlist(id:String): Mix = Mix(songs=request("getPlaylist","id" to id).getJSONObject("playlist").objects("entry").map(::parseSong))
    suspend fun createPlaylist(name:String) { request("createPlaylist","name" to name) }
    suspend fun renamePlaylist(id:String,name:String) { request("updatePlaylist","playlistId" to id,"name" to name) }
    suspend fun addToPlaylist(id:String,song:String) { request("updatePlaylist","playlistId" to id,"songIdToAdd" to song) }
    suspend fun removeFromPlaylist(id:String,index:Int) { request("updatePlaylist","playlistId" to id,"songIndexToRemove" to index.toString()) }
    suspend fun removeFromPlaylistChecked(id:String,index:Int,expectedSong:String) { val current=direct("getPlaylist","id" to id).getJSONObject("playlist").objects("entry");if(current.getOrNull(index)?.optString("id")!=expectedSong)throw ApiException("Playlist changed on the server. Refresh before removing a track.");removeFromPlaylist(id,index) }
    suspend fun deletePlaylist(id:String) { request("deletePlaylist","id" to id) }
    suspend fun favorites(): Mix { val r=request("getStarred2").optJSONObject("starred2"); return Mix(r.objects("album").map(::parseAlbum),r.objects("artist").map(::parseArtist),r.objects("song").map(::parseSong)) }
    suspend fun star(id:String,kind:String,value:Boolean) { request(if(value) "star" else "unstar",(when(kind){"album"->"albumId";"artist"->"artistId";else->"id"}) to id) }
    suspend fun rate(id:String,rating:Int) { require(rating in 0..5); request("setRating","id" to id,"rating" to rating.toString()) }
    suspend fun decade(year:Int,offset:Int=0): List<Album> { val (from,to)=decadeRange(year); return request("getAlbumList2","type" to "byYear","fromYear" to from.toString(),"toYear" to to.toString(),"size" to "48","offset" to offset.toString()).optJSONObject("albumList2").objects("album").map(::parseAlbum) }
    suspend fun scrobble(id:String) { request("scrobble","id" to id,"submission" to "true") }
    suspend fun lyrics(id:String,artist:String,title:String):List<LyricLine> {
        try { val root=request("getLyricsBySongId","id" to id).optJSONObject("lyricsList");val entry=root.objects("structuredLyrics").firstOrNull();if(entry!=null){val offset=entry.optLong("offset",0);val lines=entry.objects("line").map{LyricLine(if(it.has("start")) (it.optLong("start")+offset).coerceAtLeast(0) else null,it.optString("value"))};if(lines.isNotEmpty())return lines} } catch(e:kotlinx.coroutines.CancellationException){throw e}catch(_:IOException){}
        val text=request("getLyrics","artist" to artist,"title" to title).optJSONObject("lyrics")?.optString("value").orEmpty();val timed=parseLrc(text);return if(timed.isNotEmpty())timed else text.lines().filter{it.isNotBlank()}.map{LyricLine(null,it)}
    }
    // Fresh station samples: bypass persistent metadata cache, but retain read-only failover.
    suspend fun randomSongs(genre:String="",decade:Int=0,size:Int=80):List<Song>{
        val params=mutableListOf("size" to size.coerceIn(1,100).toString())
        if(genre.isNotBlank())params.add("genre" to genre)
        if(decade!=0){val (from,to)=decadeRange(decade);params.add("fromYear" to from.toString());params.add("toYear" to to.toString())}
        return request("getRandomSongs",*params.toTypedArray()).optJSONObject("randomSongs").objects("song").map(::parseSong)
    }
    suspend fun internetStations():List<InternetStation> = request("getInternetRadioStations").optJSONObject("internetRadioStations").objects("internetRadioStation").mapNotNull{val url=it.optString("streamUrl");if(validRadioUrl(url))InternetStation(it.optString("id"),it.optString("name"),url)else null}
    suspend fun relatedArtists(id:String):List<Artist> = request("getArtistInfo2","id" to id,"count" to "25","includeNotPresent" to "false").optJSONObject("artistInfo2").objects("similarArtist").map(::parseArtist)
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
internal fun parseAlbum(o: JSONObject) = Album(o.getString("id"), o.optString("name",o.optString("title","Unknown album")), o.optString("artist","Unknown artist"), o.coverId(), o.optInt("year"), o.optInt("songCount"),o.optString("starred").let{it.isNotBlank() && it!="null"},o.optInt("userRating"))
internal fun parseArtist(o: JSONObject) = Artist(o.getString("id"),o.optString("name","Unknown artist"),o.coverId(),o.optInt("albumCount"),o.optString("starred").let{it.isNotBlank() && it!="null"})
internal fun parseSong(o: JSONObject) = Song(o.getString("id"),o.optString("title","Unknown track"),o.optString("artist","Unknown artist"),o.optString("album",""),o.coverId(),o.optInt("duration"),o.optString("suffix"),o.optInt("bitRate"),o.optInt("track"),o.optInt("discNumber",1),o.optInt("year"),o.optString("genre"),o.optString("starred").let{it.isNotBlank() && it!="null"},o.optInt("userRating"),o.optInt("samplingRate"),o.optInt("bitDepth"),o.optJSONObject("replayGain")?.optDouble("trackGain")?.takeIf{it.isFinite()},o.optJSONObject("replayGain")?.optDouble("albumGain")?.takeIf{it.isFinite()},o.optString("albumId"),o.optInt("playCount",-1).takeIf{it>=0})
