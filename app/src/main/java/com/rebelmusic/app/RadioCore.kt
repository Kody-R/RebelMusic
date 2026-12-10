package com.rebelmusic.app

import kotlin.random.Random

enum class RadioKind { ALL, GENRE, DECADE, ARTIST, FAVORITES, FORGOTTEN, DEEP, ALBUM, CUSTOM }
data class Station(val id:String,val name:String,val kind:RadioKind,val genre:String="",val decade:Int=0,val artistId:String="",val artistName:String="",val minRating:Int=0,val favoritesOnly:Boolean=false,val avoidRecent:Boolean=true,val artistSpacing:Int=0,val eqPreset:String="",val strictRecent:Boolean=false)
val defaultStations=listOf(
    Station("all","Rebel FM",RadioKind.ALL),Station("favorites","Favorites FM",RadioKind.FAVORITES),
    Station("forgotten","Forgotten Favorites",RadioKind.FORGOTTEN),Station("deep","Deep Cuts",RadioKind.DEEP),
    Station("album","Album Radio",RadioKind.ALBUM),Station("90s","90s Rewind",RadioKind.DECADE,decade=1990),
    Station("80s","80s Rewind",RadioKind.DECADE,decade=1980),Station("00s","2000s Rewind",RadioKind.DECADE,decade=2000))
fun stationMatches(s:Station,t:Song):Boolean =
    (s.genre.isBlank() || s.genre.split(',').any{t.genre.equals(it.trim(),true)}) &&
    (s.decade==0 || t.year in s.decade..s.decade+9) &&
    (s.artistName.isBlank() || t.artist.equals(s.artistName,true)) &&
    t.rating>=s.minRating && (!s.favoritesOnly || t.starred) &&
    (s.kind!=RadioKind.FORGOTTEN || t.starred) && (s.kind!=RadioKind.FAVORITES || t.starred)

// Never repeat a currently queued track. For ordinary stations, relax the recent-history
// preference only when all eligible tracks are exhausted. Forgotten Favorites is strict.
fun radioSelection(station:Station, pool:List<Song>, queued:Set<String>, recent:Set<String>, limit:Int=20, random:Random=Random.Default):List<Song>{
    val eligible=pool.distinctBy{it.id}.filter{it.id.isNotBlank() && it.id !in queued && stationMatches(station,it)}
    val fresh=eligible.filter{it.id !in recent}
    val candidates=when {station.kind==RadioKind.FORGOTTEN || station.strictRecent -> fresh; station.avoidRecent && fresh.isNotEmpty()->fresh;else->eligible}
    val ordered=if(station.kind==RadioKind.DEEP) candidates.shuffled(random).sortedBy{it.playCount ?: Int.MAX_VALUE} else candidates.shuffled(random)
    return spacedTracks(ordered,emptyList(),station.artistSpacing,limit)
}
fun albumSelection(songs:List<Song>,queued:Set<String>):List<Song>{
    val ordered=songs.distinctBy{it.id}.filter{it.id.isNotBlank()}.sortedWith(compareBy<Song>{it.disc}.thenBy{it.track})
    return if(ordered.any{it.id in queued}) emptyList() else ordered
}
fun refillNeeded(remaining:Int, playing:Boolean, repeatOne:Boolean)=playing && !repeatOne && remaining<=4

data class InternetStation(val id:String,val name:String,val url:String)
fun validRadioUrl(value:String):Boolean=runCatching{val u=java.net.URI(value);u.scheme in listOf("https","http") && !u.host.isNullOrBlank() && u.rawUserInfo==null && u.rawFragment==null}.getOrDefault(false)

fun directRadioSupported(value:String):Boolean=validRadioUrl(value) && runCatching{val path=java.net.URI(value).path.orEmpty().lowercase();listOf(".m3u", ".m3u8", ".pls", ".mpd", ".xspf").none{path.endsWith(it)}}.getOrDefault(false)
