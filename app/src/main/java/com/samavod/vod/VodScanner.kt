package com.samavod.vod

import java.util.Locale

data class EpisodeRef(val season:Int?,val episode:Int,val name:String,val path:String,val isFinal:Boolean=false)
data class SeriesReport(val title:String,val seasons:Map<Int,List<EpisodeRef>>,val unseasoned:List<EpisodeRef>,val expectedBySeason:Map<Int,Int>,val missingBySeason:Map<Int,List<Int>>,val duplicates:Map<Int,List<EpisodeRef>>)
data class VodLibraryReport(val videos:List<FileItem>,val movies:List<FileItem>,val unclassifiedVideos:List<FileItem>,val subtitles:List<FileItem>,val series:List<SeriesReport>)

object VodScanner{
    private val seasonEpisode=Regex("(?i)(?:S(\\d{1,2})[ ._-]*E(\\d{1,3})|season[ ._-]*(\\d{1,2})[ ._-]*(?:episode|ep|e)[ ._-]*(\\d{1,3}))")
    private val turkish=Regex("(?i)b[öo]l[üu]m[ ._-]*(\\d{1,3})(?:.*?(final|son))?")
    // Parse the episode number independently from the final marker. An optional
    // lazy marker group can be skipped by the regex even when the marker exists.
    // Accept Western, Arabic-Indic, and Eastern Arabic-Indic digits.
    private val arabicEpisode=Regex("(?iu)(?:الحلقة|الحلقه|حلقة|حلقه)[ ._-]*([0-9٠-٩۰-۹]{1,3})")
    private val arabicFinalMarker=Regex("(?iu)(الأخيرة|الاخيرة|نهائي|نهائية|final)")
    private val genericEpisode=Regex("(?i)(?:episode|ep)[ ._-]*(\\d{1,3})")
    private val seasonOnly=Regex("(?iu)(?:season|s|الموسم|موسم)[ ._-]*([0-9٠-٩۰-۹]{1,2})")
    private val videoExt=setOf("mp4","mkv","avi","mov","wmv","flv","webm","m4v","ts","mpg","mpeg")
    private val subtitleExt=setOf("srt","ass","ssa","vtt","sub")
    private val movieYear=Regex("(?<!\\d)(?:19|20)\\d{2}(?!\\d)")
    private val movieFolders=setOf("movie","movies","film","films","filmler","cinema","sinema","أفلام","افلام","فيلم","سينما")
    private val genericSeriesFolders=setOf("series","tv","tv shows","tv series","shows","dizi","diziler","مسلسلات","المسلسلات","مسلسلات عربية","المسلسلات العربية","مسلسل","anime","انمي")
    fun analyze(items:List<FileItem>):VodLibraryReport{
        val videos=items.filter{!it.isDirectory&&extension(it.name) in videoExt};val subtitles=items.filter{!it.isDirectory&&extension(it.name) in subtitleExt};val parsed=videos.mapNotNull{file->parse(file)?.takeIf{seriesTitle(it)!="Untitled Series"}}
        val reports=parsed.groupBy{seriesTitle(it)}.map{(title,eps)->val seasons=eps.filter{it.season!=null}.groupBy{it.season!!}.mapValues{it.value.sortedBy{e->e.episode}};val missing=mutableMapOf<Int,List<Int>>();val dup=mutableMapOf<Int,List<EpisodeRef>>();seasons.forEach{(season,list)->val max=list.filter{it.isFinal}.maxOfOrNull{it.episode}?:list.maxOf{it.episode};val found=list.map{it.episode}.toSet();missing[season]=(1..max).filter{it !in found};dup[season]=list.groupBy{it.episode}.values.filter{it.size>1}.flatten()};SeriesReport(title,seasons,eps.filter{it.season==null},seasons.mapValues{(_,list)->list.filter{it.isFinal}.maxOfOrNull{it.episode}?:list.maxOf{e->e.episode}},missing,dup)}
        val episodic=parsed.map{it.path}.toSet()
        val nonEpisodic=videos.filter{it.path !in episodic}
        val movies=nonEpisodic.filter{file->val parents=pathSegments(file).dropLast(1);val explicitMovieFolder=parents.any{it.trim().lowercase(Locale.ROOT) in movieFolders};val seriesContainer=parents.any{it.trim().lowercase(Locale.ROOT) in genericSeriesFolders||seasonOnly.containsMatchIn(it)};explicitMovieFolder||(!seriesContainer&&movieYear.containsMatchIn(file.name))}
        val moviePaths=movies.map{it.path}.toSet()
        val unclassified=nonEpisodic.filterNot{it.path in moviePaths}
        return VodLibraryReport(videos,movies,unclassified,subtitles,reports.sortedBy{it.title.lowercase(Locale.ROOT)})
    }
    private fun pathSegments(file:FileItem)=file.path.split('/').filter{it.isNotBlank()}
    private fun episodeSegment(file:FileItem):String?=pathSegments(file).asReversed().firstOrNull{segment->seasonEpisode.containsMatchIn(segment)||turkish.containsMatchIn(segment)||arabicEpisode.containsMatchIn(segment)||genericEpisode.containsMatchIn(segment)}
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
    private fun parse(file:FileItem):EpisodeRef?{val segments=pathSegments(file);val segment=episodeSegment(file)?:return null;val se=seasonEpisode.find(segment);if(se!=null){val season=se.groupValues[1].ifBlank{se.groupValues[3]}.toIntOrNull();val ep=se.groupValues[2].ifBlank{se.groupValues[4]}.toIntOrNull()?:return null;return EpisodeRef(season,ep,segment,file.path,Regex("(?i)final|son").containsMatchIn(segment))};val tr=turkish.find(segment);if(tr!=null){val prefix=segments.takeWhile{it!=segment}.asReversed().firstOrNull{seasonOnly.containsMatchIn(it)};return EpisodeRef(prefix?.let{parseDigits(seasonOnly.find(it)?.groupValues?.get(1).orEmpty())},tr.groupValues[1].toIntOrNull()?:return null,segment,file.path,tr.groupValues[2].isNotBlank())};val ar=arabicEpisode.find(segment);if(ar!=null){val prefix=segments.takeWhile{it!=segment}.asReversed().firstOrNull{seasonOnly.containsMatchIn(it)};return EpisodeRef(prefix?.let{parseDigits(seasonOnly.find(it)?.groupValues?.get(1).orEmpty())},parseDigits(ar.groupValues[1])?:return null,segment,file.path,arabicFinalMarker.containsMatchIn(segment))};val g=genericEpisode.find(segment)?:return null;val prefix=segments.takeWhile{it!=segment}.asReversed().firstOrNull{seasonOnly.containsMatchIn(it)};return EpisodeRef(prefix?.let{parseDigits(seasonOnly.find(it)?.groupValues?.get(1).orEmpty())},g.groupValues[1].toIntOrNull()?:return null,segment,file.path,false)}
    private fun seriesTitle(e:EpisodeRef):String{
        val segments=e.path.split('/').filter{it.isNotBlank()}
        val episodeIndex=segments.indexOfLast{it==e.name}
        val before=segments.take(episodeIndex.coerceAtLeast(0)).filterNot{seasonOnly.containsMatchIn(it)}
        val folderTitle=before.lastOrNull{it.trim().lowercase(Locale.ROOT) !in genericSeriesFolders}
        val fromName=e.name.substringBeforeLast('.',e.name).replace(seasonEpisode,"").replace(turkish,"").replace(arabicEpisode,"").replace(genericEpisode,"").replace(Regex("[._-]+")," ").trim().takeUnless{it.equals("episode",true)||it.equals("ep",true)}.orEmpty()
        return folderTitle?.replace(Regex("[._-]+")," ")?.trim()?.takeUnless{it.isBlank()||it.lowercase(Locale.ROOT) in genericSeriesFolders}
            ?:fromName.ifBlank{"Untitled Series"}
    }
    private fun extension(name:String)=name.substringAfterLast('.',"").lowercase(Locale.ROOT)
}
