package com.rebelmusic.app

import java.security.MessageDigest
import java.security.SecureRandom
import java.net.URI

data class ServerConfig(val local: String, val remote: String, val useRemote: Boolean, val username: String, val password: String, val bitrate: Int = 0) {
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

data class Album(val id: String, val title: String, val artist: String, val cover: String?, val year: Int = 0, val count: Int = 0)
data class Artist(val id: String, val name: String, val cover: String?, val count: Int)
data class Song(val id: String, val title: String, val artist: String, val album: String, val cover: String?, val duration: Int, val suffix: String, val bitrate: Int, val track: Int)
data class Genre(val name: String, val count: Int)
data class Mix(val albums: List<Album> = emptyList(), val artists: List<Artist> = emptyList(), val songs: List<Song> = emptyList(), val genres: List<Genre> = emptyList())
