package com.rebelmusic.app

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal data class RadioSession(val station:Station,val account:String,val token:String=UUID.randomUUID().toString())
internal object RadioRuntime {
    val active=MutableStateFlow<RadioSession?>(null)
    val status=MutableStateFlow("")
    fun stop(){active.value=null;status.value=""}
}
internal class RadioStore(private val context:Context,private val account:String){
    private val prefs=context.getSharedPreferences("radio_v4",Context.MODE_PRIVATE)
    fun stations():List<Station> = decodeStations(prefs.getString("stations:$account","[]").orEmpty())
    fun save(stations:List<Station>){prefs.edit().putString("stations:$account",encodeStations(stations)).apply()}
    fun favoriteIds()=prefs.getStringSet("favorites:$account",emptySet())!!.toSet()
    fun toggleFavorite(s:Station){val ids=favoriteIds();val all=decodeStations(prefs.getString("favoriteDefs:$account","[]").orEmpty()).filter{it.id!=s.id};prefs.edit().putStringSet("favorites:$account",if(s.id in ids)ids-s.id else ids+s.id).putString("favoriteDefs:$account",encodeStations(if(s.id in ids)all else all+s)).apply()}
    fun favorites()=decodeStations(prefs.getString("favoriteDefs:$account","[]").orEmpty()).filter{it.id in favoriteIds()}
    fun recentStations()=decodeStations(prefs.getString("tuned:$account","[]").orEmpty())
    fun tuned(s:Station){prefs.edit().putString("tuned:$account",encodeStations((listOf(s)+recentStations().filter{it.id!=s.id}).take(20))).apply()}
    fun recentArtists():List<String> = runCatching{val a=JSONArray(prefs.getString("recent:$account","[]"));(0 until a.length()).map{a.getJSONObject(it).optString("artist")}.reversed()}.getOrDefault(emptyList())
    fun recent():Set<String> {
        val history=context.getSharedPreferences("history_v2",Context.MODE_PRIVATE)
        fun ids(raw:String?):Set<String> = runCatching{val a=JSONArray(raw?:"[]");(0 until a.length()).map{a.getJSONObject(it).getString("id")}.toSet()}.getOrDefault(emptySet())
        return ids(prefs.getString("recent:$account","[]"))+ids(history.getString(account,"[]"))
    }
    fun history():List<String> = runCatching{val a=JSONArray(prefs.getString("recent:$account","[]"));(0 until a.length()).map{val o=a.getJSONObject(it);"${java.time.Instant.ofEpochMilli(o.optLong("at")).atZone(java.time.ZoneId.systemDefault()).toLocalDate()} · ${o.optString("title")} · ${o.optString("artist")} — ${o.optString("station")}"}}.getOrDefault(emptyList())
    fun record(id:String,title:String,artist:String,station:String){val old=runCatching{JSONArray(prefs.getString("recent:$account","[]"))}.getOrDefault(JSONArray());val next=JSONArray().put(JSONObject().put("id",id).put("title",title).put("artist",artist).put("station",station).put("at",System.currentTimeMillis()));for(i in 0 until minOf(old.length(),999))next.put(old.getJSONObject(i));prefs.edit().putString("recent:$account",next.toString()).apply()}
}
internal suspend fun stationBatch(api:NavidromeApi,s:Station,queued:Set<String>,recent:Set<String>,priorArtists:List<String> = emptyList()):List<Song>{
    if(s.kind==RadioKind.ALBUM){for(a in api.albums("random",size=8).shuffled()){val tracks=albumSelection(api.album(a.id).songs,queued);if(tracks.isNotEmpty() && (if(s.strictRecent)tracks.none{it.id in recent}else !s.avoidRecent || tracks.any{it.id !in recent}))return tracks};return emptyList()}
    val pool=when{
        s.artistId.isNotBlank()->api.artist(s.artistId).albums.shuffled().take(6).flatMap{api.album(it.id).songs}
        s.kind in listOf(RadioKind.FAVORITES,RadioKind.FORGOTTEN) || s.favoritesOnly ->api.favorites().songs
        else ->if(s.genre.contains(','))s.genre.split(',').map{it.trim()}.filter{it.isNotEmpty()}.distinct().take(8).flatMap{api.randomSongs(it,s.decade,size=40)} else api.randomSongs(s.genre,s.decade)
    }
    return spacedTracks(radioSelection(s.copy(artistSpacing=0),pool,queued,recent,limit=pool.size),priorArtists,s.artistSpacing,20)
}

internal fun encodeStations(stations:List<Station>):String=JSONArray().apply{stations.take(100).forEach{s->put(JSONObject().put("id",s.id).put("name",s.name).put("kind",s.kind.name).put("genre",s.genre).put("decade",s.decade).put("artistId",s.artistId).put("artistName",s.artistName).put("rating",s.minRating).put("favorites",s.favoritesOnly).put("avoid",s.avoidRecent).put("spacing",s.artistSpacing).put("eq",s.eqPreset).put("strictRecent",s.strictRecent))}}.toString()
internal fun decodeStations(raw:String):List<Station> = runCatching{val a=JSONArray(raw);(0 until minOf(a.length(),100)).mapNotNull{i->runCatching{val o=a.getJSONObject(i);Station(o.getString("id").take(200),o.getString("name").take(120),RadioKind.valueOf(o.getString("kind")),o.optString("genre").take(300),o.optInt("decade"),o.optString("artistId").take(200),o.optString("artistName").take(120),o.optInt("rating").coerceIn(0,5),o.optBoolean("favorites"),o.optBoolean("avoid",true),o.optInt("spacing").coerceIn(0,20),o.optString("eq").take(40),o.optBoolean("strictRecent")).takeIf{it.id.isNotBlank() && it.name.isNotBlank() && (it.decade==0 || it.decade in 1900..2100 && it.decade%10==0)}}.getOrNull()}.distinctBy{it.id}}.getOrDefault(emptyList())
