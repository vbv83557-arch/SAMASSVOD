package com.samavod.vod

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.net.toUri
import java.security.MessageDigest

class FileOps(private val context:Context,private val db:ScanDatabase) {
    /**
     * Confirms the SAF document still matches the indexed duplicate snapshot. A URI existing
     * is insufficient: metadata and the small-file SHA-256 must still match before deletion.
     */
    fun exists(item:MediaItem):Boolean {
        return try{
        // ScanEngine only indexes SHA-256 for local files up to 8 MiB. Be conservative for
        // restored/legacy rows too: never stream an arbitrarily large file during cleanup.
        if(item.hash.isBlank()||item.size>8L*1024*1024)return false
        val uri=item.uri.toUri()
        val projection=arrayOf(
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        val snapshot=context.contentResolver.query(uri,projection,null,null,null)?.use{cursor->
            if(!cursor.moveToFirst())return false
            val name=cursor.getString(0)?:""
            val mime=cursor.getString(1)?:"application/octet-stream"
            val size=cursor.getLong(2).coerceAtLeast(0)
            val modified=cursor.getLong(3)
            // Reject metadata changes before opening and hashing the content stream.
            if(!DuplicateCleanupPolicy.matchesMetadata(item,name,mime,size,modified))return false
            val hash=context.contentResolver.openInputStream(uri)?.use{input->
                fileOpsSha256Hex(input)
            }?:return false
            LocalDocumentSnapshot(name,mime,size,modified,hash)
        }?:return false
        DuplicateCleanupPolicy.matchesSnapshot(item,snapshot)
        }catch(e:Exception){AppLog.error("verify duplicate snapshot ${item.name}",e);false}
    }
    fun delete(item:MediaItem):Boolean=try{val ok=DocumentsContract.deleteDocument(context.contentResolver,item.uri.toUri());if(ok){db.remove(item.uri);AppLog.info("delete",item.name)};ok}catch(e:Exception){AppLog.error("delete ${item.name}",e);false}
    fun rename(item:MediaItem,newName:String):Boolean=try{val u=DocumentsContract.renameDocument(context.contentResolver,item.uri.toUri(),newName)?:return false;db.remove(item.uri);db.put(newName,u.toString(),item.size,item.mime,item.modified,item.hash);AppLog.info("rename","${item.name} → $newName");true}catch(e:Exception){AppLog.error("rename ${item.name}",e);false}
    fun copy(item:MediaItem,targetTree:Uri,move:Boolean=false):Boolean=try{val root=DocumentsContract.getTreeDocumentId(targetTree);val parent=DocumentsContract.buildDocumentUriUsingTree(targetTree,root);val out=DocumentsContract.createDocument(context.contentResolver,parent,item.mime,item.name)?:return false;context.contentResolver.openInputStream(item.uri.toUri())!!.use{input->context.contentResolver.openOutputStream(out)!!.use{output->SafDownload.copyLarge(input,output)}};if(move)delete(item);AppLog.info(if(move)"move" else "copy",item.name);true}catch(e:Exception){AppLog.error("copy ${item.name}",e);false}
}

/**
 * SHA-256 hex of [input] streamed in 128 KiB chunks. Duplicate verification
 * re-hashes every candidate file (up to 8 MiB) before deletion; the previous
 * 32 KiB buffer issued four times as many provider reads, and "%02x".format
 * per byte built a formatter for all 32 digest bytes. Bytes hashed and the
 * lowercase hex result are identical.
 */
internal fun fileOpsSha256Hex(input: java.io.InputStream): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(128 * 1024)
    while (true) {
        val read = input.read(buffer)
        if (read < 0) break
        if (read > 0) digest.update(buffer, 0, read)
    }
    val bytes = digest.digest()
    val hex = "0123456789abcdef"
    val out = CharArray(bytes.size * 2)
    bytes.forEachIndexed { index, byte ->
        val value = byte.toInt() and 0xFF
        out[index * 2] = hex[value shr 4]
        out[index * 2 + 1] = hex[value and 0x0F]
    }
    return String(out)
}
