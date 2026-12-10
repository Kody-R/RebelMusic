package com.rebelmusic.app
fun main() {
    val track=Song("1","Track","Artist","Album",null,120,"flac",900,1,year=1995,genre="Rock",starred=true,rating=4,playCount=1)
    val checks = listOf<Pair<String,()->Unit>>(
        "Subsonic token vector" to { check(authToken("sesame","c19b2d")=="26719a1196d2a940705a59634eb18eab") },
        "Reverse proxy URL" to { check(normalizeAddress(" https://music.example.org/music/ ")=="https://music.example.org/music") },
        "Invalid URL rejection" to { listOf("music.local","ftp://host","http://u:p@host","https://host?q=x","https://host/#f","http://host:70000").forEach { check(runCatching{normalizeAddress(it)}.isFailure) } },
        "Playback time formatting" to { check(timeLabel(-1)=="0:00");check(timeLabel(185)=="3:05");check(timeLabel(3661)=="1:01:01") },
        "Random salt generation" to { val a=newSalt();check(a.matches(Regex("[0-9a-f]{32}")));check(a!=newSalt()) },
        "Server address selection" to { val c=ServerConfig("http://lan:4533","https://remote.example/",true,"user","pw");check(c.address=="https://remote.example");check(c.copy(useRemote=false).address=="http://lan:4533") }
        ,"Network-specific quality" to { val c=ServerConfig("http://lan","https://remote",false,"u","p",0,128);check(qualityFor(c,false)==0);check(qualityFor(c,true)==128) }
        ,"Failover and HTTPS rule" to { val c=ServerConfig("http://lan","https://remote",false,"u","p");check(alternative(c)?.useRemote==true);check(alternative(c.copy(failover=false))==null);check(alternative(c.copy(remote="http://remote"))==null) }
        ,"Decade boundaries" to { check(decadeRange(1980)==(1980 to 1989));check(runCatching{decadeRange(1981)}.isFailure) }
        ,"Bounded retry backoff" to { check((0..5).map(::retryDelayMs)==listOf(1000L,2000L,4000L,8000L,16000L,16000L)) }
        ,"Account cache isolation" to { val c=ServerConfig("http://lan","https://remote",false,"u","p");check(accountKey(c)==accountKey(c.copy(useRemote=true,bitrate=128)));check(accountKey(c)!=accountKey(c.copy(username="v")));check(!accountKey(c).contains("http")) }
        ,"16 valid EQ presets" to {check(audioPresets.size>=15);check(audioPresets.values.all{it.size==10 && it.all{v->v in -12..12}})}
        ,"Gain conversion" to {check(kotlin.math.abs(dbGain(6.0)-1.995262)<0.00001);check(dbGain(0.0)==1.0)}
        ,"ReplayGain fallback" to {check(selectedGain("Album",-4.0,null)==-4.0);check(selectedGain("Track",null,3.0)==0.0);check(selectedGain("Track",Double.NaN,null)==0.0)}
        ,"Headroom" to {val s=AudioSettings(bands=List(10){3});check(safeGain(s,4.0)<=dbGain(-30.0));check(safeGain(s.copy(protect=false),4.0)>1)}
        ,"PCM clipping" to {check(pcm16(2.0)==32767.toShort());check(pcm16(-2.0)==(-32768).toShort());check(pcm16(0.0)==0.toShort())}
        ,"Balance" to {check(balanceGain(100,0)==0.0);check(balanceGain(-100,1)==0.0);check(balanceGain(0,0)==1.0)}
        ,"Peak filter stability" to {val f=PeakFilter(48000,1000,12);repeat(48000){check(f.process(kotlin.math.sin(2*kotlin.math.PI*1000*it/48000)).isFinite())}}
        ,"Flat filter identity" to {val f=PeakFilter(44100,1000,0);repeat(512){val x=kotlin.math.sin(it.toDouble());check(kotlin.math.abs(f.process(x)-x)<1e-10)}}
        ,"LRC timing and repeated tags" to {check(parseLrc("[00:02.5][01:00.03]Hello\n[00:01]Start")==listOf(LyricLine(1000,"Start"),LyricLine(2500,"Hello"),LyricLine(60030,"Hello")))}
        ,"Buffer ordering" to {listOf("Low latency","Balanced","Maximum stability").forEach{val b=bufferPreset(it);check(b[0]<=b[1] && b[2]<=b[0] && b[3]<=b[0])}}
        ,"Radio filters combine" to {val s=Station("x","X",RadioKind.CUSTOM,genre="rock",decade=1990,artistName="Artist",minRating=4,favoritesOnly=true);check(stationMatches(s,track));check(!stationMatches(s,track.copy(year=2000)));check(!stationMatches(s,track.copy(starred=false)));check(!stationMatches(s,track.copy(rating=3)))}
        ,"Radio duplicate and queue exclusion" to {val s=defaultStations.first();check(radioSelection(s,listOf(track,track,track.copy(id="2")),setOf("2"),emptySet()).map{it.id}==listOf("1"))}
        ,"Radio prefers fresh tracks" to {val s=defaultStations.first();check(radioSelection(s,listOf(track,track.copy(id="2")),emptySet(),setOf("1")).map{it.id}==listOf("2"));check(radioSelection(s,listOf(track),emptySet(),setOf("1")).size==1)}
        ,"Forgotten favorites strict" to {val s=defaultStations.first{it.kind==RadioKind.FORGOTTEN};check(radioSelection(s,listOf(track,track.copy(id="2",starred=false)),emptySet(),setOf("1")).isEmpty())}
        ,"Deep cuts order" to {val s=defaultStations.first{it.kind==RadioKind.DEEP};check(radioSelection(s,listOf(track.copy(id="unknown",playCount=null),track.copy(id="many",playCount=12),track),emptySet(),emptySet()).map{it.id}==listOf("1","many","unknown"))}
        ,"Whole album order and exclusion" to {val tracks=listOf(track.copy(id="2",disc=2),track,track.copy(id="3",track=2));check(albumSelection(tracks,emptySet()).map{it.id}==listOf("1","3","2"));check(albumSelection(tracks,setOf("3")).isEmpty())}
        ,"Refill threshold" to {check(refillNeeded(4,true,false));check(!refillNeeded(5,true,false));check(!refillNeeded(0,false,false));check(!refillNeeded(0,true,true))}
        ,"Internet URL validation" to {check(validRadioUrl("https://example.org/live?x=1"));check(!validRadioUrl("file:///music"));check(!validRadioUrl("https://user:pass@example.org/live"));check(!directRadioSupported("https://example.org/live.m3u8"));check(directRadioSupported("https://example.org/live.mp3"))}
        ,"Theme catalog unique stable IDs" to {check(visualThemes.size==13);check(visualThemes.map{it.id}.distinct().size==13);check(visualThemes.map{it.face}.distinct().size==13)}
        ,"Legacy theme migration" to {check(visualTheme("Light").id=="material");check(visualTheme("Dark").id=="rebel");check(visualTheme(null).id=="rebel");check(visualTheme("unknown").id=="rebel")}
        ,"Theme selection round trip" to {visualThemes.forEach{check(visualTheme(it.id)==it)}}
        ,"Theme readable palette" to {visualThemes.forEach{check(contrastRatio(it.text,it.bg)>=4.5){it.name+" text"};check(contrastRatio(it.text,it.panel)>=4.5){it.name+" panel"};check(contrastRatio(it.muted,it.panel)>=4.5){it.name+" muted"};check(contrastRatio(it.accent,it.bg)>=4.5){it.name+" accent"};check(contrastRatio(it.accent,if(it.light)0xFFFFFFFF else 0xFF101510)>=4.5){it.name+" controls"}}}
        ,"AMOLED background" to {check(visualTheme("amoled").bg==0xFF000000)}
        ,"Layout categories" to {check(visualThemes.count{it.compact}==6);check(visualThemes.count{it.light}==1)}
        ,"Remaining duration handles unknown" to {check(remainingSeconds(5000,2000,listOf(7,8))==18L);check(remainingSeconds(0,0,listOf(8))==null);check(remainingSeconds(5000,2000,listOf(0))==null);check(remainingSeconds(5000,9000,emptyList())==0L)}
        ,"Queue preview boundaries" to {check(nextTrackIndices(2,5)==listOf(3,4));check(nextTrackIndices(4,5).isEmpty());check(nextTrackIndices(-1,5,2)==listOf(0,1));check(nextTrackIndices(0,5,-1).isEmpty())}
        ,"Tape counter" to {check(tapeCounter(42000)=="0042");check(tapeCounter(-1)=="0000");check(tapeCounter(10000000)=="0000")}

        ,"Polish specs cover all faces" to {check(PlayerFace.entries.all{polishSpec(it).inset in 12..16 && polishSpec(it).radius in 10..28})}
        ,"Equipment and artwork groups" to {check(PlayerFace.entries.count{polishSpec(it).equipment}==7)}
        ,"Progress clamps safely" to {check(progressFraction(-1,100)==0f);check(progressFraction(200,100)==1f);check(progressFraction(0,0)==0f);check(progressFraction(50,100)==.5f)}
        ,"Spectrum clamps finite values" to {check(spectrumLevel(Float.NaN)==0f);check(spectrumLevel(Float.POSITIVE_INFINITY)==0f);check(spectrumLevel(-.1f)==0f);check(spectrumLevel(1.1f)==1f);check(spectrumLevel(.4f)==.4f)}
        ,"Smart rules combine" to {val r=SmartRule("a","A",query="artist",genre="Rock",fromYear=1990,toYear=1999,minRating=4,favoritesOnly=true,format="FLAC");check(smartMatches(r,track));check(!smartMatches(r,track.copy(year=2000)));check(!smartMatches(r,track.copy(starred=false)))}
        ,"Smart results deduplicate and sort" to {val r=SmartRule("a","A",sort="Rating");check(smartResults(r,listOf(track,track,track.copy(id="2",rating=5)),1).map{it.id}==listOf("2"))}
        ,"Listening summary period and repeats" to {val e=ListenEvent("1","Track","Artist","Album",100);val x=listenSummary(listOf(e,e.copy(at=200),e.copy(id="2",at=50)),100);check(x.plays==2 && x.uniqueTracks==1 && x.topArtists==listOf("Artist" to 2))}
        ,"Discovery prioritizes familiar artists, excludes heard tracks" to {val e=ListenEvent("1","Track","Artist","Album",100);check(recommendedSongs(listOf(track,track.copy(id="2",artist="Other"),track.copy(id="3")),listOf(e)).map{it.id}==listOf("3","2"))}
        ,"Multi-genre radio rules" to {check(stationMatches(Station("x","X",RadioKind.CUSTOM,genre="Jazz, Rock"),track));check(!stationMatches(Station("x","X",RadioKind.CUSTOM,genre="Jazz, Pop"),track))}
        ,"Artist separation respects prior queue" to {val pool=listOf(track,track.copy(id="2",artist="Other"),track.copy(id="3"));check(spacedTracks(pool,listOf(track.artist),1,3).map{it.id}==listOf("2","1"))}
        ,"Strict radio excludes exhausted history" to {check(radioSelection(Station("x","X",RadioKind.CUSTOM,strictRecent=true),listOf(track),emptySet(),setOf(track.id)).isEmpty())}
        ,"Smart OR and AND" to {val r=SmartRule("x","X",genre="Rock",minRating=5,matchAny=true);check(smartMatches(r,track));check(!smartMatches(r.copy(matchAny=false),track));check(!smartMatches(r,track.copy(genre="Jazz",rating=1)))}
        ,"Stereo RMS and peak" to {val m=meterReading(2.0,.5,1.0,.5,2);check(m.rmsLeft==1f && m.rmsRight==.5f && m.peakRight==.5f);check(meterReading(0.0,0.0,0.0,0.0,0)==MeterReading())}
        ,"Limiter preserves quiet samples and bounds peaks" to {check(softLimit(.3)==.3);check(softLimit(100.0)<=1.0);check(softLimit(-100.0)>=-1.0);check(softLimit(.95)<.95)}
        ,"Amplitude to dBFS" to {check(amplitudeDb(1f)==0f);check(kotlin.math.abs(amplitudeDb(.5f)+6.0206f)<.001f)}
        ,"Scrobble duration threshold" to {check(scrobbleThreshold(120000)==60000L);check(scrobbleThreshold(600000)==240000L);check(scrobbleThreshold(0)==30000L)}
        ,"Local listening dates" to {val e=ListenEvent("1","T","A","B",0);check(listeningDays(listOf(e,e.copy(at=86400000)),java.time.ZoneId.of("UTC"))==mapOf("1970-01-02" to 1,"1970-01-01" to 1))}
        ,"Accent contrast validation" to {val t=visualTheme("rebel");check(safeAccent(t,t.bg)==t);check(safeAccent(t,0xFFFFFFFF).accent==0xFFFFFFFF)}

    )
    checks.forEach { (name,run)->run();println("PASS $name") };println("${checks.size}/${checks.size} checks passed")
}
