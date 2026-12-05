package com.samavod.vod

import java.net.HttpURLConnection
import java.net.URL

data class ConnectionConfig(val baseUrl:String,val token:String="")
class RequestCancellation {
    @Volatile private var connection:HttpURLConnection?=null
    @Volatile var isCancelled:Boolean=false;private set
    @Synchronized fun attach(value:HttpURLConnection){connection=value;if(isCancelled)value.disconnect()}
    @Synchronized fun detach(value:HttpURLConnection){if(connection===value)connection=null}
    fun cancel(){
        val active=synchronized(this){isCancelled=true;connection.also{connection=null}}
        active?.let{conn->Thread({try{conn.disconnect()}catch(_:Exception){}}, "openlist-request-cancel").apply{isDaemon=true;start()}}
    }
    fun throwIfCancelled(){if(isCancelled||Thread.currentThread().isInterrupted)throw InterruptedException("Request cancelled")}
}
object Connection {
    /** HTTPS is mandatory for remote hosts. Plain HTTP is permitted only for loopback development endpoints. */
    internal fun isSecureUrl(value:String):Boolean=try{
        val url=URL(value.trim())
        val host=url.host.trim('[',']')
        url.protocol.equals("https",true) ||
            (url.protocol.equals("http",true) && (host.equals("localhost",true)||host=="127.0.0.1"||host=="::1"))
    }catch(_:Exception){false}

    internal fun requireSecureUrl(value:String){
        require(isSecureUrl(value)){ "OpenList connections must use HTTPS. HTTP is allowed only for localhost." }
    }
    /** True only when [target] has the same scheme, host and port as [baseUrl]. The OpenList token must never be sent anywhere else. */
    internal fun sameOrigin(baseUrl:String,target:String):Boolean=try{
        val a=URL(baseUrl.trim());val b=URL(target.trim())
        a.protocol.equals(b.protocol,true)&&a.host.isNotEmpty()&&a.host.equals(b.host,true)&&(if(a.port!=-1)a.port else a.defaultPort)==(if(b.port!=-1)b.port else b.defaultPort)
    }catch(_:Exception){false}

    /**
     * Follow only same-origin API redirects. HttpURLConnection's automatic redirect handling
     * can make credential forwarding behavior dependent on the Android/JDK implementation.
     * Rejecting cross-origin redirects keeps the OpenList Authorization header on its origin.
     */
    fun request(config:ConnectionConfig,path:String,method:String="GET",body:String?=null,cancellation:RequestCancellation?=null):String {
        requireSecureUrl(config.baseUrl)
        var target=URL(config.baseUrl.trimEnd('/')+path)
        var requestMethod=method
        var requestBody=body
        var hops=0
        while(true){
            val conn=target.openConnection() as HttpURLConnection
            conn.instanceFollowRedirects=false
            cancellation?.throwIfCancelled()
            cancellation?.attach(conn)
            try {
                conn.requestMethod=requestMethod
                conn.connectTimeout=12000
                conn.readTimeout=20000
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
                    val next=URL(target,location)
                    if(!sameOrigin(config.baseUrl,next.toString()))throw IllegalStateException("Cross-origin API redirect blocked")
                    if(code==303||((code==301||code==302)&&requestMethod !in setOf("GET","HEAD"))){
                        requestMethod="GET"
                        requestBody=null
                    }
                    target=next
                    continue
                }
                val stream=if(code in 200..299)conn.inputStream else conn.errorStream
                val result=stream?.bufferedReader(Charsets.UTF_8)?.use{it.readText()}.orEmpty()
                cancellation?.throwIfCancelled()
                if(code !in 200..299)throw IllegalStateException("HTTP $code: ${result.take(300)}")
                return result
            } finally {
                cancellation?.detach(conn)
                conn.disconnect()
            }
        }
    }

    /** Redirects are followed manually so the Authorization header is only sent to the OpenList origin, never to a storage/CDN host. */
    fun download(config:ConnectionConfig,source:String,destination:java.io.OutputStream){
        requireSecureUrl(config.baseUrl)
        requireSecureUrl(source)
        var target=source;var hops=0
        while(true){
            val conn=URL(target).openConnection() as HttpURLConnection
            try{
                conn.instanceFollowRedirects=false;conn.connectTimeout=12000;conn.readTimeout=30000
                if(config.token.isNotBlank()&&sameOrigin(config.baseUrl,target))conn.setRequestProperty("Authorization",config.token)
                val code=conn.responseCode
                if(code==301||code==302||code==303||code==307||code==308){
                    val next=conn.getHeaderField("Location")?:throw IllegalStateException("HTTP $code without Location")
                    if(++hops>5)throw IllegalStateException("Too many redirects")
                    target=URL(URL(target),next).toString()
                    requireSecureUrl(target)
                    continue
                }
                if(code !in 200..299)throw IllegalStateException("HTTP $code")
                conn.inputStream.use{it.copyTo(destination)};return
            }finally{conn.disconnect()}
        }
    }

    /** Upload redirects are rejected: an InputStream cannot safely be replayed and credentials must not be forwarded. */
    fun upload(config:ConnectionConfig,path:String,input:java.io.InputStream,length:Long,mime:String="application/octet-stream"):String{
        requireSecureUrl(config.baseUrl)
        val conn=(URL(config.baseUrl.trimEnd('/')+"/api/fs/put").openConnection() as HttpURLConnection)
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
            input.use{src->conn.outputStream.use{dst->src.copyTo(dst)}}
            val code=conn.responseCode
            val body=(if(code in 200..299)conn.inputStream else conn.errorStream)?.bufferedReader()?.use{it.readText()}.orEmpty()
            if(code !in 200..299)throw IllegalStateException("HTTP $code: ${body.take(250)}")
            return body
        }finally{conn.disconnect()}
    }
}
