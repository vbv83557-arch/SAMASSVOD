package com.samavod.vod

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

class ScanEngine(private val context:Context,private val db:ScanDatabase) {
    private val cancelled=AtomicBoolean(false); @Volatile private var paused=false
    fun pause(value:Boolean){paused=value};fun cancel(){cancelled.set(true)}
    fun scan(tree:Uri,onProgress:(Int,String)->Unit,onDone:(Int)->Unit){cancelled.set(false);Thread{var count=0;try{val root=DocumentsContract.getTreeDocumentId(tree);walk(tree,root){name,uri,mime,size,modified->if(cancelled.get())return@walk;while(paused&&!cancelled.get())Thread.sleep(180);if(cancelled.get())return@walk
                // Hash small local files only. Reading multi-gigabyte media just to fingerprint it stalls scans and cannot scale.
                val digest=if(size>8L*1024*1024)"" else try{context.contentResolver.openInputStream(uri)?.use{ins->val md=MessageDigest.getInstance("SHA-256");val b=ByteArray(32*1024);var n:Int=0;while(!cancelled.get()&&ins.read(b).also{n=it}>=0)md.update(b,0,n);if(cancelled.get())throw InterruptedException("Scan cancelled");md.digest().joinToString(""){"%02x".format(it)}}?:""}catch(e:InterruptedException){throw e}catch(e:Exception){""};if(cancelled.get())return@walk;db.put(name,uri.toString(),size,mime,modified,digest);count++;onProgress(count,name)}}catch(e:Exception){if(e !is InterruptedException)AppLog.error("scan",e)};AppLog.info("scan", "$count files scanned${if(cancelled.get())" (cancelled)" else ""}");onDone(count)}.start()}
    private fun walk(tree:Uri,parent:String,consume:(String,Uri,String,Long,Long)->Unit){if(cancelled.get())return;val children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,parent);val projection=arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE,DocumentsContract.Document.COLUMN_SIZE,DocumentsContract.Document.COLUMN_LAST_MODIFIED);context.contentResolver.query(children,projection,null,null,null)?.use{c->while(c.moveToNext()&&!cancelled.get()){val id=c.getString(0)?:continue;val name=c.getString(1)?:"";val mime=c.getString(2)?:"application/octet-stream";val uri=DocumentsContract.buildDocumentUriUsingTree(tree,id);if(mime==DocumentsContract.Document.MIME_TYPE_DIR)walk(tree,id,consume)else consume(name,uri,mime,c.getLong(3).coerceAtLeast(0),c.getLong(4))}}}
}
