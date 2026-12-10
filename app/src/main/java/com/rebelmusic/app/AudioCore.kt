package com.rebelmusic.app

import kotlin.math.*

val eqFrequencies = listOf(31,62,125,250,500,1000,2000,4000,8000,16000)
val audioPresets = linkedMapOf(
    "Flat" to listOf(0,0,0,0,0,0,0,0,0,0), "Rock" to listOf(5,4,2,-1,-2,0,2,4,4,3),
    "Country" to listOf(3,2,0,1,2,2,3,2,1,0), "Jazz" to listOf(3,2,1,2,-1,-1,0,2,3,3),
    "Classical" to listOf(4,3,2,0,-1,-1,0,2,3,4), "Pop" to listOf(-1,0,2,4,5,4,2,0,-1,-2),
    "Hip-hop" to listOf(6,5,3,1,-1,-1,1,2,3,3), "Vocal" to listOf(-3,-2,-1,1,4,5,4,2,0,-1),
    "Bass boost" to listOf(8,7,5,3,1,0,0,0,0,0), "Treble boost" to listOf(0,0,0,0,0,1,2,4,5,6),
    "Metal" to listOf(5,4,1,-2,-3,0,3,5,4,2), "Acoustic" to listOf(3,2,1,0,1,2,3,2,1,0),
    "Electronic" to listOf(6,5,2,0,-2,0,1,3,5,4), "Podcast" to listOf(-6,-4,-2,0,3,4,3,1,-2,-4),
    "Loudness" to listOf(5,4,2,0,-1,-1,0,2,4,5), "Night" to listOf(-4,-3,-2,0,1,2,1,0,-2,-3)
)
data class AudioSettings(val enabled:Boolean=false,val bands:List<Int> = audioPresets.getValue("Flat"),val preamp:Int=0,val bass:Int=0,val treble:Int=0,val protect:Boolean=true,val replay:String="Off",val mono:Boolean=false,val balance:Int=0,val fade:Boolean=false,val albumMode:Boolean=false,val buffer:String="Balanced",val visual:String="Bars")
fun dbGain(db:Double)=10.0.pow(db.coerceIn(-40.0,24.0)/20.0)
fun selectedGain(mode:String,track:Double?,album:Double?):Double = (when(mode){"Track"->track;"Album"->album?:track;else->0.0} ?: 0.0).takeIf{it.isFinite()}?.coerceIn(-24.0,12.0) ?: 0.0
fun effectiveBands(s:AudioSettings)=s.bands.mapIndexed{i,v->(v+when(i){0,1->s.bass;8,9->s.treble;else->0}).coerceIn(-12,12)}
fun safeGain(s:AudioSettings,replay:Double):Double {val boost=effectiveBands(s).sumOf{max(0,it)};val requested=s.preamp+replay;return dbGain(if(s.protect) min(requested,-boost.toDouble()) else requested)}
fun pcm16(v:Double):Short=(v.coerceIn(-1.0,32767.0/32768)*32768).roundToInt().toShort()
fun balanceGain(balance:Int,channel:Int)=when{channel==0 && balance>0->1.0-balance.coerceIn(0,100)/100.0;channel==1 && balance<0->1.0+balance.coerceIn(-100,0)/100.0;else->1.0}
fun bufferPreset(name:String)=when(name){"Low latency"->listOf(10000,20000,1000,2000);"Maximum stability"->listOf(45000,90000,2500,5000);else->listOf(25000,50000,1500,3000)}
class PeakFilter(rate:Int,hz:Int,db:Int){
    private val w=2*PI*hz/rate;private val a=10.0.pow(db/40.0);private val alpha=sin(w)/(2*1.4);private val a0=1+alpha/a
    private val b0=(1+alpha*a)/a0;private val b1=-2*cos(w)/a0;private val b2=(1-alpha*a)/a0;private val a1=b1;private val a2=(1-alpha/a)/a0
    private var z1=0.0;private var z2=0.0
    fun process(x:Double):Double{val y=b0*x+z1;z1=b1*x-a1*y+z2;z2=b2*x-a2*y;return y}
}
fun parseLrc(text:String):List<LyricLine>{val re=Regex("\\[(\\d+):(\\d{2})(?:[.:](\\d{1,3}))?\\]");return text.lines().flatMap{line->val tags=re.findAll(line).toList();val value=re.replace(line,"").trim();tags.map{m->LyricLine((m.groupValues[1].toLong()*60+m.groupValues[2].toLong())*1000+m.groupValues[3].padEnd(3,'0').toLong(),value)}}.sortedBy{it.startMs}}
data class LyricLine(val startMs:Long?,val text:String)
