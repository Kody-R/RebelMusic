package com.rebelmusic.app
import org.junit.Test
import org.junit.Assert.*
class ThemeCoreTest {
    @Test fun catalog(){assertEquals(13,visualThemes.size);assertEquals(13,visualThemes.map{it.id}.toSet().size);assertEquals(13,visualThemes.map{it.face}.toSet().size)}
    @Test fun migration(){assertEquals("material",visualTheme("Light").id);assertEquals("rebel",visualTheme("Dark").id);assertEquals("rebel",visualTheme("unknown").id)}
    @Test fun selection(){visualThemes.forEach{assertEquals(it,visualTheme(it.id))}}
    @Test fun readable(){visualThemes.forEach{assertTrue(it.name,contrastRatio(it.text,it.bg)>=4.5);assertTrue(it.name,contrastRatio(it.text,it.panel)>=4.5);assertTrue(it.name,contrastRatio(it.muted,it.panel)>=4.5);assertTrue(it.name,contrastRatio(it.accent,it.bg)>=4.5)}}
}
