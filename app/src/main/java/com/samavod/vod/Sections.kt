package com.samavod.vod

enum class Sections(val key:String,val icon:String){HOME("home","⌂"),FILE_MANAGER("file_manager","▣"),SEARCH("search","⌕"),OPERATIONS("operations","⇄"),DUPLICATES("duplicates","⧉"),COMPARE("compare","⇆"),AUTOMATION("automation","⚙"),SERIES("series","▤"),MOVIES("movies","▶"),ANALYTICS("analytics","◴"),CLEANUP("cleanup","⌫"),FAVORITES("favorites","★"),RECENT("recent","◷"),LOGS("logs","≡"),SOURCES("sources","☁"),LIBRARY("library","▣"),SCAN("scan","⌕"),OFFLINE_INDEX("offline_index","▤"),SETTINGS("settings","⚙"),HELP("help","?");
    companion object { val drawerItems=listOf(HOME,FILE_MANAGER,SCAN,OPERATIONS,DUPLICATES,COMPARE,AUTOMATION,SERIES,MOVIES,ANALYTICS,FAVORITES,RECENT,SOURCES,LOGS,OFFLINE_INDEX,SETTINGS,HELP) }
}
