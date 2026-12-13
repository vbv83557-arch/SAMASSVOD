package com.samavod.vod

/**
 * The real screen each [Sections] entry renders.
 *
 * [Sections] is a navigation catalogue, not a screen catalogue: more than one entry can point at
 * the same renderer. This object is the single production source of truth for that mapping, so a
 * test can tell "another drawer entry" apart from "another destination" and the More hub can never
 * publish a card that only renames a screen the main navigation already opens.
 */
internal enum class Screens {
    HOME, FILE_MANAGER, SEARCH, OPERATIONS, DUPLICATES, COMPARE, AUTOMATION, SERIES, MOVIES,
    ANALYTICS, FAVORITES, RECENT, LIBRARY, SCAN, OFFLINE_INDEX, SOURCES, LOGS, SETTINGS, HELP
}

internal object SectionScreens {
    /** [Sections.CLEANUP] intentionally shares [Screens.DUPLICATES]: both review duplicate candidates. */
    fun screenOf(section: Sections): Screens = when (section) {
        Sections.HOME -> Screens.HOME
        Sections.FILE_MANAGER -> Screens.FILE_MANAGER
        Sections.SEARCH -> Screens.SEARCH
        Sections.OPERATIONS -> Screens.OPERATIONS
        Sections.DUPLICATES, Sections.CLEANUP -> Screens.DUPLICATES
        Sections.COMPARE -> Screens.COMPARE
        Sections.AUTOMATION -> Screens.AUTOMATION
        Sections.SERIES -> Screens.SERIES
        Sections.MOVIES -> Screens.MOVIES
        Sections.ANALYTICS -> Screens.ANALYTICS
        Sections.FAVORITES -> Screens.FAVORITES
        Sections.RECENT -> Screens.RECENT
        Sections.LIBRARY -> Screens.LIBRARY
        Sections.SCAN -> Screens.SCAN
        Sections.OFFLINE_INDEX -> Screens.OFFLINE_INDEX
        Sections.SOURCES -> Screens.SOURCES
        Sections.LOGS -> Screens.LOGS
        Sections.SETTINGS -> Screens.SETTINGS
        Sections.HELP -> Screens.HELP
    }
}
