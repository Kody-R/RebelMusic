package com.rebelmusic.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import java.util.Calendar
import java.util.UUID

@Composable internal fun SmartLibraryScreen(vm:MusicViewModel,back:()->Unit){
    val api=vm.api?:return;val account=accountKey(api.config);val context=LocalContext.current
    key(account){
        val store=remember(account){SmartStore(context,account)}
        var rules by remember{mutableStateOf(store.rules())};var editor by remember{mutableStateOf<SmartRule?>(null)}
        var results by remember{mutableStateOf<List<Song>>(emptyList())};var resultTitle by remember{mutableStateOf("")}
        var events by remember{mutableStateOf<List<ListenEvent>>(emptyList())};var period by remember{mutableStateOf("30 days")}
        var loading by remember{mutableStateOf(false)};var error by remember{mutableStateOf<String?>(null)}
        val scope=rememberCoroutineScope();var request by remember{mutableStateOf<Job?>(null)}
        suspend fun readStats(){try{events=withContext(Dispatchers.IO){SmartStore(context,account).use{it.events()}}}catch(e:CancellationException){throw e}catch(_:Exception){error="Unable to read local listening history."}}
        LaunchedEffect(account){readStats()}
        fun runRule(rule:SmartRule){request?.cancel();request=scope.launch{loading=true;error=null;results=emptyList();resultTitle=rule.name;try{results=smartResults(rule,smartCandidates(api,rule))}catch(e:CancellationException){throw e}catch(_:Exception){error="Unable to refresh this mix. Check your server connection."}finally{if(isActive)loading=false}}}
        fun discover(){request?.cancel();request=scope.launch{loading=true;error=null;results=emptyList();resultTitle="Recommended tracks";try{readStats();val pool=(0 until 5).flatMap{api.randomSongs(size=100)};results=recommendedSongs(pool,events)}catch(e:CancellationException){throw e}catch(_:Exception){error="Unable to refresh recommendations."}finally{if(isActive)loading=false}}}
        editor?.let{r->SmartRuleEditor(r,{editor=null},{updated,save->if(save){rules=(rules.filter{it.id!=updated.id}+updated).takeLast(100);store.save(rules)};editor=null;runRule(updated)})}
        val yearStart=remember{Calendar.getInstance().apply{set(Calendar.DAY_OF_YEAR,1);set(Calendar.HOUR_OF_DAY,0);set(Calendar.MINUTE,0);set(Calendar.SECOND,0);set(Calendar.MILLISECOND,0)}.timeInMillis}
        val now=System.currentTimeMillis();val since=when(period){"7 days"->now-7*86400000L;"30 days"->now-30*86400000L;"This year"->yearStart;else->0L};val summary=remember(events,period){listenSummary(events,since)}
        LazyColumn(Modifier.fillMaxSize().safeDrawingPadding(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            item{Row(verticalAlignment=Alignment.CenterVertically){Action(Icons.Default.ArrowBack,"Back",click=back);Text("Smart Music Library",style=MaterialTheme.typography.headlineSmall)}}
            item{PolishedPanel(Modifier.fillMaxWidth()){Text("DISCOVER",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary);Text("Music for you",style=MaterialTheme.typography.headlineSmall);Text("Recommendations and refreshable local mixes from your server.");Button(onClick={discover()},enabled=!loading,modifier=Modifier.fillMaxWidth()){Text("Recommended tracks")};OutlinedButton(onClick={editor=SmartRule(UUID.randomUUID().toString(),"Advanced search")},modifier=Modifier.fillMaxWidth()){Text("Advanced search / new smart playlist")}}}
            item{Text("Smart playlists",style=MaterialTheme.typography.titleLarge);Text("Saved rules are evaluated each time you refresh. Results use up to 500 server candidates.",style=MaterialTheme.typography.bodySmall)}
            items(rules,key={it.id}){r->PolishedPanel(Modifier.fillMaxWidth()){Text(r.name,style=MaterialTheme.typography.titleMedium);Text(listOf(r.query,r.genre,r.format,if(r.favoritesOnly)"Favorites" else "",if(r.minRating>0)"${r.minRating}+ stars" else "").filter{it.isNotBlank()}.joinToString(" · "),style=MaterialTheme.typography.bodySmall);Row{TextButton(onClick={runRule(r)},enabled=!loading){Text("Refresh")};TextButton(onClick={editor=r}){Text("Edit")};TextButton(onClick={rules=rules.filter{it.id!=r.id};store.save(rules)}){Text("Delete")}}}}
            if(loading)item{LinearProgressIndicator(Modifier.fillMaxWidth())};error?.let{message->item{Text(message,color=MaterialTheme.colorScheme.error)}}
            if(resultTitle.isNotBlank())item{Text(resultTitle,style=MaterialTheme.typography.titleLarge);Text("${results.size} tracks");if(results.isNotEmpty())Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(enabled=vm.ready,onClick={vm.play(results)}){Text("Play all")};OutlinedButton(enabled=vm.ready,onClick={vm.play(results,results.indices.random(),true)}){Text("Shuffle")}}else if(!loading)Text("No matching tracks in this sample.")}
            items(results,key={"result:${it.id}"}){s->Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Art(api.cover(s.cover),Modifier.size(48.dp));Column(Modifier.weight(1f).padding(horizontal=8.dp)){Text(s.title,maxLines=1);Text(s.artist,style=MaterialTheme.typography.bodySmall,maxLines=1)};TextButton(enabled=vm.ready,onClick={vm.play(results,results.indexOf(s))}){Text("Play")}}}
            item{Text("Listening insights / Rewind",style=MaterialTheme.typography.titleLarge);Text("Local qualifying plays recorded since v0.6.0. Not total listening time.",style=MaterialTheme.typography.bodySmall);LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)){items(listOf("7 days","30 days","This year","All")){v->FilterChip(period==v,{period=v},{Text(v)})}};TextButton(onClick={scope.launch{readStats()}}){Text("Refresh statistics")};PolishedPanel(Modifier.fillMaxWidth()){Text("${summary.plays} plays  ·  ${summary.uniqueTracks} unique tracks",style=MaterialTheme.typography.titleMedium)}}
            listOf("Top artists" to summary.topArtists,"Top albums" to summary.topAlbums,"Top tracks" to summary.topTracks).forEach{(label,rows)->item{Text(label,style=MaterialTheme.typography.titleMedium)};if(rows.isEmpty())item{Text("No recorded plays yet.",style=MaterialTheme.typography.bodySmall)};items(rows){(name,count)->Row(Modifier.fillMaxWidth()){Text(name,Modifier.weight(1f));Text("$count")}}}
        }
    }
}
@Composable private fun SmartRuleEditor(initial:SmartRule,close:()->Unit,apply:(SmartRule,Boolean)->Unit){
    var name by remember{mutableStateOf(initial.name)};var query by remember{mutableStateOf(initial.query)};var genre by remember{mutableStateOf(initial.genre)};var from by remember{mutableStateOf(initial.fromYear.takeIf{it>0}?.toString().orEmpty())};var to by remember{mutableStateOf(initial.toYear.takeIf{it>0}?.toString().orEmpty())};var rating by remember{mutableIntStateOf(initial.minRating)};var favorites by remember{mutableStateOf(initial.favoritesOnly)};var format by remember{mutableStateOf(initial.format)};var sort by remember{mutableStateOf(initial.sort)};var save by remember{mutableStateOf(true)}
    val valid=(from.isBlank()||(from.toIntOrNull()?:-1) in 1900..2100)&&(to.isBlank()||(to.toIntOrNull()?:-1) in 1900..2100)&&((from.toIntOrNull()?:0)<=(to.toIntOrNull()?:2100))
    AlertDialog(onDismissRequest=close,title={Text("Smart playlist rules")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){OutlinedTextField(name,{name=it},label={Text("Name")});OutlinedTextField(query,{query=it},label={Text("Title, artist or album")});OutlinedTextField(genre,{genre=it},label={Text("Genre (exact)")});OutlinedTextField(from,{from=it},label={Text("From year")});OutlinedTextField(to,{to=it},label={Text("To year")});OutlinedTextField(format,{format=it},label={Text("Format, e.g. FLAC")});Text("Minimum rating: $rating");Slider(rating.toFloat(),{rating=it.toInt()},valueRange=0f..5f,steps=4);Row(verticalAlignment=Alignment.CenterVertically){Checkbox(favorites,{favorites=it});Text("Favorites only")};Text("Sort by");listOf("Title","Rating","Most played","Least played","Year").forEach{v->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(sort==v,{sort=v});Text(v)}};Row(verticalAlignment=Alignment.CenterVertically){Checkbox(save,{save=it});Text("Save as smart playlist")}}},confirmButton={TextButton(enabled=name.isNotBlank()&&valid,onClick={apply(initial.copy(name=name.trim(),query=query.trim(),genre=genre.trim(),fromYear=from.toIntOrNull()?:0,toYear=to.toIntOrNull()?:0,minRating=rating,favoritesOnly=favorites,format=format.trim(),sort=sort),save)}){Text("Apply")}},dismissButton={TextButton(onClick=close){Text("Cancel")}})
}
