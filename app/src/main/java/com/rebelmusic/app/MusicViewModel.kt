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
    var config by mutableStateOf(store.load()); private set
    var api by mutableStateOf<NavidromeApi?>(null); private set
    var theme by mutableStateOf(store.theme); private set
    var page by mutableStateOf(Page("Home", "home")); private set
    var recent by mutableStateOf<List<Album>>(emptyList()); private set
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
        viewModelScope.launch { while(true) { updatePlayback(); delay(400) } }
        config?.let { connect(it, false) }
    }
    fun changeTheme(value: String) { theme=value; store.theme=value }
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
                val next=NavidromeApi(c); next.ping()
                if(persist) store.save(c)
                if(config != c) { controller?.stop(); controller?.clearMediaItems() }
                config=c; api=next; stack.clear(); home()
            } catch(e: CancellationException) { throw e } catch(e: Exception) { connectionError=readable(e) }
            finally { if(isActive) connecting=false }
        }
    }
    fun disconnect() {
        connectJob?.cancel(); job?.cancel(); controller?.stop(); controller?.clearMediaItems(); store.clear(); config=null; api=null; stack.clear(); recent=emptyList(); page=Page("Home","home"); busy=false; connecting=false; error=null; connectionError=null
    }
    private fun load(target: Page, push: Boolean = false, append: Boolean = false, action: suspend (NavidromeApi) -> Page) {
        val server=api ?: return
        job?.cancel(); if(push) stack.add(page) else if(!append) stack.clear()
        page=target; error=null; busy=true
        job=viewModelScope.launch {
            try { page=action(server) }
            catch(e: CancellationException) { throw e }
            catch(e: Exception) { error=readable(e) }
            finally { if(isActive) busy=false }
        }
    }
    fun home() { recent=emptyList(); val p=Page("Home","home"); load(p) { a -> val albums=a.albums("newest"); recent=try { a.albums("recent",size=12) } catch(e: CancellationException) { throw e } catch(_: Exception) { emptyList() }; p.copy(data=Mix(albums=albums)) } }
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
        "albums" -> { val x=a.albums(p.id,p.offset); p.copy(data=p.data.copy(albums=(p.data.albums+x).distinctBy { it.id }),offset=p.offset+x.size,more=x.size==48) }
        "songs","search","genre" -> { val x=if(p.kind=="genre") a.genre(p.id,p.offset) else a.search(p.id,p.offset,true).songs; p.copy(data=p.data.copy(songs=(p.data.songs+x).distinctBy { it.id }),offset=p.offset+x.size,more=x.size==100) }
        else -> p.copy(more=false)
    } } }
    fun retry() { val p=page; when(p.kind) { "home"->home(); "albums"->albums(p.id); "artists"->artists(); "songs"->songs(); "genres"->genres(); "search"->search(p.id); "album"->load(p,append=true){p.copy(data=it.album(p.id))}; "artist"->load(p,append=true){p.copy(data=it.artist(p.id))}; "genre"->load(p,append=true){ val x=it.genre(p.id);p.copy(data=Mix(songs=x),offset=x.size,more=x.size==100) } } }
    private fun item(song: Song, a: NavidromeApi): MediaItem = MediaItem.Builder().setMediaId(song.id).setUri(a.stream(song.id)).setMediaMetadata(MediaMetadata.Builder().setTitle(song.title).setArtist(song.artist).setAlbumTitle(song.album).setArtworkUri(a.cover(song.cover)?.let { Uri.parse(it) }).build()).build()
    fun play(songs: List<Song>, index: Int=0, shuffle: Boolean=false) { val a=api ?: return; val c=controller ?: return; if(songs.isEmpty() || index !in songs.indices) return; c.shuffleModeEnabled=shuffle; c.setMediaItems(songs.map { item(it,a) },index,0L); c.prepare(); c.play(); updatePlayback() }
    fun enqueue(song: Song) { val a=api ?: return; val c=controller ?: return; if(c.mediaItemCount==0) play(listOf(song)) else c.addMediaItem(item(song,a)); updatePlayback() }
    fun toggle() { controller?.let { if(it.playWhenReady && it.playbackState!=Player.STATE_ENDED) it.pause() else { if(it.playbackState==Player.STATE_ENDED) it.seekToDefaultPosition(); if(it.playbackState==Player.STATE_IDLE) it.prepare(); it.play() } }; updatePlayback() }
    fun next() { controller?.seekToNextMediaItem(); updatePlayback() }
    fun previous() { controller?.seekToPrevious(); updatePlayback() }
    fun seek(ms: Long) { controller?.seekTo(ms.coerceAtLeast(0)); updatePlayback() }
    fun shuffle() { controller?.let { it.shuffleModeEnabled=!it.shuffleModeEnabled }; updatePlayback() }
    fun repeat() { controller?.let { it.repeatMode=(it.repeatMode+1)%3 }; updatePlayback() }
    fun queueIndex(i: Int) { controller?.let { if(i in 0 until it.mediaItemCount) { it.seekToDefaultPosition(i); it.prepare(); it.play() } }; updatePlayback() }
    fun remove(i: Int) { controller?.let { if(i in 0 until it.mediaItemCount) it.removeMediaItem(i) }; updatePlayback() }
    fun retryPlayback() { controller?.prepare(); controller?.play(); updatePlayback() }
    private fun updatePlayback() { val c=controller ?: return; val m=c.mediaMetadata; playback=Playback(m.title?.toString().orEmpty(),m.artist?.toString().orEmpty(),m.artworkUri?.toString(),c.playWhenReady && c.playbackState!=Player.STATE_ENDED && c.playerError==null,c.currentPosition.coerceAtLeast(0),c.duration.coerceAtLeast(0),c.playbackState==Player.STATE_BUFFERING,c.shuffleModeEnabled,c.repeatMode,(0 until c.mediaItemCount).map { c.getMediaItemAt(it) },if(c.mediaItemCount>0)c.currentMediaItemIndex else -1,c.playerError?.let { "Playback failed (${it.errorCodeName}). Check the connection or try another bitrate." }) }
    override fun onCleared() { controller?.removeListener(listener); MediaController.releaseFuture(future); super.onCleared() }
}
