package com.rebelmusic.app
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
internal fun stationArtwork(kind:RadioKind):Int=when(kind){
 RadioKind.ALL->R.drawable.station_all
 RadioKind.FAVORITES->R.drawable.station_favorites
 RadioKind.FORGOTTEN->R.drawable.station_forgotten
 RadioKind.DEEP->R.drawable.station_deep
 RadioKind.ALBUM->R.drawable.station_album
 RadioKind.ARTIST->R.drawable.station_artist
 RadioKind.GENRE->R.drawable.station_genre
 RadioKind.DECADE->R.drawable.station_decade
 RadioKind.CUSTOM->R.drawable.station_custom
}
@Composable internal fun StationLogo(kind:RadioKind,modifier:Modifier=Modifier){Image(painterResource(stationArtwork(kind)),null,modifier,contentScale=ContentScale.Fit)}
@Composable internal fun InternetLogo(modifier:Modifier=Modifier){Image(painterResource(R.drawable.station_internet),null,modifier,contentScale=ContentScale.Fit)}
