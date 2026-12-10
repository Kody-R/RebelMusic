package com.rebelmusic.app

import kotlin.math.pow

enum class PlayerFace { CLASSIC, NIGHT, RECEIVER, CASSETTE, VINYL, LCD, DESKTOP, NEON, MATERIAL, STUDIO, FOREST, OCEAN, TERMINAL }
data class VisualTheme(val id:String,val name:String,val description:String,val face:PlayerFace,val bg:Long,val panel:Long,val accent:Long,val text:Long,val muted:Long,val secondary:Long,val light:Boolean=false,val radius:Int=12,val compact:Boolean=false,val artworkTint:Boolean=false)
val visualThemes=listOf(
    VisualTheme("rebel","Rebel Classic","Signature mint and midnight blue; artwork-led player",PlayerFace.CLASSIC,0xFF10151C,0xFF25323E,0xFF66E3C4,0xFFE8EDF2,0xFFB4C3D0,0xFF9DBCE4,artworkTint=true),
    VisualTheme("amoled","AMOLED Night","Pure black, violet highlights and minimalist artwork",PlayerFace.NIGHT,0xFF000000,0xFF181420,0xFFC4A5FF,0xFFF6F0FF,0xFFC0B5D0,0xFFAA91F2,radius=18),
    VisualTheme("hifi","Vintage Hi-Fi","Brushed receiver panel and amber analog meter",PlayerFace.RECEIVER,0xFF201A14,0xFF3B3023,0xFFFFCF79,0xFFFFF2DA,0xFFD6BE9A,0xFFE2A34C,radius=5,compact=true),
    VisualTheme("cassette","Cassette Deck","Warm tape transport with turning reels",PlayerFace.CASSETTE,0xFF241A14,0xFF463227,0xFFFFB66D,0xFFFFEAD8,0xFFD6BBA7,0xFFE39B64,radius=5,compact=true),
    VisualTheme("vinyl","Vinyl Lounge","Record grooves, artwork label and warm ivory",PlayerFace.VINYL,0xFF211C19,0xFF3D332B,0xFFF1D8A9,0xFFFFF3E4,0xFFD2BDAD,0xFFD7AA70,radius=18),
    VisualTheme("mp3","Retro MP3","Green monochrome LCD, segmented display and compact controls",PlayerFace.LCD,0xFF151E10,0xFF2E3E24,0xFFC9E88C,0xFFEAF4CC,0xFFC5D8A1,0xFFB4D479,radius=3,compact=true),
    VisualTheme("winamp","Winamp Retro","Blue-gray desktop panels with yellow and green readouts",PlayerFace.DESKTOP,0xFF151C31,0xFF29364E,0xFFFFD967,0xFFF2F5FF,0xFFC3CDE5,0xFF9FE383,radius=2,compact=true),
    VisualTheme("neon","Neon Synthwave","Magenta and cyan borders with a high-contrast visualizer",PlayerFace.NEON,0xFF100817,0xFF321A43,0xFF62F5FF,0xFFFFF0FF,0xFFE4BDE6,0xFFFF72E5,radius=16),
    VisualTheme("material","Material Modern","Bright blue Material 3, airy rounded surfaces",PlayerFace.MATERIAL,0xFFF5F8FD,0xFFE1EAF9,0xFF1555A5,0xFF16283D,0xFF42546B,0xFF315F8D,light=true,radius=24,artworkTint=true),
    VisualTheme("studio","Studio Monitor","Graphite equipment panel with orange signal meters",PlayerFace.STUDIO,0xFF141414,0xFF302B26,0xFFFFAD56,0xFFF9EFE5,0xFFD1C3B5,0xFFFFD08A,radius=4,compact=true),
    VisualTheme("forest","Forest Calm","Deep forest green, moss accents and organic curves",PlayerFace.FOREST,0xFF111F17,0xFF283C2C,0xFFBDE584,0xFFF0F5E8,0xFFC3D3BB,0xFF83C9A1,radius=24),
    VisualTheme("ocean","Ocean Breeze","Deep marine blue, turquoise accents and wave motifs",PlayerFace.OCEAN,0xFF0D2335,0xFF1B4156,0xFF77E4F4,0xFFEAF8FF,0xFFB1D4E4,0xFF8BC8FF,radius=20),
    VisualTheme("terminal","Solarized Terminal","Amber and mint console, monospaced text and segmented meter",PlayerFace.TERMINAL,0xFF141715,0xFF292D25,0xFF91F4BE,0xFFF5EDD5,0xFFD4C6A8,0xFFFFC468,radius=3,compact=true)
)
fun visualTheme(value:String?):VisualTheme = visualThemes.firstOrNull{it.id==value} ?: when(value){"Light"->visualThemes.first{it.id=="material"};else->visualThemes.first()}
fun contrastRatio(a:Long,b:Long):Double {
    fun luminance(c:Long):Double { fun channel(shift:Int):Double {val x=((c shr shift) and 255).toDouble()/255;return if(x<=.04045)x/12.92 else ((x+.055)/1.055).pow(2.4)};return .2126*channel(16)+.7152*channel(8)+.0722*channel(0) }
    val x=luminance(a);val y=luminance(b);return (maxOf(x,y)+.05)/(minOf(x,y)+.05)
}
