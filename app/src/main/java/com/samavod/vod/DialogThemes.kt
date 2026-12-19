package com.samavod.vod

import android.app.AlertDialog
import android.content.Context

/**
 * Item 134: dialog theme follows the in-app theme choice, not the
 * device night mode.
 *
 * The activity theme comes from resources, so `values-night` decides
 * `alertDialogTheme` by the system setting; the in-app light/dark/
 * high-contrast choice only recoloured programmatic views (Ds). A
 * user who picked light in the app on a dark-mode phone (or the
 * reverse) got dialogs in the device theme, except at the few sites
 * that recolour by hand. Every AlertDialog.Builder in the app now
 * goes through [builder], which passes the explicit light/dark
 * dialog style matching the current Ds state (high contrast uses
 * the dark dialog on its black background), so title, message,
 * buttons and list items all match the app choice at show time —
 * including right after toggling the theme in settings, with no
 * activity recreation.
 */
internal object DialogThemes {

    fun themeResId(dark: Boolean = Ds.dark, contrast: Boolean = Ds.contrast): Int =
        if (dark || contrast) R.style.AppDialogThemeDark else R.style.AppDialogThemeLight

    fun builder(context: Context): AlertDialog.Builder =
        AlertDialog.Builder(context, themeResId())

    /**
     * Light status/navigation bar icons (dark glyphs) only on the
     * plain light background. High contrast paints the background
     * black whatever the light/dark choice, so it needs light
     * glyphs; deriving this from Ds.dark alone made the icons
     * invisible for light + high contrast.
     */
    fun lightSystemBars(dark: Boolean = Ds.dark, contrast: Boolean = Ds.contrast): Boolean =
        !dark && !contrast
}
