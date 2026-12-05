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
        active?.let{conn->Thread({try{conn.disconnect()}catch(_:Exception){}},"openlist-request-cancel").apply{isDaemon=true;start()}}
    }
    fun throwIfCancelled(){if(isCancelled||Thread.currentThread().isInterrupted)throw InterruptedException("Request cancelled")}
}
object Connection {
    fun request(config:ConnectionConfig,path:String,method:String="GET",body:String?=null,cancellation:RequestCancellation?=null):String {
        val url=URL(config.baseUrl.trimEnd('/')+path);val conn=url.openConnection() as HttpURLConnection
        cancellation?.throwIfCancelled();cancellation?.attach(conn)
        try {conn.requestMethod=method;conn.connectTimeout=12000;conn.readTimeout=20000;conn.setRequestProperty("Accept","application/json");if(config.token.isNotBlank())conn.setRequestProperty("Authorization",config.token);if(body!=null){conn.doOutput=true;conn.setRequestProperty("Content-Type","application/json");conn.outputStream.use{it.write(body.toByteArray())}};cancellation?.throwIfCancelled();val code=conn.responseCode;val stream=if(code in 200..299)conn.inputStream else conn.errorStream;val result=stream?.bufferedReader()?.use{it.readText()}.orEmpty();cancellation?.throwIfCancelled();if(code !in 200..299)throw IllegalStateException("HTTP $code: ${result.take(300)}");return result} finally {cancellation?.detach(conn);conn.disconnect()}
    }
    fun download(config:ConnectionConfig,source:String,destination:java.io.OutputStream){val conn=(URL(source).openConnection() as HttpURLConnection);try{conn.connectTimeout=12000;conn.readTimeout=30000;if(config.token.isNotBlank())conn.setRequestProperty("Authorization",config.token);if(conn.responseCode !in 200..299)throw IllegalStateException("HTTP ${conn.responseCode}");conn.inputStream.use{it.copyTo(destination)}}finally{conn.disconnect()}}
    fun upload(config:ConnectionConfig,path:String,input:java.io.InputStream,length:Long,mime:String="application/octet-stream"):String{val conn=(URL(config.baseUrl.trimEnd('/')+"/api/fs/put").openConnection() as HttpURLConnection);try{conn.requestMethod="PUT";conn.connectTimeout=15000;conn.readTimeout=30000;conn.doOutput=true;conn.setFixedLengthStreamingMode(length);conn.setRequestProperty("Content-Type",mime);conn.setRequestProperty("File-Path",java.net.URLEncoder.encode(path,java.nio.charset.StandardCharsets.UTF_8.name()).replace("+","%20"));if(config.token.isNotBlank())conn.setRequestProperty("Authorization",config.token);input.use{src->conn.outputStream.use{dst->src.copyTo(dst)}};val code=conn.responseCode;val body=(if(code in 200..299)conn.inputStream else conn.errorStream)?.bufferedReader()?.use{it.readText()}.orEmpty();if(code !in 200..299)throw IllegalStateException("HTTP $code: ${body.take(250)}");return body}finally{conn.disconnect()}}
}
