package com.samavod.vod

enum class AccountConnectionFailure {
    AUTHENTICATION,
    PERMISSION,
    NETWORK
}

object AccountConnectionFailureClassifier {
    // Message fallback only: the code must stand alone, not be part of a
    // longer number (4010 bytes, port 1403, file 24013 stay NETWORK).
    private val standalone401 = Regex("(?<!\\d)401(?!\\d)")
    private val standalone403 = Regex("(?<!\\d)403(?!\\d)")

    fun classify(error: Throwable): AccountConnectionFailure {
        val apiCode = (error as? OpenListApiException)?.apiCode
        val message = error.message.orEmpty()
        return when {
            // The structured apiCode decides alone and outranks the
            // message text: 403 with "401" in the message is PERMISSION,
            // 401 with "403" is AUTHENTICATION.
            apiCode == 401 -> AccountConnectionFailure.AUTHENTICATION
            apiCode == 403 -> AccountConnectionFailure.PERMISSION
            standalone401.containsMatchIn(message) -> AccountConnectionFailure.AUTHENTICATION
            standalone403.containsMatchIn(message) -> AccountConnectionFailure.PERMISSION
            else -> AccountConnectionFailure.NETWORK
        }
    }
}
