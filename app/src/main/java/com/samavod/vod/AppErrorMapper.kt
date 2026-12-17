package com.samavod.vod

import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

internal enum class AppErrorKind {
    INTERNET_UNAVAILABLE,
    OPENLIST_UNAVAILABLE,
    SESSION_EXPIRED,
    AUTHENTICATION_FAILED,
    REQUEST_TIMEOUT,
    SERVER_ERROR,
    LOCAL_STORAGE_ERROR,
    INSUFFICIENT_STORAGE,
    FILE_OPERATION_FAILED,
    NOT_FOUND,
    ALREADY_EXISTS,
    UNKNOWN
}

/**
 * Converts technical failures into safe, localized user-facing categories.
 * Original diagnostics remain in AppLog, which redacts credentials.
 */
internal object AppErrorMapper {
    // Compiled once instead of on every classify() call; the patterns are
    // unchanged, so digit-boundary matching is identical.
    private val sessionCodePattern=Regex("(^|\\D)401(\\D|$)")
    private val authCodePattern=Regex("(^|\\D)403(\\D|$)")
    private val serverCodePattern=Regex("(^|\\D)(429|5\\d\\d)(\\D|$)")

    fun classify(error:Throwable, fileOperation:Boolean=false):AppErrorKind {
        // One walk over the (at most 8 deep) cause chain collects everything
        // the checks below need, instead of materializing the chain and
        // rescanning it for the text, the class names, the API code and
        // each exception type. Check order and outcomes are unchanged.
        val textBuilder=StringBuilder()
        var apiCode:Int?=null
        var hasTimeout=false
        var hasUnknownHost=false
        var hasConnect=false
        var hasStorageClass=false
        var hasTlsClass=false
        var depth=0
        var current:Throwable?=error
        while(current!=null&&depth<8){
            if(depth>0)textBuilder.append(' ')
            textBuilder.append(current.message.orEmpty())
            if(apiCode==null&&current is OpenListApiException)apiCode=current.apiCode
            if(current is SocketTimeoutException)hasTimeout=true
            if(current is UnknownHostException||current is NoRouteToHostException)hasUnknownHost=true
            if(current is ConnectException)hasConnect=true
            val className=current.javaClass.simpleName.lowercase()
            if(className.contains("sqlite")||className.contains("storage")||
                className.contains("database"))hasStorageClass=true
            if(className.contains("ssl")||className.contains("certificate"))hasTlsClass=true
            current=current.cause
            depth++
        }
        val text=textBuilder.toString().lowercase()
        if(apiCode==401)return AppErrorKind.SESSION_EXPIRED
        if(apiCode==403)return AppErrorKind.AUTHENTICATION_FAILED
        if(apiCode==404)return AppErrorKind.NOT_FOUND
        if(apiCode==409)return AppErrorKind.ALREADY_EXISTS
        if(apiCode==429||apiCode in 500..599)return AppErrorKind.SERVER_ERROR

        if (text.contains("enospc") || text.contains("no space left") ||
            text.contains("not enough space") || text.contains("disk full") ||
            text.contains("database or disk is full")) return AppErrorKind.INSUFFICIENT_STORAGE

        if (hasTimeout ||
            text.contains("timed out") || text.contains("timeout")) return AppErrorKind.REQUEST_TIMEOUT

        if (hasUnknownHost ||
            text.contains("network is unreachable") || text.contains("no internet") ||
            text.contains("unable to resolve host")) return AppErrorKind.INTERNET_UNAVAILABLE

        if (text.contains("session expired") || text.contains("token expired") ||
            sessionCodePattern.containsMatchIn(text)) return AppErrorKind.SESSION_EXPIRED

        if (authCodePattern.containsMatchIn(text) ||
            text.contains("unauthorized") || text.contains("authentication failed") ||
            text.contains("invalid credentials") ||
            (!fileOperation && (text.contains("permission denied") ||
                text.contains("access denied")))) return AppErrorKind.AUTHENTICATION_FAILED

        if (text.contains("already exists") || text.contains("already contains") ||
            Regex("(^|\\D)409(\\D|$)").containsMatchIn(text)) return AppErrorKind.ALREADY_EXISTS

        if (text.contains("not found") || text.contains("does not exist") ||
            text.contains("no such file") ||
            Regex("(^|\\D)404(\\D|$)").containsMatchIn(text)) return AppErrorKind.NOT_FOUND

        if (serverCodePattern.containsMatchIn(text)) return AppErrorKind.SERVER_ERROR

        if (hasStorageClass ||
            text.contains("database is locked") || text.contains("disk i/o error") ||
            text.contains("local storage")) return AppErrorKind.LOCAL_STORAGE_ERROR

        if (hasConnect || text.contains("connection refused") ||
            text.contains("failed to connect") || text.contains("openlist unavailable") ||
            text.contains("connection reset") || text.contains("broken pipe") ||
            hasTlsClass ||
            text.contains("certpathvalidator") || text.contains("handshake failed"))
            return AppErrorKind.OPENLIST_UNAVAILABLE

        if (fileOperation || text.contains("file operation failed"))
            return AppErrorKind.FILE_OPERATION_FAILED

        return AppErrorKind.UNKNOWN
    }

    /** Maps a stored raw error string to a safe localized message; the raw text is never shown. */
    fun userMessageFor(rawError:String, arabic:Boolean, fileOperation:Boolean=false):String =
        userMessage(classify(IllegalStateException(rawError),fileOperation),arabic)

    fun userMessage(kind:AppErrorKind, arabic:Boolean):String = when(kind) {
        AppErrorKind.INTERNET_UNAVAILABLE -> if(arabic) "لا يوجد اتصال بالإنترنت. تحقق من الشبكة ثم أعد المحاولة." else "No internet connection. Check your network and try again."
        AppErrorKind.OPENLIST_UNAVAILABLE -> if(arabic) "تعذر الوصول إلى خادم OpenList. تحقق من عنوان الخادم وحالته ثم أعد المحاولة." else "OpenList is unreachable. Check the server address and availability, then try again."
        AppErrorKind.SESSION_EXPIRED -> if(arabic) "انتهت جلسة الدخول. أعد تسجيل الدخول للحساب." else "Your session has expired. Sign in to the account again."
        AppErrorKind.AUTHENTICATION_FAILED -> if(arabic) "فشل التحقق من بيانات الدخول أو لا تملك صلاحية تنفيذ هذا الإجراء. تحقق من رمز الدخول والصلاحيات ثم أعد المحاولة." else "Authentication failed or you do not have permission to perform this action. Check the access token and permissions, then try again."
        AppErrorKind.REQUEST_TIMEOUT -> if(arabic) "انتهت مهلة الاتصال. تحقق من الشبكة وحاول مرة أخرى." else "The request timed out. Check your connection and try again."
        AppErrorKind.SERVER_ERROR -> if(arabic) "أعاد الخادم خطأً. حاول لاحقًا، وإذا استمر الخطأ راجع مسؤول الخادم." else "The server returned an error. Try again later or contact the server administrator."
        AppErrorKind.LOCAL_STORAGE_ERROR -> if(arabic) "تعذر قراءة أو كتابة بيانات التطبيق المحلية. تحقق من مساحة الجهاز ثم أعد المحاولة." else "The app could not read or write local data. Check device storage and try again."
        AppErrorKind.INSUFFICIENT_STORAGE -> if(arabic) "مساحة التخزين غير كافية لإكمال العملية. حرّر مساحة ثم أعد المحاولة." else "There is not enough storage space to complete the operation. Free up space and try again."
        AppErrorKind.FILE_OPERATION_FAILED -> if(arabic) "تعذر إكمال عملية الملف. تحقق من صلاحيات الوصول ومصدر الملف والوجهة ثم أعد المحاولة." else "The file operation failed. Check access permissions, the source, and the destination, then try again."
        AppErrorKind.NOT_FOUND -> if(arabic) "العنصر المطلوب غير موجود على الخادم؛ ربما حُذف أو نُقل. حدّث القائمة ثم أعد المحاولة." else "The requested item was not found on the server; it may have been deleted or moved. Refresh the listing and try again."
        AppErrorKind.ALREADY_EXISTS -> if(arabic) "يوجد عنصر بهذا الاسم في الوجهة. اختر اسمًا آخر أو احذف العنصر الموجود ثم أعد المحاولة." else "An item with this name already exists at the destination. Choose another name or remove the existing item and try again."
        AppErrorKind.UNKNOWN -> if(arabic) "حدث خطأ غير متوقع. أعد المحاولة؛ ويمكن نسخ تفاصيل التشخيص للمراجعة." else "An unexpected error occurred. Try again or copy the diagnostic details for review."
    }
}
