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
    fun stations():List<Station> = runCatching { val a=JSONArray(prefs.getString("stations:$account","[]"));(0 until a.length()).mapNotNull{i->runCatching{val o=a.getJSONObject(i);Station(o.getString("id"),o.getString("name"),RadioKind.valueOf(o.getString("kind")),o.optString("genre"),o.optInt("decade"),o.optString("artistId"),o.optString("artistName"),o.optInt("rating"),o.optBoolean("favorites"),o.optBoolean("avoid",true))}.getOrNull()} }.getOrDefault(emptyList())
    fun save(stations:List<Station>){val a=JSONArray();stations.take(100).forEach{s->a.put(JSONObject().put("id",s.id).put("name",s.name).put("kind",s.kind.name).put("genre",s.genre).put("decade",s.decade).put("artistId",s.artistId).put("artistName",s.artistName).put("rating",s.minRating).put("favorites",s.favoritesOnly).put("avoid",s.avoidRecent))};prefs.edit().putString("stations:$account",a.toString()).apply()}
    fun recent():Set<String> {
        val history=context.getSharedPreferences("history_v2",Context.MODE_PRIVATE)
        fun ids(raw:String?):Set<String> = runCatching{val a=JSONArray(raw?:"[]");(0 until a.length()).map{a.getJSONObject(it).getString("id")}.toSet()}.getOrDefault(emptySet())
        return ids(prefs.getString("recent:$account","[]"))+ids(history.getString(account,"[]"))
    }
    fun history():List<String> = runCatching{val a=JSONArray(prefs.getString("recent:$account","[]"));(0 until a.length()).map{val o=a.getJSONObject(it);"${o.optString("title")} · ${o.optString("artist")} — ${o.optString("station")}"}}.getOrDefault(emptyList())
    fun record(id:String,title:String,artist:String,station:String){val old=runCatching{JSONArray(prefs.getString("recent:$account","[]"))}.getOrDefault(JSONArray());val next=JSONArray().put(JSONObject().put("id",id).put("title",title).put("artist",artist).put("station",station).put("at",System.currentTimeMillis()));for(i in 0 until minOf(old.length(),199))next.put(old.getJSONObject(i));prefs.edit().putString("recent:$account",next.toString()).apply()}
}
internal suspend fun stationBatch(api:NavidromeApi,s:Station,queued:Set<String>,recent:Set<String>):List<Song>{
    if(s.kind==RadioKind.ALBUM){for(a in api.albums("random",size=8).shuffled()){val tracks=albumSelection(api.album(a.id).songs,queued);if(tracks.isNotEmpty() && (!s.avoidRecent || tracks.any{it.id !in recent}))return tracks};return emptyList()}
    val pool=when{
        s.artistId.isNotBlank()->api.artist(s.artistId).albums.shuffled().take(6).flatMap{api.album(it.id).songs}
        s.kind in listOf(RadioKind.FAVORITES,RadioKind.FORGOTTEN) || s.favoritesOnly ->api.favorites().songs
        else ->api.randomSongs(s.genre,s.decade)
    }
    return radioSelection(s,pool,queued,recent)
}
