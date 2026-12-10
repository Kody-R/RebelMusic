package com.rebelmusic.app

/** Shared visual dimensions; distinct proportions keep the thirteen player faces recognizable. */
data class PolishSpec(val inset:Int,val spacing:Int,val radius:Int,val equipment:Boolean)
fun polishSpec(face:PlayerFace):PolishSpec=when(face){
    PlayerFace.RECEIVER,PlayerFace.CASSETTE,PlayerFace.STUDIO->PolishSpec(14,12,12,true)
    PlayerFace.LCD,PlayerFace.DESKTOP,PlayerFace.TERMINAL->PolishSpec(12,10,10,true)
    PlayerFace.VINYL->PolishSpec(16,14,20,true)
    PlayerFace.NIGHT->PolishSpec(16,16,24,false)
    PlayerFace.NEON->PolishSpec(16,14,20,false)
    PlayerFace.MATERIAL,PlayerFace.FOREST->PolishSpec(16,16,28,false)
    PlayerFace.CLASSIC,PlayerFace.OCEAN->PolishSpec(16,14,22,false)
}
fun progressFraction(position:Long,duration:Long):Float=if(duration<=0L)0f else (position.toDouble()/duration).coerceIn(0.0,1.0).toFloat()
fun spectrumLevel(value:Float):Float=if(value.isFinite())value.coerceIn(0f,1f) else 0f
