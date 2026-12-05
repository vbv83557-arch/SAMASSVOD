package com.samavod.vod

data class FbState(var busy: Boolean = false, var message: String? = null, var error: Boolean = false, var progress: Int = 0)
