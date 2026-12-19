package com.samavod.vod

import android.app.*
import android.content.*
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.text.Editable
import android.text.TextWatcher
import android.view.*
import android.widget.*
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.util.Locale

// Item 13 section 4 of 14: extracted verbatim from MainActivity (no behavior change).

internal fun MainActivity.showError(error:Throwable){
    AppLog.error("remote operation",error)
    val arabic=LanguageManager.rtl(this)
    val message=AppErrorMapper.userMessage(AppErrorMapper.classify(error),arabic)
    runOnUiThread{
        DialogThemes.builder(this)
            .setTitle(if(arabic)"تعذر تنفيذ العملية" else "Operation failed")
            .setMessage(message)
            .setPositiveButton(Tr.text(this,"done"),null)
            .setNeutralButton(Tr.text(this,"copy")){_,_->copyText(AppLog.redact(error.message?:""))}
            .show()
    }
}

internal fun MainActivity.uploadRemote(uri:Uri){val meta=contentResolver.query(uri,arrayOf(android.provider.OpenableColumns.DISPLAY_NAME,android.provider.OpenableColumns.SIZE),null,null,null)?.use{c->if(c.moveToFirst())c.getString(0) to if(c.isNull(1))-1L else c.getLong(1)else null}?:return;val name=meta.first?:"Upload";val size=meta.second;if(size<0){Toast.makeText(this,if(LanguageManager.rtl(this))"تعذر معرفة حجم الملف، لم يبدأ الرفع." else "File size is unavailable; upload was not started.",Toast.LENGTH_LONG).show();return};Thread{var page=1;var exists=false;while(page<=20){when(val r=repository?.list(remotePath,page,100,true)){is ApiResult.Success->{exists=exists||r.value.items.any{it.name.equals(name,true)};if(page*100>=r.value.total)break;page++};is ApiResult.Failure->{showError(IllegalStateException(r.message));return@Thread};else->return@Thread}};runOnUiThread{if(exists){DialogThemes.builder(this).setMessage(if(LanguageManager.rtl(this))"يوجد عنصر بهذا الاسم؛ لن نستبدله." else "An item with this name exists. It will not be overwritten.").setPositiveButton(Tr.text(this,"done"),null).show();return@runOnUiThread};DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"تأكيد الرفع" else "Confirm upload").setMessage("$name • ${insights.readable(size)}\n→ $remotePath").setNegativeButton(Tr.text(this,"cancel"),null).setPositiveButton(if(LanguageManager.rtl(this))"رفع" else "Upload"){_,_->val target=remotePath.trimEnd('/')+"/"+name;try{contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)}catch(_:Exception){};val payload=org.json.JSONObject().put("kind","upload").put("account",activeUrl).put("uri",uri.toString()).put("path",target).put("size",size).put("mime",contentResolver.getType(uri)?:"application/octet-stream").put("safeRetryAfterProgress",true).toString();operationQueue.enqueue("Upload",uri.toString(),target,1,true,payload,accountUrls=setOf(activeUrl)){ctx->val cancellation=RequestCancellation();ctx.onCancel{cancellation.cancel()};ctx.checkpoint();val input=contentResolver.openInputStream(uri)?:throw IllegalStateException("Cannot read selected file");api?.upload(target,input,size,contentResolver.getType(uri)?:"application/octet-stream",cancellation)?:throw IllegalStateException("Not connected");ctx.progress(1)};renderSection()}.show()}}.start()}

internal fun MainActivity.exportSelectedRemote(){
    val items=remote.filter{it.path in remoteSelected};if(items.isEmpty())return;val ar=LanguageManager.rtl(this);val formats=if(ar)arrayOf("JSON","CSV","TXT")else arrayOf("JSON","CSV","TXT")
    DialogThemes.builder(this).setTitle(if(ar)"تصدير المحدد" else "Export selected items").setItems(formats){_,index->val ext=formats[index].lowercase(Locale.ROOT);val text=when(ext){"json"->org.json.JSONArray().apply{items.forEach{put(org.json.JSONObject().put("name",it.name).put("path",it.path).put("directory",it.isDir).put("size",it.size).put("modified",it.modified).put("type",it.type).put("hash",it.hash?:""))}}.toString(2);"csv"->buildString{append("name,path,directory,size,modified,type,hash\n");items.forEach{item->append(listOf(item.name,item.path,item.isDir.toString(),item.size.toString(),item.modified,item.type.toString(),item.hash.orEmpty()).joinToString(","){value->"\"${value.replace("\"","\"\"")}\""});append('\n')}};else->items.joinToString("\n"){ "${it.path}\t${if(it.isDir)"folder" else it.size}\t${it.modified}" }};pendingExport=text.toByteArray(Charsets.UTF_8);startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType(when(ext){"json"->"application/json";"csv"->"text/csv";else->"text/plain"}).addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"samavod-selection.$ext"),48)}.show()
}

internal fun MainActivity.writeExport(uri:Uri){val bytes=pendingExport?:return;pendingExport=null;Thread{try{contentResolver.openOutputStream(uri)?.use{it.write(bytes)}?:throw IllegalStateException("Cannot write the export file");runOnUiThread{Toast.makeText(this,if(LanguageManager.rtl(this))"اكتمل التصدير" else "Export complete",Toast.LENGTH_SHORT).show()}}catch(e:Exception){showError(e)}}.start()}

internal fun MainActivity.downloadRemote(target:Uri){val item=pendingRemote?:return;val remoteApi=api?:return;val account=activeUrl;try{contentResolver.takePersistableUriPermission(target,Intent.FLAG_GRANT_WRITE_URI_PERMISSION)}catch(_:Exception){};val payload=org.json.JSONObject().put("kind","download").put("account",account).put("path",item.path).put("uri",target.toString()).put("safeRetryAfterProgress",true).toString();operationQueue.enqueue("Download",item.path,target.toString(),1,true,payload,accountUrls=setOf(activeUrl)){ctx->val cancellation=RequestCancellation();ctx.onCancel{cancellation.cancel()};ctx.checkpoint();SafDownload.downloadTo(this,target,item.size){remoteApi.download(item.path,it,cancellation)};db.addRecentFile(account,item.path,item.name,mimeFor(item.name));ctx.progress(1)};renderSection()}

internal fun MainActivity.resolveLink(item:RemoteEntry,done:(String)->Unit){Thread{try{val link=item.url.ifBlank{api?.resolveDownload(item.path)?:throw IllegalStateException("Not connected")};runOnUiThread{done(link)}}catch(e:Exception){showError(e)}}.start()}

internal fun MainActivity.remoteDetails(item:RemoteEntry){
    val repo=repository?:return
    Thread{try{
        val detail=when(val result=repo.details(item.path)){is ApiResult.Success->result.value;is ApiResult.Failure->throw IllegalStateException(result.message);else->throw IllegalStateException("File details are unavailable")}
        var fileCount=0;var folderCount=0;var totalBytes=0L;var inspected=0;var partial=false;var reachedPageCap=false
        if(detail.item.isDirectory){val pending=java.util.ArrayDeque<String>();pending.add(item.path);while(pending.isNotEmpty()&&inspected<50000){val folder=pending.removeFirst();var page=1;var total:Int;do{val listing=when(val result=repo.list(folder,page,200,false)){is ApiResult.Success->result.value;is ApiResult.Failure->throw IllegalStateException(result.message);else->throw IllegalStateException("Folder size scan did not finish")};listing.items.forEach{child->if(child.isDirectory){folderCount++;pending.add(child.path)}else{fileCount++;totalBytes+=child.size};inspected++};total=listing.total;page++;if(inspected>=50000){if((page-1)*200<total)reachedPageCap=true;break}}while((page-1)*200<total&&inspected<50000)};partial=pending.isNotEmpty()||reachedPageCap}
        val text=buildString{append("${detail.item.name}\n${detail.item.path}\n");if(detail.item.isDirectory){append(if(LanguageManager.rtl(this@remoteDetails))"المجلدات: $folderCount\nالملفات: $fileCount\nالحجم المفهرس: ${insights.readable(totalBytes)}" else "Folders: $folderCount\nFiles: $fileCount\nIndexed size: ${insights.readable(totalBytes)}");if(partial)append(if(LanguageManager.rtl(this@remoteDetails))"\nتوقف التقرير عند 50,000 عنصر." else "\nReport capped at 50,000 items.")}else append(insights.readable(detail.item.size));append("\n${detail.item.modified}\n${detail.provider}\n${detail.hashInfo?:"Hash: unknown"}\n${detail.item.rawUrl?:""}")}
        runOnUiThread{val view=UiKit.text(this,text,13f,Ds.ink()).apply{setTextIsSelectable(true)};DialogThemes.builder(this).setTitle(if(LanguageManager.rtl(this))"تفاصيل العنصر" else "Item details").setView(ScrollView(this).apply{addView(view);setPadding(dp(18),dp(8),dp(18),dp(8))}).setPositiveButton(Tr.text(this,"copy")){_,_->copyText(text)}.setNeutralButton(Tr.text(this,"done"),null).show()}
    }catch(e:Exception){showError(e)}}.start()
}
