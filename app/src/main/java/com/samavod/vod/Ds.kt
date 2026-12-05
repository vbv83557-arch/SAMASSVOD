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
    const val RED = 0xFFE4573D.toInt()
    const val GREEN = 0xFF28C98B.toInt()
    var dark = true
    var contrast = false
    fun bg() = if (contrast) Color.BLACK else if (dark) BG else 0xFFF6F3EA.toInt()
    fun card() = if (contrast) 0xFF101010.toInt() else if (dark) SURFACE else 0xFFFFFFFF.toInt()
    fun cardAlt() = if (contrast) 0xFF161616.toInt() else if (dark) SURFACE_2 else 0xFFEDF5F1.toInt()
    fun ink() = if (contrast) Color.WHITE else if (dark) INK else 0xFF18362D.toInt()
    fun muted() = if (contrast) 0xFFE2E2E2.toInt() else if (dark) MUTED else 0xFF5F766D.toInt()
    fun teal() = if (dark || contrast) TEAL else 0xFF0A8A7D.toInt()
    fun outline() = if (contrast) 0xFF777777.toInt() else if (dark) BORDER else 0xFF9FCFC5.toInt()
    fun cardOutline() = if (contrast) 0xFF777777.toInt() else if (dark) BORDER else 0xFFD7E7E1.toInt()
    fun subtle() = if (contrast) 0xFF191919.toInt() else if (dark) SURFACE_2 else 0xFFEAF3EF.toInt()
    fun danger() = RED
    fun success() = GREEN
}
