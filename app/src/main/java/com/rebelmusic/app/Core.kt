package com.rebelmusic.app

import java.security.MessageDigest
import java.security.SecureRandom
import java.net.URI

data class ServerConfig(val local: String, val remote: String, val useRemote: Boolean, val username: String, val password: String, val bitrate: Int = 0, val cellularBitrate: Int = 192, val failover: Boolean = true, val forceMp3:Boolean=false) {
    val address get() = normalizeAddress(if (useRemote) remote else local)
    override fun toString() = "ServerConfig(useRemote=$useRemote, bitrate=$bitrate, credentials=redacted)"
}
fun normalizeAddress(raw: String): String {
    val value = raw.trim().trimEnd('/')
    val uri = try { URI(value) } catch (_: Exception) { throw IllegalArgumentException("Enter a valid HTTP or HTTPS server URL.") }
    require(uri.scheme in listOf("http", "https") && !uri.host.isNullOrBlank() && uri.rawUserInfo == null && uri.rawQuery == null && uri.rawFragment == null && (uri.port == -1 || uri.port in 1..65535)) { "Enter a valid HTTP or HTTPS server URL without credentials, query or fragment." }
    return value
}
fun authToken(password: String, salt: String): String = MessageDigest.getInstance("MD5").digest((password + salt).toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it.toInt() and 255) }
fun newSalt(): String = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it.toInt() and 255) }
fun timeLabel(seconds: Long): String { val s = seconds.coerceAtLeast(0); return if (s >= 3600) "%d:%02d:%02d".format(s/3600, s/60%60, s%60) else "%d:%02d".format(s/60, s%60) }

data class Album(val id: String, val title: String, val artist: String, val cover: String?, val year: Int = 0, val count: Int = 0, val starred: Boolean = false, val rating: Int = 0)
data class Artist(val id: String, val name: String, val cover: String?, val count: Int, val starred: Boolean = false)
data class Song(val id: String, val title: String, val artist: String, val album: String, val cover: String?, val duration: Int, val suffix: String, val bitrate: Int, val track: Int, val disc: Int = 1, val year: Int = 0, val genre: String = "", val starred: Boolean = false, val rating: Int = 0, val sampleRate:Int=0, val bitDepth:Int=0, val trackGain:Double?=null, val albumGain:Double?=null, val albumId:String="", val playCount:Int?=null)
data class Genre(val name: String, val count: Int)
data class Mix(val albums: List<Album> = emptyList(), val artists: List<Artist> = emptyList(), val songs: List<Song> = emptyList(), val genres: List<Genre> = emptyList(), val playlists: List<Playlist> = emptyList())

data class Playlist(val id: String, val name: String, val count: Int, val owner: String = "")
fun decadeRange(decade: Int): Pair<Int,Int> { require(decade in 1900..2100 && decade % 10 == 0); return decade to decade+9 }
fun retryDelayMs(attempt: Int): Long = (1000L shl attempt.coerceIn(0,4))
fun qualityFor(config: ServerConfig, cellular: Boolean) = if(cellular) config.cellularBitrate else config.bitrate
fun accountKey(config: ServerConfig): String = MessageDigest.getInstance("SHA-256").digest(listOf(config.local.trimEnd('/'),config.remote.trimEnd('/'),config.username).joinToString("\u0000").toByteArray()).joinToString(""){ "%02x".format(it.toInt() and 255) }
fun alternative(config: ServerConfig): ServerConfig? { if(!config.failover) return null; val next=config.copy(useRemote=!config.useRemote); return runCatching { val url=next.address; if(next.useRemote && !url.startsWith("https://")) null else if(url==config.address) null else next }.getOrNull() }
