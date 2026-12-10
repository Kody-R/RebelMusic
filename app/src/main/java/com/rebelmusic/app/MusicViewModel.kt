package com.rebelmusic.app

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive

 data class Page(val name: String, val kind: String, val id: String = "", val data: Mix = Mix(), val offset: Int = 0, val more: Boolean = false)
 data class Playback(val title: String = "", val artist: String = "", val art: String? = null, val playing: Boolean = false, val position: Long = 0, val duration: Long = 0, val buffering: Boolean = false, val shuffle: Boolean = false, val repeat: Int = 0, val queue: List<MediaItem> = emptyList(), val index: Int = -1, val error: String? = null)

class MusicViewModel(app: Application): AndroidViewModel(app) {
    private val store = CredentialStore(app)
    private val cache = MetadataCache(java.io.File(app.cacheDir,"metadata_v2"))
    var homeSections by mutableStateOf(store.homeSections); private set
    var cacheMb by mutableStateOf(store.cacheMb); private set
    var mostPlayed by mutableStateOf<List<Album>>(emptyList()); private set
    var message by mutableStateOf<String?>(null); private set
    var playlistOptions by mutableStateOf<List<Playlist>>(emptyList()); private set
    private val favoriteOverrides=mutableStateOf<Map<String,Boolean>>(emptyMap())
    private val ratingOverrides=mutableStateOf<Map<String,Int>>(emptyMap())
    var stats by mutableStateOf(""); private set
    private var mutationJob: Job? = null
    var config by mutableStateOf(store.load()); private set
    var api by mutableStateOf<NavidromeApi?>(null); private set
    var accent by mutableStateOf(PremiumPreferences(app).accent);private set
    var keepAwake by mutableStateOf(PremiumPreferences(app).keepAwake);private set
    fun updateAccent(v:Long?){PremiumPreferences(getApplication<Application>()).accent=v;accent=v}
    fun updateKeepAwake(v:Boolean){PremiumPreferences(getApplication<Application>()).keepAwake=v;keepAwake=v}
    var theme by mutableStateOf(visualTheme(store.theme).id); private set
    var themeMotion by mutableStateOf(store.themeMotion); private set
    var page by mutableStateOf(Page("Home", "home")); private set
    var recent by mutableStateOf<List<Album>>(emptyList()); private set
    var cachedPage by mutableStateOf(false); private set
    var busy by mutableStateOf(false); private set
    var connecting by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var connectionError by mutableStateOf<String?>(null); private set
    var playback by mutableStateOf(Playback()); private set
    var ready by mutableStateOf(false); private set
    private var job: Job? = null
    private var connectJob: Job? = null
    private val stack = mutableListOf<Page>()
    private var controller: MediaController? = null
    private val future = MediaController.Builder(app,SessionToken(app,ComponentName(app,PlaybackService::class.java))).buildAsync()
    private val listener = object: Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) { updatePlayback() }
        override fun onPlayerError(error: PlaybackException) { updatePlayback() }
    }
    init {
        future.addListener({ runCatching { future.get() }.onSuccess { c -> controller=c; c.addListener(listener); ready=true; updatePlayback() }.onFailure { playback=playback.copy(error="Unable to connect to audio service.") } },ContextCompat.getMainExecutor(app))
        viewModelScope.launch { while(true) { if(playback.playing || playback.buffering) updatePlayback(); stats="${PlaybackStats.state} · ${PlaybackStats.retries.get()} retries · ${PlaybackStats.bytes.get()/1024} KiB downloaded · ${PlaybackStats.kbps.get()} kbps transfer · ${PlaybackStats.cached.get()/1024/1024} MiB cached"; delay(if(playback.playing) 1000 else 3000) } }
        config?.let { connect(it, false) }
    }
    private var stationJob:Job?=null
    var stationLoading by mutableStateOf(false);private set
    var customStations by mutableStateOf<List<Station>>(emptyList());private set
    var stationArtists by mutableStateOf<List<Artist>>(emptyList());private set
    var stationGenres by mutableStateOf<List<Genre>>(emptyList());private set
    var internetStations by mutableStateOf<List<InternetStation>>(emptyList());private set
    var internetNotice by mutableStateOf("");private set
    var radioHistory by mutableStateOf<List<String>>(emptyList());private set
    fun radio(){job?.cancel();stack.clear();page=Page("Radio & Discovery","radio");busy=false;error=null;refreshRadio()}
    fun refreshRadio(){val a=api?:return;val key=accountKey(a.config);val rs=RadioStore(getApplication<Application>(),key);customStations=rs.stations();radioHistory=rs.history();job?.cancel();job=viewModelScope.launch{try{stationGenres=a.genres()}catch(e:CancellationException){throw e}catch(_:Exception){};try{stationArtists=a.artists()}catch(e:CancellationException){throw e}catch(_:Exception){};try{internetStations=a.internetStations();internetNotice=if(internetStations.isEmpty())"No internet stations on server" else "Direct MP3/AAC/Ogg streams; playlist and HLS URLs are not supported"}catch(e:CancellationException){throw e}catch(_:Exception){internetStations=emptyList();internetNotice="Internet radio not available from this server"}}}
    fun saveStation(s:Station){val a=api?:return;val rs=RadioStore(getApplication<Application>(),accountKey(a.config));customStations=(rs.stations().filter{it.id!=s.id}+s).takeLast(100);rs.save(customStations);if(s.id in rs.favoriteIds()){rs.toggleFavorite(s);rs.toggleFavorite(s)}}
    fun deleteStation(id:String){val a=api?:return;val rs=RadioStore(getApplication<Application>(),accountKey(a.config));rs.favorites().firstOrNull{it.id==id}?.let{rs.toggleFavorite(it)};customStations=rs.stations().filter{it.id!=id};rs.save(customStations)}
    fun stopRadio(){stationJob?.cancel();stationLoading=false;RadioRuntime.stop()}
    fun startStation(s:Station){val a=api?:return;val c=controller?:return;stopRadio();stationLoading=true;val key=accountKey(a.config);stationJob=viewModelScope.launch{try{val tracks=stationBatch(NavidromeApi(a.config),s,emptySet(),RadioStore(getApplication<Application>(),key).recent(),RadioStore(getApplication<Application>(),key).recentArtists());if(tracks.isEmpty()){message="No tracks match this station. Try broader rules or another station.";return@launch};if(api?.config?.let(::accountKey)!=key)return@launch;val r=RadioSession(s,key);val stream=NavidromeApi(a.config.copy(bitrate=qualityFor(a.config,cellular(getApplication<Application>()))));RadioRuntime.active.value=r;RadioStore(getApplication<Application>(),key).tuned(s);RadioRuntime.status.value="On air · ${s.name}";c.shuffleModeEnabled=false;c.repeatMode=Player.REPEAT_MODE_OFF;c.setMediaItems(tracks.map{songItem(it,stream,r.token)});c.prepare();c.play();updatePlayback()}catch(e:CancellationException){throw e}catch(e:Exception){message=readable(e)}finally{if(isActive)stationLoading=false}}}
    fun launchStation(id:String){val a=api?:return;val rs=RadioStore(getApplication<Application>(),accountKey(a.config));(rs.stations()+rs.favorites()+defaultStations).firstOrNull{it.id==id}?.let{radio();startStation(it)}}
    fun startInternet(s:InternetStation){val c=controller?:return;if(!directRadioSupported(s.url)){message="Use a direct HTTP(S) audio stream, not a playlist or HLS URL.";return};stopRadio();c.shuffleModeEnabled=false;c.repeatMode=Player.REPEAT_MODE_OFF;c.setMediaItem(liveItem(s));c.prepare();c.play();updatePlayback()}
    fun applyAlbumMode(enabled:Boolean){if(enabled)controller?.let{it.shuffleModeEnabled=false;it.repeatMode=Player.REPEAT_MODE_OFF};updatePlayback()}
    fun changeTheme(value: String) { theme=visualTheme(value).id; store.theme=theme }
    fun changeThemeMotion(value:Boolean){themeMotion=value;store.themeMotion=value}
    private fun readable(e: Throwable): String = when(e) {
        is ApiException -> e.message ?: "Server request failed."
        is IllegalArgumentException -> "Check the server address and settings."
        is java.net.UnknownHostException -> "Server hostname could not be resolved."
        is java.net.SocketTimeoutException -> "Server did not respond in time."
        is javax.net.ssl.SSLException -> "TLS certificate or secure connection failed."
        is java.io.IOException -> "Unable to reach server. Check the network and address."
        else -> "Unable to complete the request."
    }
    fun connect(c: ServerConfig, persist: Boolean = true) {
        connectJob?.cancel(); connectionError=null; connecting=true
        connectJob=viewModelScope.launch {
            try {
                require(c.username.isNotBlank() && c.password.isNotEmpty())
                if(c.local.isNotBlank()) normalizeAddress(c.local)
                if(c.remote.isNotBlank()) normalizeAddress(c.remote)
                val next=try { NavidromeApi(c.copy(failover=false),cache=cache).also { it.ping() }; NavidromeApi(c,cache=cache) } catch(e:java.io.IOException) { if(e is ApiException) throw e; val alt=alternative(c); try { if(alt==null)throw e;NavidromeApi(alt,cache=cache).also{it.ping()} } catch(f:java.io.IOException){if(persist || f is ApiException)throw f;NavidromeApi(c,cache=cache)} }
                if(config?.let { accountKey(it) } != accountKey(c) || config?.password != c.password) { stopRadio(); controller?.stop(); controller?.clearMediaItems(); cache.clear(); favoriteOverrides.value=emptyMap();ratingOverrides.value=emptyMap() }
                if(persist) store.save(c)
                config=c; api=next; stack.clear(); home()
            } catch(e: CancellationException) { throw e } catch(e: Exception) { connectionError=readable(e) }
            finally { if(isActive) connecting=false }
        }
    }
    fun disconnect() {
        stopRadio();customStations=emptyList();stationArtists=emptyList();stationGenres=emptyList();internetStations=emptyList();radioHistory=emptyList()
        connectJob?.cancel(); job?.cancel(); mutationJob?.cancel(); cache.clear();favoriteOverrides.value=emptyMap();ratingOverrides.value=emptyMap(); controller?.stop(); controller?.clearMediaItems(); store.clear(); config=null; api=null; stack.clear(); recent=emptyList(); page=Page("Home","home"); busy=false; connecting=false; error=null; connectionError=null
    }
    private fun load(target: Page, push: Boolean = false, append: Boolean = false, action: suspend (NavidromeApi) -> Page) {
        val server=api ?: return
        job?.cancel(); if(push) stack.add(page) else if(!append) stack.clear()
        page=target; error=null; busy=true; cachedPage=false;server.servedCached=false
        job=viewModelScope.launch {
            try { page=action(server);cachedPage=server.servedCached }
            catch(e: CancellationException) { throw e }
            catch(e: Exception) { error=readable(e) }
            finally { if(isActive) busy=false }
        }
    }
    fun home() { recent=emptyList(); mostPlayed=emptyList(); val p=Page("Home","home"); load(p) { a ->
        val albums=if("Newest" in homeSections) a.albums("newest") else emptyList()
        if("Recent" in homeSections) recent=try{a.albums("recent",size=12)}catch(e:CancellationException){throw e}catch(_:Exception){emptyList()}
        if("Most played" in homeSections) mostPlayed=try{a.albums("frequent",size=12)}catch(e:CancellationException){throw e}catch(_:Exception){emptyList()}
        p.copy(data=Mix(albums=albums)) } }
    fun changeSection(name:String){homeSections=if(name in homeSections)homeSections-name else homeSections+name;store.homeSections=homeSections;if(api!=null)home()}
    fun changeCache(value:Int){cacheMb=value;store.cacheMb=value;message="Cache limit applies after the playback service restarts."}
    fun dismissMessage(){message=null}
    fun playlists(){val p=Page("Playlists","playlists");load(p){p.copy(data=Mix(playlists=it.playlists()))}}
    fun playlist(p:Playlist){val target=Page(p.name,"playlist",p.id);load(target,true){target.copy(data=it.playlist(p.id))}}
    fun history(){val c=config?:return;val p=Page("Recently played tracks","history");load(p){val raw=getApplication<Application>().getSharedPreferences("history_v2",android.content.Context.MODE_PRIVATE).getString(accountKey(c),"[]");val arr=org.json.JSONArray(raw);val tracks=(0 until arr.length()).map{val o=arr.getJSONObject(it);Song(o.getString("id"),o.optString("title"),o.optString("artist"),o.optString("album"),o.optString("cover").takeIf{it.isNotBlank()},0,o.optString("suffix"),o.optInt("bitrate"),0)};p.copy(data=Mix(songs=tracks))}}
    fun favorites(){val p=Page("Favorites","favorites");load(p){p.copy(data=it.favorites())}}
    fun decade(year:Int){val p=Page("${year}s","decade",year.toString());load(p){val x=it.decade(year);p.copy(data=Mix(albums=x),offset=x.size,more=x.size==48)}}
    private fun mutate(action:suspend(NavidromeApi)->Unit, after:()->Unit={retry()}){val a=api?:return;if(mutationJob?.isActive==true){message="Another library update is in progress.";return};mutationJob=viewModelScope.launch{try{action(a);message="Saved to server";after()}catch(e:CancellationException){throw e}catch(e:Exception){message=readable(e)}}}
    fun createPlaylist(name:String){if(name.isNotBlank())mutate({it.createPlaylist(name.trim())},{playlists()})}
    fun renamePlaylist(id:String,name:String){if(name.isNotBlank())mutate({it.renamePlaylist(id,name.trim())},{playlists()})}
    fun deletePlaylist(id:String){mutate({it.deletePlaylist(id)},{playlists()})}
    fun addToPlaylist(id:String,song:String){mutate({it.addToPlaylist(id,song)},{})}
    fun removeFromPlaylist(id:String,index:Int,songId:String){mutate({it.removeFromPlaylistChecked(id,index,songId)})}
    fun favorite(id:String,kind:String,value:Boolean){mutate({it.star(id,kind,value)},{favoriteOverrides.value=favoriteOverrides.value+(id to value);retry()})}
    fun rate(id:String,value:Int){mutate({it.rate(id,value)},{ratingOverrides.value=ratingOverrides.value+(id to value);retry()})}
    fun fetchPlaylists(){val a=api?:return;playlistOptions=emptyList();viewModelScope.launch{try{playlistOptions=a.playlists()}catch(e:CancellationException){throw e}catch(e:Exception){message=readable(e)}}}
    fun albums(type: String = "alphabeticalByName") { val p=Page("Albums","albums",type); load(p) { val x=it.albums(type); p.copy(data=Mix(albums=x),offset=x.size,more=x.size==48) } }
    fun artists() { val p=Page("Artists","artists"); load(p) { p.copy(data=Mix(artists=it.artists())) } }
    fun songs() { val p=Page("Songs","songs"); load(p) { val x=it.search("",songsOnly=true); p.copy(data=x,offset=x.songs.size,more=x.songs.size==100) } }
    fun genres() { val p=Page("Genres","genres"); load(p) { p.copy(data=Mix(genres=it.genres())) } }
    fun search(query: String) { val p=Page("Search","search",query.trim()); if(p.id.isBlank()) { job?.cancel(); stack.clear(); page=p; error=null; busy=false; return }; load(p) { val x=it.search(p.id); p.copy(data=x,offset=x.songs.size,more=x.songs.size==100) } }
    fun album(a: Album) { val p=Page(a.title,"album",a.id); load(p,true) { p.copy(data=it.album(a.id)) } }
    fun artist(a: Artist) { val p=Page(a.name,"artist",a.id); load(p,true) { p.copy(data=it.artist(a.id)) } }
    fun genre(g: Genre) { val p=Page(g.name,"genre",g.name); load(p,true) { val x=it.genre(g.name); p.copy(data=Mix(songs=x),offset=x.size,more=x.size==100) } }
    fun back(): Boolean { if(stack.isEmpty()) return false; job?.cancel(); page=stack.removeAt(stack.lastIndex); error=null; busy=false; return true }
    fun hasBack()=stack.isNotEmpty()
    fun more() { val p=page; if(busy || !p.more) return; load(p,append=true) { a -> when(p.kind) {
        "albums","decade" -> { val x=if(p.kind=="decade") a.decade(p.id.toInt(),p.offset) else a.albums(p.id,p.offset); p.copy(data=p.data.copy(albums=(p.data.albums+x).distinctBy { it.id }),offset=p.offset+x.size,more=x.size==48) }
        "songs","search","genre" -> { val x=if(p.kind=="genre") a.genre(p.id,p.offset) else a.search(p.id,p.offset,true).songs; p.copy(data=p.data.copy(songs=(p.data.songs+x).distinctBy { it.id }),offset=p.offset+x.size,more=x.size==100) }
        else -> p.copy(more=false)
    } } }
    fun retry() { val p=page; when(p.kind) { "radio"->radio(); "home"->home(); "history"->history(); "playlists"->playlists(); "favorites"->favorites(); "decade"->decade(p.id.toInt()); "playlist"->load(p,append=true){p.copy(data=it.playlist(p.id))}; "albums"->albums(p.id); "artists"->artists(); "songs"->songs(); "genres"->genres(); "search"->search(p.id); "album"->load(p,append=true){p.copy(data=it.album(p.id))}; "artist"->load(p,append=true){p.copy(data=it.artist(p.id))}; "genre"->load(p,append=true){ val x=it.genre(p.id);p.copy(data=Mix(songs=x),offset=x.size,more=x.size==100) } } }
    private fun item(song: Song, a: NavidromeApi): MediaItem = songItem(song,NavidromeApi(a.config.copy(bitrate=qualityFor(a.config,cellular(getApplication<Application>())))))
    fun playNext(song:Song){val a=api?:return;val c=controller?:return;if(isLiveItem(c.currentMediaItem)){message="Stop internet radio before adding songs.";return};if(c.mediaItemCount==0)play(listOf(song)) else c.addMediaItem((c.currentMediaItemIndex+1).coerceIn(0,c.mediaItemCount),item(song,a));updatePlayback()}
    fun move(from:Int,to:Int){controller?.let{if(from in 0 until it.mediaItemCount && to in 0 until it.mediaItemCount)it.moveMediaItem(from,to)};updatePlayback()}
    fun clearQueue(){stopRadio();controller?.stop();controller?.clearMediaItems();updatePlayback()}
    fun currentSong():Song? {val m=playback.queue.getOrNull(playback.index)?:return null;if(isLiveItem(m))return null;val d=m.mediaMetadata;return Song(m.mediaId,d.title?.toString().orEmpty(),d.artist?.toString().orEmpty(),d.albumTitle?.toString().orEmpty(),d.extras?.getString("cover"),0,d.extras?.getString("suffix").orEmpty(),d.extras?.getInt("bitrate")?:0,0,starred=favoriteOverrides.value[m.mediaId]?:d.extras?.getBoolean("starred")?:false,rating=ratingOverrides.value[m.mediaId]?:d.extras?.getInt("rating")?:0)}
    fun play(songs: List<Song>, index: Int=0, shuffle: Boolean=false) { val a=api ?: return; val c=controller ?: return; if(songs.isEmpty() || index !in songs.indices) return; stopRadio(); val streamApi=NavidromeApi(a.config.copy(bitrate=qualityFor(a.config,cellular(getApplication<Application>())))); c.shuffleModeEnabled=shuffle && !AudioRuntime.settings.albumMode; c.setMediaItems(songs.map { songItem(it,streamApi) },index,0L); c.prepare(); c.play(); updatePlayback() }
    fun enqueue(song: Song) { val a=api ?: return; val c=controller ?: return; if(isLiveItem(c.currentMediaItem)){message="Stop internet radio before adding songs.";return}; if(c.mediaItemCount==0) play(listOf(song)) else c.addMediaItem(item(song,a)); updatePlayback() }
    fun toggle() { controller?.let { if(it.playWhenReady && it.playbackState!=Player.STATE_ENDED) it.pause() else { if(it.playbackState==Player.STATE_ENDED) it.seekToDefaultPosition(); if(it.playbackState==Player.STATE_IDLE) it.prepare(); it.play() } }; updatePlayback() }
    fun speed(value:Float){controller?.setPlaybackSpeed(value.coerceIn(.5f,2f))}
    fun next() { controller?.seekToNextMediaItem(); updatePlayback() }
    fun previous() { controller?.seekToPrevious(); updatePlayback() }
    fun seek(ms: Long) { controller?.seekTo(ms.coerceAtLeast(0)); updatePlayback() }
    fun shuffle() { if(AudioRuntime.settings.albumMode || RadioRuntime.active.value!=null || isLiveItem(controller?.currentMediaItem))return; controller?.let { it.shuffleModeEnabled=!it.shuffleModeEnabled }; updatePlayback() }
    fun repeat() { if(RadioRuntime.active.value!=null || isLiveItem(controller?.currentMediaItem))return;controller?.let { it.repeatMode=(it.repeatMode+1)%3 }; updatePlayback() }
    fun queueIndex(i: Int) { controller?.let { if(i in 0 until it.mediaItemCount) { it.seekToDefaultPosition(i); it.prepare(); it.play() } }; updatePlayback() }
    fun remove(i: Int) { controller?.let { if(i in 0 until it.mediaItemCount) {if(it.mediaItemCount==1)stopRadio();it.removeMediaItem(i)} }; updatePlayback() }
    fun retryPlayback() { controller?.prepare(); controller?.play(); updatePlayback() }
    private fun updatePlayback() { val c=controller ?: return; val m=c.mediaMetadata; playback=Playback(m.title?.toString().orEmpty(),m.artist?.toString().orEmpty(),m.artworkUri?.toString(),c.playWhenReady && c.playbackState!=Player.STATE_ENDED && c.playerError==null,c.currentPosition.coerceAtLeast(0),c.duration.coerceAtLeast(0),c.playbackState==Player.STATE_BUFFERING,c.shuffleModeEnabled,c.repeatMode,(0 until c.mediaItemCount).map { c.getMediaItemAt(it) },if(c.mediaItemCount>0)c.currentMediaItemIndex else -1,c.playerError?.let { "Playback failed (${it.errorCodeName}). Check the connection or try another bitrate." }) }
    override fun onCleared() { stationJob?.cancel(); mutationJob?.cancel(); controller?.removeListener(listener); MediaController.releaseFuture(future); super.onCleared() }
}
