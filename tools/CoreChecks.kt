package com.rebelmusic.app
fun main() {
    val checks = listOf<Pair<String,()->Unit>>(
        "Subsonic token vector" to { check(authToken("sesame","c19b2d")=="26719a1196d2a940705a59634eb18eab") },
        "Reverse proxy URL" to { check(normalizeAddress(" https://music.example.org/music/ ")=="https://music.example.org/music") },
        "Invalid URL rejection" to { listOf("music.local","ftp://host","http://u:p@host","https://host?q=x","https://host/#f","http://host:70000").forEach { check(runCatching{normalizeAddress(it)}.isFailure) } },
        "Playback time formatting" to { check(timeLabel(-1)=="0:00");check(timeLabel(185)=="3:05");check(timeLabel(3661)=="1:01:01") },
        "Random salt generation" to { val a=newSalt();check(a.matches(Regex("[0-9a-f]{32}")));check(a!=newSalt()) },
        "Server address selection" to { val c=ServerConfig("http://lan:4533","https://remote.example/",true,"user","pw");check(c.address=="https://remote.example");check(c.copy(useRemote=false).address=="http://lan:4533") }
    )
    checks.forEach { (name,run)->run();println("PASS $name") };println("${checks.size}/${checks.size} checks passed")
}
