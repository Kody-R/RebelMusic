package com.rebelmusic.app

import android.content.Intent
import android.media.AudioManager
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

@Composable internal fun AudioLab(vm:MusicViewModel,back:()->Unit){
    val context=LocalContext.current;val store=remember{AudioStore(context)};var s by remember{mutableStateOf(store.load())};var custom by remember{mutableStateOf(store.custom())};var name by remember{mutableStateOf("")}
    fun update(next:AudioSettings){s=next;store.save(next);vm.applyAlbumMode(next.albumMode)}
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        TextButton(onClick=back){Text("‹ Now Playing")};PolishedPanel(Modifier.fillMaxWidth()){Text("AUDIO LAB",style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary);Text("Sound, your way",style=MaterialTheme.typography.headlineMedium);Text("Software processing · 16-bit PCM path",color=MaterialTheme.colorScheme.onSurfaceVariant)}
        AudioToggle("Enable DSP",s.enabled){update(s.copy(enabled=it))}
        Text("Equalizer presets",fontWeight=FontWeight.Bold)
        LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){items((audioPresets+custom).entries.toList()){entry->FilterChip(selected=s.bands==entry.value,onClick={update(s.copy(bands=entry.value))},label={Text(entry.key)})}}
        Row(verticalAlignment=Alignment.CenterVertically){OutlinedTextField(name,{name=it},Modifier.weight(1f),label={Text("Custom preset name")},singleLine=true);TextButton(onClick={store.savePreset(name,s.bands);custom=store.custom();name=""},enabled=name.isNotBlank()){Text("Save")}}
        PolishedPanel(Modifier.fillMaxWidth(),"10-BAND EQUALIZER"){eqFrequencies.forEachIndexed{i,hz->AudioSlider("$hz Hz",s.bands[i],-12..12,"dB"){v->update(s.copy(bands=s.bands.mapIndexed{j,x->if(i==j)v else x}))}}}
        AudioSlider("Preamp",s.preamp,-12..6,"dB"){update(s.copy(preamp=it))};AudioSlider("Bass",s.bass,-6..6,"dB"){update(s.copy(bass=it))};AudioSlider("Treble",s.treble,-6..6,"dB"){update(s.copy(treble=it))}
        AudioToggle("Conservative clipping headroom",s.protect){update(s.copy(protect=it))};AudioToggle("Mono (stereo sources)",s.mono){update(s.copy(mono=it))};AudioSlider("Stereo balance (L / R)",s.balance,-100..100,"%"){update(s.copy(balance=it))}
        Text("ReplayGain (when metadata is supplied)");Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("Off","Track","Album").forEach{v->FilterChip(s.replay==v,{update(s.copy(replay=v))},{Text(v)})}}
        val premium=remember{PremiumPreferences(context)};var limiter by remember{mutableStateOf(premium.limiter)};var fadeMs by remember{mutableIntStateOf(premium.fadeMs)};var speed by remember{mutableFloatStateOf(1f)};AudioToggle("Soft peak limiter",limiter){limiter=it;premium.limiter=it};var profile by remember{mutableStateOf(premium.outputProfile)};var outputPreset by remember{mutableStateOf(premium.outputPreset(profile))};Text("Output EQ profile (select your device type)");LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){items(listOf("Default","Phone speaker","Wired headphones","Bluetooth")){v->FilterChip(profile==v,{profile=v;premium.outputProfile=v;outputPreset=premium.outputPreset(v)},{Text(v)})}};LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){items(listOf("")+audioPresets.keys){v->FilterChip(outputPreset==v,{outputPreset=v;premium.setOutputPreset(profile,v)},{Text(v.ifBlank{"Use base EQ"})})}};Text("Station preset takes precedence. Profile selection is manual.",style=MaterialTheme.typography.bodySmall);Text("Playback speed: ${"%.2f".format(speed)}×");Slider(speed,{speed=it;vm.speed(it)},valueRange=.5f..2f,steps=5);AudioSlider("Fade time",fadeMs,250..5000,"ms"){fadeMs=it;premium.fadeMs=it};Text("Transitions",fontWeight=FontWeight.Bold);Text("Media3 continuous queue playback; gapless depends on source and decoder. True overlapping crossfade is not supported in this release.")
        AudioToggle("Soft start and end fades",s.fade){update(s.copy(fade=it))};AudioToggle("Album mode (disable shuffle and end fades)",s.albumMode){update(s.copy(albumMode=it))}
        Text("Buffer preset (applies after service restart)");listOf("Low latency","Balanced","Maximum stability").forEach{v->FilterChip(s.buffer==v,{update(s.copy(buffer=v))},{Text(v)})}
        Text("Spectrum style");Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("Off","Bars","Line").forEach{v->FilterChip(s.visual==v,{update(s.copy(visual=v))},{Text(v)})}}
        OutlinedButton(onClick={update(AudioSettings())}){Text("Reset audio settings")}
    }
}
@Composable private fun AudioToggle(label:String,value:Boolean,change:(Boolean)->Unit){Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(label,Modifier.weight(1f));Switch(value,change)}}
@Composable private fun AudioSlider(label:String,value:Int,range:IntRange,unit:String,change:(Int)->Unit){Row(verticalAlignment=Alignment.CenterVertically){Text(label,Modifier.width(100.dp));Slider(value.toFloat().coerceIn(range.first.toFloat(),range.last.toFloat()),{change(it.toInt())},Modifier.weight(1f),valueRange=range.first.toFloat()..range.last.toFloat());Text("$value $unit",Modifier.width(65.dp))}}
@Composable internal fun AudioSpectrum(playing:Boolean){
    val style=AudioRuntime.settings.visual;var values by remember{mutableStateOf(AudioRuntime.spectrum)};val color=MaterialTheme.colorScheme.primary;val secondary=MaterialTheme.colorScheme.secondary;val theme=LocalVisualTheme.current
    DisposableEffect(style,playing){AudioRuntime.visualActive=playing && style!="Off";onDispose{AudioRuntime.visualActive=false}}
    LaunchedEffect(playing,style){while(playing && style!="Off"){values=AudioRuntime.spectrum;delay(100)}}
    if(theme.face in listOf(PlayerFace.RECEIVER,PlayerFace.STUDIO) && style!="Off")StereoMeters(playing)
    if(style!="Off")Canvas(Modifier.fillMaxWidth().height(if(theme.face==PlayerFace.RECEIVER)100.dp else if(theme.compact)58.dp else 66.dp).clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.5f)).padding(8.dp)){
        val data=(if(playing)values else List(16){0f}).ifEmpty{List(16){0f}}.map(::spectrumLevel);val w=size.width/data.size
        if(style=="Line")data.forEachIndexed{i,v->if(i>0)drawLine(color,Offset((i-1)*w+w/2,size.height-data[i-1]*size.height),Offset(i*w+w/2,size.height-v*size.height),3f)}
        else when(theme.face){
            PlayerFace.RECEIVER -> {val center=Offset(size.width*.5f,size.height*.92f);val radius=minOf(size.width*.38f,size.height*.83f);val level=data.maxOrNull()?.coerceIn(0f,1f)?:0f;for(i in 0..12){val a=(200+i*140/12)*kotlin.math.PI/180;val end=Offset(center.x+kotlin.math.cos(a).toFloat()*radius,center.y+kotlin.math.sin(a).toFloat()*radius);val inner=Offset(center.x+kotlin.math.cos(a).toFloat()*radius*.85f,center.y+kotlin.math.sin(a).toFloat()*radius*.85f);drawLine(color,inner,end,2f)};val a=(200+140*level)*kotlin.math.PI/180;drawLine(secondary,center,Offset(center.x+kotlin.math.cos(a).toFloat()*radius*.82f,center.y+kotlin.math.sin(a).toFloat()*radius*.82f),3f);drawCircle(color,3f,center)}
            PlayerFace.LCD,PlayerFace.DESKTOP,PlayerFace.STUDIO,PlayerFace.TERMINAL -> {data.forEachIndexed{i,v->for(j in 0..9){val h=size.height/10;drawRect(if(j<kotlin.math.ceil(v*10).toInt())if(j>=8)secondary else color else color.copy(alpha=.10f),Offset(i*w+2,size.height-(j+1)*h),Size((w-4).coerceAtLeast(1f),(h-2).coerceAtLeast(1f)))}}}
            else -> data.forEachIndexed{i,v->val h=v*size.height;val tint=if(theme.face==PlayerFace.NEON && i%2==1)secondary else color;if(h>0)drawRoundRect(Brush.verticalGradient(listOf(tint,tint.copy(alpha=.32f))),Offset(i*w+2,size.height-h),Size((w-4).coerceAtLeast(1f),h),CornerRadius(w*.18f))}
        }
    }
}
@Composable internal fun SleepScreen(back:()->Unit){var mode by remember{mutableStateOf(AudioRuntime.sleepMode)};var fade by remember{mutableStateOf(AudioRuntime.sleepFade)};var remaining by remember{mutableStateOf(0L)}
    LaunchedEffect(Unit){while(true){mode=AudioRuntime.sleepMode;remaining=(AudioRuntime.sleepUntil-SystemClock.elapsedRealtime()).coerceAtLeast(0);delay(500)}}
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){TextButton(onClick=back){Text("‹ Now Playing")};Text("Sleep timer",style=MaterialTheme.typography.headlineLarge);Text(if(mode=="Minutes")timeLabel(remaining/1000) else if(mode=="Off")"No timer" else "End of ${mode.lowercase()}",style=MaterialTheme.typography.headlineMedium)
        AudioToggle("Fade over final 10 seconds",fade){fade=it;AudioRuntime.sleepFade=it};listOf(15,30,45,60,90).forEach{m->OutlinedButton(onClick={AudioRuntime.sleepUntil=SystemClock.elapsedRealtime()+m*60000L;AudioRuntime.timerGeneration++;AudioRuntime.sleepMode="Minutes";mode="Minutes"},modifier=Modifier.fillMaxWidth()){Text("$m minutes")}}
        listOf("Song","Album").forEach{v->OutlinedButton(onClick={AudioRuntime.timerGeneration++;AudioRuntime.sleepMode=v;mode=v},modifier=Modifier.fillMaxWidth()){Text("End of current ${v.lowercase()}")}}
        Button(onClick={AudioRuntime.sleepMode="Off";AudioRuntime.sleepUntil=0;AudioRuntime.fadeFactor=1f;mode="Off"},modifier=Modifier.fillMaxWidth()){Text("Cancel timer")}
    }
}
@Composable internal fun LyricsScreen(vm:MusicViewModel,back:()->Unit){val p=vm.playback;val item=p.queue.getOrNull(p.index);var lines by remember{mutableStateOf(emptyList<LyricLine>())};var status by remember{mutableStateOf("Loading lyrics…")};val listState=rememberLazyListState()
    LaunchedEffect(item?.mediaId){lines=emptyList();status="Loading lyrics…";try{val api=vm.api;lines=if(api!=null && item!=null && !isLiveItem(item))api.lyrics(item.mediaId,p.artist,p.title) else emptyList();status=if(lines.isEmpty())"No lyrics available on this server." else ""}catch(e:CancellationException){throw e}catch(_:Exception){status="Lyrics unavailable for this track."}}
    val active=lines.indexOfLast{it.startMs!=null && it.startMs<=p.position};LaunchedEffect(active){if(active>=0)listState.animateScrollToItem((active-2).coerceAtLeast(0))}
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp)){TextButton(onClick=back){Text("‹ Now Playing")};Text(p.title,style=MaterialTheme.typography.headlineMedium);Text(p.artist);if(status.isNotBlank())Text(status,Modifier.padding(top=24.dp));LazyColumn(Modifier.weight(1f),state=listState,verticalArrangement=Arrangement.spacedBy(18.dp),contentPadding=PaddingValues(vertical=24.dp)){itemsIndexed(lines){i,l->Text(l.text,style=MaterialTheme.typography.headlineSmall,color=if(i==active)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,fontWeight=if(i==active)FontWeight.Bold else FontWeight.Normal)}};Button(onClick={vm.toggle()}){Text(if(p.playing)"Pause" else "Play")}}
}
@Composable internal fun DiagnosticsScreen(vm:MusicViewModel,back:()->Unit){val context=LocalContext.current;var info by remember{mutableStateOf("")};val p=vm.playback;val e=p.queue.getOrNull(p.index)?.mediaMetadata?.extras;val src="Source metadata: ${e?.getString("suffix").orEmpty()} · ${e?.getInt("bitrate")?.takeIf{it>0}?:"unknown"} kbps · ${e?.getInt("sampleRate")?.takeIf{it>0}?:"unknown"} Hz · ${e?.getInt("bitDepth")?.takeIf{it>0}?:"unknown"} bit\nRequested quality: ${e?.getInt("quality")?.takeIf{it>0}?.let{"$it kbps"}?:"Original"}\nTranscoding: ${if(e?.getBoolean("forcedMp3")==true)"MP3 fallback requested" else "requested limit is not proof of transcoding"}; inspect decoder input below."
    LaunchedEffect(Unit){while(true){val manager=context.getSystemService(AudioManager::class.java);AudioRuntime.output=manager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.joinToString{it.productName.toString()}.orEmpty();info=AudioRuntime.diagnostics();delay(1000)}}
    val report="$src\n$info";Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){TextButton(onClick=back){Text("‹ Now Playing")};Text("Audio signal path",style=MaterialTheme.typography.headlineLarge);Text(report);Button(onClick={context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,report),"Export diagnostics"))}){Text("Share diagnostics")};Text("Connected output devices are not a verified active audio route. No bit-perfect claim.")}
}
