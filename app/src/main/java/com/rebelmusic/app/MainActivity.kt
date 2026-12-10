package com.rebelmusic.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage

private val dark = darkColorScheme(primary=Color(0xFF66E3C4),onPrimary=Color(0xFF00382D),background=Color(0xFF10151C),surface=Color(0xFF171E27),surfaceVariant=Color(0xFF25323E),onSurface=Color(0xFFE8EDF2),secondary=Color(0xFF9DBCE4))
private val light = lightColorScheme(primary=Color(0xFF006B55),secondary=Color(0xFF365F8D),background=Color(0xFFF5F8FA),surface=Color.White,surfaceVariant=Color(0xFFDDE6EB))
class MainActivity: ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); enableEdgeToEdge(); setContent { val vm: MusicViewModel=viewModel(); MaterialTheme(colorScheme=if(vm.theme=="Light") light else dark) { Surface(Modifier.fillMaxSize()) { RebelApp(vm) } } } }
}
@Composable private fun Art(url: String?, modifier: Modifier=Modifier, icon: ImageVector=Icons.Default.Album) {
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant),contentAlignment=Alignment.Center) {
        Icon(icon,null,Modifier.fillMaxSize(.42f),tint=MaterialTheme.colorScheme.onSurfaceVariant)
        if(url!=null) AsyncImage(model=url,contentDescription=null,modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
    }
}
@Composable private fun Action(icon: ImageVector, label: String, enabled: Boolean=true, tint: Color=MaterialTheme.colorScheme.onSurface, click: ()->Unit) { IconButton(onClick=click,enabled=enabled) { Icon(icon,label,tint=if(enabled)tint else MaterialTheme.colorScheme.onSurface.copy(alpha=.35f)) } }
@Composable private fun RebelApp(vm: MusicViewModel) {
    var screen by rememberSaveable { mutableStateOf("library") }
    var query by rememberSaveable { mutableStateOf("") }
    val connected=vm.api!=null
    BackHandler(enabled=connected && (screen!="library" || vm.hasBack())) { if(screen!="library") screen="library" else vm.back() }
    if(!connected) { Connection(vm,false){}; return }
    if(screen=="settings") { Connection(vm,true){screen="library"}; return }
    if(screen=="player") { PlayerScreen(vm,{screen="library"},{screen="queue"}); return }
    if(screen=="queue") { QueueScreen(vm){screen="player"}; return }
    val p=vm.page
    Scaffold(contentWindowInsets=WindowInsets.safeDrawing, bottomBar={ Column {
        if(vm.playback.queue.isNotEmpty()) MiniPlayer(vm){screen="player"}
        NavigationBar { listOf(Triple("Home","home",Icons.Default.Home),Triple("Search","search",Icons.Default.Search),Triple("Library","albums",Icons.Default.LibraryMusic),Triple("Settings","settings",Icons.Default.Settings)).forEach { (label,kind,icon) ->
            val selected=when(kind){"albums"->p.kind in listOf("albums","artists","songs","genres","album","artist","genre");else->p.kind==kind}
            NavigationBarItem(selected=selected,onClick={when(kind){"home"->vm.home();"search"->vm.search(query);"albums"->vm.albums();else->screen="settings"}},icon={Icon(icon,label)},label={Text(label)})
        } }
    } }) { inset -> Column(Modifier.fillMaxSize().padding(inset)) {
        Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
            if(vm.hasBack()) Action(Icons.Default.ArrowBack,"Back"){vm.back()}
            Column(Modifier.weight(1f)) { Text(if(p.kind=="home") "REBEL / MUSIC" else p.name,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis); Text(if(p.kind=="home") "YOUR COLLECTION. YOUR RULES." else if(vm.config?.useRemote==true) "Remote server" else "Local server",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary) }
            Action(Icons.Default.Refresh,"Refresh",!vm.busy){vm.retry()}
        }
        if(p.kind in listOf("albums","artists","songs","genres")) LazyRow(contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) { items(listOf("Albums","Artists","Songs","Genres")){ label-> FilterChip(selected=p.kind==label.lowercase(),onClick={when(label){"Albums"->vm.albums();"Artists"->vm.artists();"Songs"->vm.songs();else->vm.genres()}},label={Text(label)}) } }
        if(p.kind=="albums") LazyRow(contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){ items(listOf("A–Z" to "alphabeticalByName","Newest" to "newest","Random" to "random","Most played" to "frequent")){ (label,type)-> FilterChip(selected=p.id==type,onClick={vm.albums(type)},label={Text(label)}) } }
        if(p.kind=="search") Row(Modifier.padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){ OutlinedTextField(query,{query=it},Modifier.weight(1f),singleLine=true,label={Text("Artists, albums, songs")}); Action(Icons.Default.Search,"Search library",!vm.busy){vm.search(query)} }
        if(vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        vm.error?.let { ErrorBanner(it){vm.retry()} }
        key(p.kind,p.id) { LibraryContent(vm,p) }
    } }
}
@Composable private fun ErrorBanner(message: String, retry: ()->Unit) { Surface(color=MaterialTheme.colorScheme.errorContainer,modifier=Modifier.fillMaxWidth().padding(12.dp),shape=RoundedCornerShape(12.dp)) { Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){ Text(message,Modifier.weight(1f),color=MaterialTheme.colorScheme.onErrorContainer); TextButton(onClick=retry){Text("Retry")} } } }
@Composable private fun Connection(vm: MusicViewModel, settings: Boolean, back: ()->Unit) {
    val initial=vm.config
    var local by rememberSaveable { mutableStateOf(initial?.local.orEmpty()) }; var remote by rememberSaveable { mutableStateOf(initial?.remote.orEmpty()) }
    var useRemote by rememberSaveable { mutableStateOf(initial?.useRemote?:false) }; var username by rememberSaveable { mutableStateOf(initial?.username.orEmpty()) }
    // Intentionally not saveable: a password must not enter Android's saved instance state.
    var password by remember { mutableStateOf(initial?.password.orEmpty()) }; var bitrate by rememberSaveable { mutableIntStateOf(initial?.bitrate?:0) }
    var disconnectConfirm by remember { mutableStateOf(false) }; var allowHttp by remember { mutableStateOf(false) }
    val active=if(useRemote)remote else local; val clear=active.trim().startsWith("http://",true)
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        if(settings) Action(Icons.Default.ArrowBack,"Back",click=back)
        Icon(Icons.Default.GraphicEq,null,Modifier.size(54.dp),tint=MaterialTheme.colorScheme.primary)
        Text("RebelMusic",style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Bold)
        Text(if(settings)"Connection & preferences" else "Connect to your Navidrome server",style=MaterialTheme.typography.titleMedium)
        OutlinedTextField(local,{local=it;allowHttp=false},Modifier.fillMaxWidth(),label={Text("Local server URL")},placeholder={Text("http://192.168.1.100:4533")},singleLine=true)
        OutlinedTextField(remote,{remote=it;allowHttp=false},Modifier.fillMaxWidth(),label={Text("Remote HTTPS URL (optional)")},singleLine=true)
        Row(verticalAlignment=Alignment.CenterVertically){ Text("Use remote address",Modifier.weight(1f)); Switch(useRemote,{useRemote=it;allowHttp=false}) }
        OutlinedTextField(username,{username=it},Modifier.fillMaxWidth(),label={Text("Username")},singleLine=true)
        OutlinedTextField(password,{password=it},Modifier.fillMaxWidth(),label={Text("Password")},visualTransformation=PasswordVisualTransformation(),singleLine=true)
        Text("Streaming quality",fontWeight=FontWeight.SemiBold)
        LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) { items(listOf(0,320,192,128,64)){ rate->FilterChip(selected=bitrate==rate,onClick={bitrate=rate},label={Text(if(rate==0)"Original" else "$rate kbps")}) } }
        if(clear) Row(verticalAlignment=Alignment.CenterVertically){ Checkbox(allowHttp,{allowHttp=it}); Text("I understand HTTP exposes authentication tokens and music on the network. Use only on a trusted LAN.",style=MaterialTheme.typography.bodySmall) }
        vm.connectionError?.let { Text(it,color=MaterialTheme.colorScheme.error) }
        Button(onClick={vm.connect(ServerConfig(local.trim(),remote.trim(),useRemote,username.trim(),password,bitrate))},enabled=!vm.connecting && active.isNotBlank() && username.isNotBlank() && password.isNotEmpty() && (!clear||allowHttp),modifier=Modifier.fillMaxWidth()) { Text(if(vm.connecting)"Connecting…" else if(settings)"Test & save connection" else "Connect to server") }
        if(vm.connecting) LinearProgressIndicator(Modifier.fillMaxWidth())
        Text("Appearance",fontWeight=FontWeight.SemiBold); Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){ listOf("Dark","Light").forEach { t->FilterChip(selected=vm.theme==t,onClick={vm.changeTheme(t)},label={Text(t)}) } }
        if(settings) { OutlinedButton(onClick=back,modifier=Modifier.fillMaxWidth()){Text("Return to library")}; TextButton(onClick={disconnectConfirm=true}){Text("Disconnect and forget credentials")} }
        Text("v0.1.0  •  Subsonic / OpenSubsonic",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if(disconnectConfirm) AlertDialog(onDismissRequest={disconnectConfirm=false},title={Text("Disconnect?")},text={Text("Playback will stop and the saved server login will be removed.")},confirmButton={TextButton(onClick={disconnectConfirm=false;vm.disconnect();back()}){Text("Disconnect")}},dismissButton={TextButton(onClick={disconnectConfirm=false}){Text("Cancel")}})
}
@Composable private fun LibraryContent(vm: MusicViewModel,p: Page) {
    val d=p.data; val a=vm.api; val songs=d.songs; val columns=(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp/175).coerceIn(2,5)
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(start=16.dp,end=16.dp,top=6.dp,bottom=12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
        if(p.kind=="home") {
            item { Text("Listen your way",style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold); Text("Music from your own server.",color=MaterialTheme.colorScheme.onSurfaceVariant) }
            if(vm.recent.isNotEmpty()) { item { SectionTitle("Recently played"); AlbumRail(vm,vm.recent) } }
            item { SectionTitle("Recently added") }
        }
        if(p.kind=="album" && d.albums.isNotEmpty()) item { val album=d.albums.first(); Row(Modifier.padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)){ Art(a?.cover(album.cover),Modifier.size(132.dp)); Column(Modifier.weight(1f)){Text(album.title,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold);Text(album.artist);Text(listOfNotNull(album.year.takeIf{it>0}?.toString(),"${songs.size} tracks").joinToString(" • "))} } }
        if(p.kind=="artist" && d.artists.isNotEmpty()) item { val artist=d.artists.first(); Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){Art(a?.cover(artist.cover),Modifier.size(96.dp),Icons.Default.Person);Column{Text(artist.name,style=MaterialTheme.typography.headlineSmall);Text("${artist.count} albums")}} }
        if(p.kind!="album" && d.albums.isNotEmpty()) {
            if(p.kind=="search") item { SectionTitle("Albums") }
            items(d.albums.chunked(columns)) { group-> Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){ group.forEach { album-> AlbumCard(vm,album,Modifier.weight(1f)) }; repeat(columns-group.size){Spacer(Modifier.weight(1f))} } }
        }
        if(p.kind!="artist" && d.artists.isNotEmpty()) { if(p.kind=="search") item { SectionTitle("Artists") }; items(d.artists){artist-> Row(Modifier.fillMaxWidth().clickable{vm.artist(artist)}.padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){ Art(a?.cover(artist.cover),Modifier.size(50.dp),Icons.Default.Person);Column(Modifier.weight(1f)){Text(artist.name,fontWeight=FontWeight.Medium);Text("${artist.count} albums",style=MaterialTheme.typography.bodySmall)};Icon(Icons.Default.ChevronRight,null) } } }
        items(d.genres){ genre-> ListItem(headlineContent={Text(genre.name)},supportingContent={Text("${genre.count} tracks")},leadingContent={Icon(Icons.Default.MusicNote,null)},trailingContent={Icon(Icons.Default.ChevronRight,null)},modifier=Modifier.clickable{vm.genre(genre)}) }
        if(songs.isNotEmpty()) {
            item { Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){ Button(onClick={vm.play(songs)},enabled=vm.ready,modifier=Modifier.weight(1f)){Icon(Icons.Default.PlayArrow,null);Text("Play")}; OutlinedButton(onClick={vm.play(songs,songs.indices.random(),true)},enabled=vm.ready,modifier=Modifier.weight(1f)){Icon(Icons.Default.Shuffle,null);Spacer(Modifier.width(4.dp));Text("Shuffle")}}; SectionTitle("Tracks") }
            itemsIndexed(songs){ index,song-> SongRow(vm,song){vm.play(songs,index)} }
        }
        if(p.more) item { OutlinedButton(onClick={vm.more()},enabled=!vm.busy,modifier=Modifier.fillMaxWidth()){Text("Load more")} }
        if(!vm.busy && vm.error==null && d.albums.isEmpty() && d.artists.isEmpty() && songs.isEmpty() && d.genres.isEmpty()) item { Text(if(p.kind=="search"&&p.id.isBlank())"Search your music collection." else "Nothing to show here yet.",Modifier.padding(20.dp),color=MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}
@Composable private fun SectionTitle(label:String){Text(label,Modifier.padding(top=12.dp,bottom=8.dp),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)}
@Composable private fun AlbumRail(vm: MusicViewModel, albums: List<Album>){LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){items(albums){a->AlbumCard(vm,a,Modifier.width(128.dp))}}}
@Composable private fun AlbumCard(vm:MusicViewModel,a:Album,modifier:Modifier){Column(modifier.clickable{vm.album(a)}.padding(bottom=8.dp)){Art(vm.api?.cover(a.cover),Modifier.fillMaxWidth().aspectRatio(1f));Text(a.title,Modifier.padding(top=6.dp),fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis);Text(a.artist,style=MaterialTheme.typography.bodySmall,maxLines=1,overflow=TextOverflow.Ellipsis,color=MaterialTheme.colorScheme.onSurfaceVariant)}}
@Composable private fun SongRow(vm:MusicViewModel,s:Song,play:()->Unit){Row(Modifier.fillMaxWidth().clickable(enabled=vm.ready,onClick=play).padding(vertical=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){Art(vm.api?.cover(s.cover),Modifier.size(48.dp));Column(Modifier.weight(1f)){Text(s.title,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.Medium);Text(s.artist,style=MaterialTheme.typography.bodySmall,maxLines=1,overflow=TextOverflow.Ellipsis)};Text(timeLabel(s.duration.toLong()),style=MaterialTheme.typography.labelSmall);Action(Icons.Default.QueueMusic,"Add ${s.title} to queue",vm.ready){vm.enqueue(s)}}}
@Composable private fun MiniPlayer(vm:MusicViewModel,open:()->Unit){val p=vm.playback;Surface(color=MaterialTheme.colorScheme.surfaceVariant,modifier=Modifier.fillMaxWidth().padding(horizontal=8.dp),shape=RoundedCornerShape(12.dp)){Column{Row(Modifier.fillMaxWidth().clickable(onClick=open).padding(8.dp),verticalAlignment=Alignment.CenterVertically){Art(p.art,Modifier.size(46.dp));Column(Modifier.weight(1f).padding(start=10.dp)){Text(p.title,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.SemiBold);Text(p.artist,maxLines=1,style=MaterialTheme.typography.bodySmall)};Action(if(p.playing)Icons.Default.Pause else Icons.Default.PlayArrow,"Play or pause"){vm.toggle()};Action(Icons.Default.SkipNext,"Next"){vm.next()}};LinearProgressIndicator(progress={if(p.duration>0)(p.position.toFloat()/p.duration).coerceIn(0f,1f) else 0f},modifier=Modifier.fillMaxWidth())}}}
@Composable private fun PlayerScreen(vm:MusicViewModel,back:()->Unit,queue:()->Unit){val p=vm.playback; var dragging by remember { mutableStateOf(false) }; var slider by remember { mutableFloatStateOf(0f) }; LaunchedEffect(p.index){dragging=false}; Column(Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp)){Row(verticalAlignment=Alignment.CenterVertically){Action(Icons.Default.ExpandMore,"Close player",click=back);Text("NOW PLAYING",Modifier.weight(1f),style=MaterialTheme.typography.labelLarge);Action(Icons.Default.QueueMusic,"Queue",click=queue)};BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)){if(maxWidth>maxHeight*1.4f){Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(24.dp),verticalAlignment=Alignment.CenterVertically){Art(p.art,Modifier.weight(1f).aspectRatio(1f));Column(Modifier.weight(1.2f).verticalScroll(rememberScrollState())){PlayerControls(vm,p,dragging,slider,{dragging=true;slider=it},{vm.seek(slider.toLong());dragging=false})}}}else{Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally){Art(p.art,Modifier.widthIn(max=390.dp).fillMaxWidth().aspectRatio(1f));Spacer(Modifier.height(20.dp));PlayerControls(vm,p,dragging,slider,{dragging=true;slider=it},{vm.seek(slider.toLong());dragging=false})}}}}}
@Composable private fun PlayerControls(vm:MusicViewModel,p:Playback,dragging:Boolean,slider:Float,change:(Float)->Unit,finish:()->Unit){Column(Modifier.fillMaxWidth()){Text(p.title.ifBlank{"No track selected"},style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis);Text(p.artist,style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.onSurfaceVariant);if(p.buffering) Text("Buffering…",color=MaterialTheme.colorScheme.primary);p.error?.let{ErrorBanner(it){vm.retryPlayback()}};val max=p.duration.coerceAtLeast(1).toFloat();Slider(value=(if(dragging)slider else p.position.toFloat()).coerceIn(0f,max),onValueChange=change,onValueChangeFinished=finish,valueRange=0f..max,enabled=p.duration>0);Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(timeLabel((if(dragging)slider.toLong() else p.position)/1000));Text(timeLabel(p.duration/1000))};Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){Action(Icons.Default.Shuffle,"Shuffle",tint=if(p.shuffle)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface){vm.shuffle()};Action(Icons.Default.SkipPrevious,"Previous"){vm.previous()};FilledIconButton(onClick={vm.toggle()},modifier=Modifier.size(64.dp)){Icon(if(p.playing)Icons.Default.Pause else Icons.Default.PlayArrow,"Play or pause",Modifier.size(36.dp))};Action(Icons.Default.SkipNext,"Next"){vm.next()};Action(if(p.repeat==1)Icons.Default.RepeatOne else Icons.Default.Repeat,"Repeat mode ${p.repeat}",tint=if(p.repeat!=0)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface){vm.repeat()}};Text(if(vm.config?.bitrate==0)"Original quality requested" else "Up to ${vm.config?.bitrate} kbps requested",Modifier.padding(top=12.dp),style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)}}
@Composable private fun QueueScreen(vm:MusicViewModel,back:()->Unit){val p=vm.playback;Column(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)){Row(verticalAlignment=Alignment.CenterVertically){Action(Icons.Default.ArrowBack,"Back",click=back);Text("Playback queue",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)};Text("${p.queue.size} tracks",Modifier.padding(12.dp));LazyColumn{itemsIndexed(p.queue){i,m->Row(Modifier.fillMaxWidth().clickable{vm.queueIndex(i)}.padding(6.dp),verticalAlignment=Alignment.CenterVertically){Art(m.mediaMetadata.artworkUri?.toString(),Modifier.size(46.dp));Column(Modifier.weight(1f).padding(start=10.dp)){Text(m.mediaMetadata.title?.toString().orEmpty(),color=if(i==p.index)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,maxLines=1);Text(m.mediaMetadata.artist?.toString().orEmpty(),style=MaterialTheme.typography.bodySmall,maxLines=1)};Action(Icons.Default.Close,"Remove track"){vm.remove(i)}}}}}}
