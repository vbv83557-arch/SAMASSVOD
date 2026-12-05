package com.samavod.vod

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionPolicyTest {
    @Test fun animationsRunWhenBothUserAndSystemAllowThem() {
        assertTrue(MotionPolicy.shouldAnimate(userEnabled=true,systemEnabled=true))
    }

    @Test fun userCanDisableAnimations() {
        assertFalse(MotionPolicy.shouldAnimate(userEnabled=false,systemEnabled=true))
    }

    @Test fun systemAccessibilitySettingOverridesAppPreference() {
        assertFalse(MotionPolicy.shouldAnimate(userEnabled=true,systemEnabled=false))
    }

    @Test fun animationsStayDisabledWhenBothSettingsDisableThem() {
        assertFalse(MotionPolicy.shouldAnimate(userEnabled=false,systemEnabled=false))
    }
}
