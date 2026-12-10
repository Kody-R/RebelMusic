package com.rebelmusic.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class CredentialStore(context: Context) {
    private val prefs = context.getSharedPreferences("rebelmusic", Context.MODE_PRIVATE)
    private val alias = "rebelmusic.credentials.v1"
    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(alias,null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun decode(s: String) = Base64.decode(s, Base64.NO_WRAP)
    fun save(c: ServerConfig) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE,key()) }
        val secret = encode(cipher.doFinal(c.password.toByteArray(Charsets.UTF_8)))
        check(prefs.edit().putString("local",c.local).putString("remote",c.remote).putBoolean("useRemote",c.useRemote).putString("username",c.username).putString("secret",secret).putString("iv",encode(cipher.iv)).putInt("bitrate",c.bitrate).putInt("cellularBitrate",c.cellularBitrate).putBoolean("failover",c.failover).commit()) { "Unable to save settings." }
    }
    fun load(): ServerConfig? = runCatching {
        val secret = prefs.getString("secret",null) ?: return null
        val iv = prefs.getString("iv",null) ?: return null
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,decode(iv))) }
        ServerConfig(prefs.getString("local","")!!,prefs.getString("remote","")!!,prefs.getBoolean("useRemote",false),prefs.getString("username","")!!,String(cipher.doFinal(decode(secret)),Charsets.UTF_8),prefs.getInt("bitrate",0),prefs.getInt("cellularBitrate",192),prefs.getBoolean("failover",true))
    }.getOrNull()
    fun clear() { prefs.edit().remove("secret").remove("iv").remove("username").remove("local").remove("remote").remove("useRemote").remove("bitrate").apply() }
    var cacheMb: Int
        get() = prefs.getInt("cacheMb",256)
        set(value) { prefs.edit().putInt("cacheMb",value.coerceIn(64,2048)).apply() }
    var homeSections: Set<String>
        get() = prefs.getStringSet("homeSections",setOf("Recent","Most played","Newest"))!!.toSet()
        set(value) { prefs.edit().putStringSet("homeSections",value.toSet()).apply() }
    var themeMotion: Boolean
        get()=prefs.getBoolean("theme_motion",true)
        set(value){prefs.edit().putBoolean("theme_motion",value).apply()}
    var theme: String
        get() = prefs.getString("theme","Dark") ?: "Dark"
        set(value) { prefs.edit().putString("theme",value).apply() }
}
