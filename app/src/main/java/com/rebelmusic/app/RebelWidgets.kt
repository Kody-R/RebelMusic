package com.rebelmusic.app
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken

internal object WidgetState {
    @Volatile var artwork:Bitmap?=null
    fun update(context:Context,title:String,artist:String,playing:Boolean){val p=context.getSharedPreferences("widgets_v7",Context.MODE_PRIVATE);if(p.getString("title",null)!=title || p.getString("artist",null)!=artist || p.getBoolean("playing",false)!=playing){p.edit().putString("title",title).putString("artist",artist).putBoolean("playing",playing).apply();refresh(context)}}
    fun refresh(context:Context){val manager=AppWidgetManager.getInstance(context);listOf(ArtworkWidget::class.java,CompactWidget::class.java,RadioWidget::class.java).forEach{cls->val ids=manager.getAppWidgetIds(ComponentName(context,cls));ids.forEach{id->manager.updateAppWidget(id,widgetViews(context,cls,id))}}}
    fun artworkNeeded(context:Context)=AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context,ArtworkWidget::class.java)).isNotEmpty()
}
private fun action(context:Context,name:String):PendingIntent=PendingIntent.getBroadcast(context,name.hashCode(),Intent(context,WidgetCommand::class.java).setAction("com.rebelmusic.app.widget.$name"),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
private fun launch(context:Context,station:String?=null):PendingIntent=PendingIntent.getActivity(context,station?.hashCode()?:0,Intent(context,MainActivity::class.java).setAction(Intent.ACTION_VIEW).putExtra("station",station).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
private fun widgetViews(context:Context,cls:Class<*>,id:Int):RemoteViews {
    val isRadio=cls==RadioWidget::class.java;val large=cls==ArtworkWidget::class.java;val views=RemoteViews(context.packageName,if(isRadio)R.layout.widget_radio else if(large)R.layout.widget_artwork else R.layout.widget_compact)
    if(isRadio){val config=CredentialStore(context).load();val fav=if(config!=null)RadioStore(context,accountKey(config)).favorites()else emptyList();val stations=(fav+defaultStations).distinctBy{it.id}.take(3);listOf(R.id.station1,R.id.station2,R.id.station3).forEachIndexed{i,view->val s=stations[i];views.setTextViewText(view,s.name);views.setOnClickPendingIntent(view,launch(context,s.id))}}
    else{val p=context.getSharedPreferences("widgets_v7",Context.MODE_PRIVATE);views.setTextViewText(R.id.widget_title,p.getString("title","RebelMusic").orEmpty().ifBlank{"RebelMusic"});views.setTextViewText(R.id.widget_artist,p.getString("artist","").orEmpty());views.setTextViewText(R.id.widget_toggle,if(p.getBoolean("playing",false))"Pause" else "Play");views.setOnClickPendingIntent(R.id.widget_toggle,action(context,"toggle"));views.setOnClickPendingIntent(R.id.widget_prev,action(context,"previous"));views.setOnClickPendingIntent(R.id.widget_next,action(context,"next"));views.setOnClickPendingIntent(R.id.widget_title,launch(context));if(large){val art=WidgetState.artwork;if(art!=null)views.setImageViewBitmap(R.id.widget_art,art)else views.setImageViewResource(R.id.widget_art,R.drawable.ic_launcher);views.setOnClickPendingIntent(R.id.widget_art,launch(context))}}
    return views
}
open class RebelWidget:AppWidgetProvider(){override fun onUpdate(context:Context,manager:AppWidgetManager,ids:IntArray){ids.forEach{id->manager.updateAppWidget(id,widgetViews(context,javaClass,id))}}}
class ArtworkWidget:RebelWidget()
class CompactWidget:RebelWidget()
class RadioWidget:RebelWidget()
class WidgetCommand:BroadcastReceiver(){override fun onReceive(context:Context,intent:Intent){val command=intent.action?.substringAfterLast('.')?:return;if(command !in listOf("toggle","next","previous"))return;val pending=goAsync();val app=context.applicationContext;val future=MediaController.Builder(app,SessionToken(app,ComponentName(app,PlaybackService::class.java))).buildAsync();val handler=Handler(Looper.getMainLooper());var done=false;fun finish(){if(done)return;done=true;MediaController.releaseFuture(future);pending.finish()};val timeout=Runnable{finish()};handler.postDelayed(timeout,8000);future.addListener({if(!done){try{val c=future.get();when(command){"toggle"->if(c.playWhenReady)c.pause()else if(c.mediaItemCount>0){if(c.playbackState==Player.STATE_ENDED)c.seekToDefaultPosition();if(c.playbackState==Player.STATE_IDLE)c.prepare();c.play()};"next"->c.seekToNextMediaItem();"previous"->c.seekToPrevious();else->Unit}}catch(_:Exception){}finally{handler.removeCallbacks(timeout);finish()}}},ContextCompat.getMainExecutor(app))}}
internal fun pinStation(context:Context,s:Station):Boolean{val manager=context.getSystemService(ShortcutManager::class.java)?:return false;if(!manager.isRequestPinShortcutSupported)return false;val intent=Intent(context,MainActivity::class.java).setAction(Intent.ACTION_VIEW).putExtra("station",s.id);val shortcut=ShortcutInfo.Builder(context,"station-${s.id.hashCode()}").setShortLabel(s.name.take(30)).setIcon(Icon.createWithResource(context,stationArtwork(s.kind))).setIntent(intent).build();return manager.requestPinShortcut(shortcut,null)}
