package com.rebelmusic.app
import android.content.Context
import android.net.Uri
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import java.io.File
import org.json.JSONObject
internal class PremiumPreferences(context:Context){
    private val p=context.getSharedPreferences("premium_v7",Context.MODE_PRIVATE)
    var fadeMs:Int get()=p.getInt("fadeMs",750).coerceIn(250,5000);set(v){p.edit().putInt("fadeMs",v.coerceIn(250,5000)).apply();AudioRuntime.fadeMs=v.coerceIn(250,5000)}
    var limiter:Boolean get()=p.getBoolean("limiter",false);set(v){p.edit().putBoolean("limiter",v).apply();AudioRuntime.limiter=v}
    var keepAwake:Boolean get()=p.getBoolean("keepAwake",false);set(v){p.edit().putBoolean("keepAwake",v).apply()}
    var accent:Long? get()=p.getLong("accent",0).takeIf{it!=0L};set(v){p.edit().putLong("accent",v?:0L).apply()}
    var outputProfile:String get()=p.getString("outputProfile","Default").orEmpty();set(v){p.edit().putString("outputProfile",v).apply();AudioRuntime.outputPreset=outputPreset(v)}
    fun outputPreset(profile:String)=p.getString("output:$profile","").orEmpty()
    fun setOutputPreset(profile:String,preset:String){p.edit().putString("output:$profile",preset).apply();if(profile==outputProfile)AudioRuntime.outputPreset=preset}
    fun export():String=JSONObject().put("version",1).put("fadeMs",fadeMs).put("limiter",limiter).put("keepAwake",keepAwake).put("accent",accent?:0L).toString(2)
    fun restore(raw:String){val o=JSONObject(raw);require(o.getInt("version")==1);val f=o.getInt("fadeMs");val l=o.getBoolean("limiter");val k=o.getBoolean("keepAwake");val a=o.getLong("accent");require(f in 250..5000 && (a==0L || a in 0xFF000000L..0xFFFFFFFFL));fadeMs=f;limiter=l;keepAwake=k;accent=a.takeIf{it!=0L}}
}
internal fun logoFile(context:Context,account:String,id:String):File {val hash=java.security.MessageDigest.getInstance("SHA-256").digest("$account:$id".toByteArray()).joinToString(""){"%02x".format(it)};return File(File(context.filesDir,"station_logos").apply{mkdirs()},"$hash.png")}
internal fun importLogo(context:Context,account:String,id:String,uri:Uri){
    val raw=context.contentResolver.openInputStream(uri)?.use{it.readLimited(8*1024*1024)}?:error("Cannot read image");require(raw.size<=8*1024*1024){"Image exceeds 8 MB"};val opt=BitmapFactory.Options().apply{inJustDecodeBounds=true};BitmapFactory.decodeByteArray(raw,0,raw.size,opt);require(opt.outWidth in 1..16000 && opt.outHeight in 1..16000);var sample=1;while(maxOf(opt.outWidth,opt.outHeight)/sample>1024)sample*=2;val bitmap=BitmapFactory.decodeByteArray(raw,0,raw.size,BitmapFactory.Options().apply{inSampleSize=sample})?:error("Unsupported image");val file=logoFile(context,account,id);val tmp=File(file.parentFile,file.name+".tmp");try{tmp.outputStream().use{check(bitmap.compress(Bitmap.CompressFormat.PNG,100,it))};check(tmp.renameTo(file))}finally{bitmap.recycle();tmp.delete()}
}

private fun java.io.InputStream.readLimited(max:Int):ByteArray {val out=java.io.ByteArrayOutputStream();val b=ByteArray(8192);while(true){val n=read(b);if(n<0)break;require(out.size()+n<=max){"File too large"};out.write(b,0,n)};return out.toByteArray()}
internal fun readSmallText(context:Context,uri:Uri):String=context.contentResolver.openInputStream(uri)?.use{String(it.readLimited(512*1024),Charsets.UTF_8)}?:error("Cannot open file")
