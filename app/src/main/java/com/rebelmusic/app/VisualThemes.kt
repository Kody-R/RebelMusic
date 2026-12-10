package com.rebelmusic.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import kotlin.math.*

val LocalVisualTheme=staticCompositionLocalOf { visualThemes.first() }
@Composable fun RebelVisualTheme(theme:VisualTheme,content:@Composable ()->Unit){
    val bg=Color(theme.bg);val panel=Color(theme.panel);val accent=Color(theme.accent);val fg=Color(theme.text);val muted=Color(theme.muted);val secondary=Color(theme.secondary)
    val onAccent=if(theme.light)Color.White else Color(0xFF101510)
    val colors=if(theme.light)lightColorScheme(primary=accent,onPrimary=onAccent,secondary=secondary,background=bg,onBackground=fg,surface=bg,onSurface=fg,surfaceVariant=panel,onSurfaceVariant=muted,primaryContainer=panel,onPrimaryContainer=fg,secondaryContainer=panel,onSecondaryContainer=fg,outline=muted) else darkColorScheme(primary=accent,onPrimary=onAccent,secondary=secondary,background=bg,onBackground=fg,surface=bg,onSurface=fg,surfaceVariant=panel,onSurfaceVariant=muted,primaryContainer=panel,onPrimaryContainer=fg,secondaryContainer=panel,onSecondaryContainer=fg,outline=muted)
    val mono=theme.face in listOf(PlayerFace.LCD,PlayerFace.DESKTOP,PlayerFace.TERMINAL)
    val base=Typography();val family=if(mono)FontFamily.Monospace else FontFamily.Default
    val typography=Typography(displayLarge=base.displayLarge.copy(fontFamily=family),headlineLarge=base.headlineLarge.copy(fontFamily=family),headlineMedium=base.headlineMedium.copy(fontFamily=family),headlineSmall=base.headlineSmall.copy(fontFamily=family),titleLarge=base.titleLarge.copy(fontFamily=family),titleMedium=base.titleMedium.copy(fontFamily=family),titleSmall=base.titleSmall.copy(fontFamily=family),bodyLarge=base.bodyLarge.copy(fontFamily=family),bodyMedium=base.bodyMedium.copy(fontFamily=family),bodySmall=base.bodySmall.copy(fontFamily=family),labelLarge=base.labelLarge.copy(fontFamily=family),labelMedium=base.labelMedium.copy(fontFamily=family),labelSmall=base.labelSmall.copy(fontFamily=family))
    val r=theme.radius.dp
    CompositionLocalProvider(LocalVisualTheme provides theme){MaterialTheme(colorScheme=colors,typography=typography,shapes=Shapes(extraSmall=RoundedCornerShape((theme.radius/2).dp),small=RoundedCornerShape(r),medium=RoundedCornerShape(r),large=RoundedCornerShape(r),extraLarge=RoundedCornerShape(r))){content()}}
}
@Composable fun ThemeGallery(vm:MusicViewModel,back:()->Unit){
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){IconButton(onClick=back){Icon(Icons.Default.ArrowBack,"Back")};Text("Visual themes",style=MaterialTheme.typography.headlineSmall,modifier=Modifier.weight(1f));Text("13 styles",style=MaterialTheme.typography.labelMedium)}
        Text("Select a theme to apply it immediately. Playback and audio settings stay unchanged.",Modifier.padding(8.dp),style=MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth().padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically){Text("Mechanical animations",Modifier.weight(1f));Switch(vm.themeMotion,{vm.changeThemeMotion(it)})}
        LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(bottom=12.dp)){
            items(visualThemes,key={it.id}){theme->val selected=visualTheme(vm.theme).id==theme.id
                RebelVisualTheme(theme){Surface(shape=MaterialTheme.shapes.medium,color=Color(theme.panel),modifier=Modifier.fillMaxWidth().border(if(selected)2.dp else 1.dp,if(selected)Color(theme.accent) else Color(theme.muted).copy(alpha=.35f),MaterialTheme.shapes.medium).clickable{vm.changeTheme(theme.id)}){
                    Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        Column(Modifier.width(92.dp).clip(MaterialTheme.shapes.small).background(Color(theme.bg)).padding(6.dp),horizontalAlignment=Alignment.CenterHorizontally){ThemeArtwork(null,theme,Modifier.fillMaxWidth().aspectRatio(1f),false,false,"Open Road");Text("Open Road",fontSize=10.sp,maxLines=1);Row(horizontalArrangement=Arrangement.SpaceEvenly,modifier=Modifier.fillMaxWidth()){Icon(Icons.Default.SkipPrevious,null,Modifier.size(16.dp));Icon(Icons.Default.PlayArrow,null,Modifier.size(18.dp),tint=Color(theme.accent));Icon(Icons.Default.SkipNext,null,Modifier.size(16.dp))}}
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){Text(theme.name,fontWeight=FontWeight.Bold);Text(theme.description,style=MaterialTheme.typography.bodySmall);Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf(theme.bg,theme.panel,theme.accent,theme.secondary).forEach{Box(Modifier.size(20.dp).background(Color(it),CircleShape).border(1.dp,Color(theme.muted).copy(alpha=.5f),CircleShape))}};Text(if(selected)"Active theme" else "Tap to apply",color=Color(theme.accent),style=MaterialTheme.typography.labelMedium)}
                        if(selected)Icon(Icons.Default.CheckCircle,"Selected",tint=Color(theme.accent))
                    }
                }}
            }
        }
    }
}
@Composable private fun Cover(url:String?,modifier:Modifier,shape:androidx.compose.ui.graphics.Shape=MaterialTheme.shapes.small){Box(modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceVariant),contentAlignment=Alignment.Center){Icon(Icons.Default.Album,null,Modifier.fillMaxSize(.42f),tint=MaterialTheme.colorScheme.primary);if(url!=null)AsyncImage(model=url,contentDescription="Album artwork",modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Crop)}}
@Composable fun ThemeArtwork(url:String?,theme:VisualTheme,modifier:Modifier,playing:Boolean,motion:Boolean,title:String){
    val accent=Color(theme.accent);val secondary=Color(theme.secondary);val panel=Color(theme.panel);val bg=Color(theme.bg)
    // Only mechanical themes allocate a running animation, and only while visible and playing.
    val mechanical=theme.face in listOf(PlayerFace.CASSETTE,PlayerFace.VINYL)
    val angle=if(mechanical && playing && motion){val transition=rememberInfiniteTransition(label="mechanical motion");val value by transition.animateFloat(0f,360f,infiniteRepeatable(tween(3600,easing=LinearEasing)),label="rotation");value}else 0f
    Box(modifier.clip(RoundedCornerShape(theme.radius.dp)).background(bg),contentAlignment=Alignment.Center){
        when(theme.face){
            PlayerFace.VINYL -> {Canvas(Modifier.fillMaxSize()){val r=size.minDimension*.47f;drawCircle(Color(0xFF0A0908),r);for(i in 1..15)drawCircle(Color(0xFF554D45).copy(alpha=.7f),r*(.30f+i*.044f),style=Stroke(1.dp.toPx()));drawCircle(secondary.copy(alpha=.6f),r*.33f);drawLine(secondary,Offset(size.width*.87f,size.height*.10f),Offset(size.width*.69f,size.height*.60f),5.dp.toPx())};Cover(url,Modifier.fillMaxWidth(.32f).aspectRatio(1f).rotate(angle),CircleShape)}
            PlayerFace.CASSETTE -> {Canvas(Modifier.fillMaxSize()){drawRoundRect(panel,cornerRadius=CornerRadius(9.dp.toPx()));drawRoundRect(bg,topLeft=Offset(size.width*.08f,size.height*.42f),size=Size(size.width*.84f,size.height*.32f),cornerRadius=CornerRadius(5.dp.toPx()));for(x in listOf(.27f,.73f)){val c=Offset(size.width*x,size.height*.58f);val r=size.minDimension*.116f;drawCircle(secondary,r,c);drawCircle(bg,r*.64f,c);rotate(angle,c){repeat(6){i->val a=i*PI/3;drawLine(secondary,c,Offset(c.x+cos(a).toFloat()*r*.65f,c.y+sin(a).toFloat()*r*.65f),2.dp.toPx())}}};drawLine(secondary,Offset(size.width*.27f,size.height*.71f),Offset(size.width*.73f,size.height*.71f),2.dp.toPx());for(x in listOf(.07f,.93f))for(y in listOf(.07f,.93f))drawCircle(secondary.copy(alpha=.5f),2.dp.toPx(),Offset(size.width*x,size.height*y))};Column(Modifier.align(Alignment.TopCenter).padding(top=8.dp),horizontalAlignment=Alignment.CenterHorizontally){Cover(url,Modifier.fillMaxWidth(.26f).aspectRatio(1f));Text(title,maxLines=1,fontSize=10.sp,modifier=Modifier.padding(horizontal=8.dp))};Text("SIDE A  ·  DIGITAL TAPE",Modifier.align(Alignment.BottomCenter).padding(6.dp),fontSize=9.sp,color=accent)}
            PlayerFace.RECEIVER,PlayerFace.STUDIO -> {Canvas(Modifier.fillMaxSize()){drawRect(Brush.verticalGradient(listOf(panel,secondary.copy(alpha=.25f),panel)));for(i in 0..30){val y=i*size.height/30;drawLine(bg.copy(alpha=.30f),Offset(0f,y),Offset(size.width,y),1f)};drawRoundRect(bg,topLeft=Offset(size.width*.06f,size.height*.07f),size=Size(size.width*.88f,size.height*.66f),cornerRadius=CornerRadius(4.dp.toPx()));for(x in listOf(.14f,.86f)){drawCircle(panel,size.minDimension*.065f,Offset(size.width*x,size.height*.86f));drawCircle(accent,size.minDimension*.06f,Offset(size.width*x,size.height*.86f),style=Stroke(1.dp.toPx()))}};Cover(url,Modifier.fillMaxWidth(.44f).aspectRatio(1f).align(Alignment.TopCenter).padding(top=8.dp));Text(if(theme.face==PlayerFace.RECEIVER)"STEREO RECEIVER" else "REFERENCE MONITOR",Modifier.align(Alignment.BottomCenter).padding(8.dp),fontSize=9.sp,color=accent)}
            PlayerFace.LCD,PlayerFace.DESKTOP,PlayerFace.TERMINAL -> {Canvas(Modifier.fillMaxSize()){drawRect(panel);drawRect(bg,Offset(size.width*.04f,size.height*.04f),Size(size.width*.92f,size.height*.92f));for(i in 1..24){val y=size.height*i/25;drawLine(accent.copy(alpha=.06f),Offset(0f,y),Offset(size.width,y),1f)}};Column(Modifier.fillMaxSize().padding(8.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.SpaceEvenly){Text(when(theme.face){PlayerFace.LCD->"DIGITAL AUDIO";PlayerFace.DESKTOP->"REBEL / PLAYER";else->"> NOW_PLAYING"},fontSize=10.sp,color=accent,fontFamily=FontFamily.Monospace);Cover(url,Modifier.fillMaxWidth(.52f).aspectRatio(1f));Text(title,color=accent,fontFamily=FontFamily.Monospace,fontSize=12.sp,maxLines=1)}}
            else -> {val frame=when(theme.face){PlayerFace.NEON->Brush.linearGradient(listOf(accent,secondary,accent));PlayerFace.FOREST->Brush.verticalGradient(listOf(secondary,panel));PlayerFace.OCEAN->Brush.linearGradient(listOf(accent,panel,secondary));else->Brush.linearGradient(listOf(panel,panel))};Box(Modifier.fillMaxSize().background(frame).padding(if(theme.face==PlayerFace.NEON)4.dp else if(theme.face in listOf(PlayerFace.OCEAN,PlayerFace.FOREST))9.dp else 0.dp)){Cover(url,Modifier.fillMaxSize(),RoundedCornerShape(theme.radius.dp))};if(theme.face==PlayerFace.OCEAN)Canvas(Modifier.fillMaxSize()){for(i in 0..2){val path=Path();path.moveTo(0f,size.height*(.91f+i*.025f));path.quadraticBezierTo(size.width*.5f,size.height*(.75f+i*.04f),size.width,size.height*(.91f+i*.025f));drawPath(path,accent.copy(alpha=.65f),style=Stroke(1.dp.toPx()))}}}
        }
    }
}
