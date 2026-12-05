package com.samavod.vod

/**
 * Combines SAMAVOD's in-app motion preference with Android's system-wide
 * animator accessibility setting. A user preference must never override
 * a system request to disable animations.
 */
internal object MotionPolicy {
    fun shouldAnimate(userEnabled:Boolean, systemEnabled:Boolean):Boolean =
        userEnabled && systemEnabled
}
