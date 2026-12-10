package com.rebelmusic.app
import kotlin.math.*
import java.time.Instant
import java.time.ZoneId
fun spacedTracks(pool:List<Song>,prior:List<String>,spacing:Int,limit:Int):List<Song>{
    val remaining=pool.distinctBy{it.id}.toMutableList();val out=mutableListOf<Song>();val recent=prior.toMutableList();val n=spacing.coerceIn(0,20)
    while(remaining.isNotEmpty() && out.size<limit){val blocked=recent.takeLast(n).map{it.lowercase()}.toSet();val i=remaining.indexOfFirst{it.artist.lowercase() !in blocked};if(i<0)break;val s=remaining.removeAt(i);out+=s;recent+=s.artist};return out
}
data class MeterReading(val rmsLeft:Float=0f,val rmsRight:Float=0f,val peakLeft:Float=0f,val peakRight:Float=0f)
fun meterReading(sumL:Double,sumR:Double,peakL:Double,peakR:Double,frames:Int):MeterReading {if(frames<=0)return MeterReading();return MeterReading(sqrt(sumL/frames).toFloat().coerceIn(0f,1f),sqrt(sumR/frames).toFloat().coerceIn(0f,1f),peakL.toFloat().coerceIn(0f,1f),peakR.toFloat().coerceIn(0f,1f))}
fun amplitudeDb(v:Float)=20*log10(v.coerceIn(.00001f,1f))
fun softLimit(x:Double):Double {val a=abs(x);return if(a<=.9)x else sign(x)*(.9+.1*tanh((a-.9)/.1))}
fun listeningDays(events:List<ListenEvent>,zone:ZoneId=ZoneId.systemDefault())=events.groupingBy{Instant.ofEpochMilli(it.at).atZone(zone).toLocalDate().toString()}.eachCount().toSortedMap(reverseOrder())
fun scrobbleThreshold(duration:Long):Long=if(duration>0)minOf(240000L,(duration/2).coerceAtLeast(1000L)) else 30000L
fun safeAccent(theme:VisualTheme,value:Long?):VisualTheme=if(value!=null && contrastRatio(value,theme.bg)>=4.5 && contrastRatio(value,theme.panel)>=4.5 && contrastRatio(value,if(theme.light)0xFFFFFFFF else 0xFF101510)>=4.5)theme.copy(accent=value)else theme
