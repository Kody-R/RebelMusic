package com.rebelmusic.app

import android.content.Context
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

object AudioRuntime {
    @Volatile var settings=AudioSettings()
    @Volatile var replayDb=0.0
    @Volatile var visualActive=false
    @Volatile var foreground=false
    @Volatile var meters=MeterReading()
    @Volatile var stationPreset=""
    @Volatile var outputPreset=""
    @Volatile var limiter=false
    @Volatile var fadeMs=750
    @Volatile var spectrum=List(16){0f}
    @Volatile var pcm="Unknown"
    @Volatile var input="Unknown"
    @Volatile var output="Unknown"
    @Volatile var bufferMs=0L
    @Volatile var underruns=0L
    val cacheRead=java.util.concurrent.atomic.AtomicLong()
    @Volatile var sleepUntil=0L
    @Volatile var sleepMode="Off"
    @Volatile var timerGeneration=0L
    @Volatile var sleepFade=true
    @Volatile var fadeFactor=1f
    fun cacheReadShare():String { val cached=cacheRead.get();val total=cached+PlaybackStats.bytes.get();return if(total>0) "${cached*100/total}% (session byte share, includes prefetch)" else "No data" }
    fun diagnostics()="Source/decoder input: $input\nPCM processing: $pcm\nOutput devices (connected): $output\nBuffer: $bufferMs ms\nUnderruns: $underruns\nCache bytes read: ${cacheRead.get()}\nNetwork bytes (including prefetch): ${PlaybackStats.bytes.get()}\nCache byte share: ${cacheReadShare()}\nRetries: ${PlaybackStats.retries.get()}\nState: ${PlaybackStats.state}\nDSP: ${if(settings.enabled) "On" else "Bypassed"}"
}
class AudioStore(context:Context){
    private val p=context.getSharedPreferences("audio_v3",Context.MODE_PRIVATE)
    fun load()=AudioSettings(p.getBoolean("enabled",false),p.getString("bands","")!!.split(',').mapNotNull{it.toIntOrNull()}.takeIf{it.size==10}?.map{it.coerceIn(-12,12)}?:audioPresets.getValue("Flat"),p.getInt("preamp",0),p.getInt("bass",0),p.getInt("treble",0),p.getBoolean("protect",true),p.getString("replay","Off")!!,p.getBoolean("mono",false),p.getInt("balance",0),p.getBoolean("fade",false),p.getBoolean("album",false),p.getString("buffer","Balanced")!!,p.getString("visual","Bars")!!)
    fun save(s:AudioSettings){AudioRuntime.settings=s;p.edit().putBoolean("enabled",s.enabled).putString("bands",s.bands.joinToString(",")).putInt("preamp",s.preamp).putInt("bass",s.bass).putInt("treble",s.treble).putBoolean("protect",s.protect).putString("replay",s.replay).putBoolean("mono",s.mono).putInt("balance",s.balance).putBoolean("fade",s.fade).putBoolean("album",s.albumMode).putString("buffer",s.buffer).putString("visual",s.visual).apply()}
    fun custom():Map<String,List<Int>> = p.getStringSet("custom",emptySet())!!.mapNotNull{val i=it.indexOf(':');if(i<1)null else {val b=it.substring(i+1).split(',').mapNotNull{v->v.toIntOrNull()};if(b.size==10)it.substring(0,i) to b else null}}.toMap()
    fun savePreset(name:String,bands:List<Int>){val n=name.trim().replace(':','-').take(40);if(n.isBlank())return;val all=custom()+ (n to bands);p.edit().putStringSet("custom",all.map{(k,v)->"$k:${v.joinToString(",")}"}.toSet()).apply()}
}
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class RebelAudioProcessor:BaseAudioProcessor(){
    private var previous:AudioSettings?=null
    private var filters=emptyArray<List<PeakFilter>>()
    private var sampleRate=0
    private var channels=0
    private val samples=DoubleArray(512)
    private var sampleIndex=0
    private var lastSpectrum=0L
    private var gain=1.0
    override fun onConfigure(inputAudioFormat:AudioFormat):AudioFormat = if(inputAudioFormat.encoding==C.ENCODING_PCM_16BIT)inputAudioFormat else AudioFormat.NOT_SET
    override fun onFlush(){previous=null;sampleIndex=0;gain=1.0;sampleRate=inputAudioFormat.sampleRate;channels=inputAudioFormat.channelCount;AudioRuntime.pcm="${sampleRate} Hz · ${channels}ch · PCM 16-bit"}
    override fun queueInput(inputBuffer:ByteBuffer){
        val base=AudioRuntime.settings;val s=audioPresets[AudioRuntime.stationPreset.ifBlank{AudioRuntime.outputPreset}]?.let{base.copy(enabled=true,bands=it)}?:base;val n=inputBuffer.remaining();val out=replaceOutputBuffer(n).order(ByteOrder.nativeOrder());inputBuffer.order(ByteOrder.nativeOrder())
        if(channels<=0){out.put(inputBuffer);out.flip();return}
        if(s!=previous){filters=Array(channels){effectiveBands(s).mapIndexedNotNull{i,d->val hz=eqFrequencies[i];if(d==0 || hz>=sampleRate*.45)null else PeakFilter(sampleRate,hz,d)}};previous=s}
        val target=if(s.enabled)safeGain(s,AudioRuntime.replayDb) else 1.0
        val frame=DoubleArray(channels);var sl=0.0;var sr=0.0;var pl=0.0;var pr=0.0;var count=0;val measure=AudioRuntime.visualActive && AudioRuntime.foreground
        while(inputBuffer.remaining()>=channels*2){for(c in 0 until channels)frame[c]=inputBuffer.short/32768.0
            gain+=(target-gain)*0.002
            if(s.enabled && s.mono && channels==2){val m=(frame[0]+frame[1])/2;frame[0]=m;frame[1]=m}
            for(c in 0 until channels){var x=frame[c];if(s.enabled){x*=gain;for(f in filters[c])x=f.process(x);x*=balanceGain(s.balance,c)};x*=AudioRuntime.fadeFactor;if(AudioRuntime.limiter)x=softLimit(x);out.putShort(pcm16(x));if(measure){val v=x.coerceIn(-1.0,1.0);if(c==0){sl+=v*v;pl=max(pl,abs(v));count++;if(channels==1){sr+=v*v;pr=max(pr,abs(v))}}else if(c==1){sr+=v*v;pr=max(pr,abs(v))}};if(c==0 && AudioRuntime.visualActive && AudioRuntime.foreground){samples[sampleIndex++]=x;if(sampleIndex==samples.size){sampleIndex=0;val now=SystemClock.elapsedRealtime();if(now-lastSpectrum>=100){lastSpectrum=now;AudioRuntime.spectrum=(0 until 16).map{band->val hz=60.0*1.55.pow(band);if(hz>=sampleRate/2)0f else {val w=2*PI*hz/sampleRate;val coeff=2*cos(w);var q1=0.0;var q2=0.0;for(i in samples.indices){val q=samples[i]*(.5-.5*cos(2*PI*i/(samples.size-1)))+coeff*q1-q2;q2=q1;q1=q};(sqrt(max(0.0,q1*q1+q2*q2-coeff*q1*q2))/samples.size*8).toFloat().coerceIn(0f,1f)}}}}}}}
        if(measure && count>0)AudioRuntime.meters=meterReading(sl,sr,pl,pr,count);if(inputBuffer.hasRemaining())out.put(inputBuffer);out.flip()
    }
}
