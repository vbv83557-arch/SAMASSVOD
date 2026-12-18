package com.samavod.vod

import org.json.JSONArray
import org.json.JSONObject
import android.content.Context

data class BackupSummary(val localFiles:Int,val cloudFiles:Int,val accounts:Int,val folders:Int=0,val createdAt:Long=0,val checksumValid:Boolean?=null,val incremental:Boolean=false)

/**
 * Structural JSON equality for incremental-backup diffing. Comparing
 * `toString()` serialized every baseline and current row (twice per row,
 * plus whole metadata arrays) even when nothing changed; this walks the
 * already-parsed values and allocates nothing for unchanged rows.
 * Semantics match the old string comparison except key order: two objects
 * with the same keys and values in a different order are now equal, which
 * is correct for a diff (the stored content is identical, so no upsert is
 * needed). Absent (null) still differs from an explicit JSON null, and
 * numbers still compare by their textual form (5 != 5.0).
 */
internal fun backupJsonEquals(a:Any?,b:Any?):Boolean{
    if(a===b)return true
    if(a==null||b==null)return false
    return when{
        a is JSONObject&&b is JSONObject->{
            if(a.length()!=b.length())false
            else{
                val keys=a.keys();var equal=true
                while(equal&&keys.hasNext()){val key=keys.next();equal=b.has(key)&&backupJsonEquals(a.opt(key),b.opt(key))}
                equal
            }
        }
        a is JSONArray&&b is JSONArray->a.length()==b.length()&&(0 until a.length()).all{backupJsonEquals(a.opt(it),b.opt(it))}
        a is Number&&b is Number->a.toString()==b.toString()
        else->a==b
    }
}


class BackupManager(private val db:ScanDatabase,private val context:Context?=null,private val baselineWriter:(java.io.File,ByteArray)->java.io.File={file,bytes->AtomicBackupFileWriter.write(file,bytes)}){
    fun export():String=backupJsonWithSha256(exportJson()){sha256(it)}
    /**
     * The full-backup JSON object before its sha256 field is added.
     * Internal incremental paths diff against this object directly
     * instead of serializing the whole backup (up to the 40M-char
     * preview cap) and re-parsing it with JSONObject(export()).
     * The fields those paths read (localFiles, remoteInventories and
     * the metadata keys) are identical, including the privacy-filtered
     * exportableActivitySnapshot; sha256 is not read there, and
     * advanceBaselineAfterIncremental overwrites backupId and the
     * checksum. Number types may differ from a re-parse (Long vs
     * Integer), which the diff already tolerates: backupJsonEquals
     * and metadataCanonical compare numbers by their textual form.
     */
    private fun exportJson():JSONObject{val json=db.exportSnapshot().put("schemaVersion",16).put("appVersion",appVersion()).put("compatibility",JSONObject().put("minReaderSchemaVersion",1).put("maxReaderSchemaVersion",16)).put("backupId",java.util.UUID.randomUUID().toString()).put("scanRuns",db.scanRunSnapshot()).put("fingerprints",db.fingerprintSnapshot()).put("activity",db.exportableActivitySnapshot()).put("appSettings",settingsSnapshot());val cloud=json.optJSONArray("remoteInventories")?:JSONArray();val remoteCount=(0 until cloud.length()).sumOf{cloud.optJSONObject(it)?.optJSONArray("files")?.length()?:0};json.put("recordCounts",JSONObject().put("deviceFiles",json.optJSONArray("localFiles")?.length()?:0).put("accounts",json.optJSONArray("accounts")?.length()?:0).put("remoteEntries",remoteCount).put("favorites",json.optJSONArray("favorites")?.length()?:0).put("recentPaths",json.optJSONArray("recent")?.length()?:0).put("recentFiles",json.optJSONArray("recentFiles")?.length()?:0).put("scanRuns",json.optJSONArray("scanRuns")?.length()?:0).put("fingerprints",json.optJSONArray("fingerprints")?.length()?:0).put("activity",json.optJSONArray("activity")?.length()?:0));return json}
    fun exportEncrypted(password:String):String=encryptBackup(export(),password)
    fun encryptBackup(raw:String,password:String):String{
        preview(raw)
        return BackupEncryption.encrypt(raw,password,appVersion())
    }
    fun isEncryptedBackup(raw:String):Boolean=BackupEncryption.isEncrypted(raw)
    fun decryptEncryptedBackup(raw:String,password:String):String=BackupEncryption.decrypt(raw,password)
    fun previewEncrypted(raw:String,password:String):BackupSummary=preview(decryptEncryptedBackup(raw,password))
    fun restoreEncrypted(raw:String,password:String,groups:Set<String> = setOf("device","accounts","cloud","favorites","paths","saved","scan","activity","settings")):BackupSummary=
        restore(decryptEncryptedBackup(raw,password),groups)

    /** Creates a real inventory delta against the last persisted full/delta baseline. */
    fun exportIncremental(since:Long):String{
        val baseline=loadBaseline() ?: throw IllegalStateException("Create and save a Full Backup first; incremental backup requires a verified baseline.")
        val baselineId=baseline.optString("backupId").takeIf{it.isNotBlank()} ?: throw IllegalStateException("Baseline backup has no backupId")
        require(baseline.optString("format")=="samavod-library-backup") { "The local incremental baseline is not a Full Backup snapshot" }
        val current=exportJson()
        val localBefore=objectArrayByKey(baseline.optJSONArray("localFiles"),"uri",::localUriKey)
        val localNow=objectArrayByKey(current.optJSONArray("localFiles"),"uri",::localUriKey)
        val localUpserts=JSONArray();localNow.forEach{(key,value)->if(!sameRow(localBefore[key],value,"uri",::localUriKey))localUpserts.put(value)}
        val localDeletes=JSONArray();localBefore.keys.filter{it !in localNow}.sorted().forEach{localDeletes.put(it)}
        val remoteBefore=remoteByAccount(baseline.optJSONArray("remoteInventories"));val remoteNow=remoteByAccount(current.optJSONArray("remoteInventories"))
        val remoteUpserts=JSONArray();remoteNow.forEach{(account,items)->val old=remoteBefore[account].orEmpty();val changed=JSONArray();items.forEach{(path,item)->if(!sameRow(old[path],item,"path",RemoteInventoryPolicy::canonicalPath))changed.put(item)};if(changed.length()>0)remoteUpserts.put(JSONObject().put("accountUrl",account).put("files",changed))}
        val remoteDeletes=JSONArray();remoteBefore.forEach{(account,items)->items.keys.filter{it !in remoteNow[account].orEmpty()}.sorted().forEach{path->remoteDeletes.put(JSONObject().put("accountUrl",account).put("path",path))}}
        val metadata=JSONObject();listOf("accounts","favorites","recent","recentFiles","savedBatchCommands","automationRules","automationRuleItemResults","batchWorkflows","scanRuns","fingerprints","activity","appSettings").forEach{key->if(current.has(key))metadata.put(key,current.opt(key))}
        val delta=JSONObject().put("format","samavod-library-backup-incremental").put("schemaVersion",16).put("appVersion",appVersion()).put("compatibility",JSONObject().put("minReaderSchemaVersion",1).put("maxReaderSchemaVersion",16)).put("backupId",java.util.UUID.randomUUID().toString()).put("baseBackupId",baselineId).put("since",since).put("createdAt",System.currentTimeMillis()).put("delta",JSONObject().put("localUpserts",localUpserts).put("localDeletes",localDeletes).put("remoteUpserts",remoteUpserts).put("remoteDeletes",remoteDeletes)).put("metadata",metadata)
        delta.put("recordCounts",JSONObject().put("localUpserts",localUpserts.length()).put("localDeletes",localDeletes.length()).put("remoteUpserts",(0 until remoteUpserts.length()).sumOf{remoteUpserts.optJSONObject(it)?.optJSONArray("files")?.length()?:0}).put("remoteDeletes",remoteDeletes.length()))
        return backupJsonWithSha256(delta){sha256(it)}
    }
    private fun matchesBaselineState(base:JSONObject,current:JSONObject):Boolean{val baseLocal=objectArrayByKey(base.optJSONArray("localFiles"),"uri",::localUriKey);val nowLocal=objectArrayByKey(current.optJSONArray("localFiles"),"uri",::localUriKey);if(baseLocal.keys!=nowLocal.keys||baseLocal.any{(k,v)->!sameRow(v,nowLocal[k],"uri",::localUriKey)})return false;val baseRemote=remoteByAccount(base.optJSONArray("remoteInventories"));val nowRemote=remoteByAccount(current.optJSONArray("remoteInventories"));if(baseRemote.keys!=nowRemote.keys||baseRemote.any{(account,rows)->rows.keys!=nowRemote[account]?.keys||rows.any{(path,item)->!sameRow(item,nowRemote[account]?.get(path),"path",RemoteInventoryPolicy::canonicalPath)}})return false;for(key in listOf("accounts","favorites","recent","recentFiles","savedBatchCommands","automationRules","automationRuleItemResults","batchWorkflows","scanRuns","fingerprints","activity","appSettings")){if(metadataCanonical(base.opt(key))!=metadataCanonical(current.opt(key)))return false};return true}
    // The metadata arrays carry the same identities as the inventory
    // rows above, so a baseline spelled by an older build -- account
    // "HTTPS://LIST.EXAMPLE:443/" in accounts/favorites/recent/rules,
    // favorite path "//Movies//Series/", rule target "//Movies/" --
    // is the same library, not a different one. Literal JSON text
    // also made object key order (appSettings written by another
    // build) a mismatch. Canonical form sorts object keys and
    // normalises only identity fields (account/url, path/itemPath,
    // rule target/pathPrefix, uri); every other value, and array
    // order (rule priority, recent recency), must still match.
    private fun metadataCanonical(value:Any?):String=when(value){
        null,JSONObject.NULL->"null"
        is JSONObject->value.keys().asSequence().sorted().joinToString(",","{","}"){key->JSONObject.quote(key)+":"+metadataCanonicalField(key,value.opt(key))}
        is JSONArray->(0 until value.length()).joinToString(",","[","]"){metadataCanonical(value.opt(it))}
        is String->JSONObject.quote(value)
        else->value.toString()
    }
    private fun metadataCanonicalField(key:String,value:Any?):String{
        if(value !is String)return metadataCanonical(value)
        val identity=when(key){
            "account","accountUrl","url"->AccountTokenKey.normalize(value)
            "path","itemPath"->RemoteInventoryPolicy.canonicalPath(value)
            // Rule paths keep a relative spelling relative (the rule
            // engine preserves it as written); only absolute twin
            // spellings collapse.
            "target","pathPrefix"->value.trim().let{if(it.startsWith("/"))RemoteInventoryPolicy.canonicalPath(it) else it}
            "uri"->localUriKey(value)
            else->value
        }
        return JSONObject.quote(identity)
    }
    // Incremental identity is the same identity the live tables use:
    // a baseline written before canonicalisation (or restored from an
    // older full backup) can spell one local file with a padded uri,
    // one account as "https://EXAMPLE.com:443/" and one remote file
    // as "//Movies//a.mkv/", while the current export spells all
    // three canonically. Literal keys made that same library look
    // changed: the delta re-upserted and re-deleted every such row,
    // twin account groups overwrote each other whole, and
    // matchesBaselineState rejected the incremental restore as a
    // different library. Keys are canonical here, twin groups merge,
    // the first twin row wins, and row comparison normalises only
    // the identity field -- every other field must still match.
    private fun localUriKey(uri:String):String=uri.trim()
    private fun sameRow(before:JSONObject?,now:JSONObject?,key:String,identity:(String)->String):Boolean{
        if(before==null||now==null)return before==now
        fun normalised(row:JSONObject):JSONObject=JSONObject(row.toString()).put(key,identity(row.optString(key)))
        return backupJsonEquals(normalised(before),normalised(now))
    }
    private fun objectArrayByKey(array:JSONArray?,key:String,identity:(String)->String):Map<String,JSONObject>{val out=linkedMapOf<String,JSONObject>();if(array!=null)for(i in 0 until array.length()){val obj=array.optJSONObject(i)?:continue;val id=identity(obj.optString(key));if(id.isNotBlank()&&id !in out)out[id]=obj};return out}
    private fun remoteByAccount(array:JSONArray?):Map<String,Map<String,JSONObject>>{val out=linkedMapOf<String,MutableMap<String,JSONObject>>();if(array!=null)for(i in 0 until array.length()){val group=array.optJSONObject(i)?:continue;val account=AccountTokenKey.normalize(group.optString("accountUrl"));if(account.isBlank())continue;val rows=out.getOrPut(account){linkedMapOf()};objectArrayByKey(group.optJSONArray("files"),"path",RemoteInventoryPolicy::canonicalPath).forEach{(path,item)->if(path !in rows)rows[path]=item}};return out}
    private fun baselineFile()=context?.let{java.io.File(it.noBackupFilesDir,"samavod-incremental-baseline.json")}
    private fun loadBaseline():JSONObject?=try{val current=baselineFile();val legacy=context?.let{java.io.File(it.filesDir,"samavod-incremental-baseline.json")};val source=current?.takeIf{it.isFile&&it.length()>0}?:legacy?.takeIf{it.isFile&&it.length()>0};val raw=source?.readText(Charsets.UTF_8);if(source!=null&&current!=null&&source!=current){baselineWriter(current,raw!!.toByteArray(Charsets.UTF_8));source.delete()};raw?.let{JSONObject(it)}}catch(_:Exception){null}
    private fun clearBaseline(){baselineFile()?.delete()}
    /** Persist only after a full backup has been saved/restored successfully. */
    fun rememberFullBaseline(raw:String){val json=JSONObject(raw);require(json.optString("format")=="samavod-library-backup"){"Only a Full Backup can establish a baseline"};preview(raw);rememberValidatedFullBaseline(raw)}
    // Baseline write for a raw backup the caller already ran through preview()
    // (full restore): same bytes to the same file, without parsing and
    // integrity-checking the whole backup again.
    private fun rememberValidatedFullBaseline(raw:String){val file=baselineFile()?:return;baselineWriter(file,raw.toByteArray(Charsets.UTF_8))}
    /** Promote the successfully saved delta to the next chain point. */
    fun advanceBaselineAfterIncremental(raw:String){preview(raw);val delta=JSONObject(raw);val old=loadBaseline()?:throw IllegalStateException("Baseline missing");require(delta.optString("baseBackupId")==old.optString("backupId")){"Incremental base changed before save"};val full=exportJson();full.put("backupId",delta.optString("backupId"));rememberFullBaseline(backupJsonWithSha256(full){sha256(it)})}
    private fun applyIncremental(raw:String,groups:Set<String>):BackupSummary{
        val delta=JSONObject(raw)
        val baseline=loadBaseline()?:throw IllegalStateException("Full baseline is missing. Restore the base Full Backup first.")
        require(delta.optString("baseBackupId")==baseline.optString("backupId")){"Incremental chain mismatch: expected base ${baseline.optString("backupId")}, got ${delta.optString("baseBackupId")}"}
        require(matchesBaselineState(baseline,exportJson())){"Current library does not match this incremental base. Restore the matching Full/previous delta chain first."}
        val safety=export()
        val accountSafety=if("accounts" in groups)db.accountRestoreSnapshot() else emptyList()
        val oldBaseline=baseline.toString(2)
        val d=delta.optJSONObject("delta")?:throw IllegalStateException("Incremental payload is missing")
        var insertedAccountIds=emptySet<Long>()
        try{
            if("device" in groups){
                // P0-04: collect the delta rows first (same order, same
                // blank-uri skip) and write them with compiled statements
                // instead of one ContentValues/SQL build per row.
                val deletes=d.optJSONArray("localDeletes")?:JSONArray()
                db.removeAll((0 until deletes.length()).map{deletes.optString(it)})
                val up=d.optJSONArray("localUpserts")?:JSONArray()
                val upserts=mutableListOf<MediaItem>()
                for(i in 0 until up.length()){
                    val item=up.optJSONObject(i)?:continue
                    val uri=item.optString("uri")
                    if(uri.isNotBlank())upserts+=MediaItem(0L,item.optString("name"),uri,item.optLong("size"),item.optString("mime","application/octet-stream"),item.optLong("modified"),item.optString("hash"))
                }
                db.putAll(upserts)
            }
            if("cloud" in groups){
                val deletes=d.optJSONArray("remoteDeletes")?:JSONArray()
                val remoteDeletes=mutableListOf<Pair<String,String>>()
                for(i in 0 until deletes.length()){
                    val item=deletes.optJSONObject(i)?:continue
                    remoteDeletes+=item.optString("accountUrl") to item.optString("path")
                }
                db.removeRemoteInventoryAll(remoteDeletes)
                val up=d.optJSONArray("remoteUpserts")?:JSONArray()
                for(i in 0 until up.length()){
                    val group=up.optJSONObject(i)?:continue
                    val account=group.optString("accountUrl")
                    val rows=group.optJSONArray("files")?:JSONArray()
                    val items=mutableListOf<FileItem>()
                    for(j in 0 until rows.length()){
                        val item=rows.optJSONObject(j)?:continue
                        items+=FileItem(item.optString("name"),item.optString("path"),item.optBoolean("directory"),item.optLong("size"),item.optString("modified"),hash=item.optString("hash"))
                    }
                    if(account.isNotBlank())db.saveRemoteInventory(account,items)
                }
            }
            val metadata=delta.optJSONObject("metadata")?:JSONObject()
            insertedAccountIds=db.replaceBackupCollections(metadata,groups)
            if("settings" in groups)restoreSettings(metadata.toString())
            advanceBaselineAfterIncremental(raw)
            return preview(raw)
        }catch(failure:Exception){
            try{db.restoreSnapshotReplacing(JSONObject(safety),groups)}catch(rollback:Exception){failure.addSuppressed(rollback)}
            if("accounts" in groups){
                try{db.rollbackRestoredAccounts(accountSafety,insertedAccountIds)}catch(rollback:Exception){failure.addSuppressed(rollback)}
            }
            if("settings" in groups){
                try{restoreSettings(safety)}catch(rollback:Exception){failure.addSuppressed(rollback)}
            }
            try{rememberFullBaseline(oldBaseline)}catch(rollback:Exception){failure.addSuppressed(rollback)}
            throw IllegalStateException("Incremental restore failed; rollback was attempted from the Pre-Restore snapshot.",failure)
        }
    }
    fun preview(raw:String):BackupSummary=previewParsed(raw).second
    // One parse for preview + restore: restore reuses this object instead of
    // re-parsing the raw backup (up to the 40,000,000-char cap) for the
    // snapshot, the settings and the baseline validation. The sha256 field
    // preview removes for its integrity check is put back, so the returned
    // object carries exactly the fields a fresh parse would.
    private fun previewParsed(raw:String):Pair<JSONObject,BackupSummary>{require(raw.length<=40_000_000){"Backup is too large"};val json=JSONObject(raw);val fmt=json.optString("format");require(fmt=="samavod-library-backup"||fmt=="samavod-library-backup-incremental"){"This is not a SAMAVOD backup"};require(json.optInt("schemaVersion",1) in 1..16){"Backup was created by an unsupported app schema version"};val compatibility=json.optJSONObject("compatibility");if(compatibility!=null){val minReader=compatibility.optInt("minReaderSchemaVersion",1);val maxReader=compatibility.optInt("maxReaderSchemaVersion",Int.MAX_VALUE);require(minReader in 1..16&&maxReader>=16&&maxReader>=minReader){"Backup is not compatible with this reader version"}};val expected=json.optString("sha256").takeIf{it.isNotBlank()};val valid=if(expected==null)null else {json.remove("sha256");expected.equals(sha256(json.toString(2)),true)};require(valid!=false){"Backup integrity check failed"};if(expected!=null)json.put("sha256",expected);val local=json.optJSONArray("localFiles")?:JSONArray();val clouds=json.optJSONArray("remoteInventories")?:JSONArray();val (cloudCount,cloudFolders)=backupRemoteCounts(clouds);if(fmt=="samavod-library-backup"){json.optJSONObject("recordCounts")?.let{counts->require(counts.optInt("deviceFiles",local.length())==local.length()&&counts.optInt("accounts",json.optJSONArray("accounts")?.length()?:0)==(json.optJSONArray("accounts")?.length()?:0)&&counts.optInt("remoteEntries",cloudCount)==cloudCount&&counts.optInt("favorites",json.optJSONArray("favorites")?.length()?:0)==(json.optJSONArray("favorites")?.length()?:0)&&counts.optInt("recentPaths",json.optJSONArray("recent")?.length()?:0)==(json.optJSONArray("recent")?.length()?:0)&&counts.optInt("recentFiles",json.optJSONArray("recentFiles")?.length()?:0)==(json.optJSONArray("recentFiles")?.length()?:0)&&counts.optInt("scanRuns",json.optJSONArray("scanRuns")?.length()?:0)==(json.optJSONArray("scanRuns")?.length()?:0)&&counts.optInt("fingerprints",json.optJSONArray("fingerprints")?.length()?:0)==(json.optJSONArray("fingerprints")?.length()?:0)&&counts.optInt("activity",json.optJSONArray("activity")?.length()?:0)==(json.optJSONArray("activity")?.length()?:0)){"Backup record counts do not match the manifest"}}};val incremental=fmt=="samavod-library-backup-incremental";if(incremental){require(expected!=null&&json.optString("baseBackupId").isNotBlank()){"Incremental backup must include SHA-256 and Base Backup ID"};require(json.optJSONObject("recordCounts")!=null){"Incremental manifest is missing"};val d=json.optJSONObject("delta")?:throw IllegalArgumentException("Incremental payload is missing");val lu=d.optJSONArray("localUpserts")?:JSONArray();val ld=d.optJSONArray("localDeletes")?:JSONArray();val ru=d.optJSONArray("remoteUpserts")?:JSONArray();val rd=d.optJSONArray("remoteDeletes")?:JSONArray();val (remoteUpsertCount,remoteUpsertFolders)=backupRemoteCounts(ru);json.optJSONObject("recordCounts")?.let{counts->require(counts.optInt("localUpserts",lu.length())==lu.length()&&counts.optInt("localDeletes",ld.length())==ld.length()&&counts.optInt("remoteUpserts",remoteUpsertCount)==remoteUpsertCount&&counts.optInt("remoteDeletes",rd.length())==rd.length()){"Incremental record counts do not match manifest"}};val folderCount=remoteUpsertFolders;val meta=json.optJSONObject("metadata")?:JSONObject();return json to BackupSummary(lu.length()+ld.length(),remoteUpsertCount+rd.length(),meta.optJSONArray("accounts")?.length()?:0,folderCount,json.optLong("createdAt"),valid,true)};val folders=cloudFolders;return json to BackupSummary(local.length(),cloudCount,json.optJSONArray("accounts")?.length()?:0,folders,json.optLong("createdAt"),valid,false)}
    fun restore(raw:String,groups:Set<String> = setOf("device","accounts","cloud","favorites","paths","saved","scan","activity","settings")):BackupSummary{
        val (json,summary)=previewParsed(raw)
        require(db.resumableScan()==null){"Pause or cancel the active scan before restoring a backup."}
        val safety=export()
        val accountSafety=if("accounts" in groups)db.accountRestoreSnapshot() else emptyList()
        val priorBaseline=loadBaseline()?.toString(2)
        context?.let{app->
            val bytes=safety.toByteArray(Charsets.UTF_8)
            val file=java.io.File(app.noBackupFilesDir,"samavod-pre-restore-${System.currentTimeMillis()}.json")
            // The Pre-Restore snapshot is the rollback source: write it atomically so an
            // interrupted write can never leave a truncated safety file behind.
            AtomicBackupFileWriter.write(file,bytes)
            val saved=JSONObject(safety)
            db.recordBackup(saved.optString("backupId",java.util.UUID.randomUUID().toString()),saved.optLong("createdAt",System.currentTimeMillis()),bytes.size.toLong(),saved.optString("sha256"),file.absolutePath,"PreRestore")
        }
        if(summary.incremental){
            require(groups.containsAll(setOf("device","cloud","accounts","favorites","paths","saved","scan","activity","settings"))){"Incremental restore requires selecting all inventory and metadata groups together; use a Full Backup for selective restore."}
            return applyIncremental(raw,groups)
        }
        var insertedAccountIds=emptySet<Long>()
        try{
            insertedAccountIds=db.restoreSnapshotReplacing(json,groups)
            if("settings" in groups)restoreSettings(json)
            if(groups.containsAll(setOf("device","accounts","cloud","favorites","paths","saved","scan","activity","settings")))rememberValidatedFullBaseline(raw)
            return summary
        }catch(failure:Exception){
            try{db.restoreSnapshotReplacing(JSONObject(safety),groups)}catch(rollback:Exception){failure.addSuppressed(rollback)}
            if("accounts" in groups){
                try{db.rollbackRestoredAccounts(accountSafety,insertedAccountIds)}catch(rollback:Exception){failure.addSuppressed(rollback)}
            }
            if("settings" in groups){
                try{restoreSettings(safety)}catch(rollback:Exception){failure.addSuppressed(rollback)}
            }
            try{if(priorBaseline!=null)rememberFullBaseline(priorBaseline)else clearBaseline()}catch(rollback:Exception){failure.addSuppressed(rollback)}
            throw IllegalStateException("Restore failed; rollback to the Pre-Restore snapshot was attempted.",failure)
        }
    }
    private fun appVersion():String=context?.let{app->runCatching{app.packageManager.getPackageInfo(app.packageName,0).versionName}.getOrNull()}?: "unknown"
    private fun settingsSnapshot():JSONObject{
        val values=context?.getSharedPreferences(SettingsRepository.PREFS_NAME,Context.MODE_PRIVATE)?.all?:emptyMap()
        val keys=setOf(
            "dark","theme_mode","language","text_scale","icon_scale","page_size","animations",
            "high_contrast","file_grid_view","file_sort_order","file_sort_descending",
            "show_file_size","show_file_modified","operation_notifications",
            "file_date_format","file_folders_first","cache_enabled","cache_ttl_minutes",
            "download_network_policy","operation_notification_progress",
            "operation_notification_completion","operation_notification_failure",
            "recent_history_enabled","diagnostic_logging_enabled","confirm_before_delete",
            "auto_backup_after_full",BackupScheduler.PREF_INTERVAL,
        )
        return JSONObject().apply{keys.forEach{key->values[key]?.let{put(key,it)}}}
    }
    private fun restoreSettings(raw:String)=restoreSettings(JSONObject(raw))
    private fun restoreSettings(root:JSONObject){
        val app=context?:return
        val values=root.optJSONObject("appSettings")?:return
        val prefs=app.getSharedPreferences(SettingsRepository.PREFS_NAME,Context.MODE_PRIVATE)
        val editor=prefs.edit()
        // A restore writes preferences directly, bypassing the privacy toggles:
        // an explicitly restored "off" must also clear what is already recorded.
        val privacyClear=RestoredPrivacyClearPolicy.decide(
            recentHistoryRestored=if(values.has(SettingsRepository.KEY_RECENT_HISTORY_ENABLED)&&!values.isNull(SettingsRepository.KEY_RECENT_HISTORY_ENABLED))values.optBoolean(SettingsRepository.KEY_RECENT_HISTORY_ENABLED,true) else null,
            diagnosticLoggingRestored=if(values.has(SettingsRepository.KEY_DIAGNOSTIC_LOGGING_ENABLED)&&!values.isNull(SettingsRepository.KEY_DIAGNOSTIC_LOGGING_ENABLED))values.optBoolean(SettingsRepository.KEY_DIAGNOSTIC_LOGGING_ENABLED,true) else null,
        )
        // Strict JSON types only: optBoolean/optInt coerce wrong types
        // (e.g. "confirm_before_delete":0 or "yes") to false/0, silently
        // disabling delete confirmation or the cache. A wrong-typed value
        // reads as the repository default for that key.
        fun bool(key:String)=SettingsRestoreValuePolicy.booleanValue(values.opt(key))
        fun str(key:String)=SettingsRestoreValuePolicy.stringValue(values.opt(key))
        fun int(key:String)=SettingsRestoreValuePolicy.intValue(values.opt(key))
        fun dbl(key:String)=SettingsRestoreValuePolicy.doubleValue(values.opt(key))
        fun lng(key:String)=SettingsRestoreValuePolicy.longValue(values.opt(key))
        // Backups own only this explicit whitelist. Missing keys are removed so that
        // legacy backups restore repository defaults and rollback is exact.
        val keys=setOf(
            "dark","theme_mode","language","text_scale","icon_scale","page_size","animations",
            "high_contrast","file_grid_view","file_sort_order","file_sort_descending",
            "show_file_size","show_file_modified","operation_notifications",
            "file_date_format","file_folders_first","cache_enabled","cache_ttl_minutes",
            "download_network_policy","operation_notification_progress",
            "operation_notification_completion","operation_notification_failure",
            "recent_history_enabled","diagnostic_logging_enabled","confirm_before_delete",
            "auto_backup_after_full",BackupScheduler.PREF_INTERVAL,
        )
        keys.forEach{key->if(!values.has(key)||values.isNull(key))editor.remove(key)}
        bool("dark")?.let{editor.putBoolean("dark",it)}
        if((values.has("theme_mode")&&!values.isNull("theme_mode"))||values.has("dark")){
            editor.putString(
                SettingsRepository.KEY_THEME_MODE,
                ThemeMode.parse(str("theme_mode"),(bool("dark")?:true)).storedValue,
            )
        }
        if(values.has("language")&&!values.isNull("language"))editor.putString(SettingsRepository.KEY_LANGUAGE,SettingsPolicy.language((str("language")?:"")))
        if(values.has("text_scale")&&!values.isNull("text_scale"))editor.putFloat(SettingsRepository.KEY_TEXT_SCALE,SettingsPolicy.textScale((dbl("text_scale")?:1.0).toFloat()))
        if(values.has("icon_scale")&&!values.isNull("icon_scale"))editor.putFloat(SettingsRepository.KEY_ICON_SCALE,SettingsPolicy.iconScale((dbl("icon_scale")?:1.0).toFloat()))
        if(values.has("page_size")&&!values.isNull("page_size"))editor.putInt(SettingsRepository.KEY_PAGE_SIZE,SettingsPolicy.pageSize((int("page_size")?:100)))
        if(values.has("animations")&&!values.isNull("animations"))editor.putBoolean(SettingsRepository.KEY_ANIMATIONS,(bool("animations")?:true))
        if(values.has("high_contrast")&&!values.isNull("high_contrast"))editor.putBoolean(SettingsRepository.KEY_HIGH_CONTRAST,(bool("high_contrast")?:false))
        if(values.has("file_grid_view")&&!values.isNull("file_grid_view"))editor.putBoolean(SettingsRepository.KEY_GRID_VIEW,(bool("file_grid_view")?:false))
        if(values.has("file_sort_order")&&!values.isNull("file_sort_order"))editor.putString(SettingsRepository.KEY_SORT_ORDER,SettingsPolicy.sortOrder((str("file_sort_order")?:"")))
        if(values.has("file_sort_descending")&&!values.isNull("file_sort_descending"))editor.putBoolean(SettingsRepository.KEY_SORT_DESCENDING,(bool("file_sort_descending")?:false))
        if(values.has("show_file_size")&&!values.isNull("show_file_size"))editor.putBoolean(SettingsRepository.KEY_SHOW_FILE_SIZE,(bool("show_file_size")?:true))
        if(values.has("show_file_modified")&&!values.isNull("show_file_modified"))editor.putBoolean(SettingsRepository.KEY_SHOW_FILE_MODIFIED,(bool("show_file_modified")?:true))
        if(values.has("operation_notifications")&&!values.isNull("operation_notifications"))editor.putBoolean(SettingsRepository.KEY_OPERATION_NOTIFICATIONS,(bool("operation_notifications")?:false))
        if(values.has("file_date_format")&&!values.isNull("file_date_format"))editor.putString(SettingsRepository.KEY_DATE_FORMAT,SettingsPolicy.dateFormat((str("file_date_format")?:"")).storedValue)
        if(values.has("file_folders_first")&&!values.isNull("file_folders_first"))editor.putBoolean(SettingsRepository.KEY_FOLDERS_FIRST,(bool("file_folders_first")?:true))
        if(values.has("cache_enabled")&&!values.isNull("cache_enabled"))editor.putBoolean(SettingsRepository.KEY_CACHE_ENABLED,(bool("cache_enabled")?:true))
        if(values.has("cache_ttl_minutes")&&!values.isNull("cache_ttl_minutes"))editor.putInt(SettingsRepository.KEY_CACHE_TTL_MINUTES,SettingsPolicy.cacheTtlMinutes((int("cache_ttl_minutes")?:SettingsPolicy.DEFAULT_CACHE_TTL_MINUTES)))
        if(values.has("download_network_policy")&&!values.isNull("download_network_policy"))editor.putString(SettingsRepository.KEY_DOWNLOAD_NETWORK_POLICY,SettingsPolicy.downloadNetworkPolicy((str("download_network_policy")?:"")).storedValue)
        if(values.has("operation_notification_progress")&&!values.isNull("operation_notification_progress"))editor.putBoolean(SettingsRepository.KEY_OPERATION_NOTIFICATION_PROGRESS,(bool("operation_notification_progress")?:true))
        if(values.has("operation_notification_completion")&&!values.isNull("operation_notification_completion"))editor.putBoolean(SettingsRepository.KEY_OPERATION_NOTIFICATION_COMPLETION,(bool("operation_notification_completion")?:true))
        if(values.has("operation_notification_failure")&&!values.isNull("operation_notification_failure"))editor.putBoolean(SettingsRepository.KEY_OPERATION_NOTIFICATION_FAILURE,(bool("operation_notification_failure")?:true))
        if(values.has("recent_history_enabled")&&!values.isNull("recent_history_enabled"))editor.putBoolean(SettingsRepository.KEY_RECENT_HISTORY_ENABLED,(bool("recent_history_enabled")?:true))
        if(values.has("diagnostic_logging_enabled")&&!values.isNull("diagnostic_logging_enabled"))editor.putBoolean(SettingsRepository.KEY_DIAGNOSTIC_LOGGING_ENABLED,(bool("diagnostic_logging_enabled")?:true))
        if(values.has("confirm_before_delete")&&!values.isNull("confirm_before_delete"))editor.putBoolean(SettingsRepository.KEY_CONFIRM_BEFORE_DELETE,(bool("confirm_before_delete")?:true))
        if(values.has("auto_backup_after_full")&&!values.isNull("auto_backup_after_full"))editor.putBoolean("auto_backup_after_full",(bool("auto_backup_after_full")?:false))
        if(values.has(BackupScheduler.PREF_INTERVAL)&&!values.isNull(BackupScheduler.PREF_INTERVAL)){
            val interval=SettingsPolicy.scheduledBackupIntervalMillis((lng(BackupScheduler.PREF_INTERVAL)?:0L))
            editor.putLong(BackupScheduler.PREF_INTERVAL,interval)
        }
        if(!editor.commit())throw IllegalStateException("Unable to persist restored application settings")
        if(privacyClear.clearRecentHistory)db.clearRecentHistory()
        if(privacyClear.clearDiagnosticLogs)db.clearLogs()
        // Restored schedule must replace/cancel the registered job, not only fill a missing one.
        BackupScheduler.resync(app)
    }
    private fun sha256(value:String)=backupSha256Hex(value)
}

/**
 * SHA-256 hex of [value] without materialising its whole UTF-8 byte array.
 * Backup JSON can reach the 40,000,000-char preview cap, so the old
 * `value.toByteArray(UTF_8)` doubled peak memory on every export, preview
 * integrity check and baseline advance. Encoding in bounded chunks yields
 * byte-identical input to the digest as long as a surrogate pair is never
 * split across chunks, so stored checksums stay valid.
 */
internal fun backupSha256Hex(value:String):String {
    val digest=java.security.MessageDigest.getInstance("SHA-256")
    var start=0
    while(start<value.length) {
        var end=minOf(start+8192,value.length)
        if(end<value.length && value[end-1].isHighSurrogate() && value[end].isLowSurrogate()) end--
        digest.update(value.substring(start,end).toByteArray(Charsets.UTF_8))
        start=end
    }
    val hex="0123456789abcdef"
    val out=StringBuilder(64)
    for(byte in digest.digest()) {
        val bits=byte.toInt() and 0xFF
        out.append(hex[bits ushr 4]).append(hex[bits and 0x0F])
    }
    return out.toString()
}

/**
 * Serializes [json] once and appends its SHA-256 as the last field.
 * The old code ran `toString(2)` twice on the whole backup (once to hash,
 * once to return) -- up to the 40,000,000-char preview cap, on every full
 * export, incremental export and baseline advance. `JSONObject.toString(2)`
 * ends a non-empty object with "\n}" and separates fields with ",\n  ",
 * and the checksum was always inserted last (advanceBaselineAfterIncremental
 * removed and re-put it, which also lands last), so splicing the field into
 * the single serialization is byte-identical to the old second
 * serialization; previewParsed removes the field and re-serializes to
 * verify, which reproduces the hashed body exactly. Any unexpected shape
 * falls back to the old put-and-serialize path. The hex digest needs no
 * JSON escaping. Note [json] itself is not mutated; no caller relied on
 * that.
 */
internal fun backupJsonWithSha256(json:JSONObject,sha256:(String)->String):String {
    val body=json.toString(2)
    val hash=sha256(body)
    return when {
        body=="{}" -> "{\n  \"sha256\": \"$hash\"\n}"
        body.endsWith("\n}") -> body.dropLast(2)+",\n  \"sha256\": \"$hash\"\n}"
        else -> { json.put("sha256",hash); json.toString(2) }
    }
}

/**
 * Counts remote rows and folders in one pass.
 *
 * [BackupManager.preview] previously walked every remote row twice: once
 * to total the files per account group and again, row by row, to count
 * the folders. For a large library backup (preview accepts up to 40 MB)
 * that is two full scans with an `optJSONObject` per row. This returns
 * exactly the same pair: groups that are not objects or have no `files`
 * array contribute zero, non-object rows count as files but never as
 * folders, and a row is a folder only when `optBoolean("directory")`
 * is true.
 */
internal fun backupRemoteCounts(groups: JSONArray): Pair<Int, Int> {
    var files = 0
    var folders = 0
    for (i in 0 until groups.length()) {
        val rows = groups.optJSONObject(i)?.optJSONArray("files") ?: continue
        files += rows.length()
        for (j in 0 until rows.length()) {
            if (rows.optJSONObject(j)?.optBoolean("directory") == true) folders++
        }
    }
    return files to folders
}
