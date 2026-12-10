package com.rebelmusic.app

import android.app.PendingIntent
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import java.io.IOException
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.media3.common.*
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.*
import androidx.media3.datasource.cache.*
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.analytics.AnalyticsListener
import android.media.AudioManager
import android.os.SystemClock
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.*

fun cellular(context:Context):Boolean { val cm=context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager; return cm.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)==true }
fun unmeteredWifi(context:Context):Boolean { val cm=context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager; val n=cm.getNetworkCapabilities(cm.activeNetwork);return n?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)==true && !cm.isActiveNetworkMetered }
object PlaybackStats { val kbps=AtomicLong(); val bytes=AtomicLong(); val retries=AtomicLong(); val cached=AtomicLong(); @Volatile var state="Idle" }
// Live streams deliberately bypass the music cache. Media3 progressive sources propagate
// the custom cache key into DataSpec; non-live items use the existing cache factory.
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
private class RadioRoutingSource(private val cached:DataSource.Factory,private val live:DataSource.Factory):DataSource {
    private var source:DataSource?=null
    private val listeners=mutableListOf<TransferListener>()
    override fun addTransferListener(transferListener:TransferListener){listeners.add(transferListener);source?.addTransferListener(transferListener)}
    override fun open(dataSpec:DataSpec):Long{val selected=if(dataSpec.key?.startsWith("internet:")==true)live else cached;val ds=selected.createDataSource();source=ds;listeners.forEach{ds.addTransferListener(it)};return ds.open(dataSpec)}
    override fun read(buffer:ByteArray,offset:Int,length:Int):Int=(source?:throw IOException("Data source not open")).read(buffer,offset,length)
    override fun getUri():Uri?=source?.uri
    override fun getResponseHeaders():Map<String,List<String>> = source?.responseHeaders?:emptyMap()
    override fun close(){try{source?.close()}finally{source=null}}
}
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
fun liveItem(s:InternetStation):MediaItem {require(validRadioUrl(s.url));return MediaItem.Builder().setMediaId("internet:${s.id}").setUri(s.url).setCustomCacheKey("internet:${s.id}").setMediaMetadata(MediaMetadata.Builder().setTitle(s.name).setArtist("Internet radio").setExtras(Bundle().apply{putBoolean("internetRadio",true)}).build()).build()}
fun isLiveItem(item:MediaItem?):Boolean = item?.mediaMetadata?.extras?.getBoolean("internetRadio")==true
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
fun songItem(song:Song,api:NavidromeApi,radioToken:String=""):MediaItem {
    val extra=Bundle().apply { putString("radioToken",radioToken);putString("cover",song.cover);putString("suffix",song.suffix);putInt("bitrate",song.bitrate);putInt("quality",api.config.bitrate);putBoolean("starred",song.starred);putInt("rating",song.rating);putBoolean("remote",api.config.useRemote);putBoolean("forcedMp3",api.config.forceMp3);putInt("duration",song.duration);putInt("sampleRate",song.sampleRate);putInt("bitDepth",song.bitDepth);putString("albumId",song.albumId);song.trackGain?.let{putDouble("trackGain",it)};song.albumGain?.let{putDouble("albumGain",it)} }
    return MediaItem.Builder().setMediaId(song.id).setUri(api.stream(song.id)).setCustomCacheKey("${accountKey(api.config)}:${api.config.bitrate}:${if(api.config.forceMp3)"mp3:" else ""}${song.id}")
        .setMediaMetadata(MediaMetadata.Builder().setTitle(song.title).setArtist(song.artist).setAlbumTitle(song.album).setArtworkUri(api.cover(song.cover)?.let(Uri::parse)).setExtras(extra).build()).build()
}
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private val radioScope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private var radioJob:Job?=null
    private var radioNextAttempt=0L
    private var radioToken=""
    private fun refillRadio(){
        val r=RadioRuntime.active.value ?: return
        if(r.token!=radioToken){radioToken=r.token;radioNextAttempt=0;radioJob?.cancel();radioJob=null}
        val c=store.load()?:return
        if(accountKey(c)!=r.account){RadioRuntime.stop();return}
        val current=player.currentMediaItem?:return
        val index=player.currentMediaItemIndex
        if(current.mediaMetadata.extras?.getString("radioToken")!=r.token && (index until player.mediaItemCount).none{player.getMediaItemAt(it).mediaMetadata.extras?.getString("radioToken")==r.token}){RadioRuntime.stop();return}
        if(!refillNeeded(player.mediaItemCount-index-1,player.playWhenReady,player.repeatMode==Player.REPEAT_MODE_ONE) || radioJob?.isActive==true || SystemClock.elapsedRealtime()<radioNextAttempt)return
        val queued=(index until player.mediaItemCount).map{player.getMediaItemAt(it).mediaId}.toSet()
        radioJob=radioScope.launch {
            try {
                RadioRuntime.status.value="Finding more music…"
                val tracks=stationBatch(NavidromeApi(c),r.station,queued,RadioStore(this@PlaybackService,r.account).recent(),RadioStore(this@PlaybackService,r.account).recentArtists()+(index until player.mediaItemCount).map{player.getMediaItemAt(it).mediaMetadata.artist?.toString().orEmpty()})
                if(RadioRuntime.active.value?.token!=r.token || !player.playWhenReady || player.mediaItemCount==0)return@launch
                val now=player.currentMediaItemIndex
                val existing=(now until player.mediaItemCount).map{player.getMediaItemAt(it).mediaId}.toSet()
                val fresh=if(r.station.kind==RadioKind.ALBUM && tracks.any{it.id in existing})emptyList()else tracks.filter{it.id !in existing}
                if(fresh.isEmpty()){RadioRuntime.status.value="No new matches; retrying in 30 seconds";radioNextAttempt=SystemClock.elapsedRealtime()+30000;return@launch}
                val api=NavidromeApi(c.copy(bitrate=qualityFor(c,cellular(this@PlaybackService))))
                val ended=player.playbackState==Player.STATE_ENDED
                val firstNew=player.mediaItemCount
                player.addMediaItems(fresh.map{songItem(it,api,r.token)})
                if(ended && AudioRuntime.sleepMode=="Off"){player.seekToDefaultPosition(firstNew);player.prepare();player.play()}
                if(player.currentMediaItemIndex>60)player.removeMediaItems(0,player.currentMediaItemIndex-40)
                RadioRuntime.status.value="On air · ${r.station.name}"
                radioNextAttempt=SystemClock.elapsedRealtime()+5000
            }catch(e:CancellationException){throw e}catch(_:Exception){if(RadioRuntime.active.value?.token==r.token){RadioRuntime.status.value="Station temporarily unavailable; retrying in 30 seconds";radioNextAttempt=SystemClock.elapsedRealtime()+30000}}
        }
    }
    private var session:MediaSession?=null
    private lateinit var player:ExoPlayer
    private lateinit var store:CredentialStore
    private lateinit var cache:SimpleCache
    private lateinit var factory:CacheDataSource.Factory
    private val handler=Handler(Looper.getMainLooper())
    private val io=Executors.newSingleThreadExecutor()
    private var writer:CacheWriter?=null
    private var secondWriter:CacheWriter?=null
    private var timerTrack=""
    private var timerAlbum=""
    private var lastTimerMode="Off"
    private var lastTimerGeneration=-1L
    private var lastPlaying=false
    private var fadeStarted=0L
    private val audioTick=object:Runnable{override fun run(){
        val now=SystemClock.elapsedRealtime();val mode=AudioRuntime.sleepMode;val current=player.currentMediaItem;val album=albumKey(current)
        if(mode!=lastTimerMode || lastTimerGeneration!=AudioRuntime.timerGeneration){lastTimerGeneration=AudioRuntime.timerGeneration;timerTrack=current?.mediaId.orEmpty();timerAlbum=album;lastTimerMode=mode}
        val nextAlbum=albumKey(player.nextMediaItemIndex.takeIf{it in 0 until player.mediaItemCount}?.let{player.getMediaItemAt(it)})
        val pauseAtEnd=mode=="Song" || (mode=="Album" && nextAlbum!=album)
        if(player.pauseAtEndOfMediaItems!=pauseAtEnd)player.setPauseAtEndOfMediaItems(pauseAtEnd)
        val remaining=when(mode){"Minutes"->AudioRuntime.sleepUntil-now;"Song"->if(player.duration>0)player.duration-player.currentPosition else Long.MAX_VALUE;"Album"->if(player.duration>0 && albumKey(player.nextMediaItemIndex.takeIf{it in 0 until player.mediaItemCount}?.let{player.getMediaItemAt(it)})!=album)player.duration-player.currentPosition else Long.MAX_VALUE;else->Long.MAX_VALUE}
        if(mode!="Off" && (remaining<=0 || player.playbackState==Player.STATE_ENDED || (mode=="Song" && timerTrack!=current?.mediaId) || (mode=="Album" && timerAlbum!=album))){player.pause();AudioRuntime.sleepMode="Off";AudioRuntime.sleepUntil=0}
        val playing=player.isPlaying;if(playing && !lastPlaying)fadeStarted=now;lastPlaying=playing
        val settings=AudioRuntime.settings;AudioRuntime.stationPreset=RadioRuntime.active.value?.takeIf{current?.mediaMetadata?.extras?.getString("radioToken")==it.token}?.station?.eqPreset.orEmpty();val fadeMs=AudioRuntime.fadeMs.toFloat();val intro=if(settings.fade && playing)((now-fadeStarted)/fadeMs).coerceIn(0f,1f) else 1f
        val outro=if(settings.fade && !settings.albumMode && (nextAlbum!=album || album.isBlank()) && player.duration>0)((player.duration-player.currentPosition)/fadeMs).coerceIn(0f,1f) else 1f
        val sleep=if(AudioRuntime.sleepMode!="Off" && AudioRuntime.sleepFade && remaining!=Long.MAX_VALUE)(remaining/10000f).coerceIn(0f,1f) else 1f
        AudioRuntime.fadeFactor=minOf(intro,outro,sleep);val e=current?.mediaMetadata?.extras
        AudioRuntime.replayDb=selectedGain(settings.replay,e?.takeIf{it.containsKey("trackGain")}?.getDouble("trackGain"),e?.takeIf{it.containsKey("albumGain")}?.getDouble("albumGain"))
        AudioRuntime.bufferMs=(player.bufferedPosition-player.currentPosition).coerceAtLeast(0);val f=player.audioFormat;AudioRuntime.input=f?.let{"${it.sampleMimeType} · ${it.sampleRate} Hz · ${it.channelCount}ch · ${if(it.bitrate>0)it.bitrate/1000 else 0} kbps"}?:"Unknown"
        if(playing || mode!="Off")handler.postDelayed(this,250) else handler.postDelayed(this,1500)
    }}
    private fun albumKey(m:MediaItem?):String {if(m==null)return "";val d=m.mediaMetadata;return d.extras?.getString("albumId").orEmpty().ifBlank{ "${d.artist}|${d.albumTitle}" }}
    private var prefetchKey=""
    private var attempts=0
    private var retry:Runnable?=null
    private var generation=0
    private var lastScrobble=""
    private var playedMs=0L
    private var playingSince=0L
    private fun accruePlay(){val now=SystemClock.elapsedRealtime();if(playingSince>0)playedMs+=(now-playingSince).coerceAtLeast(0);playingSince=if(player.isPlaying)now else 0L}
    private var lastBytes=0L
    private var lastId=""
    private var lastQuality=-1
    private var widgetArtKey=""
    private var widgetArtJob:Job?=null
    private fun updateWidget(){runCatching{updateWidgetInternal()}}
    private fun updateWidgetInternal(){val m=player.currentMediaItem;val d=m?.mediaMetadata;val title=d?.title?.toString().orEmpty();val artist=d?.artist?.toString().orEmpty();val art=d?.artworkUri?.toString().orEmpty();val key=m?.mediaId.orEmpty()+":"+art;WidgetState.update(this,title,artist,player.playWhenReady && player.playbackState!=Player.STATE_ENDED);if(!WidgetState.artworkNeeded(this)){widgetArtKey="";return};if(widgetArtKey==key)return;widgetArtKey=key;widgetArtJob?.cancel();WidgetState.artwork=null;WidgetState.refresh(this);if(art.isNotBlank())widgetArtJob=radioScope.launch{try{val req=coil.request.ImageRequest.Builder(this@PlaybackService).data(art).size(192).allowHardware(false).build();val result=this@PlaybackService.imageLoader.execute(req);if(result is coil.request.SuccessResult && widgetArtKey==key){WidgetState.artwork=result.drawable.toBitmap(192,192);WidgetState.refresh(this@PlaybackService)}}catch(e:CancellationException){throw e}catch(_:Exception){}}}

    private val prefs by lazy { getSharedPreferences("queue_v2",MODE_PRIVATE) }
    private val tick=object:Runnable { override fun run(){ accruePlay();if(player.isPlaying){val id=player.currentMediaItem?.mediaId.orEmpty();if(!isLiveItem(player.currentMediaItem) && id.isNotBlank() && id!=lastScrobble && playedMs>=scrobbleThreshold(player.duration)){lastScrobble=id;recordHistory();val c=store.load();if(c!=null)io.submit{runCatching{kotlinx.coroutines.runBlocking{NavidromeApi(c).scrobble(id)}}} } }; if(player.mediaItemCount>0 && (player.isPlaying || prefs.getString("radioToken","")!=RadioRuntime.active.value?.token.orEmpty())) save(); val total=PlaybackStats.bytes.get();PlaybackStats.kbps.set((total-lastBytes)*8/5000);lastBytes=total;if(player.isPlaying)refreshFutureQuality();if(!unmeteredWifi(this@PlaybackService)){writer?.cancel();secondWriter?.cancel();prefetchKey=""} else if(player.isPlaying)prefetch();PlaybackStats.cached.set(cache.cacheSpace); refillRadio(); updateWidget(); handler.postDelayed(this,5000) } }
    override fun onCreate(){super.onCreate();store=CredentialStore(this)
        cache=SimpleCache(File(cacheDir,"stream_v2"),LeastRecentlyUsedCacheEvictor(store.cacheMb*1024L*1024L),StandaloneDatabaseProvider(this))
        val upstream=DefaultHttpDataSource.Factory().setConnectTimeoutMs(10000).setReadTimeoutMs(20000).setTransferListener(object:TransferListener{
            override fun onTransferInitializing(source:DataSource,dataSpec:DataSpec,isNetwork:Boolean){}
            override fun onTransferStart(source:DataSource,dataSpec:DataSpec,isNetwork:Boolean){}
            override fun onBytesTransferred(source:DataSource,dataSpec:DataSpec,isNetwork:Boolean,bytesTransferred:Int){if(isNetwork)PlaybackStats.bytes.addAndGet(bytesTransferred.toLong())}
            override fun onTransferEnd(source:DataSource,dataSpec:DataSpec,isNetwork:Boolean){}
        })
        AudioRuntime.settings=AudioStore(this).load();AudioRuntime.limiter=PremiumPreferences(this).limiter;AudioRuntime.fadeMs=PremiumPreferences(this).fadeMs;AudioRuntime.outputPreset=PremiumPreferences(this).let{it.outputPreset(it.outputProfile)}
        factory=CacheDataSource.Factory().setEventListener(object:CacheDataSource.EventListener{override fun onCachedBytesRead(cacheSizeBytes:Long,cachedBytesRead:Long){AudioRuntime.cacheRead.addAndGet(cachedBytesRead)};override fun onCacheIgnored(reason:Int){}}).setCache(cache).setUpstreamDataSourceFactory(upstream).setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        val renderers=object:DefaultRenderersFactory(this){override fun buildAudioSink(context:Context,enableFloatOutput:Boolean,enableAudioTrackPlaybackParams:Boolean):AudioSink=DefaultAudioSink.Builder(context).setEnableFloatOutput(false).setAudioProcessors(arrayOf(RebelAudioProcessor())).build()}
        val b=bufferPreset(AudioRuntime.settings.buffer)
        player=ExoPlayer.Builder(this,renderers).setLoadControl(DefaultLoadControl.Builder().setBufferDurationsMs(b[0],b[1],b[2],b[3]).build()).setMediaSourceFactory(DefaultMediaSourceFactory(this).setDataSourceFactory(DataSource.Factory{RadioRoutingSource(factory,upstream)})).build().apply{
            setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),true);setHandleAudioBecomingNoisy(true);setWakeMode(C.WAKE_MODE_LOCAL)
        }
        player.addAnalyticsListener(object:AnalyticsListener{override fun onAudioUnderrun(eventTime:AnalyticsListener.EventTime,bufferSize:Int,bufferSizeMs:Long,elapsedSinceLastFeedMs:Long){AudioRuntime.underruns++}})
        restore()
        player.addListener(object:Player.Listener{
            override fun onEvents(player:Player,events:Player.Events){updateWidget()}
            override fun onIsPlayingChanged(isPlaying:Boolean){accruePlay()}
            override fun onMediaItemTransition(mediaItem:MediaItem?,reason:Int){if(lastTimerGeneration==AudioRuntime.timerGeneration && ((AudioRuntime.sleepMode=="Song" && reason in listOf(Player.MEDIA_ITEM_TRANSITION_REASON_AUTO,Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT)) || (AudioRuntime.sleepMode=="Album" && timerAlbum!=albumKey(mediaItem)))){player.pause();AudioRuntime.sleepMode="Off";AudioRuntime.fadeFactor=1f};val e=mediaItem?.mediaMetadata?.extras;AudioRuntime.stationPreset=RadioRuntime.active.value?.takeIf{e?.getString("radioToken")==it.token}?.station?.eqPreset.orEmpty();AudioRuntime.replayDb=selectedGain(AudioRuntime.settings.replay,e?.takeIf{it.containsKey("trackGain")}?.getDouble("trackGain"),e?.takeIf{it.containsKey("albumGain")}?.getDouble("albumGain"));val id=mediaItem?.mediaId.orEmpty();if(id!=lastId || reason==Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT || reason==Player.MEDIA_ITEM_TRANSITION_REASON_AUTO){lastId=id;generation++;attempts=0;playedMs=0;playingSince=if(player.isPlaying)SystemClock.elapsedRealtime()else 0L;lastScrobble="";cancelRetry()};save();prefetch()}
            override fun onTimelineChanged(timeline:Timeline,reason:Int){save();prefetch()}
            override fun onPlayWhenReadyChanged(playWhenReady:Boolean,reason:Int){if(!playWhenReady && reason==Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM && AudioRuntime.sleepMode in listOf("Song","Album")){AudioRuntime.sleepMode="Off";AudioRuntime.fadeFactor=1f;player.setPauseAtEndOfMediaItems(false)};save();if(playWhenReady)prefetch() else {writer?.cancel();secondWriter?.cancel();prefetchKey="";cancelRetry()}}
            override fun onPositionDiscontinuity(oldPosition:Player.PositionInfo,newPosition:Player.PositionInfo,reason:Int){save()}
            override fun onPlaybackStateChanged(state:Int){PlaybackStats.state=when(state){Player.STATE_READY->"Ready";Player.STATE_BUFFERING->"Buffering";Player.STATE_ENDED->"Ended";else->"Idle"};if(state==Player.STATE_READY){attempts=0;prefetch()}}
            override fun onPlayerError(error:PlaybackException){PlaybackStats.state=error.errorCodeName; if(player.playWhenReady && (error.errorCode in 2000..2999 || error.errorCode in 3000..4999)) scheduleRetry(error.errorCode in 3000..4999)}
        })
        val activity=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        session=MediaSession.Builder(this,player).setSessionActivity(activity).build();updateWidget();handler.postDelayed(tick,5000);handler.post(audioTick)
    }
    private fun refreshFutureQuality(){
        if(isLiveItem(player.currentMediaItem))return;val c=store.load()?:return;val q=qualityFor(c,cellular(this));if(lastQuality==q)return;lastQuality=q
        writer?.cancel();secondWriter?.cancel();prefetchKey="";val current=player.currentMediaItemIndex
        for(i in 0 until player.mediaItemCount){if(i==current)continue;val m=player.getMediaItemAt(i);if(m.mediaMetadata.extras?.getInt("quality")!=q){val remote=m.mediaMetadata.extras?.getBoolean("remote")?:c.useRemote;runCatching{player.replaceMediaItem(i,rebuild(m,c.copy(useRemote=remote,bitrate=q)))}}}
    }
    private fun recordHistory(){val c=store.load()?:return;val m=player.currentMediaItem?:return;val d=m.mediaMetadata;val key=accountKey(c);val event=ListenEvent(m.mediaId,d.title?.toString().orEmpty(),d.artist?.toString().orEmpty(),d.albumTitle?.toString().orEmpty(),System.currentTimeMillis());io.submit{runCatching{SmartStore(this,key).use{it.record(event)}}};val history=getSharedPreferences("history_v2",MODE_PRIVATE);RadioRuntime.active.value?.takeIf{it.account==key && d.extras?.getString("radioToken")==it.token}?.let{RadioStore(this,key).record(m.mediaId,d.title?.toString().orEmpty(),d.artist?.toString().orEmpty(),it.station.name)};val old=runCatching{JSONArray(history.getString(key,"[]"))}.getOrDefault(JSONArray());val item=JSONObject().put("id",m.mediaId).put("title",d.title?.toString()).put("artist",d.artist?.toString()).put("album",d.albumTitle?.toString()).put("cover",d.extras?.getString("cover")).put("suffix",d.extras?.getString("suffix")).put("bitrate",d.extras?.getInt("bitrate")?:0);val next=JSONArray().put(item);for(i in 0 until old.length()){val o=old.optJSONObject(i)?:continue;if(o.optString("id")!=m.mediaId && next.length()<200)next.put(o)};history.edit().putString(key,next.toString()).apply()}
    private fun cancelRetry(){retry?.let(handler::removeCallbacks);retry=null}
    private fun scheduleRetry(transcode:Boolean=false){cancelRetry();if(attempts>=4){PlaybackStats.state="Retry limit reached";return};val g=generation;val index=player.currentMediaItemIndex;val pos=player.currentPosition;val attempt=attempts++;PlaybackStats.retries.incrementAndGet();PlaybackStats.state="Retry ${attempt+1}/4";retry=Runnable{
        if(g!=generation || !player.playWhenReady || index !in 0 until player.mediaItemCount)return@Runnable
        val old=player.getMediaItemAt(index);if(isLiveItem(old)){player.seekToDefaultPosition(index);player.prepare();return@Runnable};val c=store.load() ?: return@Runnable;val wasRemote=old.mediaMetadata.extras?.getBoolean("remote")?:c.useRemote
        val base=c.copy(useRemote=wasRemote);val chosen=if(transcode)base else alternative(base)?:base;val q=if(transcode)192 else qualityFor(c,cellular(this));val item=rebuild(old,chosen.copy(bitrate=q,forceMp3=transcode));player.replaceMediaItem(index,item);attempts=attempt+1;player.seekTo(index,pos);player.prepare()
    };handler.postDelayed(retry!!,retryDelayMs(attempt))}
    private fun rebuild(item:MediaItem,c:ServerConfig):MediaItem {val m=item.mediaMetadata;val e=m.extras;return songItem(Song(item.mediaId,m.title?.toString().orEmpty(),m.artist?.toString().orEmpty(),m.albumTitle?.toString().orEmpty(),e?.getString("cover"),0,e?.getString("suffix").orEmpty(),e?.getInt("bitrate")?:0,0,starred=e?.getBoolean("starred")?:false,rating=e?.getInt("rating")?:0,sampleRate=e?.getInt("sampleRate")?:0,bitDepth=e?.getInt("bitDepth")?:0,trackGain=e?.takeIf{it.containsKey("trackGain")}?.getDouble("trackGain"),albumGain=e?.takeIf{it.containsKey("albumGain")}?.getDouble("albumGain"),albumId=e?.getString("albumId").orEmpty()).copy(duration=e?.getInt("duration")?:0),NavidromeApi(c),e?.getString("radioToken").orEmpty())}
    private fun prefetch(){if(isLiveItem(player.currentMediaItem))return;if(!player.playWhenReady || !unmeteredWifi(this))return;val n=player.nextMediaItemIndex;if(n !in 0 until player.mediaItemCount)return;val m=player.getMediaItemAt(n);val local=m.localConfiguration?:return;val key=local.customCacheKey?:return;if(key==prefetchKey)return;writer?.cancel();secondWriter?.cancel();prefetchKey=key;val spec=DataSpec.Builder().setUri(local.uri).setKey(key).setLength(512*1024L).build();val w=CacheWriter(factory.createDataSource(),spec,null,null);writer=w;io.submit{runCatching{w.cache()}};if(!player.shuffleModeEnabled && n+1<player.mediaItemCount){val second=player.getMediaItemAt(n+1).localConfiguration;if(second!=null){val k=second.customCacheKey;if(k!=null && k!=key){val sw=CacheWriter(factory.createDataSource(),DataSpec.Builder().setUri(second.uri).setKey(k).setLength(512*1024L).build(),null,null);secondWriter=sw;io.submit{runCatching{sw.cache()}}}}}}
    private fun save(){val c=store.load()?:return;val scope=accountKey(c);if(player.mediaItemCount>0 && isLiveItem(player.currentMediaItem)){prefs.edit().remove("tracks").remove("radioToken").remove("radioSession").apply();return};if(player.mediaItemCount>0 && player.getMediaItemAt(0).localConfiguration?.customCacheKey?.startsWith("$scope:")!=true)return;val a=JSONArray();for(i in 0 until player.mediaItemCount){val m=player.getMediaItemAt(i);val meta=m.mediaMetadata;val e=meta.extras;a.put(JSONObject().put("id",m.mediaId).put("radioToken",e?.getString("radioToken")).put("title",meta.title?.toString()).put("artist",meta.artist?.toString()).put("album",meta.albumTitle?.toString()).put("cover",e?.getString("cover")).put("suffix",e?.getString("suffix")).put("bitrate",e?.getInt("bitrate")?:0).put("starred",e?.getBoolean("starred")?:false).put("rating",e?.getInt("rating")?:0).put("duration",e?.getInt("duration")?:0).put("sampleRate",e?.getInt("sampleRate")?:0).put("bitDepth",e?.getInt("bitDepth")?:0).put("albumId",e?.getString("albumId")).put("trackGain",e?.takeIf{it.containsKey("trackGain")}?.getDouble("trackGain")).put("albumGain",e?.takeIf{it.containsKey("albumGain")}?.getDouble("albumGain")))};val active=RadioRuntime.active.value?.takeIf{r->r.account==scope && (0 until player.mediaItemCount).any{player.getMediaItemAt(it).mediaMetadata.extras?.getString("radioToken")==r.token}};prefs.edit().putString("radioSession",active?.let{encodeStations(listOf(it.station))}.orEmpty()).putString("radioToken",active?.token.orEmpty()).putString("account",scope).putString("tracks",a.toString()).putInt("index",player.currentMediaItemIndex).putLong("position",player.currentPosition).putBoolean("shuffle",player.shuffleModeEnabled).putInt("repeat",player.repeatMode).apply()}
    private fun restore(){runCatching{val c=store.load()?:return;if(prefs.getString("account","")!=accountKey(c))return;val a=JSONArray(prefs.getString("tracks","[]"));val api=NavidromeApi(c.copy(bitrate=qualityFor(c,cellular(this))));val savedToken=prefs.getString("radioToken","").orEmpty();val savedStation=decodeStations(prefs.getString("radioSession","").orEmpty()).firstOrNull();val items=(0 until a.length()).map{val o=a.getJSONObject(it);songItem(Song(o.getString("id"),o.optString("title"),o.optString("artist"),o.optString("album"),o.optString("cover").takeIf{it.isNotBlank()},0,o.optString("suffix"),o.optInt("bitrate"),0,starred=o.optBoolean("starred"),rating=o.optInt("rating"),sampleRate=o.optInt("sampleRate"),bitDepth=o.optInt("bitDepth"),trackGain=o.optDouble("trackGain").takeIf{it.isFinite()},albumGain=o.optDouble("albumGain").takeIf{it.isFinite()},albumId=o.optString("albumId")).copy(duration=o.optInt("duration")),api,o.optString("radioToken").takeIf{it==savedToken && savedStation!=null}.orEmpty())};if(items.isNotEmpty()){player.setMediaItems(items,prefs.getInt("index",0).coerceIn(items.indices),prefs.getLong("position",0).coerceAtLeast(0));player.shuffleModeEnabled=prefs.getBoolean("shuffle",false);player.repeatMode=prefs.getInt("repeat",0).coerceIn(0,2);player.playWhenReady=false;if(savedStation!=null && savedToken.isNotBlank() && items.any{it.mediaMetadata.extras?.getString("radioToken")==savedToken}){RadioRuntime.active.value=RadioSession(savedStation,accountKey(c),savedToken);RadioRuntime.status.value="Restored · ${savedStation.name}"}}}}
    override fun onGetSession(controllerInfo:MediaSession.ControllerInfo)=session
    override fun onDestroy(){save();runCatching{WidgetState.update(this,player.mediaMetadata.title?.toString().orEmpty(),player.mediaMetadata.artist?.toString().orEmpty(),false)};radioScope.cancel();RadioRuntime.stop();handler.removeCallbacksAndMessages(null);writer?.cancel();secondWriter?.cancel();io.shutdownNow();session?.release();player.release();cache.release();session=null;super.onDestroy()}
}
