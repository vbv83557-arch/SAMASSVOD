package com.samavod.vod

enum class AccountConnectionFailure {
    AUTHENTICATION,
    PERMISSION,
    NETWORK
}

object AccountConnectionFailureClassifier {
    fun classify(error: Throwable): AccountConnectionFailure {
        val apiCode = (error as? OpenListApiException)?.apiCode
        val message = error.message.orEmpty()
        return when {
            apiCode == 401 || message.contains("401") -> AccountConnectionFailure.AUTHENTICATION
            apiCode == 403 || message.contains("403") -> AccountConnectionFailure.PERMISSION
            else -> AccountConnectionFailure.NETWORK
        }
    }
}
