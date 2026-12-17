package com.samavod.vod

import android.graphics.Color

object Ds {
    const val BRAND = 0xFFE8B33A.toInt()
    const val TEAL = 0xFF18C2B0.toInt()
    const val BG = 0xFF071F1B.toInt()
    const val SURFACE = 0xFF0F2E27.toInt()
    const val SURFACE_2 = 0xFF163A31.toInt()
    const val BORDER = 0xFF235246.toInt()
    const val INK = 0xFFF2F8F6.toInt()
    const val MUTED = 0xFF9DBDB5.toInt()
    // Danger text on dark surfaces: >=4.5:1 on BG/SURFACE/SURFACE_2 (was #E4573D, 3.98:1 on SURFACE).
    const val RED = 0xFFF08066.toInt()
    // Danger button background / danger text on light surfaces: white on it is 5.49:1,
    // and it is >=4.5:1 as text on the light bg/card/cardAlt/subtle surfaces.
    const val DANGER_BG = 0xFFBE3A26.toInt()
    const val GREEN = 0xFF28C98B.toInt()
    // Light-theme text shades: same hues darkened to >=4.5:1 (WCAG AA) on every light surface.
    const val BRAND_LIGHT = 0xFF846621.toInt()
    const val RED_LIGHT = 0xFFB64631.toInt()
    const val GREEN_LIGHT = 0xFF187953.toInt()
    var dark = true
    var contrast = false
    fun bg() = if (contrast) Color.BLACK else if (dark) BG else 0xFFF6F3EA.toInt()
    fun card() = if (contrast) 0xFF101010.toInt() else if (dark) SURFACE else 0xFFFFFFFF.toInt()
    fun cardAlt() = if (contrast) 0xFF161616.toInt() else if (dark) SURFACE_2 else 0xFFEDF5F1.toInt()
    fun ink() = if (contrast) Color.WHITE else if (dark) INK else 0xFF18362D.toInt()
    fun muted() = if (contrast) 0xFFE2E2E2.toInt() else if (dark) MUTED else 0xFF556B62.toInt()
    fun teal() = if (dark || contrast) TEAL else 0xFF087A6E.toInt()
    fun outline() = if (contrast) 0xFF777777.toInt() else if (dark) BORDER else 0xFF9FCFC5.toInt()
    fun cardOutline() = if (contrast) 0xFF777777.toInt() else if (dark) BORDER else 0xFFD7E7E1.toInt()
    fun subtle() = if (contrast) 0xFF191919.toInt() else if (dark) SURFACE_2 else 0xFFEAF3EF.toInt()
    fun brand() = if (dark || contrast) BRAND else BRAND_LIGHT
    fun danger() = if (dark || contrast) RED else RED_LIGHT
    fun success() = if (dark || contrast) GREEN else GREEN_LIGHT
    // Fill behind white danger-button text: RED only reaches 3.67:1.
    fun dangerBg() = DANGER_BG
}
