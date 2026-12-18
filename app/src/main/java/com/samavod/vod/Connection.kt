package com.samavod.vod

import java.net.HttpURLConnection
import java.net.URL

data class ConnectionConfig(val baseUrl:String,val token:String="")
class RequestCancellation {
    @Volatile private var connection:HttpURLConnection?=null
    @Volatile private var input:java.io.InputStream?=null
    @Volatile var isCancelled:Boolean=false;private set
    @Synchronized fun attach(value:HttpURLConnection){connection=value;if(isCancelled)value.disconnect()}
    @Synchronized fun detach(value:HttpURLConnection){if(connection===value)connection=null}
    @Synchronized fun attachInput(value:java.io.InputStream){input=value;if(isCancelled)try{value.close()}catch(_:Exception){}}
    @Synchronized fun detachInput(value:java.io.InputStream){if(input===value)input=null}
    fun cancel(){
        val active=synchronized(this){isCancelled=true;val values=connection to input;connection=null;input=null;values}
        Thread({
            try{active.first?.disconnect()}catch(_:Exception){}
            try{active.second?.close()}catch(_:Exception){}
        }, "openlist-request-cancel").apply{isDaemon=true;start()}
    }
    fun throwIfCancelled(){if(isCancelled||Thread.currentThread().isInterrupted)throw InterruptedException("Request cancelled")}
}
object Connection {
    /**
     * Literal loopback host allowlist for plain HTTP. Exact strings only: no DNS names that
     * might resolve locally, no expanded IPv6 forms, no link-local/ULA addresses. `::1` is the
     * IPv6 loopback and never leaves the device, exactly like `127.0.0.1`.
     */
    private val loopbackHosts=setOf("localhost","127.0.0.1","::1")
    internal fun isLoopbackHost(host:String):Boolean=host.trim('[',']').lowercase() in loopbackHosts

    /** HTTPS is mandatory for remote hosts. Plain HTTP is permitted only for loopback development endpoints. */
    internal fun isSecureUrl(value:String):Boolean=try{
        isSecureParsed(URL(value.trim()))
    }catch(_:Exception){false}

    // Single-parse helpers: validateBaseUrl runs on every API request and used
    // to parse the same base URL twice (once inside requireSecureUrl, once for
    // the userinfo check); isSecureDownloadUrl parsed its target up to three
    // times. Parsing once and judging the parsed URL keeps every accept/reject
    // decision and message identical -- no validation result is cached, so a
    // changed configuration is always revalidated from scratch.
    private fun isSecureParsed(url:URL):Boolean=
        url.protocol.equals("https",true) ||
            (url.protocol.equals("http",true) && isLoopbackHost(url.host))

    private fun isLoopbackHttpParsed(url:URL):Boolean=
        url.protocol.equals("http",true) && isLoopbackHost(url.host)

    internal fun requireSecureUrl(value:String){
        require(isSecureUrl(value)){ "OpenList connections must use HTTPS. HTTP is allowed only for localhost." }
    }

    /**
     * Validate a configured OpenList base URL. Unlike a one-off download source URL,
     * which may legitimately carry a signed query string, the base URL is joined with
     * API paths, so embedded credentials (userinfo), a query string, or a fragment
     * would corrupt those joins and can leak credentials. Reject all three here;
     * this check applies to the base URL only, never to download source URLs.
     */
    internal fun validateBaseUrl(value:String){
        val trimmed=value.trim()
        // An unparseable base URL failed requireSecureUrl first, so it keeps
        // that exact rejection message here.
        val url=try{URL(trimmed)}catch(_:Exception){
            throw IllegalArgumentException("OpenList connections must use HTTPS. HTTP is allowed only for localhost.")
        }
        require(isSecureParsed(url)){
            "OpenList connections must use HTTPS. HTTP is allowed only for localhost."
        }
        require(url.userInfo.isNullOrEmpty()){
            "OpenList base URL must not contain embedded credentials (userinfo); use the token field instead."
        }
        require(!trimmed.contains('?')){
            "OpenList base URL must not contain a query string."
        }
        require(!trimmed.contains('#')){
            "OpenList base URL must not contain a fragment."
        }
    }

    /** True only for plain-HTTP loopback URLs (localhost / 127.0.0.1 / [::1]). */
    internal fun isLoopbackHttpUrl(value:String):Boolean=try{
        isLoopbackHttpParsed(URL(value.trim()))
    }catch(_:Exception){false}

    /**
     * Download targets: HTTPS is always allowed. Plain-HTTP loopback is allowed
     * only when the configured base itself is a loopback HTTP endpoint, so a
     * remote (HTTPS) account can never be redirected/downgraded to a local
     * plaintext service. Remote HTTP is always rejected.
     */
    internal fun isSecureDownloadUrl(baseUrl:String,target:String):Boolean=try{
        val url=URL(target.trim())
        url.protocol.equals("https",true) ||
            (isLoopbackHttpParsed(url) && isLoopbackHttpUrl(baseUrl))
    }catch(_:Exception){false}

    internal fun requireSecureDownloadUrl(baseUrl:String,target:String){
        require(isSecureDownloadUrl(baseUrl,target)){
            "Downloads must use HTTPS. HTTP localhost is allowed only when the configured server is itself localhost."
        }
    }
    /** True only when [target] has the same scheme, host and port as [baseUrl]. The OpenList token must never be sent anywhere else. */
    internal fun sameOrigin(baseUrl:String,target:String):Boolean=try{
        val a=URL(baseUrl.trim());val b=URL(target.trim())
        a.protocol.equals(b.protocol,true)&&a.host.isNotEmpty()&&a.host.equals(b.host,true)&&(if(a.port!=-1)a.port else a.defaultPort)==(if(b.port!=-1)b.port else b.defaultPort)
    }catch(_:Exception){false}

    /**
     * Resolve a redirect `Location` against [current], rejecting values that are not
     * well-formed URI-references before any further request is made: blank or
     * fragment-only values (which would resolve to the current URL and burn the hop
     * budget), whitespace/control characters anywhere (header parsers already strip
     * leading/trailing optional whitespace, so anything left is interior and invalid),
     * backslashes (not valid in a URI-reference and treated as slashes by some other
     * parsers), embedded credentials (userinfo), unparseable values, and any
     * resolved target that is not plain HTTP(S) with a non-empty host and an
     * in-range port. The scheme/host/port allowlist is defence in depth: the
     * call sites already gate origin and download security, but a redirect must
     * never even resolve to `ftp:`/`file:`/`jar:` (all of which [URL] parses),
     * an empty-host `https:///path`, or an out-of-range port. All rejections
     * share one error so callers see a uniform failure.
     * Ordinary relative, query-only, protocol-relative (`//host`) and absolute
     * locations resolve exactly as [URL] would; origin/security gating stays with
     * [sameOrigin] and [requireSecureDownloadUrl] at the call sites.
     */
    internal fun resolveRedirectLocation(current:URL,location:String):URL{
        if(location.isBlank()||location.startsWith("#")||
            location.any{it.code<=0x20||it.code in 0x7f..0x9f||it=='\\'}){
            throw IllegalStateException("Invalid redirect Location")
        }
        // java.net.URL does not implement RFC 3986 query-only resolution: it
        // merges "?q" into the current directory instead of keeping the current
        // path, which then fails the origin gate. Resolve query-only locations
        // explicitly against the current path (replacing any current query).
        // The authority is taken after any userinfo so embedded credentials in
        // the current URL are never carried into the redirect target.
        val resolved=try{
            if(location.startsWith("?")&&!current.authority.isNullOrEmpty()){
                URL(current.protocol+"://"+current.authority.substringAfter('@')+
                    current.path+location)
            }else URL(current,location)
        }catch(_:Exception){
            throw IllegalStateException("Invalid redirect Location")
        }
        if(!resolved.userInfo.isNullOrEmpty()||
            !(resolved.protocol.equals("http",true)||resolved.protocol.equals("https",true))||
            resolved.host.isNullOrEmpty()||
            (resolved.port!=-1&&resolved.port !in 1..65535)){
            throw IllegalStateException("Invalid redirect Location")
        }
        return resolved
    }

    /**
     * Follow only same-origin API redirects. HttpURLConnection's automatic redirect handling
     * can make credential forwarding behavior dependent on the Android/JDK implementation.
     * Rejecting cross-origin redirects keeps the OpenList Authorization header on its origin.
     *
     * [totalTimeoutMs] bounds the whole API path (all redirect hops plus reading the
     * response body), unlike the per-connection connect/read timeouts. The 60s default
     * preserves existing call sites while ensuring a slow-drip response or a chain of
     * redirects cannot hang a request indefinitely. Must be positive.
     */
    fun request(config:ConnectionConfig,path:String,method:String="GET",body:String?=null,cancellation:RequestCancellation?=null,totalTimeoutMs:Long=DEFAULT_TOTAL_TIMEOUT_MS):String {
        require(totalTimeoutMs>0){"totalTimeoutMs must be positive, was $totalTimeoutMs"}
        val deadlineNanos=deadlineFromNow(totalTimeoutMs)
        validateBaseUrl(config.baseUrl)
        var target=URL(config.baseUrl.trimEnd('/')+path)
        var requestMethod=method
        var requestBody=body
        var hops=0
        while(true){
            requireBeforeDeadline(deadlineNanos,totalTimeoutMs)
            val conn=target.openConnection() as HttpURLConnection
            conn.instanceFollowRedirects=false
            cancellation?.throwIfCancelled()
            cancellation?.attach(conn)
            try {
                conn.requestMethod=requestMethod
                conn.connectTimeout=minOf(12000L,remainingMs(deadlineNanos,totalTimeoutMs)).toInt()
                conn.readTimeout=minOf(20000L,remainingMs(deadlineNanos,totalTimeoutMs)).toInt()
                conn.setRequestProperty("Accept","application/json")
                if(config.token.isNotBlank())conn.setRequestProperty("Authorization",config.token)
                if(requestBody!=null){
                    conn.doOutput=true
                    conn.setRequestProperty("Content-Type","application/json")
                    conn.outputStream.use{it.write(requestBody.toByteArray(Charsets.UTF_8))}
                }
                cancellation?.throwIfCancelled()
                val code=conn.responseCode
                if(code==301||code==302||code==303||code==307||code==308){
                    val location=conn.getHeaderField("Location")?:throw IllegalStateException("HTTP $code without Location")
                    if(++hops>5)throw IllegalStateException("Too many redirects")
                    val next=resolveRedirectLocation(target,location)
                    if(!sameOrigin(config.baseUrl,next.toString()))throw IllegalStateException("Cross-origin API redirect blocked")
                    if(code==303||((code==301||code==302)&&requestMethod !in setOf("GET","HEAD"))){
                        requestMethod="GET"
                        requestBody=null
                    }
                    target=next
                    continue
                }
                val stream=if(code in 200..299)conn.inputStream else conn.errorStream
                val result=stream?.use{readBounded(it,16L*1024*1024,deadlineNanos,totalTimeoutMs,expectedBytes=conn.contentLengthLong)}.orEmpty()
                cancellation?.throwIfCancelled()
                if(code !in 200..299)throw IllegalStateException("HTTP $code: ${result.take(300)}")
                return result
            } finally {
                cancellation?.detach(conn)
                conn.disconnect()
            }
        }
    }

    internal const val DEFAULT_TOTAL_TIMEOUT_MS:Long=60_000L

    /** Monotonic deadline [totalTimeoutMs] from now, saturated so huge values cannot overflow. */
    internal fun deadlineFromNow(totalTimeoutMs:Long,nowNanos:Long=System.nanoTime()):Long{
        val nanos=if(totalTimeoutMs>Long.MAX_VALUE/1_000_000L)Long.MAX_VALUE else totalTimeoutMs*1_000_000L
        return if(Long.MAX_VALUE-nowNanos<nanos)Long.MAX_VALUE else nowNanos+nanos
    }

    /**
     * Throws [java.net.SocketTimeoutException] once [nowNanos] reaches [deadlineNanos].
     * The clock is injectable so deadline behaviour is unit-testable without sleeping.
     */
    internal fun requireBeforeDeadline(deadlineNanos:Long,totalTimeoutMs:Long,nowNanos:Long=System.nanoTime()){
        if(nowNanos>=deadlineNanos)throw java.net.SocketTimeoutException("API request exceeded total deadline of $totalTimeoutMs ms")
    }

    /** Milliseconds left until the deadline, at least 1 so socket timeouts never become infinite (0). */
    internal fun remainingMs(deadlineNanos:Long,totalTimeoutMs:Long,nowNanos:Long=System.nanoTime()):Long{
        requireBeforeDeadline(deadlineNanos,totalTimeoutMs,nowNanos)
        return maxOf(1L,(deadlineNanos-nowNanos)/1_000_000L)
    }

    internal fun readBounded(input:java.io.InputStream,maxBytes:Long):String=
        readBounded(input,maxBytes,Long.MAX_VALUE,DEFAULT_TOTAL_TIMEOUT_MS)

    /**
     * [readBounded] with a total deadline: checked before every chunk read and again
     * after it, so a response that drips bytes slowly is aborted once the deadline
     * passes instead of only being bounded by the per-read socket timeout.
     */
    /**
     * Initial capacity for a bounded read. A known Content-Length presizes the
     * buffer so a large listing body is not recopied at every doubling from
     * the 32-byte default; the presize is capped at 1 MiB (and at [maxBytes])
     * so a lying or oversized header cannot force a huge allocation for a
     * small body. Unknown length keeps a modest 8 KiB start.
     */
    internal fun boundedReadInitialCapacity(expectedBytes:Long,maxBytes:Long):Int{
        if(expectedBytes<=0L||maxBytes<=0L)return 8192
        return minOf(expectedBytes,maxBytes,1024L*1024L).toInt().coerceAtLeast(32)
    }

    /**
     * Chunk size for a bounded read: the historical 32 KiB until the body proves
     * large (256 KiB read), then 128 KiB like the download/upload copy paths, so
     * a multi-megabyte listing needs a quarter of the read and deadline checks
     * while a small response allocates exactly what it allocated before.
     */
    internal fun boundedReadChunkSize(totalSoFar:Long):Int=if(totalSoFar>=256L*1024L)128*1024 else 32*1024

    internal fun readBounded(input:java.io.InputStream,maxBytes:Long,deadlineNanos:Long,totalTimeoutMs:Long,clock:()->Long={System.nanoTime()},expectedBytes:Long=-1L):String{
        val out=java.io.ByteArrayOutputStream(boundedReadInitialCapacity(expectedBytes,maxBytes));var buffer=ByteArray(boundedReadChunkSize(0L));var total=0L
        while(true){
            requireBeforeDeadline(deadlineNanos,totalTimeoutMs,clock())
            val read=input.read(buffer)
            requireBeforeDeadline(deadlineNanos,totalTimeoutMs,clock())
            if(read<0)break
            total+=read;require(total<=maxBytes){"Response exceeds $maxBytes bytes"};out.write(buffer,0,read)
            val chunkSize=boundedReadChunkSize(total);if(buffer.size<chunkSize)buffer=ByteArray(chunkSize)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    /**
     * Copy [input] to [output], honouring cancellation. When [maxBytes] is non-null the
     * copy is capped: a chunk that would push the total past [maxBytes] is not written
     * and an [IllegalStateException] is thrown instead, so the destination never holds
     * more than [maxBytes]. A null [maxBytes] (the default) preserves the unbounded
     * behaviour; a non-positive [maxBytes] is rejected before any byte is read.
     */
    /** Chunk size for whole-file download/upload copies; matches SafDownload's large-copy buffer. */
    internal const val COPY_BUFFER_BYTES:Int=128*1024
    internal fun copyCancellable(input:java.io.InputStream,output:java.io.OutputStream,cancellation:RequestCancellation?,maxBytes:Long?=null){
        require(maxBytes==null||maxBytes>0){"maxBytes must be positive when set, was $maxBytes"}
        val buffer=ByteArray(COPY_BUFFER_BYTES)
        var total=0L
        while(true){
            cancellation?.throwIfCancelled()
            val read=input.read(buffer)
            if(read<0)break
            if(read>0){
                if(maxBytes!=null&&read.toLong()>maxBytes-total){
                    throw IllegalStateException("Download exceeds $maxBytes bytes")
                }
                output.write(buffer,0,read)
                total+=read
                cancellation?.throwIfCancelled()
            }
        }
    }

    /**
     * Redirects are followed manually so credentials stay on the OpenList origin; cancellation closes the active socket.
     * [maxBytes] optionally caps how many bytes may be written to [destination]; null (the
     * default) keeps the previous unbounded behaviour, and a non-positive value is rejected
     * before any network access.
     */
    fun download(config:ConnectionConfig,source:String,destination:java.io.OutputStream,cancellation:RequestCancellation?=null,maxBytes:Long?=null){
        require(maxBytes==null||maxBytes>0){"maxBytes must be positive when set, was $maxBytes"}
        validateBaseUrl(config.baseUrl)
        requireSecureDownloadUrl(config.baseUrl,source)
        var target=source;var hops=0
        while(true){
            cancellation?.throwIfCancelled()
            val conn=URL(target).openConnection() as HttpURLConnection
            cancellation?.attach(conn)
            try{
                conn.instanceFollowRedirects=false;conn.connectTimeout=12000;conn.readTimeout=30000
                if(config.token.isNotBlank()&&sameOrigin(config.baseUrl,target))conn.setRequestProperty("Authorization",config.token)
                cancellation?.throwIfCancelled()
                val code=conn.responseCode
                if(code==301||code==302||code==303||code==307||code==308){
                    val next=conn.getHeaderField("Location")?:throw IllegalStateException("HTTP $code without Location")
                    if(++hops>5)throw IllegalStateException("Too many redirects")
                    target=resolveRedirectLocation(URL(target),next).toString()
                    requireSecureDownloadUrl(config.baseUrl,target)
                    continue
                }
                if(code !in 200..299)throw IllegalStateException("HTTP $code")
                conn.inputStream.use{copyCancellable(it,destination,cancellation,maxBytes)}
                cancellation?.throwIfCancelled()
                return
            }finally{cancellation?.detach(conn);conn.disconnect()}
        }
    }

    /** Upload response bodies are capped at this many characters; see [readUploadResponse]. */
    internal const val UPLOAD_RESPONSE_MAX_CHARS:Int=16384

    /** An upload response body plus whether it was cut at [UPLOAD_RESPONSE_MAX_CHARS]. */
    internal data class UploadResponseBody(val text:String,val truncated:Boolean)

    /**
     * Reads at most [maxChars] characters and reports truncation explicitly instead of
     * silently returning a partial body that looks complete. One extra character is
     * probed past the cap so a body of exactly [maxChars] is not misreported.
     */
    internal fun readUploadResponse(reader:java.io.Reader,maxChars:Int=UPLOAD_RESPONSE_MAX_CHARS,cancellation:RequestCancellation?=null):UploadResponseBody{
        require(maxChars>0){"maxChars must be positive, was $maxChars"}
        val result=StringBuilder();val chars=CharArray(4096)
        while(result.length<maxChars){
            cancellation?.throwIfCancelled()
            val read=reader.read(chars,0,minOf(chars.size,maxChars-result.length))
            if(read<0)return UploadResponseBody(result.toString(),false)
            result.append(chars,0,read)
        }
        cancellation?.throwIfCancelled()
        return UploadResponseBody(result.toString(),reader.read()>=0)
    }

    /**
     * Error message for a failed upload. When the body was truncated the message says
     * so, so the excerpt is never mistaken for the server's complete error text.
     */
    internal fun formatUploadError(code:Int,body:UploadResponseBody,maxChars:Int=UPLOAD_RESPONSE_MAX_CHARS):String{
        val excerpt=body.text.take(250)
        return if(body.truncated)
            "HTTP $code: $excerpt [response body truncated at $maxChars characters; error excerpt may be incomplete]"
        else
            "HTTP $code: $excerpt"
    }

    /**
     * Upload redirects are rejected: an InputStream cannot safely be replayed and credentials must not be forwarded.
     * On success the returned body is unchanged from before (capped at
     * [UPLOAD_RESPONSE_MAX_CHARS] characters, no marker appended, so JSON parsing of a
     * normal response is unaffected); truncation is surfaced in the error message on failure.
     */
    fun upload(config:ConnectionConfig,path:String,input:java.io.InputStream,length:Long,mime:String="application/octet-stream",cancellation:RequestCancellation?=null):String{
      // This function owns [input] (callers hand over a freshly opened stream and
      // never close it themselves), so it must close it on every path -- including
      // validation/cancellation failures before the copy starts. Closing twice is
      // harmless for the stream types used here.
      try{
        validateBaseUrl(config.baseUrl)
        cancellation?.throwIfCancelled()
        val conn=(URL(config.baseUrl.trimEnd('/')+"/api/fs/put").openConnection() as HttpURLConnection)
        cancellation?.attach(conn)
        try{
            conn.instanceFollowRedirects=false
            conn.requestMethod="PUT"
            conn.connectTimeout=15000
            conn.readTimeout=30000
            conn.doOutput=true
            conn.setFixedLengthStreamingMode(length)
            conn.setRequestProperty("Content-Type",mime)
            conn.setRequestProperty("File-Path",java.net.URLEncoder.encode(path,java.nio.charset.StandardCharsets.UTF_8.name()).replace("+","%20"))
            if(config.token.isNotBlank())conn.setRequestProperty("Authorization",config.token)
            cancellation?.throwIfCancelled()
            cancellation?.attachInput(input)
            try{input.use{src->conn.outputStream.use{dst->copyCancellable(src,dst,cancellation)}}}
            finally{cancellation?.detachInput(input)}
            cancellation?.throwIfCancelled()
            val code=conn.responseCode
            val body=(if(code in 200..299)conn.inputStream else conn.errorStream)?.bufferedReader()?.use{reader->
                readUploadResponse(reader,cancellation=cancellation)
            }?:UploadResponseBody("",false)
            cancellation?.throwIfCancelled()
            if(code !in 200..299)throw IllegalStateException(formatUploadError(code,body))
            return body.text
        }finally{cancellation?.detach(conn);conn.disconnect()}
      }finally{try{input.close()}catch(_:Exception){}}
    }
}
