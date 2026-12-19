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

// Item 13 section 7 of 14: extracted verbatim from MainActivity (no behavior change).

internal fun MainActivity.transferPayload(sourceUrl:String,targetUrl:String,move:Boolean,entries:List<CrossAccountTransfer.PathEntry>,safeRetryAfterProgress:Boolean=false,kind:String="cloud_transfer",conflictAction:TransferConflictAction=TransferConflictAction.SKIP,replaceConfirmed:Boolean=false):String {
    val array=org.json.JSONArray();entries.forEach{entry->val item=entry.item;array.put(org.json.JSONObject().put("name",item.name).put("path",item.path).put("directory",item.isDirectory).put("size",item.size).put("modified",item.modified).put("type",item.type).put("hash",item.hash?:"").put("url",item.rawUrl?:"").put("sourceParent",entry.sourceParent).put("targetParent",entry.targetParent).put("targetName",entry.targetName))}
    return org.json.JSONObject().put("kind",kind).put("sourceUrl",sourceUrl).put("targetUrl",targetUrl).put("account",sourceUrl).put("move",move).put("safeRetryAfterProgress",safeRetryAfterProgress).put("conflictAction",conflictAction.name).put("replaceConfirmed",replaceConfirmed).put("start",0).put("items",array).toString()
}

internal fun MainActivity.restoreTransferWork(task:FileOperation):OperationWork? {
    val payload=try{org.json.JSONObject(task.resumePayload)}catch(_:Exception){return null};val kind=payload.optString("kind")
    if(kind=="remote_scan")return restoreRemoteScan(task,payload)
    if(kind=="cloud_transfer")return restoreCloudTransfer(task,payload)
    if(kind=="same_copy"||kind=="same_move")return restoreCloudTransfer(task,payload)?:restoreSameServerTransfer(task,payload)
    if(kind=="same_delete")return restoreSameServerDelete(task,payload)
    if(kind=="same_create_folder")return restoreSameServerCreateFolder(task,payload)
    if(kind=="upload")return restoreUpload(payload)
    if(kind=="download")return restoreDownload(payload)
    return null
}

internal fun MainActivity.restoreRemoteScan(task:FileOperation,payload:org.json.JSONObject):OperationWork? {
    val mode=payload.optString("mode");if(mode !in setOf("FULL","UPDATE","SMART","TEMP"))return null
    val rootPath=payload.optString("root",task.source).ifBlank{"/"};val runId=payload.optLong("runId",-1L);if(runId<=0)return null
    val account=accountsRepo.all().firstOrNull{it.baseUrl==payload.optString("account",task.target)}?:return null
    val token=accountsRepo.token(account);if(token.isBlank())return null
    val api=OpenListApi(ConnectionConfig(account.baseUrl,token));val repo=OpenListRepository(api,cache,account.baseUrl)
    return OperationWork{ctx->
        val scanner=RemoteLibraryScanner(account.baseUrl,repo,db);ctx.onCancel{scanner.cancel()}
        try{val result=scanner.scan(rootPath,mode,runId){_,_->ctx.checkpoint()};ctx.checkpoint();db.finishScan(runId,result.size,"Completed",diff=scanner.lastDiff)}
        catch(error:Exception){db.finishScan(runId,db.remoteScanCheckpointCount(runId),if(error is InterruptedException)"Cancelled" else "Failed",error.message.orEmpty());throw error}
    }
}

internal fun MainActivity.restoreUpload(payload:org.json.JSONObject):OperationWork?{val uri=try{Uri.parse(payload.getString("uri"))}catch(_:Exception){return null};val account=accountsRepo.all().firstOrNull{it.baseUrl==payload.optString("account")}?:return null;if(accountsRepo.token(account).isBlank()||contentResolver.persistedUriPermissions.none{it.uri==uri&&it.isReadPermission})return null;val path=payload.optString("path");val size=payload.optLong("size",-1);if(path.isBlank()||size<0)return null;val api=OpenListApi(ConnectionConfig(account.baseUrl,accountsRepo.token(account)));val repo=OpenListRepository(api,cache,account.baseUrl);return OperationWork{ctx->val cancellation=RequestCancellation();ctx.onCancel{cancellation.cancel()};ctx.checkpoint();if(repo.details(path) is ApiResult.Success)throw IllegalStateException("Destination already exists; check it before retrying");val input=contentResolver.openInputStream(uri)?:throw IllegalStateException("Original upload file is unavailable");api.upload(path,input,size,payload.optString("mime","application/octet-stream"),cancellation);ctx.progress(1)}}

internal fun MainActivity.restoreDownload(payload:org.json.JSONObject):OperationWork?{val account=accountsRepo.all().firstOrNull{it.baseUrl==payload.optString("account")}?:return null;val uri=try{Uri.parse(payload.getString("uri"))}catch(_:Exception){return null};if(accountsRepo.token(account).isBlank()||contentResolver.persistedUriPermissions.none{it.uri==uri&&it.isWritePermission})return null;val path=payload.optString("path");if(path.isBlank())return null;val api=OpenListApi(ConnectionConfig(account.baseUrl,accountsRepo.token(account)));return OperationWork{ctx->val cancellation=RequestCancellation();ctx.onCancel{cancellation.cancel()};ctx.checkpoint();SafDownload.downloadTo(this,uri,-1){api.download(path,it,cancellation)};ctx.progress(1)}}

internal fun MainActivity.restoreCloudTransfer(task:FileOperation,payload:org.json.JSONObject):OperationWork?{
    val sourceUrl=payload.optString("sourceUrl");val targetUrl=payload.optString("targetUrl");val move=payload.optBoolean("move");val array=payload.optJSONArray("items")?:return null
    val entries=mutableListOf<CrossAccountTransfer.PathEntry>();for(i in 0 until array.length()){val item=array.optJSONObject(i)?:continue;entries+=CrossAccountTransfer.PathEntry(FileItem(item.optString("name"),item.optString("path"),item.optBoolean("directory"),item.optLong("size"),item.optString("modified"),item.optInt("type"),item.optString("hash").ifBlank{null},item.optString("url").ifBlank{null}),item.optString("sourceParent"),item.optString("targetParent"),item.optString("targetName").ifBlank{item.optString("name")})}
    if(entries.isEmpty())return null
    val source=accountsRepo.all().firstOrNull{it.baseUrl==sourceUrl}?:return null;val target=accountsRepo.all().firstOrNull{it.baseUrl==targetUrl}?:return null
    if(accountsRepo.token(source).isBlank()||accountsRepo.token(target).isBlank())return null
    return OperationWork{ctx->val sourceApi=OpenListApi(ConnectionConfig(source.baseUrl,accountsRepo.token(source)));val targetApi=OpenListApi(ConnectionConfig(target.baseUrl,accountsRepo.token(target)));val sourceRepo=OpenListRepository(sourceApi,cache,source.baseUrl);val targetRepo=OpenListRepository(targetApi,cache,target.baseUrl)
        if(source.baseUrl!=target.baseUrl){val restoredConfirmed=payload.optBoolean("replaceConfirmed");val restored=BulkTransferConflictPolicy.restoredAction(payload.optString("conflictAction"),restoredConfirmed);SafDownload.downloadBlockMessage(this)?.let{throw IllegalStateException(it)};CrossAccountTransfer(sourceRepo,sourceApi,targetRepo,targetApi).transferPaths(entries,move,{ctx.isCancelled},{ctx.progress(it)},conflictResolver=BulkTransferConflictResolver(restored,restoredConfirmed,entries.map{it.targetName.lowercase(Locale.ROOT)}.toSet()).asFunction())}else entries.forEachIndexed{index,entry->ctx.checkpoint();val result=if(move)sourceRepo.move(entry.sourceParent,entry.targetParent,listOf(entry.item.name))else sourceRepo.copy(entry.sourceParent,entry.targetParent,listOf(entry.item.name));if(result !is ApiResult.Success)throw IllegalStateException((result as? ApiResult.Failure)?.message?:"OpenList transfer failed");val detail=targetRepo.details(entry.targetParent.trimEnd('/')+"/"+entry.item.name);if(detail !is ApiResult.Success||(!entry.item.isDirectory&&detail.value.item.size!=entry.item.size))throw IllegalStateException("Transfer verification failed: ${entry.item.name}");ctx.progress(index+1)}
    }
}

internal fun MainActivity.restoreSameServerTransfer(task:FileOperation,payload:org.json.JSONObject):OperationWork?{
    val move=payload.optBoolean("move");val path=payload.optString("path");val array=payload.optJSONArray("names")?:return null;val start=payload.optInt("start",0)
    val names=mutableListOf<String>();for(i in 0 until array.length()){val n=array.optString(i);if(n.isNotBlank())names+=n}
    if(names.isEmpty())return null
    val account=accountsRepo.all().firstOrNull{it.baseUrl==payload.optString("account").ifBlank{activeUrl}}?:return null
    if(accountsRepo.token(account).isBlank())return null
    val api=OpenListApi(ConnectionConfig(account.baseUrl,accountsRepo.token(account)));val repo=OpenListRepository(api,cache,account.baseUrl)
    return OperationWork{ctx->names.forEachIndexed{index,name->if(index<start)return@forEachIndexed;ctx.checkpoint();val result=if(move)repo.move(path,path,listOf(name))else repo.copy(path,path,listOf(name));if(result !is ApiResult.Success)throw IllegalStateException((result as? ApiResult.Failure)?.message?:"OpenList transfer failed");ctx.progress(start+index+1)}}
}

internal fun MainActivity.restoreSameServerDelete(task:FileOperation,payload:org.json.JSONObject):OperationWork?{
    val path=payload.optString("path");val array=payload.optJSONArray("names")?:return null;val start=payload.optInt("start",0)
    val names=mutableListOf<String>();for(i in 0 until array.length()){val n=array.optString(i);if(n.isNotBlank())names+=n}
    if(names.isEmpty())return null
    val account=accountsRepo.all().firstOrNull{it.baseUrl==payload.optString("account").ifBlank{activeUrl}}?:return null
    if(accountsRepo.token(account).isBlank())return null
    val api=OpenListApi(ConnectionConfig(account.baseUrl,accountsRepo.token(account)));val repo=OpenListRepository(api,cache,account.baseUrl)
    return OperationWork{ctx->names.forEachIndexed{index,name->if(index<start)return@forEachIndexed;ctx.checkpoint();when(val r=repo.deleteIfPresent(path,name)){is ApiResult.Success->ctx.progress(start+index+1);is ApiResult.Failure->throw IllegalStateException(r.message);else->throw IllegalStateException("Delete did not finish")}}}
}

internal fun MainActivity.restoreSameServerCreateFolder(task:FileOperation,payload:org.json.JSONObject):OperationWork?{
    val path=payload.optString("path")?:return null
    val account=accountsRepo.all().firstOrNull{it.baseUrl==activeUrl}?:return null
    if(accountsRepo.token(account).isBlank())return null
    val api=OpenListApi(ConnectionConfig(account.baseUrl,accountsRepo.token(account)));val repo=OpenListRepository(api,cache,account.baseUrl)
    return OperationWork{ctx->ctx.checkpoint();when(val r=repo.createFolder(path)){is ApiResult.Success->ctx.progress(1);is ApiResult.Failure->throw IllegalStateException(r.message);else->throw IllegalStateException("Create folder did not finish")}}
}

internal fun MainActivity.showTransferProgress(id:Long,title:String){
    transferDialog?.dismiss()
    val ar=LanguageManager.rtl(this)
    val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(10),dp(20),dp(8))}
    val status=UiKit.text(this,if(ar)"جارٍ تجهيز النقل…" else "Preparing transfer…",14f,Ds.muted())
    val bar=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{isIndeterminate=true;progressTintList=android.content.res.ColorStateList.valueOf(Ds.BRAND);progressBackgroundTintList=android.content.res.ColorStateList.valueOf(Ds.outline())}
    box.addView(status);box.addView(bar,LinearLayout.LayoutParams(-1,dp(10)).apply{topMargin=dp(12)})
    val dialog=themedDialog(DialogThemes.builder(this).setTitle(title).setView(box).setNegativeButton(if(ar)"إخفاء" else "Hide"){d,_->d.dismiss()} )
    transferDialog=dialog;dialog.show()
    val handler=android.os.Handler(android.os.Looper.getMainLooper())
    val poll=object:Runnable{override fun run(){
        val task=db.tasks().firstOrNull{it.id==id}?:return
        val percent=if(task.total>0)task.completed*100/task.total else 0
        when(task.status){
            "Completed"->{handler.removeCallbacks(this);if(dialog.isShowing)dialog.dismiss();if(section==Sections.FILE_MANAGER&&connectionState==ConnectionState.CONNECTED)loadRemote(activeUrl,activeToken,true);return}
            "Failed"->{handler.removeCallbacks(this);if(dialog.isShowing){bar.isIndeterminate=false;bar.progress=percent;bar.progressTintList=android.content.res.ColorStateList.valueOf(Ds.RED);status.setTextColor(Ds.RED);status.text="${if(ar)"فشلت العملية" else "Operation failed"}: ${task.error}";dialog.setButton(AlertDialog.BUTTON_NEGATIVE,if(ar)"إخفاء" else "Hide"){d,_->d.dismiss()}}else themedDialog(DialogThemes.builder(this@showTransferProgress).setTitle(if(ar)"فشل النسخ أو النقل" else "Copy or move failed").setMessage(task.error.ifBlank{if(ar)"تعذر إكمال العملية." else "The operation could not be completed."}).setPositiveButton(if(ar)"إخفاء" else "Hide",null)).show();return}
            "Cancelled"->{handler.removeCallbacks(this);if(dialog.isShowing){status.text=if(ar)"أُلغي النقل" else "Transfer cancelled";status.setTextColor(Ds.muted())};return}
            else->{if(dialog.isShowing){bar.isIndeterminate=false;bar.progress=percent;status.text="$percent%  •  ${task.completed}/${task.total}  •  ${if(ar)"جارٍ التنفيذ" else "In progress"}"}}
        }
        handler.postDelayed(this,350)
    }}
    handler.post(poll)
}
