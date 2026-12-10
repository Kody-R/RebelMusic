package com.rebelmusic.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.*

/** Original resolution-independent artwork: no external images, no bitmap allocations in draw. */
@Composable internal fun CoverFallback(modifier:Modifier=Modifier){
    val colors=MaterialTheme.colorScheme
    Canvas(modifier){
        val w=size.width;val h=size.height
        drawRect(Brush.linearGradient(listOf(colors.surfaceVariant,colors.background,colors.primary.copy(alpha=.45f))))
        drawCircle(Brush.radialGradient(listOf(colors.secondary.copy(alpha=.75f),Color.Transparent),Offset(w*.73f,h*.23f),w*.48f),w*.48f,Offset(w*.73f,h*.23f))
        for(i in 0..5){val p=Path().apply{moveTo(0f,h*(.64f+i*.06f));cubicTo(w*.33f,h*(.35f+i*.09f),w*.66f,h*(.96f-i*.04f),w,h*(.48f+i*.09f));lineTo(w,h);lineTo(0f,h);close()};drawPath(p,colors.primary.copy(alpha=.08f+i*.045f))}
        val c=Offset(w*.5f,h*.5f);val r=size.minDimension*.24f
        drawCircle(colors.background.copy(alpha=.85f),r,c);for(i in 1..5)drawCircle(colors.primary.copy(alpha=.22f),r*i/5,c,style=Stroke((r*.025f).coerceAtLeast(1f)))
        drawCircle(colors.primary,r*.26f,c);drawCircle(colors.background,r*.075f,c)
    }
}

@Composable internal fun PolishedPanel(modifier:Modifier=Modifier,label:String?=null,content:@Composable ColumnScope.()->Unit){
    val c=MaterialTheme.colorScheme;val face=LocalVisualTheme.current.face;val spec=polishSpec(face);val shape=RoundedCornerShape(spec.radius.dp)
    val display=face in listOf(PlayerFace.LCD,PlayerFace.DESKTOP,PlayerFace.TERMINAL,PlayerFace.STUDIO)
    val surface=if(display)listOf(c.surfaceVariant,c.surface,c.surfaceVariant.copy(alpha=.68f)) else listOf(c.surfaceVariant,c.surfaceVariant.copy(alpha=.82f),c.surface)
    Column(modifier.clip(shape).background(Brush.linearGradient(surface)).border(1.dp,c.outline.copy(alpha=.25f),shape).padding(spec.inset.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
        if(label!=null){Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Box(Modifier.padding(top=5.dp).size(5.dp,12.dp).background(c.primary,RoundedCornerShape(2.dp)));Text(label,style=MaterialTheme.typography.labelLarge,color=c.primary,fontWeight=FontWeight.SemiBold)};HorizontalDivider(color=c.outline.copy(alpha=.16f))}
        content()
    }
}

/** Equipment surfaces use proportional geometry, gradients, highlights and machined details. */
@Composable internal fun EquipmentGraphic(theme:VisualTheme,angle:Float,modifier:Modifier=Modifier,progress:Float=0f){
    val metal=Color(theme.panel);val trim=Color(theme.secondary);val ink=Color(theme.bg);val accent=Color(theme.accent)
    Canvas(modifier){
        val w=size.width;val h=size.height;val u=size.minDimension;val corner=CornerRadius(u*.035f)
        fun rr(x:Float,y:Float,ww:Float,hh:Float,brush:Brush,r:Float=.025f){drawRoundRect(brush,Offset(w*x,h*y),Size(w*ww,h*hh),CornerRadius(u*r))}
        fun screw(x:Float,y:Float){val c=Offset(w*x,h*y);val r=u*.019f;drawCircle(Color.Black.copy(alpha=.8f),r*1.2f,c);drawCircle(Brush.radialGradient(listOf(trim,metal,Color.Black),c,r),r,c);drawLine(ink,Offset(c.x-r*.65f,c.y-r*.25f),Offset(c.x+r*.65f,c.y+r*.25f),u*.006f)}
        fun knob(x:Float,y:Float,r:Float){val c=Offset(w*x,h*y);val rad=u*r;drawCircle(Color.Black.copy(alpha=.75f),rad*1.15f,c);drawCircle(Brush.sweepGradient(listOf(trim,metal,trim,ink,trim),c),rad,c);drawCircle(Brush.radialGradient(listOf(metal,trim,metal),c,rad*.8f),rad*.73f,c);drawLine(accent,Offset(c.x,c.y-rad*.92f),Offset(c.x,c.y-rad*.58f),u*.009f,StrokeCap.Round)}
        drawRoundRect(Brush.verticalGradient(listOf(trim.copy(alpha=.55f),metal,ink,metal)),cornerRadius=corner)
        drawRoundRect(trim.copy(alpha=.36f),cornerRadius=corner,style=Stroke(u*.004f))
        when(theme.face){
            PlayerFace.CASSETTE->{
                rr(.035f,.05f,.93f,.90f,Brush.verticalGradient(listOf(metal,ink,metal)),.04f)
                rr(.10f,.10f,.80f,.30f,Brush.verticalGradient(listOf(Color(0xFFF1D9AE),Color(0xFFC1A17C))))
                for(i in 0..2)drawLine(Color(0xFF80684E).copy(alpha=.4f),Offset(w*.13f,h*(.28f+i*.035f)),Offset(w*.87f,h*(.28f+i*.035f)),u*.002f)
                rr(.11f,.43f,.78f,.32f,Brush.verticalGradient(listOf(Color(0xFF08090A),Color(0xFF34302D),Color.Black)),.04f)
                for(x in listOf(.28f,.72f)){val c=Offset(w*x,h*.59f);val r=u*.135f;drawCircle(Color(0xFF181717),r*1.15f,c);drawCircle(Brush.radialGradient(listOf(Color(0xFFD8BF9C),Color(0xFF664A34),Color(0xFF281B14)),c,r),r,c);for(i in 1..7)drawCircle(Color.Black.copy(alpha=.27f),r*(.49f+i*.065f),c,style=Stroke(u*.004f));drawCircle(Color(0xFFE8D5B9),r*.52f,c);rotate(if(x<.5f)angle else angle*1.5f,c){repeat(6){i->val a=i*PI/3;drawLine(ink,c,Offset(c.x+cos(a).toFloat()*r*.48f,c.y+sin(a).toFloat()*r*.48f),u*.018f,StrokeCap.Round)}};drawCircle(ink,r*.15f,c)}
                rr(.40f,.50f,.20f,.18f,Brush.horizontalGradient(listOf(Color(0xFF59412E),Color(0xFF251E1C),Color(0xFF59412E))),.008f)
                for(x in listOf(.065f,.935f))for(y in listOf(.08f,.92f))screw(x,y)
                val p=Path().apply{moveTo(w*.27f,h*.95f);lineTo(w*.34f,h*.81f);lineTo(w*.66f,h*.81f);lineTo(w*.73f,h*.95f);close()};drawPath(p,Color.Black.copy(alpha=.5f));for(x in listOf(.39f,.61f))drawCircle(trim.copy(alpha=.6f),u*.024f,Offset(w*x,h*.88f))
            }
            PlayerFace.VINYL->{
                rr(.03f,.03f,.94f,.94f,Brush.linearGradient(listOf(metal,ink,metal)),.03f)
                val c=Offset(w*.46f,h*.50f);val r=u*.405f
                drawCircle(Color.Black.copy(alpha=.7f),r*1.075f,c);drawCircle(Brush.sweepGradient(listOf(Color(0xFF151515),Color(0xFF3B3837),Color(0xFF080808),Color(0xFF2B2929),Color(0xFF151515)),c),r,c)
                for(i in 1..44)drawCircle(Color.White.copy(alpha=if(i%7==0).15f else .055f),r*(.34f+i*.0147f),c,style=Stroke(u*.0018f))
                drawCircle(trim,r*.31f,c);drawCircle(Color.Black,r*.025f,c)
                val pivot=Offset(w*.89f,h*.16f);val t=progress.coerceIn(0f,1f);val elbow=Offset(w*(.82f-.09f*t),h*.53f);val tip=Offset(w*(.70f-.18f*t),h*(.72f-.08f*t))
                drawCircle(Color.Black,u*.057f,pivot);drawCircle(Brush.radialGradient(listOf(trim,metal),pivot,u*.048f),u*.048f,pivot);drawLine(Color.Black.copy(alpha=.7f),pivot,elbow,u*.026f,StrokeCap.Round);drawLine(trim,pivot,elbow,u*.015f,StrokeCap.Round);drawLine(trim,elbow,tip,u*.012f,StrokeCap.Round);drawRoundRect(ink,Offset(tip.x-u*.025f,tip.y-u*.016f),Size(u*.05f,u*.055f),CornerRadius(u*.008f));knob(.87f,.88f,.038f);screw(.09f,.09f)
            }
            else->{
                for(i in 0..86){val y=h*i/86;drawLine(if(i%2==0)Color.White.copy(alpha=.035f) else Color.Black.copy(alpha=.12f),Offset(w*.02f,y),Offset(w*.98f,y),1f)}
                rr(.06f,.08f,.88f,.64f,Brush.verticalGradient(listOf(Color.Black,Color(0xFF161B1C),Color.Black)),.018f)
                rr(.075f,.10f,.85f,.60f,Brush.linearGradient(listOf(Color(0xFF252D2D),Color(0xFF0B1011))),.012f)
                for(i in 0..5){val x=w*(.10f+i*.037f);drawLine(trim.copy(alpha=.22f),Offset(x,h*.18f),Offset(x,h*.62f),u*.003f)}
                knob(.15f,.85f,.076f);knob(.85f,.85f,.076f)
                for(i in 0..4){rr(.33f+i*.073f,.80f,.052f,.09f,Brush.verticalGradient(listOf(trim.copy(alpha=.65f),metal,ink)),.009f)}
                drawCircle(accent,u*.012f,Offset(w*.5f,h*.16f));screw(.035f,.055f);screw(.965f,.055f)
            }
        }
    }
}
