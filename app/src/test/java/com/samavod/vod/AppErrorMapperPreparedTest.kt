package com.samavod.vod

import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Test

class AppErrorMapperPreparedTest {
    @Test fun statusCodesNeedNonDigitBoundaries() {
        assertEquals(AppErrorKind.SESSION_EXPIRED,AppErrorMapper.classify(IllegalStateException("x401y")))
        assertEquals(AppErrorKind.UNKNOWN,AppErrorMapper.classify(IllegalStateException("1401")))
        assertEquals(AppErrorKind.UNKNOWN,AppErrorMapper.classify(IllegalStateException("4010")))
        assertEquals(AppErrorKind.AUTHENTICATION_FAILED,AppErrorMapper.classify(IllegalStateException("(403)")))
        assertEquals(AppErrorKind.SERVER_ERROR,AppErrorMapper.classify(IllegalStateException("HTTP 429")))
        assertEquals(AppErrorKind.SERVER_ERROR,AppErrorMapper.classify(IllegalStateException("HTTP 599")))
        assertEquals(AppErrorKind.UNKNOWN,AppErrorMapper.classify(IllegalStateException("HTTP 600")))
        assertEquals(AppErrorKind.UNKNOWN,AppErrorMapper.classify(IllegalStateException("HTTP 1429")))
    }

    @Test fun typedApiCodeWinsOverMessageTextAndChainIsCappedAtEight() {
        assertEquals(AppErrorKind.SERVER_ERROR,
            AppErrorMapper.classify(OpenListApiException(500,"HTTP 401")))
        var deep:Throwable=IllegalStateException("HTTP 401")
        repeat(8){deep=IllegalStateException("wrap",deep)}
        // The 401 sits at depth 9, past the cap, so it is not seen.
        assertEquals(AppErrorKind.UNKNOWN,AppErrorMapper.classify(deep))
        var shallow:Throwable=IllegalStateException("HTTP 401")
        repeat(7){shallow=IllegalStateException("wrap",shallow)}
        assertEquals(AppErrorKind.SESSION_EXPIRED,AppErrorMapper.classify(shallow))
    }

    @Test fun matchesLegacyClassificationOnRandomMessages() {
        val tokens=listOf("401","403","429","500","503","599","600","1401","timeout","timed out",
            "unauthorized","session expired","token expired","no space left","enospc","disk full",
            "database is locked","local storage","connection refused","failed to connect",
            "unable to resolve host","no internet","file operation failed","weird","x","42")
        val random=Random(23)
        repeat(2_000){
            val message=(0 until random.nextInt(0,4)).joinToString(" "){tokens.random(random)}
            val error=when(random.nextInt(5)){
                0->SocketTimeoutException(message)
                1->UnknownHostException(message)
                2->ConnectException(message)
                3->OpenListApiException(listOf(200,401,403,429,500,503).random(random),message)
                else->IllegalStateException(message,IllegalStateException(tokens.random(random)))
            }
            val fileOperation=random.nextBoolean()
            assertEquals(legacyClassify(error,fileOperation),
                AppErrorMapper.classify(error,fileOperation))
        }
    }

    // Pre-change implementation, copied verbatim as the reference oracle.
    private fun legacyClassify(error:Throwable,fileOperation:Boolean=false):AppErrorKind {
        val chain=generateSequence(error){it.cause}.take(8).toList()
        val text=chain.joinToString(" "){it.message.orEmpty()}.lowercase()
        val classes=chain.map{it.javaClass.simpleName.lowercase()}
        val apiCode=chain.filterIsInstance<OpenListApiException>().firstOrNull()?.apiCode
        if(apiCode==401)return AppErrorKind.SESSION_EXPIRED
        if(apiCode==403)return AppErrorKind.AUTHENTICATION_FAILED
        if(apiCode==429||apiCode in 500..599)return AppErrorKind.SERVER_ERROR
        if(text.contains("enospc")||text.contains("no space left")||
            text.contains("not enough space")||text.contains("disk full")||
            text.contains("database or disk is full"))return AppErrorKind.INSUFFICIENT_STORAGE
        if(chain.any{it is java.net.SocketTimeoutException}||
            text.contains("timed out")||text.contains("timeout"))return AppErrorKind.REQUEST_TIMEOUT
        if(chain.any{it is UnknownHostException||it is java.net.NoRouteToHostException}||
            text.contains("network is unreachable")||text.contains("no internet")||
            text.contains("unable to resolve host"))return AppErrorKind.INTERNET_UNAVAILABLE
        if(text.contains("session expired")||text.contains("token expired")||
            Regex("(^|\\D)401(\\D|$)").containsMatchIn(text))return AppErrorKind.SESSION_EXPIRED
        if(Regex("(^|\\D)403(\\D|$)").containsMatchIn(text)||
            text.contains("unauthorized")||text.contains("authentication failed")||
            text.contains("invalid credentials"))return AppErrorKind.AUTHENTICATION_FAILED
        if(Regex("(^|\\D)(429|5\\d\\d)(\\D|$)").containsMatchIn(text))return AppErrorKind.SERVER_ERROR
        if(classes.any{it.contains("sqlite")||it.contains("storage")||it.contains("database")}||
            text.contains("database is locked")||text.contains("disk i/o error")||
            text.contains("local storage"))return AppErrorKind.LOCAL_STORAGE_ERROR
        if(chain.any{it is ConnectException}||text.contains("connection refused")||
            text.contains("failed to connect")||text.contains("openlist unavailable"))
            return AppErrorKind.OPENLIST_UNAVAILABLE
        if(fileOperation||text.contains("file operation failed"))
            return AppErrorKind.FILE_OPERATION_FAILED
        return AppErrorKind.UNKNOWN
    }
}
