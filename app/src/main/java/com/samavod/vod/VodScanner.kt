package com.samavod.vod

import java.util.Locale

data class EpisodeRef(val season:Int?,val episode:Int,val name:String,val path:String,val isFinal:Boolean=false)
data class SeriesReport(val title:String,val seasons:Map<Int,List<EpisodeRef>>,val unseasoned:List<EpisodeRef>,val expectedBySeason:Map<Int,Int>,val missingBySeason:Map<Int,List<Int>>,val duplicates:Map<Int,List<EpisodeRef>>)
data class VodLibraryReport(val videos:List<FileItem>,val movies:List<FileItem>,val unclassifiedVideos:List<FileItem>,val subtitles:List<FileItem>,val series:List<SeriesReport>)

object VodScanner{
    // Season/episode numbers are read in full, never truncated: up to six
    // digits parse as written (E1234 is episode 1234, S123E01 is season 123),
    // and a longer digit run does not match at all instead of silently
    // dropping its tail. The six-digit cap also bounds the missing-episode
    // range a single name can demand.
    private val seasonEpisode=Regex("(?i)(?:S(\\d{1,6})[ ._-]*E(\\d{1,6})(?!\\d)|season[ ._-]*(\\d{1,6})(?!\\d)[ ._-]*(?:episode|ep|e)[ ._-]*(\\d{1,6})(?!\\d))")
    // "son" only counts as a standalone token (separate or digit-adjacent),
    // never inside a word like "Jackson".
    private val turkish=Regex("(?i)b[öo]l[üu]m[ ._-]*(\\d{1,6})(?!\\d)(?:.*?(final|(?<![A-Za-z])son(?![A-Za-z])))?")
    // Parse the episode number independently from the final marker. An optional
    // lazy marker group can be skipped by the regex even when the marker exists.
    // Accept Western, Arabic-Indic, and Eastern Arabic-Indic digits.
    private val arabicEpisode=Regex("(?iu)(?:الحلقة|الحلقه|حلقة|حلقه)[ ._-]*([0-9٠-٩۰-۹]{1,6})(?![0-9٠-٩۰-۹])")
    private val arabicFinalMarker=Regex("(?iu)(الأخيرة|الاخيرة|نهائي|نهائية|final)")
    // "ep"/"episode" only count at a token boundary, never inside a word
    // like "Deep" or "Step".
    private val genericEpisode=Regex("(?i)(?<![A-Za-z])(?:episode|ep)[ ._-]*(\\d{1,6})(?!\\d)")
    private val seasonOnly=Regex("(?iu)(?:season|s|الموسم|موسم)[ ._-]*([0-9٠-٩۰-۹]{1,6})(?![0-9٠-٩۰-۹])")
    private val finalOrSon=Regex("(?i)final|(?<![A-Za-z])son(?![A-Za-z])")
    private val separatorPattern=Regex("[._-]+")
    private val videoExt=setOf("mp4","mkv","avi","mov","wmv","flv","webm","m4v","ts","mpg","mpeg")
    private val subtitleExt=setOf("srt","ass","ssa","vtt","sub")
    private val movieYear=Regex("(?<!\\d)(?:19|20)\\d{2}(?!\\d)")
    private val movieFolders=setOf("movie","movies","film","films","filmler","cinema","sinema","أفلام","افلام","فيلم","سينما")
    private val genericSeriesFolders=setOf("series","tv","tv shows","tv series","shows","dizi","diziler","مسلسلات","المسلسلات","مسلسلات عربية","المسلسلات العربية","مسلسل","anime","انمي")
    fun analyze(items:List<FileItem>):VodLibraryReport{
        // One physical file under twin path spellings ("//Show//Season 1//x.mkv"
        // beside "/Show/Season 1/x.mkv", e.g. legacy index rows merged with a
        // transient scan) is one episode/movie, not a duplicate episode.
        // Blank paths keep their literal identity so unrelated rows never merge.
        // One pass over the distinct inventory: each extension is computed
        // once, and each parsed episode's series title is computed once.
        val seenPaths = HashSet<String>()
        val videos=mutableListOf<FileItem>();val subtitles=mutableListOf<FileItem>()
        for(item in items){
            // A directory row never claims a path identity: a file row at
            // the same path is a real file, not a spelling twin of the
            // directory, whichever row is listed first.
            if(item.isDirectory)continue
            val canonical=RemoteInventoryPolicy.canonicalPath(item.path)
            val identity=if(canonical.isBlank())"\u0000"+item.path+"\u0000"+item.name else canonical
            if(!seenPaths.add(identity))continue
            val ext=extension(item.name)
            if(ext in videoExt)videos+=item else if(ext in subtitleExt)subtitles+=item
        }
        val parsed=mutableListOf<EpisodeRef>()
        // Series group case-insensitively ("Show" and "show" are one
        // series); the first spelling seen stays the displayed title.
        val byTitle=LinkedHashMap<String,MutableList<EpisodeRef>>()
        val titleSpelling=HashMap<String,String>()
        for(file in videos){
            val ref=parse(file)?:continue
            val title=seriesTitle(ref)
            if(title=="Untitled Series")continue
            parsed+=ref
            val key=title.lowercase(Locale.ROOT)
            if(key !in titleSpelling)titleSpelling[key]=title
            byTitle.getOrPut(key){mutableListOf()}+=ref
        }
        val reports=byTitle.map{(key,eps)->seriesReport(titleSpelling.getValue(key),eps)}
        val episodic=parsed.map{it.path}.toSet()
        val nonEpisodic=videos.filter{it.path !in episodic}
        val movies=nonEpisodic.filter{file->isMovie(file)}
        val moviePaths=movies.map{it.path}.toSet()
        val unclassified=nonEpisodic.filterNot{it.path in moviePaths}
        // Sort key computed once per series, never inside the comparator.
        val sortedReports=reports.map{it.title.lowercase(Locale.ROOT) to it}
            .sortedBy{it.first}.map{it.second}
        return VodLibraryReport(videos,movies,unclassified,subtitles,sortedReports)
    }
    private fun seriesReport(title:String,eps:List<EpisodeRef>):SeriesReport{
        val seasonLists=LinkedHashMap<Int,MutableList<EpisodeRef>>()
        val unseasoned=mutableListOf<EpisodeRef>()
        for(ref in eps){
            val season=ref.season
            if(season==null)unseasoned+=ref else seasonLists.getOrPut(season){mutableListOf()}+=ref
        }
        val seasons=LinkedHashMap<Int,List<EpisodeRef>>()
        val expected=LinkedHashMap<Int,Int>()
        val missing=LinkedHashMap<Int,List<Int>>()
        val dup=LinkedHashMap<Int,List<EpisodeRef>>()
        for((season,list) in seasonLists){
            val sorted=list.sortedBy{it.episode}
            seasons[season]=sorted
            // One pass per season for the expected count, the found set and the
            // duplicate groups (the final-episode maximum used to be scanned twice).
            var maxEpisode=sorted.first().episode
            var maxFinal:Int?=null
            val found=HashSet<Int>()
            val byEpisode=LinkedHashMap<Int,MutableList<EpisodeRef>>()
            for(ref in sorted){
                if(ref.episode>maxEpisode)maxEpisode=ref.episode
                if(ref.isFinal&&(maxFinal==null||ref.episode>maxFinal))maxFinal=ref.episode
                found+=ref.episode
                byEpisode.getOrPut(ref.episode){mutableListOf()}+=ref
            }
            val expectedCount=maxFinal?:maxEpisode
            expected[season]=expectedCount
            missing[season]=(1..expectedCount).filter{it !in found}
            val duplicates=byEpisode.values.filter{it.size>1}.flatten()
            if(duplicates.isNotEmpty())dup[season]=duplicates
        }
        // Unseasoned duplicates are reported like seasoned ones, under the
        // sentinel key -1 (season 0 is a real season, so it cannot serve).
        if(unseasoned.isNotEmpty()){
            val byEpisode=LinkedHashMap<Int,MutableList<EpisodeRef>>()
            for(ref in unseasoned)byEpisode.getOrPut(ref.episode){mutableListOf()}+=ref
            val duplicates=byEpisode.values.filter{it.size>1}.flatten()
            if(duplicates.isNotEmpty())dup[-1]=duplicates
        }
        return SeriesReport(title,seasons,unseasoned,expected,missing,dup)
    }
    private fun isMovie(file:FileItem):Boolean{
        var seriesContainer=false
        for(parent in pathSegments(file).dropLast(1)){
            val normalized=parent.trim().lowercase(Locale.ROOT)
            if(normalized in movieFolders)return true
            if(normalized in genericSeriesFolders||seasonOnly.containsMatchIn(parent))seriesContainer=true
        }
        return !seriesContainer&&movieYear.containsMatchIn(file.name)
    }
    private fun pathSegments(file:FileItem)=file.path.split('/').filter{it.isNotBlank()}
    private fun episodeSegment(segments:List<String>):String?=segments.asReversed().firstOrNull{segment->seasonEpisode.containsMatchIn(segment)||turkish.containsMatchIn(segment)||arabicEpisode.containsMatchIn(segment)||genericEpisode.containsMatchIn(segment)}
    private fun parseDigits(value:String):Int? {
        val normalized=value.map { ch ->
            when(ch) {
                in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
                in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                else -> ch
            }
        }.joinToString("")
        return normalized.toIntOrNull()
    }
    private fun seasonFromPrefix(segments:List<String>,segment:String):Int?{
        val prefix=segments.takeWhile{it!=segment}.asReversed().firstOrNull{seasonOnly.containsMatchIn(it)}
        return prefix?.let{parseDigits(seasonOnly.find(it)?.groupValues?.get(1).orEmpty())}
    }
    private fun parse(file:FileItem):EpisodeRef?{val segments=pathSegments(file);val segment=episodeSegment(segments)?:return null;val se=seasonEpisode.find(segment);if(se!=null){val season=se.groupValues[1].ifBlank{se.groupValues[3]}.toIntOrNull();val ep=se.groupValues[2].ifBlank{se.groupValues[4]}.toIntOrNull()?:return null;return EpisodeRef(season,ep,segment,file.path,finalOrSon.containsMatchIn(segment))};val tr=turkish.find(segment);if(tr!=null){return EpisodeRef(seasonFromPrefix(segments,segment),tr.groupValues[1].toIntOrNull()?:return null,segment,file.path,tr.groupValues[2].isNotBlank())};val ar=arabicEpisode.find(segment);if(ar!=null){return EpisodeRef(seasonFromPrefix(segments,segment),parseDigits(ar.groupValues[1])?:return null,segment,file.path,arabicFinalMarker.containsMatchIn(segment))};val g=genericEpisode.find(segment)?:return null;return EpisodeRef(seasonFromPrefix(segments,segment),g.groupValues[1].toIntOrNull()?:return null,segment,file.path,false)}
    private fun seriesTitle(e:EpisodeRef):String{
        val segments=e.path.split('/').filter{it.isNotBlank()}
        val episodeIndex=segments.indexOfLast{it==e.name}
        val before=segments.take(episodeIndex.coerceAtLeast(0)).filterNot{seasonOnly.containsMatchIn(it)}
        val folderTitle=before.lastOrNull{it.trim().lowercase(Locale.ROOT) !in genericSeriesFolders}
        // The from-name fallback is built only when no usable folder title exists.
        val fromFolder=folderTitle?.replace(separatorPattern," ")?.trim()?.takeUnless{it.isBlank()||it.lowercase(Locale.ROOT) in genericSeriesFolders}
        if(fromFolder!=null)return fromFolder
        val fromName=e.name.substringBeforeLast('.',e.name).replace(seasonEpisode,"").replace(turkish,"").replace(arabicEpisode,"").replace(genericEpisode,"").replace(separatorPattern," ").trim().takeUnless{it.equals("episode",true)||it.equals("ep",true)}.orEmpty()
        return fromName.ifBlank{"Untitled Series"}
    }
    // Identity spelling only (P12): a padded server name ("Show S01E01.mkv ")
    // is the same video/subtitle as its clean spelling; without the trim the
    // extension "mkv " matched no known set and the file vanished from VOD.
    private fun extension(name:String)=name.trim().substringAfterLast('.',"").trim().lowercase(Locale.ROOT)
}
