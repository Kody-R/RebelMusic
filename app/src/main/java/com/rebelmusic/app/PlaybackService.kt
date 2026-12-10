package com.rebelmusic.app

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.media3.common.*
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.*
import androidx.media3.datasource.cache.*
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

fun cellular(context:Context):Boolean { val cm=context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager; return cm.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)==true }
fun unmeteredWifi(context:Context):Boolean { val cm=context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager; val n=cm.getNetworkCapabilities(cm.activeNetwork);return n?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)==true && !cm.isActiveNetworkMetered }
object PlaybackStats { val kbps=AtomicLong(); val bytes=AtomicLong(); val retries=AtomicLong(); val cached=AtomicLong(); @Volatile var state="Idle" }
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
fun songItem(song:Song,api:NavidromeApi):MediaItem {
    val extra=Bundle().apply { putString("cover",song.cover);putString("suffix",song.suffix);putInt("bitrate",song.bitrate);putInt("quality",api.config.bitrate);putBoolean("starred",song.starred);putInt("rating",song.rating);putBoolean("remote",api.config.useRemote) }
    return MediaItem.Builder().setMediaId(song.id).setUri(api.stream(song.id)).setCustomCacheKey("${accountKey(api.config)}:${api.config.bitrate}:${song.id}")
        .setMediaMetadata(MediaMetadata.Builder().setTitle(song.title).setArtist(song.artist).setAlbumTitle(song.album).setArtworkUri(api.cover(song.cover)?.let(Uri::parse)).setExtras(extra).build()).build()
}
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var session:MediaSession?=null
    private lateinit var player:ExoPlayer
    private lateinit var store:CredentialStore
    private lateinit var cache:SimpleCache
    private lateinit var factory:CacheDataSource.Factory
    private val handler=Handler(Looper.getMainLooper())
    private val io=Executors.newSingleThreadExecutor()
    private var writer:CacheWriter?=null
    private var prefetchKey=""
    private var attempts=0
    private var retry:Runnable?=null
    private var generation=0
    private var lastScrobble=""
    private var playedMs=0L
    private var lastBytes=0L
    private var lastId=""
    private var lastQuality=-1
    private val prefs by lazy { getSharedPreferences("queue_v2",MODE_PRIVATE) }
    private val tick=object:Runnable { override fun run(){ if(player.isPlaying){playedMs+=5000;val id=player.currentMediaItem?.mediaId.orEmpty();if(id.isNotBlank() && id!=lastScrobble && playedMs>=30000){lastScrobble=id;recordHistory();val c=store.load();if(c!=null)io.submit{runCatching{kotlinx.coroutines.runBlocking{NavidromeApi(c).scrobble(id)}}} } }; if(player.mediaItemCount>0 && player.isPlaying) save(); val total=PlaybackStats.bytes.get();PlaybackStats.kbps.set((total-lastBytes)*8/5000);lastBytes=total;if(player.isPlaying)refreshFutureQuality();if(!unmeteredWifi(this@PlaybackService)){writer?.cancel();prefetchKey=""} else if(player.isPlaying)prefetch();PlaybackStats.cached.set(cache.cacheSpace); handler.postDelayed(this,5000) } }
    override fun onCreate(){super.onCreate();store=CredentialStore(this)
        cache=SimpleCache(File(cacheDir,"stream_v2"),LeastRecentlyUsedCacheEvictor(store.cacheMb*1024L*1024L),StandaloneDatabaseProvider(this))
        val upstream=DefaultHttpDataSource.Factory().setConnectTimeoutMs(10000).setReadTimeoutMs(20000).setTransferListener(object:TransferListener{
            override fun onTransferInitializing(source:DataSource,dataSpec:DataSpec,isNetwork:Boolean){}
            override fun onTransferStart(source:DataSource,dataSpec:DataSpec,isNetwork:Boolean){}
            override fun onBytesTransferred(source:DataSource,dataSpec:DataSpec,isNetwork:Boolean,bytesTransferred:Int){if(isNetwork)PlaybackStats.bytes.addAndGet(bytesTransferred.toLong())}
            override fun onTransferEnd(source:DataSource,dataSpec:DataSpec,isNetwork:Boolean){}
        })
        factory=CacheDataSource.Factory().setCache(cache).setUpstreamDataSourceFactory(upstream).setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        player=ExoPlayer.Builder(this).setMediaSourceFactory(DefaultMediaSourceFactory(this).setDataSourceFactory(factory)).build().apply{
            setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),true);setHandleAudioBecomingNoisy(true);setWakeMode(C.WAKE_MODE_LOCAL)
        }
        restore()
        player.addListener(object:Player.Listener{
            override fun onMediaItemTransition(mediaItem:MediaItem?,reason:Int){val id=mediaItem?.mediaId.orEmpty();if(id!=lastId){lastId=id;generation++;attempts=0;playedMs=0;lastScrobble="";cancelRetry()};save();prefetch()}
            override fun onTimelineChanged(timeline:Timeline,reason:Int){save();prefetch()}
            override fun onPlayWhenReadyChanged(playWhenReady:Boolean,reason:Int){save();if(playWhenReady)prefetch() else {writer?.cancel();prefetchKey="";cancelRetry()}}
            override fun onPositionDiscontinuity(oldPosition:Player.PositionInfo,newPosition:Player.PositionInfo,reason:Int){save()}
            override fun onPlaybackStateChanged(state:Int){PlaybackStats.state=when(state){Player.STATE_READY->"Ready";Player.STATE_BUFFERING->"Buffering";Player.STATE_ENDED->"Ended";else->"Idle"};if(state==Player.STATE_READY){attempts=0;prefetch()}}
            override fun onPlayerError(error:PlaybackException){PlaybackStats.state=error.errorCodeName; if(player.playWhenReady && error.errorCode in 2000..2999) scheduleRetry()}
        })
        val activity=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        session=MediaSession.Builder(this,player).setSessionActivity(activity).build();handler.postDelayed(tick,5000)
    }
    private fun refreshFutureQuality(){
        val c=store.load()?:return;val q=qualityFor(c,cellular(this));if(lastQuality==q)return;lastQuality=q
        writer?.cancel();prefetchKey="";val current=player.currentMediaItemIndex
        for(i in 0 until player.mediaItemCount){if(i==current)continue;val m=player.getMediaItemAt(i);if(m.mediaMetadata.extras?.getInt("quality")!=q){val remote=m.mediaMetadata.extras?.getBoolean("remote")?:c.useRemote;runCatching{player.replaceMediaItem(i,rebuild(m,c.copy(useRemote=remote,bitrate=q)))}}}
    }
    private fun recordHistory(){val c=store.load()?:return;val m=player.currentMediaItem?:return;val d=m.mediaMetadata;val key=accountKey(c);val history=getSharedPreferences("history_v2",MODE_PRIVATE);val old=runCatching{JSONArray(history.getString(key,"[]"))}.getOrDefault(JSONArray());val item=JSONObject().put("id",m.mediaId).put("title",d.title?.toString()).put("artist",d.artist?.toString()).put("album",d.albumTitle?.toString()).put("cover",d.extras?.getString("cover")).put("suffix",d.extras?.getString("suffix")).put("bitrate",d.extras?.getInt("bitrate")?:0);val next=JSONArray().put(item);for(i in 0 until old.length()){val o=old.optJSONObject(i)?:continue;if(o.optString("id")!=m.mediaId && next.length()<200)next.put(o)};history.edit().putString(key,next.toString()).apply()}
    private fun cancelRetry(){retry?.let(handler::removeCallbacks);retry=null}
    private fun scheduleRetry(){cancelRetry();if(attempts>=4){PlaybackStats.state="Retry limit reached";return};val g=generation;val index=player.currentMediaItemIndex;val pos=player.currentPosition;val attempt=attempts++;PlaybackStats.retries.incrementAndGet();PlaybackStats.state="Retry ${attempt+1}/4";retry=Runnable{
        if(g!=generation || !player.playWhenReady || index !in 0 until player.mediaItemCount)return@Runnable
        val c=store.load() ?: return@Runnable;val old=player.getMediaItemAt(index);val wasRemote=old.mediaMetadata.extras?.getBoolean("remote")?:c.useRemote
        val base=c.copy(useRemote=wasRemote);val chosen=alternative(base)?:base;val q=qualityFor(c,cellular(this));val item=rebuild(old,chosen.copy(bitrate=q));player.replaceMediaItem(index,item);attempts=attempt+1;player.seekTo(index,pos);player.prepare()
    };handler.postDelayed(retry!!,retryDelayMs(attempt))}
    private fun rebuild(item:MediaItem,c:ServerConfig):MediaItem {val m=item.mediaMetadata;val e=m.extras;return songItem(Song(item.mediaId,m.title?.toString().orEmpty(),m.artist?.toString().orEmpty(),m.albumTitle?.toString().orEmpty(),e?.getString("cover"),0,e?.getString("suffix").orEmpty(),e?.getInt("bitrate")?:0,0,starred=e?.getBoolean("starred")?:false,rating=e?.getInt("rating")?:0),NavidromeApi(c))}
    private fun prefetch(){if(!player.playWhenReady || !unmeteredWifi(this))return;val n=player.nextMediaItemIndex;if(n !in 0 until player.mediaItemCount)return;val m=player.getMediaItemAt(n);val local=m.localConfiguration?:return;val key=local.customCacheKey?:return;if(key==prefetchKey)return;writer?.cancel();prefetchKey=key;val spec=DataSpec.Builder().setUri(local.uri).setKey(key).setLength(512*1024L).build();val w=CacheWriter(factory.createDataSource(),spec,null,null);writer=w;io.submit{runCatching{w.cache()}}}
    private fun save(){val c=store.load()?:return;val scope=accountKey(c);if(player.mediaItemCount>0 && player.getMediaItemAt(0).localConfiguration?.customCacheKey?.startsWith("$scope:")!=true)return;val a=JSONArray();for(i in 0 until player.mediaItemCount){val m=player.getMediaItemAt(i);val meta=m.mediaMetadata;val e=meta.extras;a.put(JSONObject().put("id",m.mediaId).put("title",meta.title?.toString()).put("artist",meta.artist?.toString()).put("album",meta.albumTitle?.toString()).put("cover",e?.getString("cover")).put("suffix",e?.getString("suffix")).put("bitrate",e?.getInt("bitrate")?:0).put("starred",e?.getBoolean("starred")?:false).put("rating",e?.getInt("rating")?:0))};prefs.edit().putString("account",scope).putString("tracks",a.toString()).putInt("index",player.currentMediaItemIndex).putLong("position",player.currentPosition).putBoolean("shuffle",player.shuffleModeEnabled).putInt("repeat",player.repeatMode).apply()}
    private fun restore(){runCatching{val c=store.load()?:return;if(prefs.getString("account","")!=accountKey(c))return;val a=JSONArray(prefs.getString("tracks","[]"));val api=NavidromeApi(c.copy(bitrate=qualityFor(c,cellular(this))));val items=(0 until a.length()).map{val o=a.getJSONObject(it);songItem(Song(o.getString("id"),o.optString("title"),o.optString("artist"),o.optString("album"),o.optString("cover").takeIf{it.isNotBlank()},0,o.optString("suffix"),o.optInt("bitrate"),0,starred=o.optBoolean("starred"),rating=o.optInt("rating")),api)};if(items.isNotEmpty()){player.setMediaItems(items,prefs.getInt("index",0).coerceIn(items.indices),prefs.getLong("position",0).coerceAtLeast(0));player.shuffleModeEnabled=prefs.getBoolean("shuffle",false);player.repeatMode=prefs.getInt("repeat",0).coerceIn(0,2);player.playWhenReady=false}}}
    override fun onGetSession(controllerInfo:MediaSession.ControllerInfo)=session
    override fun onDestroy(){handler.removeCallbacksAndMessages(null);writer?.cancel();io.shutdownNow();save();session?.release();player.release();cache.release();session=null;super.onDestroy()}
}
