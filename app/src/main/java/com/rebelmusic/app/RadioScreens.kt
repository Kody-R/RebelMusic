package com.rebelmusic.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Radio
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.util.UUID

@Composable internal fun RadioScreen(vm:MusicViewModel){
    val active by RadioRuntime.active.collectAsState();val status by RadioRuntime.status.collectAsState()
    var editor by remember{mutableStateOf<Station?>(null)}
    var genreFilter by remember{mutableStateOf("")};var artistFilter by remember{mutableStateOf("")}
    var showDecades by remember{mutableStateOf(false)};var showGenres by remember{mutableStateOf(false)};var showArtists by remember{mutableStateOf(false)};var showHistory by remember{mutableStateOf(false)};var showInternet by remember{mutableStateOf(false)}
    fun start(s:Station)=vm.startStation(s)
    editor?.let{s->StationEditor(s,{editor=null}){vm.saveStation(it);editor=null}}
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        item{Text("Your music, always on",style=MaterialTheme.typography.headlineSmall);Text("Choose a station and let RebelMusic build your queue.")}
        if(active!=null || vm.stationLoading)item{Card(Modifier.fillMaxWidth()){Column(Modifier.padding(12.dp)){Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){active?.let{StationLogo(it.station.kind,Modifier.size(72.dp))};Column(Modifier.weight(1f)){Text(if(vm.stationLoading)"Tuning station…" else status,style=MaterialTheme.typography.titleMedium);Text("Personal radio",style=MaterialTheme.typography.labelSmall)}};if(vm.stationLoading)LinearProgressIndicator(Modifier.fillMaxWidth());TextButton(onClick={vm.stopRadio()}){Text("Stop radio / keep queue")}}}}
        items(defaultStations,key={it.id}){s->StationRow(s,active?.station?.id==s.id,vm.ready && !vm.stationLoading,{start(s)})}
        item{Text("Browse stations",style=MaterialTheme.typography.titleLarge);Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){FilterChip(showGenres,{showGenres=!showGenres},{Text("Genre")},leadingIcon={StationLogo(RadioKind.GENRE,Modifier.size(24.dp))});FilterChip(showArtists,{showArtists=!showArtists},{Text("Artist")},leadingIcon={StationLogo(RadioKind.ARTIST,Modifier.size(24.dp))});FilterChip(showDecades,{showDecades=!showDecades},{Text("Decade")},leadingIcon={StationLogo(RadioKind.DECADE,Modifier.size(24.dp))})}}
        if(showGenres){item{OutlinedTextField(genreFilter,{genreFilter=it},label={Text("Filter genres")},singleLine=true,modifier=Modifier.fillMaxWidth())};items(vm.stationGenres.filter{it.name.contains(genreFilter,true)}.take(100),key={"genre:${it.name}"}){g->StationRow(Station("genre:${g.name}","${g.name} FM",RadioKind.GENRE,genre=g.name),active?.station?.id=="genre:${g.name}",vm.ready&&!vm.stationLoading,{start(Station("genre:${g.name}","${g.name} FM",RadioKind.GENRE,genre=g.name))})}}
        if(showDecades){items((2030 downTo 1900 step 10).toList(),key={"decade:$it"}){y->val s=Station("decade:$y","${y}s Radio",RadioKind.DECADE,decade=y);StationRow(s,active?.station?.id==s.id,vm.ready&&!vm.stationLoading,{start(s)})}}
        if(showArtists){item{OutlinedTextField(artistFilter,{artistFilter=it},label={Text("Filter artists")},singleLine=true,modifier=Modifier.fillMaxWidth())};items(vm.stationArtists.filter{it.name.contains(artistFilter,true)}.take(100),key={"artist:${it.id}"}){a->val s=Station("artist:${a.id}","${a.name} Radio",RadioKind.ARTIST,artistId=a.id,artistName=a.name);StationRow(s,active?.station?.id==s.id,vm.ready&&!vm.stationLoading,{start(s)})}}
        item{Row(verticalAlignment=Alignment.CenterVertically){StationLogo(RadioKind.CUSTOM,Modifier.size(46.dp));Spacer(Modifier.width(8.dp));Text("Custom stations",Modifier.weight(1f),style=MaterialTheme.typography.titleLarge);TextButton(onClick={editor=Station(UUID.randomUUID().toString(),"",RadioKind.CUSTOM)}){Text("New")}}}
        items(vm.customStations,key={it.id}){s->StationRow(s,active?.station?.id==s.id,vm.ready&&!vm.stationLoading,{start(s)},{editor=s},{vm.deleteStation(s.id)})}
        item{TextButton(onClick={showHistory=!showHistory;if(showHistory)vm.refreshRadio()}){Text(if(showHistory)"Hide radio history" else "Radio history")}}
        if(showHistory){if(vm.radioHistory.isEmpty())item{Text("No station listening history yet.")};items(vm.radioHistory){Text(it,style=MaterialTheme.typography.bodySmall)}}
        item{TextButton(onClick={showInternet=!showInternet}){InternetLogo(Modifier.size(42.dp));Spacer(Modifier.width(8.dp));Text(if(showInternet)"Hide internet stations" else "Server internet stations")}}
        if(showInternet){item{Text(vm.internetNotice)};items(vm.internetStations){s->Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){InternetLogo(Modifier.size(60.dp));Spacer(Modifier.width(8.dp));Text(s.name,Modifier.weight(1f));Button(enabled=vm.ready&&!vm.stationLoading,onClick={vm.startInternet(s)}){Text("Listen")}}}}
    }
}
@Composable private fun StationRow(s:Station,active:Boolean,enabled:Boolean,play:()->Unit,edit:(()->Unit)?=null,delete:(()->Unit)?=null){
    PolishedPanel(Modifier.fillMaxWidth()){Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){StationLogo(s.kind,Modifier.size(76.dp));Column(Modifier.weight(1f)){Text(s.name,style=MaterialTheme.typography.titleMedium);Text(if(active)"ON AIR" else s.kind.name.lowercase().replaceFirstChar{it.uppercase()},style=MaterialTheme.typography.labelMedium,color=if(active)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)};Button(onClick=play,enabled=enabled){Text("Play")}};if(edit!=null || delete!=null)Row{edit?.let{TextButton(onClick=it){Text("Edit")}};delete?.let{TextButton(onClick=it){Text("Delete")}}}}
}
@Composable private fun StationEditor(initial:Station,close:()->Unit,save:(Station)->Unit){
    var name by remember{mutableStateOf(initial.name)};var genre by remember{mutableStateOf(initial.genre)};var decade by remember{mutableStateOf(initial.decade.takeIf{it!=0}?.toString().orEmpty())};var artist by remember{mutableStateOf(initial.artistName)};var rating by remember{mutableIntStateOf(initial.minRating)};var favorite by remember{mutableStateOf(initial.favoritesOnly)};var avoid by remember{mutableStateOf(initial.avoidRecent)}
    val year=decade.toIntOrNull();val valid=decade.isBlank() || (year!=null && year in 1900..2100 && year%10==0)
    AlertDialog(onDismissRequest=close,title={Text("Custom station")},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)){OutlinedTextField(name,{name=it},label={Text("Station name")});OutlinedTextField(genre,{genre=it},label={Text("Genre (optional, exact)")});OutlinedTextField(decade,{decade=it},label={Text("Decade, e.g. 1990")},isError=!valid);OutlinedTextField(artist,{artist=it},label={Text("Artist (optional, exact)")});Text("Minimum rating: $rating");Slider(rating.toFloat(),{rating=it.toInt()},valueRange=0f..5f,steps=4);Row(verticalAlignment=Alignment.CenterVertically){Checkbox(favorite,{favorite=it});Text("Starred tracks only")};Row(verticalAlignment=Alignment.CenterVertically){Checkbox(avoid,{avoid=it});Text("Prefer tracks not recently played")}}},confirmButton={TextButton(enabled=name.isNotBlank()&&valid,onClick={save(initial.copy(name=name.trim(),genre=genre.trim(),decade=year?:0,artistName=artist.trim(),minRating=rating,favoritesOnly=favorite,avoidRecent=avoid))}){Text("Save")}},dismissButton={TextButton(onClick=close){Text("Cancel")}})
}
