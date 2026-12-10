package com.rebelmusic.app
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable internal fun IndependentPlayerScreen(vm:MusicViewModel,back:()->Unit,queue:()->Unit,open:(String)->Unit){
    val p=vm.playback;val theme=LocalVisualTheme.current;val spec=polishSpec(theme.face)
    var dragging by remember(p.index){mutableStateOf(false)};var slider by remember(p.index){mutableFloatStateOf(0f)}
    val context=LocalContext.current;var shade by remember(p.art,theme.id){mutableStateOf(Color.Transparent)}
    LaunchedEffect(p.art,theme.id){val url=p.art.takeIf{theme.artworkTint};if(url!=null){val result=runCatching{context.imageLoader.execute(ImageRequest.Builder(context).data(url).size(96).allowHardware(false).build())}.getOrNull();if(result is SuccessResult)shade=withContext(Dispatchers.Default){Color(Palette.from(result.drawable.toBitmap()).generate().getDominantColor(0xFF20352F.toInt()))}}}
    val u=PlayerParts(vm,p,theme,queue,open,if(dragging)slider.toLong() else p.position,{dragging=true;slider=it},{vm.seek(slider.toLong());dragging=false})
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(shade.copy(alpha=.22f),MaterialTheme.colorScheme.background))).safeDrawingPadding().padding(horizontal=spec.inset.dp)){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Action(Icons.Default.ExpandMore,"Close player",click=back);Column(Modifier.weight(1f)){Text("NOW PLAYING",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary);Text(theme.name,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold,maxLines=1)};Action(Icons.Default.QueueMusic,"Queue",click=queue)}
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)){val wide=maxWidth>=650.dp
            key(theme.id,wide){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom=16.dp),verticalArrangement=Arrangement.spacedBy(spec.spacing.dp)){
                when(theme.face){PlayerFace.CLASSIC->ClassicPlayer(u,wide);PlayerFace.NIGHT->NightPlayer(u,wide);PlayerFace.RECEIVER->ReceiverPlayer(u,wide);PlayerFace.CASSETTE->CassettePlayer(u,wide);PlayerFace.VINYL->VinylPlayer(u,wide);PlayerFace.LCD->Mp3Player(u,wide);PlayerFace.DESKTOP->DesktopPlayer(u,wide);PlayerFace.NEON->NeonPlayer(u,wide);PlayerFace.MATERIAL->MaterialPlayer(u,wide);PlayerFace.STUDIO->StudioPlayer(u,wide);PlayerFace.FOREST->ForestPlayer(u,wide);PlayerFace.OCEAN->OceanPlayer(u,wide);PlayerFace.TERMINAL->TerminalPlayer(u,wide)}
                if(p.buffering)Text("Buffering…",color=MaterialTheme.colorScheme.primary);p.error?.let{ErrorBanner(it){vm.retryPlayback()}}
            }}
        }
    }
}
private class PlayerParts(val vm:MusicViewModel,val p:Playback,val theme:VisualTheme,val queue:()->Unit,val open:(String)->Unit,val position:Long,val change:(Float)->Unit,val finish:()->Unit){
    @Composable fun Face(ratio:Float=1f){Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){ThemeArtwork(p.art,theme,Modifier.widthIn(max=420.dp).fillMaxWidth().aspectRatio(ratio).shadow(if(theme.light)8.dp else 3.dp,MaterialTheme.shapes.large).trackSwipe(vm),p.playing,vm.themeMotion,p.title,progressFraction(p.position,p.duration))}}
    @Composable fun EquipmentControls(){var speed by remember{mutableFloatStateOf(1f)};Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){FilledTonalButton(onClick={vm.previous()}){Text("REW")};FilledTonalButton(onClick={vm.toggle()}){Text(if(p.playing)"PAUSE" else "PLAY")};FilledTonalButton(onClick={vm.next()}){Text("FF")}};Text("Transport speed: ${"%.2f".format(speed)}×",style=MaterialTheme.typography.labelMedium);Slider(speed,{speed=it;vm.speed(it)},valueRange=.5f..2f,steps=5)}
    @Composable fun Metadata(center:Boolean=false){Column(Modifier.fillMaxWidth(),horizontalAlignment=if(center)Alignment.CenterHorizontally else Alignment.Start){Text(p.title.ifBlank{"No track selected"},style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.SemiBold,maxLines=2,overflow=TextOverflow.Ellipsis);Text(p.artist,style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.onSurfaceVariant,maxLines=2,overflow=TextOverflow.Ellipsis);p.queue.getOrNull(p.index)?.mediaMetadata?.albumTitle?.toString()?.takeIf{it.isNotBlank()}?.let{Text(it,style=MaterialTheme.typography.bodySmall,maxLines=1,overflow=TextOverflow.Ellipsis)}}}
    @Composable fun Identity(){Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){Art(p.art,Modifier.size(72.dp).trackSwipe(vm));Column(Modifier.weight(1f)){Metadata()}}}
    @Composable fun Seek(){val max=p.duration.coerceAtLeast(1L).toFloat();Slider(value=position.toFloat().coerceIn(0f,max),onValueChange=change,onValueChangeFinished=finish,valueRange=0f..max,enabled=p.duration>0);Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(timeLabel(position/1000),style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurface);Text(if(p.duration>0)timeLabel(p.duration/1000) else "LIVE / —",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)}}
    @Composable fun Transport(rect:Boolean=false){
        val c=MaterialTheme.colorScheme;val shape=if(rect)RoundedCornerShape(10.dp) else CircleShape
        Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(c.surfaceVariant.copy(alpha=.58f)).border(1.dp,c.outline.copy(alpha=.17f),MaterialTheme.shapes.large).padding(vertical=6.dp),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){
            Action(Icons.Default.Shuffle,"Shuffle",tint=if(p.shuffle)c.primary else c.onSurfaceVariant){vm.shuffle()}
            Action(Icons.Default.SkipPrevious,"Previous"){vm.previous()}
            FilledIconButton(onClick={vm.toggle()},modifier=Modifier.size(56.dp).shadow(4.dp,shape),shape=shape,colors=IconButtonDefaults.filledIconButtonColors(containerColor=c.primary,contentColor=c.onPrimary)){Icon(if(p.playing)Icons.Default.Pause else Icons.Default.PlayArrow,if(p.playing)"Pause" else "Play",Modifier.size(30.dp))}
            Action(Icons.Default.SkipNext,"Next"){vm.next()}
            Action(if(p.repeat==1)Icons.Default.RepeatOne else Icons.Default.Repeat,"Repeat mode ${p.repeat}",tint=if(p.repeat!=0)c.primary else c.onSurfaceVariant){vm.repeat()}
        }
    }
    @Composable fun Tools(){LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){items(listOf("audio" to "EQ","lyrics" to "Lyrics","sleep" to "Sleep","diagnostics" to "Signal path","visualizer" to "Visualize")){(route,label)->FilledTonalButton(onClick={open(route)},shape=MaterialTheme.shapes.medium){Text(label,maxLines=1)}}}}
    @Composable fun TrackActions(){Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){val s=vm.currentSong();if(s!=null){Action(if(s.starred)Icons.Default.Favorite else Icons.Default.FavoriteBorder,if(s.starred)"Remove favorite" else "Favorite track",tint=MaterialTheme.colorScheme.primary){vm.favorite(s.id,"song",!s.starred)};SongMenu(vm,s,null)};TextButton(onClick=queue){Text("Queue (${p.queue.size})")};Spacer(Modifier.weight(1f));TextButton(onClick={open("diagnostics")}){Text("Info")}}}
    @Composable fun Quality(){val e=p.queue.getOrNull(p.index)?.mediaMetadata?.extras;val rate=e?.getInt("quality")?:0;val format=e?.getString("suffix").orEmpty().uppercase().ifBlank{"Unknown format"};val bit=e?.getInt("bitrate")?.takeIf{it>0}?.let{"$it kbps"}.orEmpty();Text(listOf(format,bit,if(rate==0)"Original requested" else "Up to $rate kbps requested").filter{it.isNotBlank()}.joinToString(" · "),style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary)}
    @Composable fun Remaining(){val rest=p.queue.drop((p.index+1).coerceAtLeast(0));val album=p.queue.getOrNull(p.index)?.mediaMetadata?.albumTitle;val durations: (List<androidx.media3.common.MediaItem>)->List<Int> = { items -> items.map{it.mediaMetadata.extras?.getInt("duration")?:0} };val q=remainingSeconds(p.duration,p.position,durations(rest));val a=if(album==null)null else remainingSeconds(p.duration,p.position,durations(rest.takeWhile{it.mediaMetadata.albumTitle==album}));Text("Queue: ${q?.let(::timeLabel)?:"Unknown"} · Album: ${a?.let(::timeLabel)?:"Unknown"}",style=MaterialTheme.typography.labelSmall)}
    @Composable fun Spectrum(){AudioSpectrum(p.playing)}
    @Composable fun UpNext(limit:Int=3){Text("UP NEXT",style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary);val indices=nextTrackIndices(p.index,p.queue.size,limit);if(indices.isEmpty())Text("No upcoming tracks",style=MaterialTheme.typography.bodySmall);indices.forEach{i->val item=p.queue[i];Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surface.copy(alpha=.7f)).clickable{vm.queueIndex(i)}.padding(horizontal=8.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){Art(item.mediaMetadata.artworkUri?.toString(),Modifier.size(36.dp));Column(Modifier.weight(1f)){Text(item.mediaMetadata.title?.toString().orEmpty(),maxLines=1,overflow=TextOverflow.Ellipsis);Text(item.mediaMetadata.artist?.toString().orEmpty(),style=MaterialTheme.typography.bodySmall,maxLines=1,overflow=TextOverflow.Ellipsis)};Text(timeLabel((item.mediaMetadata.extras?.getInt("duration")?:0).toLong()),style=MaterialTheme.typography.labelSmall)}};TextButton(onClick=queue){Text("Open full queue")}}
    @Composable fun Status(){Text(vm.stats,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
}
@Composable private fun Panel(label:String?=null,content:@Composable ColumnScope.()->Unit){PolishedPanel(Modifier.fillMaxWidth(),label,content)}
@Composable private fun Split(wide:Boolean,first:@Composable ()->Unit,second:@Composable ()->Unit){if(wide)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(14.dp),verticalAlignment=Alignment.Top){Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(10.dp)){first()};Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(10.dp)){second()}}else Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp)){first();second()}}
@Composable private fun ClassicPlayer(u:PlayerParts,w:Boolean){Split(w,{u.Face()},{u.Metadata();u.Spectrum();u.Seek();u.Transport();u.TrackActions();u.Tools();u.Quality();u.Remaining();u.Status()})}
@Composable private fun NightPlayer(u:PlayerParts,w:Boolean){Split(w,{u.Face();u.Metadata(true)},{u.Seek();u.Transport();u.TrackActions();u.Quality();u.Tools();u.Remaining();u.Spectrum();u.Status()})}
@Composable private fun ReceiverPlayer(u:PlayerParts,w:Boolean){Split(w,{Panel("REBEL HIGH FIDELITY • DIGITAL RECEIVER"){u.Spectrum();u.Face(1.65f);u.Quality();u.EquipmentControls()}},{Panel("SOURCE / TRANSPORT"){u.Metadata();u.Seek();u.Transport(true);u.TrackActions()};Panel("AUDIO CONTROLS"){u.Tools();u.Remaining();u.Status()}})}
@Composable private fun CassettePlayer(u:PlayerParts,w:Boolean){Split(w,{Panel("REBEL CASSETTE • DIGITAL TAPE"){u.Face(1.5f);Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("TAPE COUNTER");Text(tapeCounter(u.position),fontFamily=FontFamily.Monospace,fontSize=22.sp,color=MaterialTheme.colorScheme.primary)};u.Transport(true)}},{Panel("TAPE LABEL"){u.Metadata();u.Seek();u.TrackActions();u.Quality()};Panel("MONITOR"){u.Spectrum();u.Tools();u.Remaining();u.Status()}})}
@Composable private fun VinylPlayer(u:PlayerParts,w:Boolean){Split(w,{Panel("REBEL TURNTABLE • DIGITAL RECORD"){u.Face();u.Seek();u.EquipmentControls()}},{u.Metadata(true);u.Transport();u.TrackActions();Panel("LISTENING ROOM"){u.Quality();u.Spectrum();u.Tools();u.Remaining();u.Status()}})}
@Composable private fun Mp3Player(u:PlayerParts,w:Boolean){Split(w,{Panel("DIGITAL AUDIO PLAYER"){u.Identity();Text(timeLabel(u.position/1000),fontFamily=FontFamily.Monospace,fontSize=32.sp,color=MaterialTheme.colorScheme.primary);u.Spectrum();u.Quality();u.Seek()}},{Panel("TRANSPORT"){u.Transport(true);u.TrackActions();u.Tools();u.Remaining()};Panel("TRACK LIST"){u.UpNext(4);u.Status()}})}
@Composable private fun DesktopPlayer(u:PlayerParts,w:Boolean){Split(w,{Panel("REBEL / PLAYER"){u.Identity();u.Seek();u.Transport(true);u.TrackActions();u.Quality()};Panel("EQUALIZER / SPECTRUM"){u.Spectrum();u.Tools();u.Status()}},{Panel("PLAYLIST / UP NEXT"){u.UpNext(8);u.Remaining()}})}
@Composable private fun NeonPlayer(u:PlayerParts,w:Boolean){Split(w,{u.Face();u.Metadata(true);u.TrackActions()},{Panel("LIVE SPECTRUM"){u.Spectrum();u.Seek();u.Transport()};u.Quality();Panel("QUICK CONTROLS"){u.Tools();u.Remaining();u.Status()}})}
@Composable private fun MaterialPlayer(u:PlayerParts,w:Boolean){Split(w,{u.Metadata();u.Face()},{Panel{u.Seek();u.Transport();u.TrackActions()};u.Tools();u.Quality();u.Remaining();u.Spectrum();u.Status()})}
@Composable private fun StudioPlayer(u:PlayerParts,w:Boolean){Split(w,{Panel("REFERENCE / SIGNAL MONITOR"){u.Spectrum();u.Quality();u.Status();Text("Decoder: ${AudioRuntime.input}",style=MaterialTheme.typography.bodySmall);Text("Buffer: ${AudioRuntime.bufferMs} ms · Underruns: ${AudioRuntime.underruns}",style=MaterialTheme.typography.bodySmall);u.Identity()}},{Panel("TRANSPORT"){u.Seek();u.Transport(true);u.TrackActions()};Panel("PROCESSING / SESSION"){u.Tools();u.Remaining();u.UpNext(3)}})}
@Composable private fun ForestPlayer(u:PlayerParts,w:Boolean){Split(w,{u.Face();u.Metadata(true);u.Quality()},{Panel("LISTEN"){u.Transport();u.Seek();u.TrackActions()};u.Tools();u.Spectrum();u.Remaining();u.Status()})}
@Composable private fun OceanPlayer(u:PlayerParts,w:Boolean){Split(w,{u.Face(1.2f);u.Metadata();u.Spectrum()},{Panel("PLAYBACK"){u.Seek();u.Transport();u.Quality();u.TrackActions()};Panel("UPCOMING WAVES"){u.UpNext(3);u.Remaining()};u.Tools();u.Status()})}
@Composable private fun TerminalPlayer(u:PlayerParts,w:Boolean){Split(w,{Panel("> NOW_PLAYING"){u.Identity();u.Quality();u.Spectrum();u.Seek();u.Transport(true);u.TrackActions()};Panel("> COMMANDS"){u.Tools();u.Status()}},{Panel("> UP_NEXT"){u.UpNext(8);u.Remaining()}})}
