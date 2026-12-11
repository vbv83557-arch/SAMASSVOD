package com.samavod.vod

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract

class FileOps(private val context:Context,private val db:ScanDatabase) {
    fun exists(item:MediaItem):Boolean=try{context.contentResolver.query(Uri.parse(item.uri),null,null,null,null)?.use{it.moveToFirst()}?:false}catch(e:Exception){AppLog.error("verify ${item.name}",e);false}
    fun delete(item:MediaItem):Boolean=try{val ok=DocumentsContract.deleteDocument(context.contentResolver,Uri.parse(item.uri));if(ok){db.remove(item.uri);AppLog.info("delete",item.name)};ok}catch(e:Exception){AppLog.error("delete ${item.name}",e);false}
    fun rename(item:MediaItem,newName:String):Boolean=try{val u=DocumentsContract.renameDocument(context.contentResolver,Uri.parse(item.uri),newName)?:return false;db.remove(item.uri);db.put(newName,u.toString(),item.size,item.mime,item.modified,item.hash);AppLog.info("rename","${item.name} → $newName");true}catch(e:Exception){AppLog.error("rename ${item.name}",e);false}
    fun copy(item:MediaItem,targetTree:Uri,move:Boolean=false):Boolean=try{val root=DocumentsContract.getTreeDocumentId(targetTree);val parent=DocumentsContract.buildDocumentUriUsingTree(targetTree,root);val out=DocumentsContract.createDocument(context.contentResolver,parent,item.mime,item.name)?:return false;context.contentResolver.openInputStream(Uri.parse(item.uri))!!.use{input->context.contentResolver.openOutputStream(out)!!.use{output->input.copyTo(output)}};if(move)delete(item);AppLog.info(if(move)"move" else "copy",item.name);true}catch(e:Exception){AppLog.error("copy ${item.name}",e);false}
}
