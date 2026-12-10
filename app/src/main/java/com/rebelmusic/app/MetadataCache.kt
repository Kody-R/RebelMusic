package com.rebelmusic.app

import java.io.File
import java.security.MessageDigest
import org.json.JSONObject

/** Bounded disk cache of successful read responses, never authentication URLs. */
class MetadataCache(private val directory: File) {
    private fun file(key:String) = File(directory,MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).joinToString(""){"%02x".format(it.toInt() and 255)})
    @Synchronized fun get(key:String): JSONObject? = runCatching { val f=file(key); if(System.currentTimeMillis()-f.lastModified()>7*86400000L) null else JSONObject(f.readText()) }.getOrNull()
    @Synchronized fun put(key:String,data:JSONObject) { runCatching { directory.mkdirs(); val f=file(key); f.writeText(data.toString()); val files=directory.listFiles().orEmpty().sortedBy{it.lastModified()}; var size=files.sumOf{it.length()}; for(old in files) { if(size<=32*1024*1024) break; size-=old.length(); old.delete() } } }
    @Synchronized fun clear() { directory.listFiles()?.forEach{it.delete()} }
}
