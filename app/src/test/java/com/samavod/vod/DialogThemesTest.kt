package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DialogThemesTest {

    @Test fun dialogThemeFollowsAppChoiceNotDevice() {
        assertEquals(R.style.AppDialogThemeLight, DialogThemes.themeResId(dark = false, contrast = false))
        assertEquals(R.style.AppDialogThemeDark, DialogThemes.themeResId(dark = true, contrast = false))
        // High contrast sits on a black background in both modes.
        assertEquals(R.style.AppDialogThemeDark, DialogThemes.themeResId(dark = false, contrast = true))
        assertEquals(R.style.AppDialogThemeDark, DialogThemes.themeResId(dark = true, contrast = true))
    }

    @Test fun lightSystemBarsOnlyOnPlainLightBackground() {
        assertTrue(DialogThemes.lightSystemBars(dark = false, contrast = false))
        assertFalse(DialogThemes.lightSystemBars(dark = true, contrast = false))
        // The reported bug: light + high contrast has a black
        // background, so dark glyphs were invisible.
        assertFalse(DialogThemes.lightSystemBars(dark = false, contrast = true))
        assertFalse(DialogThemes.lightSystemBars(dark = true, contrast = true))
    }
}
