package com.rebelmusic.app
import android.content.Context
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject
internal class SmartStore(context:Context,private val account:String):SQLiteOpenHelper(context.applicationContext,"smart_library_v6.db",null,1){
 private val prefs=context.getSharedPreferences("smart_rules_v6",Context.MODE_PRIVATE)
 override fun onCreate(db:SQLiteDatabase){db.execSQL("CREATE TABLE listens (seq INTEGER PRIMARY KEY AUTOINCREMENT, account TEXT NOT NULL, track TEXT NOT NULL, title TEXT NOT NULL, artist TEXT NOT NULL, album TEXT NOT NULL, at INTEGER NOT NULL)");db.execSQL("CREATE INDEX listen_account ON listens(account, at)")}
 override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int)=Unit
 fun record(e:ListenEvent){val db=writableDatabase;db.beginTransaction();try{db.insertOrThrow("listens",null,ContentValues().apply{put("account",account);put("track",e.id);put("title",e.title);put("artist",e.artist);put("album",e.album);put("at",e.at)});db.execSQL("DELETE FROM listens WHERE account=? AND seq NOT IN (SELECT seq FROM listens WHERE account=? ORDER BY seq DESC LIMIT 10000)",arrayOf(account,account));db.setTransactionSuccessful()}finally{db.endTransaction()}}
 fun events():List<ListenEvent> = readableDatabase.query("listens",arrayOf("track","title","artist","album","at"),"account=?",arrayOf(account),null,null,"seq DESC","10000").use{c->buildList{while(c.moveToNext())add(ListenEvent(c.getString(0),c.getString(1),c.getString(2),c.getString(3),c.getLong(4)))}}
 fun rules():List<SmartRule> = runCatching{val a=JSONArray(prefs.getString(account,"[]"));(0 until a.length()).mapNotNull{i->runCatching{val o=a.getJSONObject(i);SmartRule(o.getString("id"),o.getString("name"),o.optString("query"),o.optString("genre"),o.optInt("from"),o.optInt("to"),o.optInt("rating"),o.optBoolean("favorites"),o.optString("format"),o.optString("sort","Title"))}.getOrNull()}}.getOrDefault(emptyList())
 fun save(rules:List<SmartRule>){val a=JSONArray();rules.take(100).forEach{r->a.put(JSONObject().put("id",r.id).put("name",r.name).put("query",r.query).put("genre",r.genre).put("from",r.fromYear).put("to",r.toYear).put("rating",r.minRating).put("favorites",r.favoritesOnly).put("format",r.format).put("sort",r.sort))};prefs.edit().putString(account,a.toString()).apply()}
}
internal suspend fun smartCandidates(api:NavidromeApi,r:SmartRule):List<Song>{if(r.favoritesOnly)return api.favorites().songs.take(500);val out=mutableListOf<Song>();if(r.query.isNotBlank()||r.genre.isNotBlank()){for(p in 0 until 5){val b=if(r.query.isNotBlank())api.search(r.query,p*100,true).songs else api.genre(r.genre,p*100);out+=b;if(b.size<100)break}}else repeat(5){out+=api.randomSongs(size=100)};return out}
