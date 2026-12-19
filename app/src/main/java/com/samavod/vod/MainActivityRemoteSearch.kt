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

// Item 13 section 3 of 14: extracted verbatim from MainActivity (no behavior change).

internal fun MainActivity.debounceSearch(){
    searchJob?.let{searchHandler.removeCallbacks(it)}
    val value=remoteQuery.trim()
    remoteRequestEpoch.invalidate()
    remoteListingCancellation?.cancel()
    remoteListingCancellation=null
    remotePageLoadGate.startNewRequest()
    if(value.isEmpty()){
        remoteSearchActive=false
        remoteSearchText=""
        localSearchResults=null
        loadRemote(activeUrl,activeToken)
        return
    }
    searchJob=Runnable{performRemoteSearch(value)}
    searchHandler.postDelayed(searchJob!!,450)
}

internal fun MainActivity.performRemoteSearch(query:String){
    val repo=repository?:return
    val generation=remoteRequestEpoch.begin()
    remoteListingCancellation?.cancel()
    remoteListingCancellation=null
    remotePageLoadGate.startNewRequest()
    val spec=RemoteSearchSpec.parse(query)
    remoteSearchText=spec.terms.ifBlank{query}
    remoteSearchPage=1
    localSearchOffset=0
    val structured=spec.terms.isBlank()&&(spec.extension!=null||spec.sizeBytes!=null||spec.type!=null||spec.folder!=null||spec.year!=null)
    if(structured){
        remoteSearchActive=false
        localSearchResults=null
        connectionState=ConnectionState.CONNECTING
        val cancellation=RequestCancellation()
        remoteListingCancellation=cancellation
        renderSection()
        Thread{
            try{
                val source=if(globalSearch){
                    db.remoteInventory(activeUrl).map{RemoteEntry(it.name,it.path,it.isDirectory,it.size,it.modified,hash=it.hash)}
                }else{
                    val all=mutableListOf<RemoteEntry>()
                    var page=1
                    var total:Int
                    do{
                        val result=repo.list(remotePath,page,UiKit.pageSize,false,cancellation)
                        val listing=when(result){
                            is ApiResult.Success->result.value
                            is ApiResult.Failure->throw IllegalStateException(result.message)
                            else->throw IllegalStateException("Directory search did not finish")
                        }
                        total=listing.total
                        all+=listing.items.map{RemoteEntry(it.name,it.path,it.isDirectory,it.size,it.modified,it.rawUrl.orEmpty(),it.type,it.hash)}
                        page++
                    }while((page-1)*UiKit.pageSize<total&&all.size<10000)
                    all
                }
                val matched=source.filter(spec::matches)
                runOnUiThread{
                    if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                    localSearchResults=matched
                    remote=RemotePagination.page(matched,0,UiKit.pageSize).toMutableList()
                    localSearchOffset=remote.size
                    remoteTotal=matched.size
                    remoteListingCancellation=null
                    remotePageLoadGate.complete()
                    connectionState=ConnectionState.CONNECTED
                    if(!globalSearch&&source.size>=10000)remoteError=if(LanguageManager.rtl(this))"اكتمل البحث ضمن أول 10,000 عنصر؛ استخدم مجلدًا أضيق." else "Search covered the first 10,000 items; narrow the folder for a complete scan."
                    renderSection()
                }
            }catch(error:Exception){
                runOnUiThread{
                    if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                    val presentation=RemoteListingFailurePresentationMapper.resolve(error,LanguageManager.rtl(this))
                    connectionState=presentation.state
                    remoteError=presentation.message
                    remoteListingCancellation=null
                    remotePageLoadGate.complete()
                    renderSection()
                }
            }
        }.start()
        return
    }
    localSearchResults=null
    remoteSearchActive=true
    connectionState=ConnectionState.CONNECTING
    val cancellation=RequestCancellation()
    remoteListingCancellation=cancellation
    Thread{
        when(val result=repo.search(if(globalSearch)"/" else remotePath,remoteSearchText,1,UiKit.pageSize,cancellation=cancellation)){
            is ApiResult.Success->try{
                val parsed=parseSearchPage(result.value,spec,if(globalSearch)"/" else remotePath)
                runOnUiThread{
                    if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                    remote=parsed.first.toMutableList()
                    remoteTotal=parsed.second
                    remoteSearchPage=1
                    remoteListingCancellation=null
                    remotePageLoadGate.complete()
                    connectionState=ConnectionState.CONNECTED
                    renderSection()
                }
            }catch(error:Exception){
                runOnUiThread{
                    if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                    remoteListingCancellation=null
                    remotePageLoadGate.complete()
                    showError(error)
                }
            }
            is ApiResult.Failure->runOnUiThread{
                if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                remoteListingCancellation=null
                remotePageLoadGate.complete()
                connectionState=ConnectionState.ERROR
                remoteError=result.message
                renderSection()
            }
            ApiResult.Cancelled,ApiResult.Loading->runOnUiThread{
                if(remoteRequestEpoch.isCurrent(generation)){
                    remoteListingCancellation=null
                    remotePageLoadGate.complete()
                }
            }
        }
    }.start()
}

internal fun MainActivity.loadNextPage(){
    if(!remotePageLoadGate.tryBeginPage())return
    localSearchResults?.let{all->
        if(localSearchOffset>=all.size){
            remotePageLoadGate.complete()
            return
        }
        val next=RemotePagination.page(all,localSearchOffset,UiKit.pageSize)
        remote=RemotePagination.appendDistinct(remote,next)
        localSearchOffset+=next.size
        remotePageLoadGate.complete()
        renderSection()
        return
    }
    val repo=repository?:run{
        remotePageLoadGate.complete()
        return
    }
    val generation=remoteRequestEpoch.begin()
    if(remoteSearchActive){
        val page=remoteSearchPage+1
        val spec=RemoteSearchSpec.parse(remoteQuery)
        val cancellation=RequestCancellation()
        remoteListingCancellation?.cancel()
        remoteListingCancellation=cancellation
        Thread{
            when(val result=repo.search(if(globalSearch)"/" else remotePath,remoteSearchText,page,UiKit.pageSize,cancellation=cancellation)){
                is ApiResult.Success->try{
                    val parsed=parseSearchPage(result.value,spec,if(globalSearch)"/" else remotePath)
                    runOnUiThread{
                        if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                        val before=remote.size
                        remote=RemotePagination.appendDistinct(remote,parsed.first)
                        remoteTotal=maxOf(remoteTotal,parsed.second)
                        remoteSearchPage=page
                        remoteListingCancellation=null
                        if(remote.size==before){
                            remotePageLoadGate.blockPagination()
                            remoteError=if(LanguageManager.rtl(this))"توقّف التحميل: الصفحة التالية لم تضف عناصر جديدة." else "Loading stopped: the next page added no new items."
                        }else remotePageLoadGate.complete()
                        renderSection()
                    }
                }catch(error:Exception){
                    runOnUiThread{
                        if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                        remoteListingCancellation=null
                        remotePageLoadGate.complete()
                        showError(error)
                    }
                }
                is ApiResult.Failure->runOnUiThread{
                    if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                    remoteListingCancellation=null
                    remotePageLoadGate.complete()
                    remoteError=result.message
                    renderSection()
                }
                ApiResult.Cancelled,ApiResult.Loading->runOnUiThread{
                    if(remoteRequestEpoch.isCurrent(generation)){
                        remoteListingCancellation=null
                        remotePageLoadGate.complete()
                    }
                }
            }
        }.start()
        return
    }
    val page=remoteListingPage+1
    val cancellation=RequestCancellation()
    remoteListingCancellation?.cancel()
    remoteListingCancellation=cancellation
    Thread{
        when(val result=repo.list(remotePath,page,UiKit.pageSize,true,cancellation)){
            is ApiResult.Success->runOnUiThread{
                if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                val before=remote.size
                remote=RemotePagination.appendDistinct(remote,result.value.items.map{RemoteEntry(it.name,it.path,it.isDirectory,it.size,it.modified,it.rawUrl.orEmpty(),it.type,it.hash)})
                remoteListingPage=page
                remoteListingCancellation=null
                remoteTotal=maxOf(remoteTotal,result.value.total)
                if(remote.size==before){
                    remotePageLoadGate.blockPagination()
                    remoteError=if(LanguageManager.rtl(this))"توقّف التحميل: الصفحة التالية لم تضف عناصر جديدة." else "Loading stopped: the next page added no new items."
                }else remotePageLoadGate.complete()
                renderSection()
            }
            is ApiResult.Failure->runOnUiThread{
                if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                remoteListingCancellation=null
                remotePageLoadGate.complete()
                val failure=result.cause?:IllegalStateException(result.message)
                val presentation=RemoteListingFailurePresentationMapper.resolve(failure,LanguageManager.rtl(this))
                connectionState=presentation.state
                remoteError=presentation.message
                renderSection()
            }
            ApiResult.Cancelled,ApiResult.Loading->runOnUiThread{
                if(remoteRequestEpoch.isCurrent(generation)){
                    remoteListingCancellation=null
                    remotePageLoadGate.complete()
                }
            }
        }
    }.start()
}

internal fun MainActivity.loadRemote(url:String,token:String,refresh:Boolean=false){
    remoteRequestEpoch.invalidate()
    remoteListingCancellation?.cancel()
    remoteListingCancellation=null
    remotePageLoadGate.startNewRequest()
    remoteSearchActive=false
    remoteSearchText=""
    localSearchResults=null
    localSearchOffset=0
    remoteListingPage=1
    if(url!=activeUrl||repository==null){
        remotePageLoadGate.complete()
        remoteError=if(LanguageManager.rtl(this))"اتصل بحساب أولاً." else "Connect an account first."
        renderSection()
        return
    }
    val preserveCurrentListing=refresh&&remoteListingAvailable
    if(!preserveCurrentListing)remoteListingAvailable=false
    remoteStale=false
    remoteError=null
    if(!preserveCurrentListing){
        remote.clear()
        remoteTotal=0
    }
    connectionState=ConnectionState.CONNECTING
    renderSection()
    val requestedPath=remotePath
    val repo=repository!!
    val generation=remoteRequestEpoch.begin()
    val cancellation=RequestCancellation()
    remoteListingCancellation=cancellation
    Thread{
        when(val result=repo.list(requestedPath,1,UiKit.pageSize,refresh,cancellation)){
            is ApiResult.Success->runOnUiThread{
                if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                remote=result.value.items.map{RemoteEntry(it.name,it.path,it.isDirectory,it.size,it.modified,it.rawUrl.orEmpty(),it.type,it.hash)}.toMutableList()
                remoteTotal=result.value.total
                directoryWritable=result.value.writable
                sortRemote()
                remoteListingPage=1
                remoteListingAvailable=true
                remoteListingCancellation=null
                remotePageLoadGate.complete()
                remoteStale=result.value.fromStaleCache
                connectionState=if(remoteStale)ConnectionState.OFFLINE else ConnectionState.CONNECTED
                remoteError=if(remoteStale)if(LanguageManager.rtl(this))"تعرض نسخة محفوظة من هذا المجلد." else "Showing a saved copy of this folder." else null
                db.addRecent(activeUrl,requestedPath)
                renderSection()
            }
            is ApiResult.Failure->runOnUiThread{
                if(!remoteRequestEpoch.isCurrent(generation))return@runOnUiThread
                remoteListingCancellation=null
                remotePageLoadGate.complete()
                val failure=result.cause?:IllegalStateException(result.message)
                val presentation=RemoteListingFailurePresentationMapper.resolve(failure,LanguageManager.rtl(this))
                connectionState=presentation.state
                remoteError=if(preserveCurrentListing){
                    if(LanguageManager.rtl(this))"تعذر تحديث القائمة؛ ما زالت القائمة السابقة معروضة. ${presentation.message}" else "Refresh failed; the previous listing remains visible. ${presentation.message}"
                }else presentation.message
                remoteStale=preserveCurrentListing
                AppLog.error("listDirectory",failure)
                renderSection()
            }
            ApiResult.Cancelled,ApiResult.Loading->runOnUiThread{
                if(remoteRequestEpoch.isCurrent(generation)){
                    remoteListingCancellation=null
                    remotePageLoadGate.complete()
                }
            }
        }
    }.start()
}
