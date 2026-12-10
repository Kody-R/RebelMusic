package com.rebelmusic.app
fun remainingSeconds(durationMs:Long, positionMs:Long, upcoming:List<Int>):Long? {
    if(durationMs<=0 || upcoming.any{it<=0}) return null
    return (durationMs-positionMs.coerceIn(0L,durationMs))/1000 + upcoming.sumOf{it.toLong()}
}
fun nextTrackIndices(index:Int,count:Int,limit:Int=3):List<Int> = ((index+1).coerceAtLeast(0) until count.coerceAtLeast(0)).take(limit.coerceAtLeast(0))
fun tapeCounter(positionMs:Long):String = (positionMs.coerceAtLeast(0)/1000 % 10000).toString().padStart(4,'0')
