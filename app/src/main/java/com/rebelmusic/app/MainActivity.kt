package com.rebelmusic.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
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
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.WindowCompat
import androidx.palette.graphics.Palette
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity: ComponentActivity() {
    private var requestedStation by mutableStateOf<String?>(null)
    override fun onNewIntent(intent:android.content.Intent){super.onNewIntent(intent);setIntent(intent);requestedStation=intent.getStringExtra("station");intent.removeExtra("station")}
    override fun onStart(){super.onStart();AudioRuntime.foreground=true}
    override fun onStop(){AudioRuntime.foreground=false;super.onStop()}
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); requestedStation=intent.getStringExtra("station");intent.removeExtra("station"); enableEdgeToEdge(); setContent { val vm: MusicViewModel=viewModel(); LaunchedEffect(requestedStation,vm.ready,vm.api){val id=requestedStation;if(id!=null && vm.ready && vm.api!=null){vm.launchStation(id);requestedStation=null}}; val chosen=safeAccent(visualTheme(vm.theme),vm.accent); SideEffect { if(vm.keepAwake && vm.playback.playing)window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); WindowCompat.getInsetsController(window,window.decorView).apply { isAppearanceLightStatusBars=chosen.light;isAppearanceLightNavigationBars=chosen.light } }; RebelVisualTheme(chosen) { Surface(Modifier.fillMaxSize()) { RebelApp(vm) } } } }
}
@Composable internal fun Art(url: String?, modifier: Modifier=Modifier, icon: ImageVector=Icons.Default.Album) {
    Box(modifier.clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceVariant),contentAlignment=Alignment.Center) {
        if(icon==Icons.Default.Album)CoverFallback(Modifier.fillMaxSize()) else Icon(icon,null,Modifier.fillMaxSize(.42f),tint=MaterialTheme.colorScheme.onSurfaceVariant)
        if(url!=null) AsyncImage(model=url,contentDescription=null,modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
    }
}
@Composable internal fun Action(icon: ImageVector, label: String, enabled: Boolean=true, tint: Color=MaterialTheme.colorScheme.onSurface, click: ()->Unit) { IconButton(onClick=click,enabled=enabled) { Icon(icon,label,tint=if(enabled)tint else MaterialTheme.colorScheme.onSurface.copy(alpha=.35f)) } }
@Composable private fun RebelApp(vm: MusicViewModel) {
    var screen by rememberSaveable { mutableStateOf("library") }
    var query by rememberSaveable { mutableStateOf("") }
    val connected=vm.api!=null
    BackHandler(enabled=connected && (screen!="library" || vm.hasBack())) { if(screen in listOf("audio","lyrics","sleep","diagnostics","queue","visualizer")) screen="player" else if(screen=="themes") screen="library" else if(screen!="library") screen="library" else vm.back() }
    vm.message?.let { msg -> AlertDialog(onDismissRequest={vm.dismissMessage()},title={Text("RebelMusic")},text={Text(msg)},confirmButton={TextButton(onClick={vm.dismissMessage()}){Text("OK")}}) }
    if(!connected) { Connection(vm,false,{}, {}); return }
    if(screen=="premium"){PremiumSettings(vm){screen="library"};return}
    if(screen=="radioPlayer"){val active by RadioRuntime.active.collectAsState();val r=active;if(r!=null)RadioPlayer(vm,r,{screen="library"},{screen="queue"},{screen=it})else IndependentPlayerScreen(vm,{screen="library"},{screen="queue"},{screen=it});return}
    if(screen=="visualizer"){FullVisualization(vm){screen="player"};return}
    if(screen=="smart") { SmartLibraryScreen(vm){screen="library"}; return }
    if(screen=="themes") { ThemeGallery(vm){screen="library"}; return }
    if(screen=="settings") { Connection(vm,true,{screen="library"},{screen="themes"},{screen="premium"}); return }
    if(screen=="player") { PlayerScreen(vm,{screen="library"},{screen="queue"},{screen=it}); return }
    if(screen=="audio"){AudioLab(vm){screen="player"};return}
    if(screen=="sleep"){SleepScreen{screen="player"};return}
    if(screen=="lyrics"){LyricsScreen(vm){screen="player"};return}
    if(screen=="diagnostics"){DiagnosticsScreen(vm){screen="player"};return}
    if(screen=="queue") { QueueScreen(vm){screen="player"}; return }
    val p=vm.page
    LaunchedEffect(query,p.kind) { if(p.kind=="search" && query.trim()!=p.id){delay(350);vm.search(query)} }
    Scaffold(contentWindowInsets=WindowInsets.safeDrawing, bottomBar={ Column {
        if(vm.playback.queue.isNotEmpty()) MiniPlayer(vm){screen=if(RadioRuntime.active.value!=null)"radioPlayer" else "player"}
        NavigationBar(containerColor=MaterialTheme.colorScheme.surfaceContainer,tonalElevation=0.dp) { listOf(Triple("Home","home",Icons.Default.Home),Triple("Search","search",Icons.Default.Search),Triple("Library","albums",Icons.Default.LibraryMusic),Triple("Radio","radio",Icons.Default.Radio),Triple("Playlists","playlists",Icons.Default.QueueMusic)).forEach { (label,kind,icon) ->
            val selected=when(kind){"albums"->p.kind in listOf("albums","artists","songs","genres","album","artist","genre","decade","favorites");else->p.kind==kind}
            NavigationBarItem(selected=selected,onClick={when(kind){"home"->vm.home();"search"->vm.search(query);"albums"->vm.albums();"playlists"->vm.playlists();"radio"->vm.radio();else->screen="settings"}},icon={Icon(icon,label)},label={Text(label)},colors=NavigationBarItemDefaults.colors(selectedIconColor=MaterialTheme.colorScheme.primary,selectedTextColor=MaterialTheme.colorScheme.primary,indicatorColor=MaterialTheme.colorScheme.primary.copy(alpha=.14f)))
        } }
    } }) { inset -> Column(Modifier.fillMaxSize().padding(inset)) {
        Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
            if(vm.hasBack()) Action(Icons.Default.ArrowBack,"Back"){vm.back()}
            Column(Modifier.weight(1f)) { Text(if(p.kind=="home") "REBEL / MUSIC" else p.name,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis); Text(if(p.kind=="home") "YOUR COLLECTION. YOUR RULES." else if(vm.api?.config?.useRemote==true) "Remote server" else "Local server",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary) }
            Action(Icons.Default.Palette,"Visual themes"){screen="themes"}; Action(Icons.Default.Refresh,"Refresh",!vm.busy){vm.retry()}; Action(Icons.Default.Settings,"Settings"){screen="settings"}
        }
        if(p.kind in listOf("albums","artists","songs","genres","favorites","decade")) LazyRow(contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) { items(listOf("Albums","Artists","Songs","Genres","Favorites","Decades")){ label-> FilterChip(selected=p.kind==label.lowercase() || (p.kind=="decade" && label=="Decades"),onClick={when(label){"Albums"->vm.albums();"Artists"->vm.artists();"Songs"->vm.songs();"Genres"->vm.genres();"Favorites"->vm.favorites();else->vm.decade(2020)}},label={Text(label)}) } }
        if(p.kind=="albums") LazyRow(contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){ items(listOf("A–Z" to "alphabeticalByName","Newest" to "newest","Random" to "random","Most played" to "frequent","By artist" to "alphabeticalByArtist","Highest rated" to "highest","Favorites" to "starred")){ (label,type)-> FilterChip(selected=p.id==type,onClick={vm.albums(type)},label={Text(label)}) } }
        if(p.kind=="decade") LazyRow(contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){items((2020 downTo 1900 step 10).toList()){year->FilterChip(selected=p.id==year.toString(),onClick={vm.decade(year)},label={Text("${year}s")})}}
        if(p.kind=="search") Row(Modifier.padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){ OutlinedTextField(query,{query=it},Modifier.weight(1f),singleLine=true,label={Text("Artists, albums, songs")}); Action(Icons.Default.Search,"Search library",!vm.busy){vm.search(query)} }
        if(vm.cachedPage) Text("Cached library data — server unavailable",Modifier.padding(horizontal=16.dp),color=MaterialTheme.colorScheme.tertiary,style=MaterialTheme.typography.labelMedium)
        if(vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        vm.error?.let { ErrorBanner(it){vm.retry()} }
        key(p.kind,p.id) { if(p.kind=="radio")RadioScreen(vm,{screen="radioPlayer"}) else LibraryContent(vm,p){screen="smart"} }
    } }
}
@Composable internal fun ErrorBanner(message: String, retry: ()->Unit) { Surface(color=MaterialTheme.colorScheme.errorContainer,modifier=Modifier.fillMaxWidth().padding(12.dp),shape=RoundedCornerShape(12.dp)) { Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){ Text(message,Modifier.weight(1f),color=MaterialTheme.colorScheme.onErrorContainer); TextButton(onClick=retry){Text("Retry")} } } }
@Composable private fun Connection(vm: MusicViewModel, settings: Boolean, back: ()->Unit, themes: ()->Unit,premium:()->Unit={}) {
    val initial=vm.config
    var local by rememberSaveable { mutableStateOf(initial?.local.orEmpty()) }; var remote by rememberSaveable { mutableStateOf(initial?.remote.orEmpty()) }
    var useRemote by rememberSaveable { mutableStateOf(initial?.useRemote?:false) }; var username by rememberSaveable { mutableStateOf(initial?.username.orEmpty()) }
    // Intentionally not saveable: a password must not enter Android's saved instance state.
    var password by remember { mutableStateOf(initial?.password.orEmpty()) }; var bitrate by rememberSaveable { mutableIntStateOf(initial?.bitrate?:0) }
    var cellRate by rememberSaveable { mutableIntStateOf(initial?.cellularBitrate?:192) }; var failover by rememberSaveable { mutableStateOf(initial?.failover?:true) }; var disconnectConfirm by remember { mutableStateOf(false) }; var allowHttp by remember { mutableStateOf(false) }
    val active=if(useRemote)remote else local; val clear=active.trim().startsWith("http://",true) || (failover && local.trim().startsWith("http://",true))
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        if(settings){Action(Icons.Default.ArrowBack,"Back",click=back);OutlinedButton(onClick=premium){Text("Premium preferences")}}
        Icon(Icons.Default.GraphicEq,null,Modifier.size(54.dp),tint=MaterialTheme.colorScheme.primary)
        Text("RebelMusic",style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Bold)
        Text(if(settings)"Connection & preferences" else "Connect to your Navidrome server",style=MaterialTheme.typography.titleMedium)
        OutlinedTextField(local,{local=it;allowHttp=false},Modifier.fillMaxWidth(),label={Text("Local server URL")},placeholder={Text("http://192.168.1.100:4533")},singleLine=true)
        OutlinedTextField(remote,{remote=it;allowHttp=false},Modifier.fillMaxWidth(),label={Text("Remote HTTPS URL (optional)")},singleLine=true)
        Row(verticalAlignment=Alignment.CenterVertically){ Text("Use remote address",Modifier.weight(1f)); Switch(useRemote,{useRemote=it;allowHttp=false}) }
        OutlinedTextField(username,{username=it},Modifier.fillMaxWidth(),label={Text("Username")},singleLine=true)
        OutlinedTextField(password,{password=it},Modifier.fillMaxWidth(),label={Text("Password")},visualTransformation=PasswordVisualTransformation(),singleLine=true)
        Text("Wi-Fi streaming quality",fontWeight=FontWeight.SemiBold)
        LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) { items(listOf(0,320,256,192,128,96,64)){ rate->FilterChip(selected=bitrate==rate,onClick={bitrate=rate},label={Text(if(rate==0)"Original" else "$rate kbps")}) } }
        Text("Cellular streaming quality",fontWeight=FontWeight.SemiBold)
        LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){items(listOf(0,320,256,192,128,96,64)){rate->FilterChip(selected=cellRate==rate,onClick={cellRate=rate},label={Text(if(rate==0)"Original" else "$rate kbps")})}}
        Row(verticalAlignment=Alignment.CenterVertically){Text("Automatic local / remote failover",Modifier.weight(1f));Switch(failover,{failover=it;allowHttp=false})}
        Text("Streaming cache (applies on service restart)",fontWeight=FontWeight.SemiBold)
        LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){items(listOf(64,128,256,512,1024,2048)){mb->FilterChip(selected=vm.cacheMb==mb,onClick={vm.changeCache(mb)},label={Text("$mb MB")})}}
        Text("Home sections",fontWeight=FontWeight.SemiBold)
        listOf("Recent","Most played","Newest").forEach{section->Row(verticalAlignment=Alignment.CenterVertically){Checkbox(section in vm.homeSections,{vm.changeSection(section)});Text(section)}}
        Text("Playback diagnostics",fontWeight=FontWeight.SemiBold);Text(vm.stats,style=MaterialTheme.typography.bodySmall)
        if(clear) Row(verticalAlignment=Alignment.CenterVertically){ Checkbox(allowHttp,{allowHttp=it}); Text("I understand HTTP exposes authentication tokens and music on the network. Use only on a trusted LAN.",style=MaterialTheme.typography.bodySmall) }
        vm.connectionError?.let { Text(it,color=MaterialTheme.colorScheme.error) }
        Button(onClick={vm.connect(ServerConfig(local.trim(),remote.trim(),useRemote,username.trim(),password,bitrate,cellRate,failover))},enabled=!vm.connecting && active.isNotBlank() && username.isNotBlank() && password.isNotEmpty() && (!clear||allowHttp),modifier=Modifier.fillMaxWidth()) { Text(if(vm.connecting)"Connecting…" else if(settings)"Test & save connection" else "Connect to server") }
        if(vm.connecting) LinearProgressIndicator(Modifier.fillMaxWidth())
        Text("Appearance",fontWeight=FontWeight.SemiBold); if(settings) OutlinedButton(onClick=themes,modifier=Modifier.fillMaxWidth()){Text("Visual themes · ${visualTheme(vm.theme).name}")} else Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){ listOf("rebel","material").forEach { t->FilterChip(selected=visualTheme(vm.theme).id==t,onClick={vm.changeTheme(t)},label={Text(visualTheme(t).name)}) } }
        if(settings) { OutlinedButton(onClick=back,modifier=Modifier.fillMaxWidth()){Text("Return to library")}; TextButton(onClick={disconnectConfirm=true}){Text("Disconnect and forget credentials")} }
        Text("v0.6.0  •  Subsonic / OpenSubsonic",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if(disconnectConfirm) AlertDialog(onDismissRequest={disconnectConfirm=false},title={Text("Disconnect?")},text={Text("Playback will stop and the saved server login will be removed.")},confirmButton={TextButton(onClick={disconnectConfirm=false;vm.disconnect();back()}){Text("Disconnect")}},dismissButton={TextButton(onClick={disconnectConfirm=false}){Text("Cancel")}})
}
@Composable private fun LibraryContent(vm: MusicViewModel,p: Page,openSmart:()->Unit) {
    val d=p.data; val a=vm.api; var filter by remember(p.id,p.kind){mutableStateOf("")}; var sort by remember(p.id,p.kind){mutableStateOf("Original")}; val filtered=d.songs.filter{filter.isBlank() || "${it.title} ${it.artist} ${it.album} ${it.genre}".contains(filter,true)}; val songs=when{p.kind=="playlist"->d.songs;p.kind=="album"->filtered.sortedWith(compareBy<Song>{it.disc}.thenBy{it.track});sort=="Title"->filtered.sortedBy{it.title.lowercase()};sort=="Artist"->filtered.sortedBy{it.artist.lowercase()};sort=="Year"->filtered.sortedByDescending{it.year};else->filtered}; val columns=(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp/175).coerceIn(2,5)
    var create by remember { mutableStateOf(false) }
    if(create) NameDialog("Create playlist", "", {create=false}){vm.createPlaylist(it);create=false}
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(start=16.dp,end=16.dp,top=6.dp,bottom=12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
        if(p.kind=="home" || p.kind=="playlists" || p.kind=="search") item { PolishedPanel(Modifier.fillMaxWidth()){Row(verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("Smart Music Library",style=MaterialTheme.typography.titleMedium);Text("Smart mixes · Listening insights",style=MaterialTheme.typography.bodySmall)};TextButton(onClick=openSmart){Text("Explore")}}} }
        if(p.kind=="home") {
            item { PolishedPanel(Modifier.fillMaxWidth()){Text("YOUR PERSONAL MUSIC SPACE",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary);Text("Listen your way",style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.SemiBold);Text("Music from your own server.",color=MaterialTheme.colorScheme.onSurfaceVariant)} }
            if("Recent" in vm.homeSections) item { Row(verticalAlignment=Alignment.CenterVertically){Text("Recently played albums",Modifier.weight(1f),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold);TextButton(onClick={vm.history()}){Text("Tracks")}}; if(vm.recent.isNotEmpty())AlbumRail(vm,vm.recent) }
            item { Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(onClick={vm.favorites()},modifier=Modifier.weight(1f)){Text("Favorites")};OutlinedButton(onClick={vm.playlists()},modifier=Modifier.weight(1f)){Text("Playlists")}} }
            if(vm.mostPlayed.isNotEmpty()) item { SectionTitle("Most played"); AlbumRail(vm,vm.mostPlayed) }
            if("Newest" in vm.homeSections) item { SectionTitle("Recently added") }
        }
        if(p.kind=="playlists") item { Button(onClick={create=true}){Text("Create playlist")} }
        items(d.playlists){pl->PlaylistRow(vm,pl)}
        if(p.kind=="album" && d.albums.isNotEmpty()) item { val album=d.albums.first(); Row(Modifier.padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)){ Art(a?.cover(album.cover),Modifier.size(132.dp)); Column(Modifier.weight(1f)){Text(album.title,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold);Text(album.artist);Text(listOfNotNull(album.year.takeIf{it>0}?.toString(),"${songs.size} tracks").joinToString(" • ")); Row{Action(if(album.starred)Icons.Default.Favorite else Icons.Default.FavoriteBorder,"Favorite album"){vm.favorite(album.id,"album",!album.starred)};RatingMenu(album.rating){vm.rate(album.id,it)}}} } }
        if(p.kind=="artist" && d.artists.isNotEmpty()) item { val artist=d.artists.first(); Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){Art(a?.cover(artist.cover),Modifier.size(96.dp),Icons.Default.Person);Column{Text(artist.name,style=MaterialTheme.typography.headlineSmall);Text("${artist.count} albums");Action(if(artist.starred)Icons.Default.Favorite else Icons.Default.FavoriteBorder,"Favorite artist"){vm.favorite(artist.id,"artist",!artist.starred)}}} }
        if(p.kind!="album" && d.albums.isNotEmpty()) {
            if(p.kind=="search") item { SectionTitle("Albums") }
            items(d.albums.chunked(columns)) { group-> Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){ group.forEach { album-> AlbumCard(vm,album,Modifier.weight(1f)) }; repeat(columns-group.size){Spacer(Modifier.weight(1f))} } }
        }
        if(p.kind!="artist" && d.artists.isNotEmpty()) { if(p.kind=="search") item { SectionTitle("Artists") }; items(d.artists){artist-> Row(Modifier.fillMaxWidth().clickable{vm.artist(artist)}.padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){ Art(a?.cover(artist.cover),Modifier.size(50.dp),Icons.Default.Person);Column(Modifier.weight(1f)){Text(artist.name,fontWeight=FontWeight.Medium);Text("${artist.count} albums",style=MaterialTheme.typography.bodySmall)};Icon(Icons.Default.ChevronRight,null) } } }
        items(d.genres){ genre-> ListItem(headlineContent={Text(genre.name)},supportingContent={Text("${genre.count} tracks")},leadingContent={Icon(Icons.Default.MusicNote,null)},trailingContent={Icon(Icons.Default.ChevronRight,null)},modifier=Modifier.clickable{vm.genre(genre)}) }
        if(d.songs.isNotEmpty() && p.kind!="playlist") item { OutlinedTextField(filter,{filter=it},Modifier.fillMaxWidth(),singleLine=true,label={Text("Filter loaded tracks")});if(p.kind!="album") LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){items(listOf("Original","Title","Artist","Year")){v->FilterChip(selected=sort==v,onClick={sort=v},label={Text(v)})}} }
        if(songs.isNotEmpty()) {
            item { Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){ Button(onClick={vm.play(songs)},enabled=vm.ready,modifier=Modifier.weight(1f)){Icon(Icons.Default.PlayArrow,null);Text("Play")}; OutlinedButton(onClick={vm.play(songs,songs.indices.random(),true)},enabled=vm.ready,modifier=Modifier.weight(1f)){Icon(Icons.Default.Shuffle,null);Spacer(Modifier.width(4.dp));Text("Shuffle")}}; SectionTitle("Tracks") }
            itemsIndexed(songs){ index,song-> if(p.kind=="album" && (index==0 || songs[index-1].disc!=song.disc) && songs.any{it.disc>1}) SectionTitle("Disc ${song.disc}"); SongRow(vm,song,if(p.kind=="playlist")index else null){vm.play(songs,index)} }
        }
        if(p.more) item { OutlinedButton(onClick={vm.more()},enabled=!vm.busy,modifier=Modifier.fillMaxWidth()){Text("Load more")} }
        if(!vm.busy && vm.error==null && d.albums.isEmpty() && d.artists.isEmpty() && songs.isEmpty() && d.genres.isEmpty() && d.playlists.isEmpty() && p.kind!="playlists") item { Text(if(p.kind=="search"&&p.id.isBlank())"Search your music collection." else "Nothing to show here yet.",Modifier.padding(20.dp),color=MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}
@Composable private fun SectionTitle(label:String){Text(label,Modifier.padding(top=12.dp,bottom=8.dp),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)}
@Composable private fun AlbumRail(vm: MusicViewModel, albums: List<Album>){LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp)){items(albums){a->AlbumCard(vm,a,Modifier.width(128.dp))}}}
@Composable private fun AlbumCard(vm:MusicViewModel,a:Album,modifier:Modifier){Column(modifier.clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.45f)).clickable{vm.album(a)}.padding(8.dp)){Art(vm.api?.cover(a.cover),Modifier.fillMaxWidth().aspectRatio(1f));Text(a.title,Modifier.padding(top=6.dp),fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis);Text(a.artist,style=MaterialTheme.typography.bodySmall,maxLines=1,overflow=TextOverflow.Ellipsis,color=MaterialTheme.colorScheme.onSurfaceVariant)}}
@Composable private fun SongRow(vm:MusicViewModel,s:Song,playlistIndex:Int?=null,play:()->Unit){Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.26f)).clickable(enabled=vm.ready,onClick=play).padding(horizontal=8.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){Art(vm.api?.cover(s.cover),Modifier.size(48.dp));Column(Modifier.weight(1f)){Text(s.title,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.Medium);Text(s.artist,style=MaterialTheme.typography.bodySmall,maxLines=1,overflow=TextOverflow.Ellipsis)};Text(timeLabel(s.duration.toLong()),style=MaterialTheme.typography.labelSmall);SongMenu(vm,s,playlistIndex)}}
@Composable private fun MiniPlayer(vm:MusicViewModel,open:()->Unit){val p=vm.playback;val station by RadioRuntime.active.collectAsState();Surface(color=MaterialTheme.colorScheme.surfaceVariant,modifier=Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=5.dp).shadow(4.dp,MaterialTheme.shapes.medium).border(1.dp,MaterialTheme.colorScheme.outline.copy(alpha=.22f),MaterialTheme.shapes.medium),shape=MaterialTheme.shapes.medium){Column{Row(Modifier.fillMaxWidth().clickable(onClick=open).padding(8.dp),verticalAlignment=Alignment.CenterVertically){if(isLiveItem(p.queue.getOrNull(p.index))) InternetLogo(Modifier.size(46.dp)) else if(station!=null) StationImage(station!!.station,station!!.account,Modifier.size(46.dp)) else Art(p.art,Modifier.size(46.dp));Column(Modifier.weight(1f).padding(start=10.dp)){Text(p.title,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.SemiBold);Text(p.artist,maxLines=1,style=MaterialTheme.typography.bodySmall)};Action(if(p.playing)Icons.Default.Pause else Icons.Default.PlayArrow,"Play or pause"){vm.toggle()};Action(Icons.Default.SkipNext,"Next"){vm.next()}};LinearProgressIndicator(progress={progressFraction(p.position,p.duration)},modifier=Modifier.fillMaxWidth())}}}
@Composable private fun PlayerScreen(vm:MusicViewModel,back:()->Unit,queue:()->Unit,open:(String)->Unit){ IndependentPlayerScreen(vm,back,queue,open) }
@Composable private fun QueueScreen(vm:MusicViewModel,back:()->Unit){val p=vm.playback;Column(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)){Row(verticalAlignment=Alignment.CenterVertically){Action(Icons.Default.ArrowBack,"Back",click=back);Text("Playback queue",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)};Row(verticalAlignment=Alignment.CenterVertically){Text("${p.queue.size} tracks",Modifier.weight(1f).padding(12.dp));TextButton(onClick={vm.clearQueue()}){Text("Clear")}};LazyColumn{itemsIndexed(p.queue){i,m->Row(Modifier.fillMaxWidth().padding(vertical=3.dp).clip(MaterialTheme.shapes.medium).background(if(i==p.index)MaterialTheme.colorScheme.primary.copy(alpha=.13f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.35f)).clickable{vm.queueIndex(i)}.padding(8.dp),verticalAlignment=Alignment.CenterVertically){Art(m.mediaMetadata.artworkUri?.toString(),Modifier.size(46.dp));Column(Modifier.weight(1f).padding(start=10.dp)){Text(m.mediaMetadata.title?.toString().orEmpty(),color=if(i==p.index)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,maxLines=1);Text(m.mediaMetadata.artist?.toString().orEmpty(),style=MaterialTheme.typography.bodySmall,maxLines=1)};Action(Icons.Default.KeyboardArrowUp,"Move up",i>0){vm.move(i,i-1)};Action(Icons.Default.KeyboardArrowDown,"Move down",i<p.queue.lastIndex){vm.move(i,i+1)};Action(Icons.Default.Close,"Remove track"){vm.remove(i)}}}}}}

internal fun Modifier.trackSwipe(vm:MusicViewModel)=pointerInput(vm){var distance=0f;detectHorizontalDragGestures(onDragStart={distance=0f},onDragEnd={if(distance>80)vm.previous() else if(distance< -80)vm.next();distance=0f},onDragCancel={distance=0f}){change,amount->change.consume();distance+=amount}}
@Composable private fun NameDialog(title:String,initial:String,close:()->Unit,save:(String)->Unit){var name by remember{mutableStateOf(initial)};AlertDialog(onDismissRequest=close,title={Text(title)},text={OutlinedTextField(name,{name=it},label={Text("Name")},singleLine=true)},confirmButton={TextButton(enabled=name.isNotBlank(),onClick={save(name)}){Text("Save")}},dismissButton={TextButton(onClick=close){Text("Cancel")}})}
@Composable private fun RatingMenu(rating:Int,rate:(Int)->Unit){var open by remember{mutableStateOf(false)};Box{TextButton(onClick={open=true}){Text(if(rating>0)"★ $rating" else "Rate")};DropdownMenu(expanded=open,onDismissRequest={open=false}){(0..5).forEach{r->DropdownMenuItem(text={Text(if(r==0)"Remove rating" else "★".repeat(r))},onClick={open=false;rate(r)})}}}}
@Composable private fun PlaylistRow(vm:MusicViewModel,p:Playlist){var menu by remember{mutableStateOf(false)};var rename by remember{mutableStateOf(false)};var delete by remember{mutableStateOf(false)};ListItem(headlineContent={Text(p.name)},supportingContent={Text("${p.count} tracks · ${p.owner}")},leadingContent={Icon(Icons.Default.QueueMusic,null)},modifier=Modifier.clickable{vm.playlist(p)},trailingContent={Box{Action(Icons.Default.MoreVert,"Playlist options"){menu=true};DropdownMenu(menu,{menu=false}){DropdownMenuItem(text={Text("Rename")},onClick={menu=false;rename=true});DropdownMenuItem(text={Text("Delete")},onClick={menu=false;delete=true})}}});if(rename)NameDialog("Rename playlist",p.name,{rename=false}){vm.renamePlaylist(p.id,it);rename=false};if(delete)AlertDialog(onDismissRequest={delete=false},title={Text("Delete ${p.name}?")},text={Text("This deletes the playlist on your server, not the music files.")},confirmButton={TextButton(onClick={delete=false;vm.deletePlaylist(p.id)}){Text("Delete")}},dismissButton={TextButton(onClick={delete=false}){Text("Cancel")}})}
@Composable internal fun SongMenu(vm:MusicViewModel,s:Song,playlistIndex:Int?){var menu by remember{mutableStateOf(false)};var pick by remember{mutableStateOf(false)};var rate by remember{mutableStateOf(false)};Box{Action(Icons.Default.MoreVert,"Track options"){menu=true};DropdownMenu(menu,{menu=false}){DropdownMenuItem(text={Text("Play next")},onClick={menu=false;vm.playNext(s)});DropdownMenuItem(text={Text("Add to queue")},onClick={menu=false;vm.enqueue(s)});DropdownMenuItem(text={Text(if(s.starred)"Remove favorite" else "Favorite")},onClick={menu=false;vm.favorite(s.id,"song",!s.starred)});DropdownMenuItem(text={Text("Add to playlist")},onClick={menu=false;vm.fetchPlaylists();pick=true});DropdownMenuItem(text={Text("Rate track (${s.rating})")},onClick={menu=false;rate=true});if(playlistIndex!=null)DropdownMenuItem(text={Text("Remove from playlist")},onClick={menu=false;vm.removeFromPlaylist(vm.page.id,playlistIndex,s.id)})}};if(pick)AlertDialog(onDismissRequest={pick=false},title={Text("Add to playlist")},text={Column(Modifier.heightIn(max=300.dp).verticalScroll(rememberScrollState())){if(vm.playlistOptions.isEmpty())Text("No playlists loaded. Create one in Playlists.");vm.playlistOptions.forEach{p->TextButton(onClick={pick=false;vm.addToPlaylist(p.id,s.id)}){Text(p.name)}}}},confirmButton={TextButton(onClick={pick=false}){Text("Close")}});if(rate)AlertDialog(onDismissRequest={rate=false},title={Text("Rate ${s.title}")},text={Column{(0..5).forEach{r->TextButton(onClick={rate=false;vm.rate(s.id,r)}){Text(if(r==0)"Remove rating" else "★".repeat(r))}}}},confirmButton={TextButton(onClick={rate=false}){Text("Cancel")}})}
