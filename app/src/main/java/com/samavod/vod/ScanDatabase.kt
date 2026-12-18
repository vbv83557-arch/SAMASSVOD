package com.samavod.vod

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.sqlite.transaction
import org.json.JSONArray
import org.json.JSONObject

data class MediaItem(val id: Long, val name: String, val uri: String, val size: Long, val mime: String, val modified: Long, val hash: String, val selected: Boolean = false)
data class LibraryTotals(val totalFiles:Int,val totalBytes:Long,val videos:Int,val audio:Int)
data class FavoriteEntry(val account:String,val path:String,val label:String,val kind:String,val addedAt:Long=0L)
data class RecentFileEntry(val account:String,val path:String,val opened:Long,val label:String,val kind:String)
data class AutomationRuleItemResult(val ruleId:Long,val operationId:Long,val itemPath:String,val status:String,val error:String,val updatedAt:Long)
data class InventoryDiff(val added:Int=0,val modified:Int=0,val deleted:Int=0)
data class RemoteScanPageCursor(val activePath:String,val nextPage:Int,val total:Int,val firstPageFingerprint:String)
data class ResumableScan(val id:Long,val account:String,val mode:String,val root:String,val activePath:String,val status:String,val count:Int)
data class AccountRestoreState(
    val url:String,
    val token:String?,
    val path:String?,
    val synced:Int,
    val accountName:String,
    val tier:String,
    val protected:Int,
    val active:Int,
)

class ScanDatabase(c: Context) : SQLiteOpenHelper(c, "samavod.db", null, 26) {
    private val appContext: Context = c.applicationContext

    // Prompt 16 recent-history setting: when off, newly opened files and
    // locations are not recorded. Existing rows are kept (clearing stays an
    // explicit user action) and backup restore writes rows directly, so an
    // explicit restore is never silently dropped by this gate.
    private fun recentHistoryEnabled(): Boolean =
        SettingsRepository(appContext).read().recentHistoryEnabled
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE media(id INTEGER PRIMARY KEY, name TEXT, uri TEXT UNIQUE, size INTEGER, mime TEXT, modified INTEGER, hash TEXT, scanned INTEGER)")
        db.execSQL("CREATE TABLE operations(id INTEGER PRIMARY KEY, action TEXT, detail TEXT, time INTEGER)")
        db.execSQL("CREATE TABLE sources(id INTEGER PRIMARY KEY, url TEXT UNIQUE, token TEXT, path TEXT, synced INTEGER, account_name TEXT NOT NULL DEFAULT '', tier TEXT NOT NULL DEFAULT 'FULL', protected INTEGER NOT NULL DEFAULT 0, active INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE TABLE favorites(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, label TEXT NOT NULL, kind TEXT NOT NULL, added_at INTEGER NOT NULL DEFAULT 0, UNIQUE(account_url,path))")
        db.execSQL("CREATE TABLE recent_locations(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, opened INTEGER NOT NULL, UNIQUE(account_url,path))")
        db.execSQL("CREATE TABLE recent_files(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, opened INTEGER NOT NULL, label TEXT NOT NULL DEFAULT '', kind TEXT NOT NULL DEFAULT 'file', UNIQUE(account_url,path))")
        db.execSQL("CREATE TABLE operation_queue(id INTEGER PRIMARY KEY, type TEXT, source TEXT, target TEXT, total INTEGER, completed INTEGER, status TEXT, error TEXT, created INTEGER, updated INTEGER, resume_payload TEXT NOT NULL DEFAULT '', account_scope_known INTEGER NOT NULL DEFAULT 1)");db.execSQL("CREATE TABLE operation_accounts(operation_id INTEGER NOT NULL, account_url TEXT NOT NULL, PRIMARY KEY(operation_id,account_url))");db.execSQL("CREATE INDEX idx_operation_accounts_account ON operation_accounts(account_url)")
        db.execSQL("CREATE TABLE remote_inventory(account_url TEXT NOT NULL, path TEXT NOT NULL, name TEXT, is_dir INTEGER, size INTEGER, modified TEXT, mime TEXT, hash TEXT, scanned INTEGER, thumb TEXT, added_at INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(account_url,path))")
        db.execSQL("CREATE TABLE scan_runs(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, mode TEXT NOT NULL, started INTEGER NOT NULL, finished INTEGER NOT NULL DEFAULT 0, item_count INTEGER NOT NULL DEFAULT 0, status TEXT NOT NULL, error TEXT NOT NULL DEFAULT '', added_count INTEGER NOT NULL DEFAULT 0, modified_count INTEGER NOT NULL DEFAULT 0, deleted_count INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE TABLE app_clipboard(item_order INTEGER PRIMARY KEY, source_account TEXT NOT NULL, source_path TEXT NOT NULL, operation TEXT NOT NULL, created INTEGER NOT NULL, name TEXT NOT NULL, path TEXT NOT NULL, is_dir INTEGER NOT NULL, size INTEGER NOT NULL, modified TEXT NOT NULL, url TEXT NOT NULL DEFAULT '', type INTEGER NOT NULL DEFAULT 0, hash TEXT)")
        db.execSQL("CREATE TABLE saved_batch_commands(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,mode INTEGER NOT NULL,first_arg TEXT NOT NULL,second_arg TEXT NOT NULL DEFAULT '',created INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE automation_rules(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,extension TEXT NOT NULL DEFAULT '',contains_text TEXT NOT NULL DEFAULT '',target_path TEXT NOT NULL,move INTEGER NOT NULL DEFAULT 0,created INTEGER NOT NULL,enabled INTEGER NOT NULL DEFAULT 1,priority INTEGER NOT NULL DEFAULT 0,min_size_bytes INTEGER,max_size_bytes INTEGER,modified_before INTEGER,modified_after INTEGER,path_prefix TEXT NOT NULL DEFAULT '',account_url TEXT NOT NULL DEFAULT '',last_run_at INTEGER,last_result TEXT NOT NULL DEFAULT '')")
        db.execSQL("CREATE TABLE batch_workflows(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,extension TEXT NOT NULL DEFAULT '',contains_text TEXT NOT NULL DEFAULT '',rename_mode INTEGER NOT NULL DEFAULT -1,first_arg TEXT NOT NULL DEFAULT '',second_arg TEXT NOT NULL DEFAULT '',action TEXT NOT NULL DEFAULT 'NONE',target_path TEXT NOT NULL DEFAULT '',created INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE automation_rule_item_results(id INTEGER PRIMARY KEY AUTOINCREMENT,rule_id INTEGER NOT NULL,operation_id INTEGER NOT NULL,item_path TEXT NOT NULL,status TEXT NOT NULL,error TEXT NOT NULL DEFAULT '',updated_at INTEGER NOT NULL,UNIQUE(operation_id,item_path))")
        db.execSQL("CREATE INDEX idx_rule_item_results_rule ON automation_rule_item_results(rule_id,operation_id)")
        createScanSupport(db)
        createRemoteScanCheckpointSupport(db)
        createRemoteScanPageSupport(db)
        createScanTelemetrySupport(db)
        createTemporaryScanSupport(db)
    }
    private fun createScanSupport(db:SQLiteDatabase){db.execSQL("CREATE TABLE IF NOT EXISTS scan_stage(account_url TEXT NOT NULL,path TEXT NOT NULL,name TEXT,is_dir INTEGER,size INTEGER,modified TEXT,mime TEXT,hash TEXT,scanned INTEGER,thumb TEXT,PRIMARY KEY(account_url,path))");db.execSQL("CREATE TABLE IF NOT EXISTS inventory_fingerprints(account_url TEXT NOT NULL,path TEXT NOT NULL,fingerprint TEXT NOT NULL,algorithm TEXT NOT NULL,created INTEGER NOT NULL,PRIMARY KEY(account_url,path))");db.execSQL("CREATE INDEX IF NOT EXISTS idx_remote_account_dir ON remote_inventory(account_url,is_dir)");db.execSQL("CREATE INDEX IF NOT EXISTS idx_scan_runs_account ON scan_runs(account_url,started)");db.execSQL("CREATE TABLE IF NOT EXISTS backup_history(id INTEGER PRIMARY KEY AUTOINCREMENT,backup_id TEXT NOT NULL,created INTEGER NOT NULL,size INTEGER NOT NULL,sha256 TEXT NOT NULL,destination TEXT NOT NULL DEFAULT '',status TEXT NOT NULL)")}
    private fun createRemoteScanCheckpointSupport(db:SQLiteDatabase){db.execSQL("CREATE TABLE IF NOT EXISTS remote_scan_checkpoint(run_id INTEGER PRIMARY KEY,account_url TEXT NOT NULL,mode TEXT NOT NULL,root TEXT NOT NULL,created INTEGER NOT NULL)");db.execSQL("CREATE TABLE IF NOT EXISTS remote_scan_pending(id INTEGER PRIMARY KEY AUTOINCREMENT,run_id INTEGER NOT NULL,path TEXT NOT NULL,UNIQUE(run_id,path))");db.execSQL("CREATE INDEX IF NOT EXISTS idx_scan_pending_run ON remote_scan_pending(run_id,id)");db.execSQL("CREATE TABLE IF NOT EXISTS remote_scan_visited(run_id INTEGER NOT NULL,path TEXT NOT NULL,PRIMARY KEY(run_id,path))");db.execSQL("CREATE TABLE IF NOT EXISTS remote_scan_items(run_id INTEGER NOT NULL,path TEXT NOT NULL,name TEXT,is_dir INTEGER,size INTEGER,modified TEXT,mime TEXT,hash TEXT,thumb TEXT,PRIMARY KEY(run_id,path))");db.execSQL("CREATE TABLE IF NOT EXISTS remote_scan_fingerprints(run_id INTEGER NOT NULL,path TEXT NOT NULL,fingerprint TEXT NOT NULL,PRIMARY KEY(run_id,path))")}
    private fun createRemoteScanPageSupport(db:SQLiteDatabase){
        val existing=mutableSetOf<String>()
        db.rawQuery("PRAGMA table_info(remote_scan_checkpoint)",null).use{while(it.moveToNext())existing+=it.getString(1)}
        if("active_path" !in existing)db.execSQL("ALTER TABLE remote_scan_checkpoint ADD COLUMN active_path TEXT NOT NULL DEFAULT ''")
        if("next_page" !in existing)db.execSQL("ALTER TABLE remote_scan_checkpoint ADD COLUMN next_page INTEGER NOT NULL DEFAULT 1")
        if("page_total" !in existing)db.execSQL("ALTER TABLE remote_scan_checkpoint ADD COLUMN page_total INTEGER NOT NULL DEFAULT 0")
        if("first_page_fingerprint" !in existing)db.execSQL("ALTER TABLE remote_scan_checkpoint ADD COLUMN first_page_fingerprint TEXT NOT NULL DEFAULT ''")
        db.execSQL("CREATE TABLE IF NOT EXISTS remote_scan_page_items(run_id INTEGER NOT NULL,folder_path TEXT NOT NULL,page_num INTEGER NOT NULL,item_path TEXT NOT NULL,name TEXT,is_dir INTEGER,size INTEGER,modified TEXT,mime TEXT,hash TEXT,thumb TEXT,PRIMARY KEY(run_id,folder_path,page_num,item_path))")
    }
    private fun createScanTelemetrySupport(db:SQLiteDatabase){
        val existing=mutableSetOf<String>()
        db.rawQuery("PRAGMA table_info(scan_runs)",null).use{while(it.moveToNext())existing+=it.getString(1)}
        if("requests_made" !in existing)db.execSQL("ALTER TABLE scan_runs ADD COLUMN requests_made INTEGER NOT NULL DEFAULT 0")
        if("folders_skipped" !in existing)db.execSQL("ALTER TABLE scan_runs ADD COLUMN folders_skipped INTEGER NOT NULL DEFAULT 0")
        if("requests_avoided" !in existing)db.execSQL("ALTER TABLE scan_runs ADD COLUMN requests_avoided INTEGER NOT NULL DEFAULT 0")
        if("retry_count" !in existing)db.execSQL("ALTER TABLE scan_runs ADD COLUMN retry_count INTEGER NOT NULL DEFAULT 0")
        if("current_path" !in existing)db.execSQL("ALTER TABLE scan_runs ADD COLUMN current_path TEXT NOT NULL DEFAULT ''")
    }
    private fun createTemporaryScanSupport(db:SQLiteDatabase){db.execSQL("CREATE TABLE IF NOT EXISTS temporary_scan(account_url TEXT NOT NULL, path TEXT NOT NULL, name TEXT, is_dir INTEGER, size INTEGER, modified TEXT, hash TEXT, root TEXT NOT NULL DEFAULT '/', created INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(account_url,path))")}
    fun recoverInterruptedScans(){
        val db=writableDatabase
        db.transaction{
            db.execSQL("UPDATE scan_runs SET status='Interrupted',error='App restarted; scan can resume from its saved folder and page' WHERE TRIM(status)='Running' COLLATE NOCASE AND finished=0 AND id IN (SELECT run_id FROM remote_scan_checkpoint)")
            // Paused/Interrupted without a checkpoint can never resume
            // (resumableScan joins the checkpoint): a restored phantom
            // or a pause before the first checkpoint would otherwise
            // block index deletion as "active" forever.
            db.execSQL("UPDATE scan_runs SET status='Failed',finished=?,error=CASE WHEN TRIM(error)='' THEN 'App stopped before a resumable scan checkpoint was saved' ELSE error END WHERE TRIM(status) COLLATE NOCASE IN ('Running','Paused','Interrupted') AND finished=0 AND id NOT IN (SELECT run_id FROM remote_scan_checkpoint)",arrayOf(System.currentTimeMillis()))
        }
    }
    fun resumableScan():ResumableScan?=readableDatabase.rawQuery("SELECT r.id,r.account_url,r.mode,c.root,COALESCE(NULLIF(r.current_path,''),NULLIF(c.active_path,''),c.root),r.status,r.item_count FROM scan_runs r JOIN remote_scan_checkpoint c ON c.run_id=r.id WHERE TRIM(r.status) COLLATE NOCASE IN ('Running','Paused','Interrupted') AND r.finished=0 ORDER BY MIN(MAX(r.started,0),${System.currentTimeMillis()}) DESC,r.id DESC LIMIT 1",null).use{if(it.moveToFirst()){val root=RemoteScanCheckpointPolicy.canonicalRoot(it.getString(3).orEmpty());ResumableScan(it.getLong(0),ScanRunPolicy.canonicalAccount(it.getString(1).orEmpty()),ScanRunPolicy.canonicalMode(it.getString(2).orEmpty()),root,RemoteScanPagePolicy.canonicalActivePath(it.getString(4).orEmpty()).ifBlank{root},ScanRunPolicy.canonicalStatus(it.getString(5).orEmpty()),it.getInt(6).coerceAtLeast(0))}else null}
    fun noteScanInterrupted(id:Long,error:String){writableDatabase.update("scan_runs",ContentValues().apply{put("status","Interrupted");put("error",ScanRunPolicy.canonicalError(error).take(300))},"id=? AND finished=0 AND TRIM(status) COLLATE NOCASE IN ('Running','Paused','Interrupted')",arrayOf(id.toString()))}
    fun supersedeUnfinishedScans(except:Long){val ids=mutableListOf<Long>();readableDatabase.rawQuery("SELECT id FROM scan_runs WHERE finished=0 AND TRIM(status) COLLATE NOCASE IN ('Running','Paused','Interrupted') AND id<>?",arrayOf(except.toString())).use{while(it.moveToNext())ids+=it.getLong(0)};ids.forEach{finishScan(it,0,"Cancelled","Replaced by a newer scan");clearRemoteScanCheckpoint(it)}}
    @Synchronized fun replaceTemporaryScan(account:String,root:String,items:List<FileItem>){
        val cleanAccount=TemporaryScanPolicy.canonicalAccount(account);if(cleanAccount.isBlank())return
        val db=writableDatabase;db.transaction{
            // Delete every stored spelling, not just the exact one, so
            // no stale twin library survives the replacement.
            deleteStoredAccountSpellings(db,"temporary_scan",cleanAccount,TemporaryScanPolicy::canonicalAccount)
            val now=System.currentTimeMillis();val cleanRoot=TemporaryScanPolicy.canonicalRoot(root)
            val byPath=linkedMapOf<String,RemoteInventoryPolicy.Entry>()
            items.forEach{item->TemporaryScanPolicy.canonical(cleanAccount,item)?.let{byPath[it.path]=it}}
            // One compiled INSERT OR REPLACE for the whole temporary scan
            // instead of a fresh ContentValues and SQL build per row; same
            // canonical entries (byPath dedupe above), columns, conflict
            // replacement on the (account_url,path) primary key, null hash
            // stays null, and one created stamp as before.
            db.compileStatement("INSERT OR REPLACE INTO temporary_scan(account_url,path,name,is_dir,size,modified,hash,root,created) VALUES(?,?,?,?,?,?,?,?,?)").use{statement->
                byPath.values.forEach{entry->
                    statement.clearBindings()
                    statement.bindString(1,entry.account);statement.bindString(2,entry.path);statement.bindString(3,entry.name)
                    statement.bindLong(4,if(entry.isDirectory)1L else 0L);statement.bindLong(5,entry.size)
                    statement.bindString(6,entry.modified)
                    if(entry.hash==null)statement.bindNull(7) else statement.bindString(7,entry.hash)
                    statement.bindString(8,cleanRoot);statement.bindLong(9,now)
                    statement.executeInsert()
                }
            }
        }
    }
    fun temporaryScan(account:String):List<FileItem>{
        val cleanAccount=TemporaryScanPolicy.canonicalAccount(account);if(cleanAccount.isBlank())return emptyList()
        val byPath=linkedMapOf<String,FileItem>()
        readableDatabase.rawQuery("SELECT account_url,name,path,is_dir,size,modified,hash FROM temporary_scan",null).use{cursor->
            while(cursor.moveToNext()){
                if(TemporaryScanPolicy.canonicalAccount(cursor.getString(0).orEmpty())!=cleanAccount)continue
                val entry=TemporaryScanPolicy.canonical(cleanAccount,cursor.getString(1).orEmpty(),cursor.getString(2).orEmpty(),cursor.getInt(3)!=0,cursor.getLong(4),cursor.getString(5).orEmpty(),cursor.getString(6))?:continue
                byPath[entry.path]=entry.toFileItem()
            }
        }
        return byPath.values.sortedBy{it.path}
    }
    fun liveScanTelemetry(id:Long):String?=readableDatabase.rawQuery("SELECT status,item_count,current_path,started,requests_made,folders_skipped,requests_avoided,retry_count,mode,account_url,finished,error,added_count,modified_count,deleted_count FROM scan_runs WHERE id=?",arrayOf(id.toString())).use{if(!it.moveToFirst())return null;val run=ScanRunPolicy.canonical(it.getString(9).orEmpty(),it.getString(8).orEmpty(),it.getLong(3),it.getLong(10),it.getInt(1),it.getString(0).orEmpty(),it.getString(11).orEmpty(),it.getInt(12),it.getInt(13),it.getInt(14),it.getInt(4),it.getInt(5),it.getInt(6),it.getInt(7))?:return null;val baseline=scanRunsFor(run.account).firstOrNull{other->other.first!=id&&other.second.mode==run.mode&&other.second.status=="Completed"}?.second?.items?:0;listOf(run.status,run.items.toString(),it.getString(2).orEmpty(),run.started.toString(),run.requestsMade.toString(),run.foldersSkipped.toString(),run.requestsAvoided.toString(),run.retries.toString(),baseline.toString()).joinToString("|")}
    fun updateScanProgress(id:Long,count:Int,path:String){writableDatabase.update("scan_runs",ContentValues().apply{put("item_count",count.coerceAtLeast(0));put("current_path",path)},"id=? AND finished=0 AND TRIM(status) COLLATE NOCASE IN ('Running','Paused','Interrupted')",arrayOf(id.toString()))}
    fun setScanStatus(id:Long,status:String){writableDatabase.update("scan_runs",ContentValues().apply{put("status",ScanRunPolicy.canonicalStatus(status))},"id=? AND finished=0 AND TRIM(status) COLLATE NOCASE IN ('Running','Paused','Interrupted')",arrayOf(id.toString()))}
    // Saved-page rows may carry any spelling of the folder; delete
    // every one of them so a stale twin page cannot resurrect.
    private fun deleteRemoteScanPageItems(db:SQLiteDatabase,runId:Long,canonicalFolder:String,page:Int?=null){
        val spellings=mutableListOf<String>()
        db.rawQuery("SELECT DISTINCT folder_path FROM remote_scan_page_items WHERE run_id=?",arrayOf(runId.toString())).use{while(it.moveToNext()){val spelling=it.getString(0).orEmpty();if(RemoteScanPagePolicy.canonicalFolder(spelling)==canonicalFolder)spellings+=spelling}}
        spellings.forEach{spelling->
            if(page==null)db.delete("remote_scan_page_items","run_id=? AND folder_path=?",arrayOf(runId.toString(),spelling))
            // Page 1 also clears stored page 0/negative rows, which
            // canonicalise to page 1 on read.
            else if(page==1)db.delete("remote_scan_page_items","run_id=? AND folder_path=? AND page_num<=1",arrayOf(runId.toString(),spelling))
            else db.delete("remote_scan_page_items","run_id=? AND folder_path=? AND page_num=?",arrayOf(runId.toString(),spelling,page.toString()))
        }
    }
    fun beginRemoteScanFolder(runId:Long,path:String){
        val db=writableDatabase;val folder=RemoteScanPagePolicy.canonicalFolder(path)
        val active=db.rawQuery("SELECT active_path FROM remote_scan_checkpoint WHERE run_id=?",arrayOf(runId.toString())).use{if(it.moveToFirst())it.getString(0).orEmpty() else null}?:return
        // The same folder in another spelling keeps its saved pages;
        // only a genuinely different folder resets the cursor.
        if(RemoteScanPagePolicy.canonicalActivePath(active)==folder){
            if(active!=folder)db.execSQL("UPDATE remote_scan_checkpoint SET active_path=? WHERE run_id=?",arrayOf<Any?>(folder,runId))
        }else db.execSQL("UPDATE remote_scan_checkpoint SET active_path=?,next_page=1,page_total=0,first_page_fingerprint='' WHERE run_id=?",arrayOf<Any?>(folder,runId))
    }
    fun remoteScanPageCursor(runId:Long):RemoteScanPageCursor=readableDatabase.rawQuery("SELECT active_path,next_page,page_total,first_page_fingerprint FROM remote_scan_checkpoint WHERE run_id=?",arrayOf(runId.toString())).use{if(it.moveToFirst())RemoteScanPageCursor(RemoteScanPagePolicy.canonicalActivePath(it.getString(0).orEmpty()),RemoteScanPagePolicy.canonicalPage(it.getInt(1)),RemoteScanPagePolicy.canonicalTotal(it.getInt(2)),RemoteScanPagePolicy.canonicalFingerprint(it.getString(3).orEmpty()))else RemoteScanPageCursor("",1,0,"")}
    @Synchronized fun saveRemoteScanPage(runId:Long,path:String,page:Int,total:Int,firstPageFingerprint:String,items:List<FileItem>){
        val folder=RemoteScanPagePolicy.canonicalFolder(path);val cleanPage=RemoteScanPagePolicy.canonicalPage(page)
        val db=writableDatabase;db.transaction{
            // Re-saving a page replaces every spelling of it, so rows
            // from a shifted listing do not linger beside the new page.
            deleteRemoteScanPageItems(db,runId,folder,cleanPage)
            val byPath=linkedMapOf<String,FileItem>()
            items.forEach{item->RemoteScanPagePolicy.canonical(item)?.let{byPath[it.path]=it}}
            // One compiled INSERT OR REPLACE for the whole page instead
            // of a fresh ContentValues per row; same canonical byPath
            // values (folder/cleanPage, thumb included), same conflict
            // replacement, null hash/thumb stay null. No statement for
            // an empty page, as the loop compiled nothing either.
            if(byPath.isNotEmpty())db.compileStatement("INSERT OR REPLACE INTO remote_scan_page_items(run_id,folder_path,page_num,item_path,name,is_dir,size,modified,mime,hash,thumb) VALUES(?,?,?,?,?,?,?,?,?,?,?)").use{statement->
                byPath.values.forEach{item->
                statement.clearBindings()
                statement.bindLong(1,runId);statement.bindString(2,folder);statement.bindLong(3,cleanPage.toLong())
                statement.bindString(4,item.path);statement.bindString(5,item.name)
                statement.bindLong(6,if(item.isDirectory)1L else 0L);statement.bindLong(7,item.size)
                statement.bindString(8,item.modified);statement.bindString(9,mimeForName(item.name))
                    if(item.hash==null)statement.bindNull(10) else statement.bindString(10,item.hash)
                    val thumb=VodThumbnailPolicy.persistableThumbnail(item.thumbnail)
                    if(thumb==null)statement.bindNull(11) else statement.bindString(11,thumb)
                statement.executeInsert()
                }
            }
            db.execSQL("UPDATE remote_scan_checkpoint SET active_path=?,next_page=?,page_total=?,first_page_fingerprint=CASE WHEN ?=1 THEN ? ELSE first_page_fingerprint END WHERE run_id=?",arrayOf<Any?>(folder,cleanPage+1,RemoteScanPagePolicy.canonicalTotal(total),cleanPage,RemoteScanPagePolicy.canonicalFingerprint(firstPageFingerprint),runId))
        }
    }
    fun remoteScanPageItems(runId:Long,path:String):List<FileItem>{
        val folder=RemoteScanPagePolicy.canonicalFolder(path);val byPath=linkedMapOf<String,FileItem>()
        readableDatabase.rawQuery("SELECT folder_path,name,item_path,is_dir,size,modified,hash,thumb FROM remote_scan_page_items WHERE run_id=? ORDER BY page_num,item_path",arrayOf(runId.toString())).use{while(it.moveToNext()){
            if(RemoteScanPagePolicy.canonicalFolder(it.getString(0).orEmpty())!=folder)continue
            // Later pages overwrite earlier twins of the same item.
            RemoteScanPagePolicy.canonical(it.getString(1).orEmpty(),it.getString(2).orEmpty(),it.getInt(3)!=0,it.getLong(4),it.getString(5).orEmpty(),it.getString(6),it.getString(7))?.let{item->byPath[item.path]=item}
        }}
        return byPath.values.toList()
    }
    @Synchronized fun resetRemoteScanPages(runId:Long,path:String){val folder=RemoteScanPagePolicy.canonicalFolder(path);val db=writableDatabase;db.transaction{deleteRemoteScanPageItems(db,runId,folder);db.execSQL("UPDATE remote_scan_checkpoint SET active_path=?,next_page=1,page_total=0,first_page_fingerprint='' WHERE run_id=?",arrayOf<Any?>(folder,runId))}}
    @Synchronized fun beginRemoteScanCheckpoint(runId:Long,account:String,mode:String,root:String){
        val cleanAccount=RemoteScanCheckpointPolicy.canonicalAccount(account)
        val cleanMode=RemoteScanCheckpointPolicy.canonicalMode(mode)
        val cleanRoot=RemoteScanCheckpointPolicy.canonicalRoot(root)
        require(cleanAccount.isNotBlank()&&cleanMode.isNotBlank()){"Scan checkpoint needs an account and a mode"}
        val db=writableDatabase
        val existing=db.rawQuery("SELECT account_url,mode,root FROM remote_scan_checkpoint WHERE run_id=?",arrayOf(runId.toString())).use{if(it.moveToFirst())Triple(it.getString(0).orEmpty(),it.getString(1).orEmpty(),it.getString(2).orEmpty())else null}
        if(existing!=null){
            // The same run in another spelling resumes; only a
            // genuinely different account/mode/root is a mismatch.
            if(!RemoteScanCheckpointPolicy.matches(existing.first,existing.second,existing.third,cleanAccount,cleanMode,cleanRoot))throw IllegalStateException("Scan checkpoint does not match this run")
            if(existing!=Triple(cleanAccount,cleanMode,cleanRoot))db.execSQL("UPDATE remote_scan_checkpoint SET account_url=?,mode=?,root=? WHERE run_id=?",arrayOf<Any?>(cleanAccount,cleanMode,cleanRoot,runId))
            return
        }
        db.transaction{db.insert("remote_scan_checkpoint",null,ContentValues().apply{put("run_id",runId);put("account_url",cleanAccount);put("mode",cleanMode);put("root",cleanRoot);put("created",System.currentTimeMillis())});db.insert("remote_scan_pending",null,ContentValues().apply{put("run_id",runId);put("path",cleanRoot)})}
    }
    fun nextRemoteScanFolder(runId:Long):String?{
        readableDatabase.rawQuery("SELECT path FROM remote_scan_pending WHERE run_id=? ORDER BY id",arrayOf(runId.toString())).use{while(it.moveToNext()){RemoteScanCheckpointPolicy.canonicalPendingPath(it.getString(0).orEmpty())?.let{path->return path}}}
        return null
    }
    @Synchronized fun recordRemoteScanFolder(runId:Long,path:String,items:List<FileItem>,children:List<String>,fingerprint:String,retainedFingerprints:Map<String,String>){
        val folder=RemoteScanPagePolicy.canonicalFolder(path)
        val db=writableDatabase;db.transaction{
            val byPath=linkedMapOf<String,FileItem>()
            items.forEach{item->RemoteScanPagePolicy.canonical(item)?.let{byPath[it.path]=it}}
            // Heal stored twins of the incoming items so the count
            // and the published inventory see each path once.
            val staleItems=mutableListOf<String>()
            db.rawQuery("SELECT path FROM remote_scan_items WHERE run_id=?",arrayOf(runId.toString())).use{while(it.moveToNext()){val stored=it.getString(0).orEmpty();if(RemoteInventoryPolicy.canonicalPath(stored) in byPath)staleItems+=stored}}
            staleItems.forEach{db.delete("remote_scan_items","run_id=? AND path=?",arrayOf(runId.toString(),it))}
            // One compiled INSERT OR REPLACE for the folder's canonical
            // items instead of a fresh ContentValues per row; same
            // columns (thumb included), same conflict replacement, null
            // hash/thumb stay null, stale-twin healing above untouched.
            if(byPath.isNotEmpty())db.compileStatement("INSERT OR REPLACE INTO remote_scan_items(run_id,path,name,is_dir,size,modified,mime,hash,thumb) VALUES(?,?,?,?,?,?,?,?,?)").use{statement->
                byPath.values.forEach{item->
                statement.clearBindings()
                statement.bindLong(1,runId);statement.bindString(2,item.path);statement.bindString(3,item.name)
                statement.bindLong(4,if(item.isDirectory)1L else 0L);statement.bindLong(5,item.size)
                statement.bindString(6,item.modified);statement.bindString(7,mimeForName(item.name))
                    if(item.hash==null)statement.bindNull(8) else statement.bindString(8,item.hash)
                    val thumb=VodThumbnailPolicy.persistableThumbnail(item.thumbnail)
                    if(thumb==null)statement.bindNull(9) else statement.bindString(9,thumb)
                statement.executeInsert()
                }
            }
            db.insertWithOnConflict("remote_scan_visited",null,ContentValues().apply{put("run_id",runId);put("path",folder)},SQLiteDatabase.CONFLICT_REPLACE)
            // Recording the folder clears every spelling of it from
            // the queue and the saved pages, so no twin re-scans.
            val pendingSpellings=mutableListOf<String>();val pendingCanonical=mutableSetOf<String>()
            db.rawQuery("SELECT path FROM remote_scan_pending WHERE run_id=?",arrayOf(runId.toString())).use{while(it.moveToNext()){val stored=it.getString(0).orEmpty();RemoteScanCheckpointPolicy.canonicalPendingPath(stored)?.let{canonical->pendingCanonical+=canonical;if(canonical==folder)pendingSpellings+=stored}}}
            pendingSpellings.forEach{db.delete("remote_scan_pending","run_id=? AND path=?",arrayOf(runId.toString(),it))}
            deleteRemoteScanPageItems(db,runId,folder)
            db.execSQL("UPDATE remote_scan_checkpoint SET active_path='',next_page=1,page_total=0,first_page_fingerprint='' WHERE run_id=?",arrayOf(runId))
            val visited=mutableSetOf(folder)
            db.rawQuery("SELECT path FROM remote_scan_visited WHERE run_id=?",arrayOf(runId.toString())).use{while(it.moveToNext())RemoteScanCheckpointPolicy.canonicalPendingPath(it.getString(0).orEmpty())?.let{visited+=it}}
            children.forEach{child->
                val cleanChild=RemoteScanCheckpointPolicy.canonicalPendingPath(child)?:return@forEach
                if(cleanChild !in visited&&cleanChild !in pendingCanonical){
                    db.insertWithOnConflict("remote_scan_pending",null,ContentValues().apply{put("run_id",runId);put("path",cleanChild)},SQLiteDatabase.CONFLICT_IGNORE)
                    pendingCanonical+=cleanChild
                }
            }
            val fingerprints=linkedMapOf<String,String>()
            (mapOf(folder to fingerprint)+retainedFingerprints).forEach{(key,value)->
                val cleanValue=RemoteScanCheckpointPolicy.canonicalFingerprint(value)
                val cleanFolder=RemoteScanCheckpointPolicy.canonicalFingerprintFolder(key)
                if(cleanValue.isNotBlank()&&cleanFolder.isNotBlank())fingerprints[cleanFolder]=cleanValue
            }
            val staleFingerprints=mutableListOf<String>()
            db.rawQuery("SELECT path FROM remote_scan_fingerprints WHERE run_id=?",arrayOf(runId.toString())).use{while(it.moveToNext()){val stored=it.getString(0).orEmpty();if(RemoteScanCheckpointPolicy.canonicalFingerprintFolder(stored) in fingerprints)staleFingerprints+=stored}}
            staleFingerprints.forEach{db.delete("remote_scan_fingerprints","run_id=? AND path=?",arrayOf(runId.toString(),it))}
            // One compiled INSERT OR REPLACE for every canonical
            // fingerprint instead of a fresh ContentValues per row; same
            // merge order (retained wins), folder: prefix, stale-twin
            // healing above and conflict replacement.
            if(fingerprints.isNotEmpty())db.compileStatement("INSERT OR REPLACE INTO remote_scan_fingerprints(run_id,path,fingerprint) VALUES(?,?,?)").use{statement->
                fingerprints.forEach{(cleanFolder,value)->
                statement.clearBindings()
                statement.bindLong(1,runId);statement.bindString(2,"folder:$cleanFolder");statement.bindString(3,value)
                statement.executeInsert()
                }
            }
        }
    }
    fun remoteScanCheckpointItems(runId:Long):List<FileItem>{
        val byPath=linkedMapOf<String,FileItem>()
        readableDatabase.rawQuery("SELECT name,path,is_dir,size,modified,hash,thumb FROM remote_scan_items WHERE run_id=?",arrayOf(runId.toString())).use{cursor->
            while(cursor.moveToNext()){
                RemoteScanPagePolicy.canonical(cursor.getString(0).orEmpty(),cursor.getString(1).orEmpty(),cursor.getInt(2)!=0,cursor.getLong(3),cursor.getString(4).orEmpty(),cursor.getString(5),cursor.getString(6))?.let{byPath[it.path]=it}
            }
        }
        return byPath.values.toList()
    }
    fun remoteScanCheckpointFingerprints(runId:Long):Map<String,String>{val out=linkedMapOf<String,String>();readableDatabase.rawQuery("SELECT path,fingerprint FROM remote_scan_fingerprints WHERE run_id=?",arrayOf(runId.toString())).use{while(it.moveToNext()){val value=RemoteScanCheckpointPolicy.canonicalFingerprint(it.getString(1).orEmpty());val cleanFolder=RemoteScanCheckpointPolicy.canonicalFingerprintFolder(it.getString(0).orEmpty());if(value.isNotBlank()&&cleanFolder.isNotBlank())out[cleanFolder]=value}};return out}
    fun remoteScanCheckpointCount(runId:Long):Int{
        val paths=mutableSetOf<String>()
        readableDatabase.rawQuery("SELECT path FROM remote_scan_items WHERE run_id=?",arrayOf(runId.toString())).use{while(it.moveToNext()){val canonical=RemoteInventoryPolicy.canonicalPath(it.getString(0).orEmpty());if(canonical.isNotBlank())paths+=canonical}}
        return paths.size
    }
    @Synchronized fun clearRemoteScanCheckpoint(runId:Long){val db=writableDatabase;listOf("remote_scan_pending","remote_scan_visited","remote_scan_page_items","remote_scan_items","remote_scan_fingerprints","remote_scan_checkpoint").forEach{db.delete(it,"run_id=?",arrayOf(runId.toString()))}}
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {if(oldVersion<2){db.execSQL("ALTER TABLE sources ADD COLUMN account_name TEXT NOT NULL DEFAULT ''");db.execSQL("ALTER TABLE sources ADD COLUMN tier TEXT NOT NULL DEFAULT 'FULL'");db.execSQL("ALTER TABLE sources ADD COLUMN protected INTEGER NOT NULL DEFAULT 0");db.execSQL("ALTER TABLE sources ADD COLUMN active INTEGER NOT NULL DEFAULT 0");db.execSQL("CREATE TABLE IF NOT EXISTS favorites(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, label TEXT NOT NULL, kind TEXT NOT NULL, UNIQUE(account_url,path))");db.execSQL("CREATE TABLE IF NOT EXISTS recent_locations(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, opened INTEGER NOT NULL, UNIQUE(account_url,path))");db.execSQL("CREATE TABLE IF NOT EXISTS operation_queue(id INTEGER PRIMARY KEY, type TEXT, source TEXT, target TEXT, total INTEGER, completed INTEGER, status TEXT, error TEXT, created INTEGER, updated INTEGER)")};if(oldVersion<3)db.execSQL("CREATE TABLE IF NOT EXISTS remote_inventory(account_url TEXT NOT NULL, path TEXT NOT NULL, name TEXT, is_dir INTEGER, size INTEGER, modified TEXT, mime TEXT, hash TEXT, scanned INTEGER, PRIMARY KEY(account_url,path))");if(oldVersion<4)db.execSQL("CREATE TABLE IF NOT EXISTS scan_runs(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, mode TEXT NOT NULL, started INTEGER NOT NULL, finished INTEGER NOT NULL DEFAULT 0, item_count INTEGER NOT NULL DEFAULT 0, status TEXT NOT NULL, error TEXT NOT NULL DEFAULT '')");if(oldVersion<5)db.execSQL("CREATE TABLE IF NOT EXISTS app_clipboard(item_order INTEGER PRIMARY KEY, source_account TEXT NOT NULL, source_path TEXT NOT NULL, operation TEXT NOT NULL, created INTEGER NOT NULL, name TEXT NOT NULL, path TEXT NOT NULL, is_dir INTEGER NOT NULL, size INTEGER NOT NULL, modified TEXT NOT NULL, url TEXT NOT NULL DEFAULT '', type INTEGER NOT NULL DEFAULT 0, hash TEXT)");if(oldVersion<6)db.execSQL("CREATE TABLE IF NOT EXISTS saved_batch_commands(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,mode INTEGER NOT NULL,first_arg TEXT NOT NULL,second_arg TEXT NOT NULL DEFAULT '',created INTEGER NOT NULL)");if(oldVersion<7)db.execSQL("CREATE TABLE IF NOT EXISTS automation_rules(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,extension TEXT NOT NULL DEFAULT '',contains_text TEXT NOT NULL DEFAULT '',target_path TEXT NOT NULL,move INTEGER NOT NULL DEFAULT 0,created INTEGER NOT NULL)");if(oldVersion<8)db.execSQL("ALTER TABLE operation_queue ADD COLUMN resume_payload TEXT NOT NULL DEFAULT ''");if(oldVersion<9)db.execSQL("CREATE TABLE recent_files(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, opened INTEGER NOT NULL, UNIQUE(account_url,path))");if(oldVersion<10)db.execSQL("CREATE TABLE batch_workflows(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,extension TEXT NOT NULL DEFAULT '',contains_text TEXT NOT NULL DEFAULT '',rename_mode INTEGER NOT NULL DEFAULT -1,first_arg TEXT NOT NULL DEFAULT '',second_arg TEXT NOT NULL DEFAULT '',action TEXT NOT NULL DEFAULT 'NONE',target_path TEXT NOT NULL DEFAULT '',created INTEGER NOT NULL)");if(oldVersion<11)createScanSupport(db);if(oldVersion<12){db.execSQL("ALTER TABLE scan_runs ADD COLUMN added_count INTEGER NOT NULL DEFAULT 0");db.execSQL("ALTER TABLE scan_runs ADD COLUMN modified_count INTEGER NOT NULL DEFAULT 0");db.execSQL("ALTER TABLE scan_runs ADD COLUMN deleted_count INTEGER NOT NULL DEFAULT 0")};if(oldVersion<13)createRemoteScanCheckpointSupport(db);if(oldVersion<14)createRemoteScanPageSupport(db);if(oldVersion<15)createScanTelemetrySupport(db);if(oldVersion<16)createScanTelemetrySupport(db);if(oldVersion<17)createTemporaryScanSupport(db);if(oldVersion<18){db.execSQL("ALTER TABLE operation_queue ADD COLUMN account_scope_known INTEGER NOT NULL DEFAULT 0");db.execSQL("CREATE TABLE IF NOT EXISTS operation_accounts(operation_id INTEGER NOT NULL, account_url TEXT NOT NULL, PRIMARY KEY(operation_id,account_url))");db.execSQL("CREATE INDEX IF NOT EXISTS idx_operation_accounts_account ON operation_accounts(account_url)");backfillOperationAccounts(db)};if(oldVersion<19){db.execSQL("ALTER TABLE automation_rules ADD COLUMN enabled INTEGER NOT NULL DEFAULT 1");db.execSQL("ALTER TABLE automation_rules ADD COLUMN priority INTEGER NOT NULL DEFAULT 0");db.execSQL("ALTER TABLE automation_rules ADD COLUMN min_size_bytes INTEGER");db.execSQL("ALTER TABLE automation_rules ADD COLUMN max_size_bytes INTEGER");db.execSQL("ALTER TABLE automation_rules ADD COLUMN modified_before INTEGER");db.execSQL("ALTER TABLE automation_rules ADD COLUMN modified_after INTEGER");db.execSQL("ALTER TABLE automation_rules ADD COLUMN path_prefix TEXT NOT NULL DEFAULT ''");db.execSQL("ALTER TABLE automation_rules ADD COLUMN account_url TEXT NOT NULL DEFAULT ''");db.execSQL("ALTER TABLE automation_rules ADD COLUMN last_run_at INTEGER");db.execSQL("ALTER TABLE automation_rules ADD COLUMN last_result TEXT NOT NULL DEFAULT ''")};if(oldVersion<20){db.execSQL("CREATE TABLE IF NOT EXISTS automation_rule_item_results(id INTEGER PRIMARY KEY AUTOINCREMENT,rule_id INTEGER NOT NULL,operation_id INTEGER NOT NULL,item_path TEXT NOT NULL,status TEXT NOT NULL,error TEXT NOT NULL DEFAULT '',updated_at INTEGER NOT NULL,UNIQUE(operation_id,item_path))");db.execSQL("CREATE INDEX IF NOT EXISTS idx_rule_item_results_rule ON automation_rule_item_results(rule_id,operation_id)")};if(oldVersion<21)upgradeRecentFiles(db);if(oldVersion<22)zeroSourceTokens(db);if(oldVersion<23)addThumbnailColumns(db);if(oldVersion<24)addFavoriteAddedAtColumn(db);if(oldVersion<25)collapseFavoriteRecentTwins(db);if(oldVersion<26)addRemoteInventoryAddedAtColumn(db)}
    // Prompt 9: unsigned poster reference for indexed cards; signed
    // thumbnail URLs are never persisted (VodThumbnailPolicy).
    private fun addThumbnailColumns(db:SQLiteDatabase){
        for(table in listOf("remote_inventory","scan_stage","remote_scan_items","remote_scan_page_items")){
            val exists=db.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?",arrayOf(table)).use{it.moveToFirst()}
            if(!exists)continue
            val columns=mutableSetOf<String>()
            db.rawQuery("PRAGMA table_info($table)",null).use{while(it.moveToNext())columns+=it.getString(1)}
            if("thumb" !in columns)db.execSQL("ALTER TABLE $table ADD COLUMN thumb TEXT")
        }
    }
    // Prompt 14: when a favorite was first added, so the favorites screen
    // can offer newest-first sorting. Existing rows keep 0 (unknown) rather
    // than a fabricated timestamp; re-adding a favorite preserves it.
    private fun addFavoriteAddedAtColumn(db:SQLiteDatabase){
        val exists=db.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name='favorites'",null).use{it.moveToFirst()}
        if(!exists)return
        val columns=mutableSetOf<String>()
        db.rawQuery("PRAGMA table_info(favorites)",null).use{while(it.moveToNext())columns+=it.getString(1)}
        if("added_at" !in columns)db.execSQL("ALTER TABLE favorites ADD COLUMN added_at INTEGER NOT NULL DEFAULT 0")
    }
    // Item 79: when a remote-inventory entry was first seen, so the
    // inventory can offer "recently added" sorting. Existing rows
    // keep 0 (unknown) rather than a fabricated timestamp; the first
    // scan that sees an entry stamps it (RemoteInventoryAddedAtPolicy).
    private fun addRemoteInventoryAddedAtColumn(db:SQLiteDatabase){
        val exists=db.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name='remote_inventory'",null).use{it.moveToFirst()}
        if(!exists)return
        val columns=mutableSetOf<String>()
        db.rawQuery("PRAGMA table_info(remote_inventory)",null).use{while(it.moveToNext())columns+=it.getString(1)}
        if("added_at" !in columns)db.execSQL("ALTER TABLE remote_inventory ADD COLUMN added_at INTEGER NOT NULL DEFAULT 0")
    }
    // Prompt 14 migration: rows stored before identity normalisation
    // ("/Movies" beside "/Movies/", the same account URL in another
    // spelling such as "https://A.example:443/")
    // stayed twins forever -- writes and restore collapse new arrivals,
    // but the live table kept both, so isFavorite/removal missed one.
    // Version 25 merges each twin group once, with the same rules as
    // restore: earliest known added_at, latest opened, and the label/kind
    // of the already-canonical (or latest-seen) row.
    private fun collapseFavoriteRecentTwins(db:SQLiteDatabase){
        fun tableExists(name:String)=db.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?",arrayOf(name)).use{it.moveToFirst()}
        fun columns(name:String):Set<String>{val out=mutableSetOf<String>();db.rawQuery("PRAGMA table_info($name)",null).use{while(it.moveToNext())out+=it.getString(1)};return out}
        if(tableExists("favorites")){
            val hasAddedAt="added_at" in columns("favorites")
            data class Row(val account:String,val path:String,val label:String,val kind:String,val addedAt:Long)
            val rows=mutableListOf<Row>()
            db.rawQuery("SELECT account_url,path,label,kind${if(hasAddedAt)",added_at" else ""} FROM favorites ORDER BY id",null).use{while(it.moveToNext())rows+=Row(it.getString(0).orEmpty(),it.getString(1).orEmpty(),it.getString(2).orEmpty(),it.getString(3).orEmpty(),if(hasAddedAt)it.getLong(4) else 0L)}
            val merged=rows.groupBy{normalizedAccount(it.account) to normalizedEntryPath(it.path)}.map{(identity,group)->
                val canonical=group.firstOrNull{it.account==identity.first&&it.path==identity.second}?:group.first()
                Row(identity.first,identity.second,canonical.label.ifBlank{group.firstOrNull{it.label.isNotBlank()}?.label.orEmpty()},canonical.kind.ifBlank{group.firstOrNull{it.kind.isNotBlank()}?.kind.orEmpty()},group.map{saneAddedAt(it.addedAt)}.filter{it>0}.minOrNull()?:0L)
            }
            if(merged.size!=rows.size||merged.zip(rows).any{(a,b)->a.account!=b.account||a.path!=b.path}){
                db.delete("favorites",null,null)
                merged.forEach{row->db.insertOrThrow("favorites",null,ContentValues().apply{put("account_url",row.account);put("path",row.path);put("label",row.label);put("kind",row.kind);if(hasAddedAt)put("added_at",row.addedAt)})}
            }
        }
        if(tableExists("recent_locations")){
            val rows=mutableListOf<Triple<String,String,Long>>()
            db.rawQuery("SELECT account_url,path,opened FROM recent_locations ORDER BY id",null).use{while(it.moveToNext())rows+=Triple(it.getString(0).orEmpty(),it.getString(1).orEmpty(),it.getLong(2))}
            val merged=rows.groupBy{normalizedAccount(it.first) to normalizedEntryPath(it.second)}.map{(identity,group)->Triple(identity.first,identity.second,group.maxOf{it.third})}
            if(merged.size!=rows.size||merged.zip(rows).any{(a,b)->a.first!=b.first||a.second!=b.second}){
                db.delete("recent_locations",null,null)
                merged.forEach{row->db.insertOrThrow("recent_locations",null,ContentValues().apply{put("account_url",row.first);put("path",row.second);put("opened",row.third)})}
            }
        }
        if(tableExists("recent_files")){
            val cols=columns("recent_files");val hasLabel="label" in cols;val hasKind="kind" in cols
            data class RecentRow(val account:String,val path:String,val opened:Long,val label:String,val kind:String)
            val rows=mutableListOf<RecentRow>()
            db.rawQuery("SELECT account_url,path,opened${if(hasLabel)",label" else ""}${if(hasKind)",kind" else ""} FROM recent_files ORDER BY id",null).use{while(it.moveToNext()){var i=3;rows+=RecentRow(it.getString(0).orEmpty(),it.getString(1).orEmpty(),it.getLong(2),if(hasLabel)it.getString(i++).orEmpty() else "",if(hasKind)it.getString(i).orEmpty() else "")}}
            val merged=rows.groupBy{normalizedAccount(it.account) to normalizedEntryPath(it.path)}.map{(identity,group)->
                val latest=group.maxByOrNull{it.opened}!!
                val byNewest=group.sortedByDescending{it.opened}
                RecentRow(identity.first,identity.second,latest.opened,
                    recentFileLabel(latest.label,byNewest.firstOrNull{it.label.isNotBlank()}?.label.orEmpty(),identity.second),
                    recentFileKind(latest.kind,byNewest.firstOrNull{it.kind.isNotBlank()}?.kind.orEmpty()))
            }
            if(merged.size!=rows.size||merged.zip(rows).any{(a,b)->a.account!=b.account||a.path!=b.path}){
                db.delete("recent_files",null,null)
                merged.forEach{row->db.insertOrThrow("recent_files",null,ContentValues().apply{put("account_url",row.account);put("path",row.path);put("opened",row.opened);if(hasLabel)put("label",row.label);if(hasKind)put("kind",row.kind)})}
            }
        }
    }
    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {zeroSourceTokens(db)}
    private fun zeroSourceTokens(db:SQLiteDatabase){val exists=db.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name='sources'",null).use{it.moveToFirst()};if(exists)db.execSQL("UPDATE sources SET token=''")}
    private fun upgradeRecentFiles(db:SQLiteDatabase){
        db.execSQL("CREATE TABLE IF NOT EXISTS recent_files(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, opened INTEGER NOT NULL, UNIQUE(account_url,path))")
        val columns=mutableSetOf<String>()
        db.rawQuery("PRAGMA table_info(recent_files)",null).use{while(it.moveToNext())columns+=it.getString(1)}
        if("label" !in columns)db.execSQL("ALTER TABLE recent_files ADD COLUMN label TEXT NOT NULL DEFAULT ''")
        if("kind" !in columns)db.execSQL("ALTER TABLE recent_files ADD COLUMN kind TEXT NOT NULL DEFAULT 'file'")
    }
    // Prompt 12 local media: writes and reads canonicalise through
    // LocalMediaPolicy, so restored padded-uri twins collapse onto
    // one identity, a blank name / generic mime heals from the
    // extension (recent videos see the file again), and negative
    // sizes / future times / whitespace hashes stop corrupting the
    // totals, ordering and duplicate groups. Newest scanned wins a
    // twin pair.
    private fun storedMedia():List<LocalMediaPolicy.Entry>{
        val now=System.currentTimeMillis()
        val byUri=linkedMapOf<String,LocalMediaPolicy.Entry>()
        readableDatabase.rawQuery(
            "SELECT id,name,uri,size,mime,modified,hash,COALESCE(scanned,0) FROM media",
            null
        ).use{cursor->
            while(cursor.moveToNext()){
                val entry=LocalMediaPolicy.canonical(
                    cursor.getLong(0),cursor.getString(1).orEmpty(),
                    cursor.getString(2).orEmpty(),cursor.getLong(3),
                    cursor.getString(4).orEmpty(),cursor.getLong(5),
                    cursor.getString(6).orEmpty(),cursor.getLong(7),now
                )?:continue
                val old=byUri[entry.uri]
                if(old==null||entry.scanned>old.scanned||
                    (entry.scanned==old.scanned&&entry.modified>=old.modified)
                )byUri[entry.uri]=entry
            }
        }
        return byUri.values.toList()
    }
    @Synchronized fun put(name:String, uri:String, size:Long, mime:String, modified:Long, hash:String, scannedAt:Long=System.currentTimeMillis()) {
        val now=System.currentTimeMillis()
        val entry=LocalMediaPolicy.canonical(
            0L,name,uri,size,mime,modified,hash,scannedAt,now
        )?:return
        val v=ContentValues().apply {
            put("name",entry.name);put("uri",entry.uri);put("size",entry.size)
            put("mime",entry.mime);put("modified",entry.modified)
            put("hash",entry.hash);put("scanned",entry.scanned)
        }
        if(writableDatabase.insertWithOnConflict("media",null,v,SQLiteDatabase.CONFLICT_REPLACE)==-1L)throw IllegalStateException("Failed to restore or persist media row")
    }

    /**
     * P0-04: [put] for a whole incremental-backup delta with one compiled
     * INSERT OR REPLACE rebound per row instead of a fresh ContentValues and
     * SQL build per row. Same values, same per-row scanned stamp, and the
     * same per-row lock granularity as calling the @Synchronized [put] in a
     * loop; a SQLiteException becomes the same IllegalStateException [put]
     * threw for its -1 result. No statement is compiled for an empty list.
     */
    fun putAll(items:List<MediaItem>){
        if(items.isEmpty())return
        writableDatabase.compileStatement("INSERT OR REPLACE INTO media(name,uri,size,mime,modified,hash,scanned) VALUES(?,?,?,?,?,?,?)").use{statement->
            items.forEach{item->
                val now=System.currentTimeMillis()
                val entry=LocalMediaPolicy.canonical(
                    item.id,item.name,item.uri,item.size,item.mime,
                    item.modified,item.hash,now,now
                )?:return@forEach
                synchronized(this){
                statement.clearBindings()
                statement.bindString(1,entry.name)
                statement.bindString(2,entry.uri)
                statement.bindLong(3,entry.size)
                statement.bindString(4,entry.mime)
                statement.bindLong(5,entry.modified)
                statement.bindString(6,entry.hash)
                statement.bindLong(7,entry.scanned)
                try{statement.executeInsert()}catch(error:android.database.sqlite.SQLiteException){
                        throw IllegalStateException("Failed to restore or persist media row",error)
                    }
                }
            }
        }
    }

    /** Remove stale cache rows only beneath the selected SAF tree after a complete scan. */
    @Synchronized fun pruneLocalTree(treeUri:String, scanStartedAt:Long):Int {
        val now=System.currentTimeMillis()
        val prefix=treeUri.trim().trimEnd('/')+"/document/"
        return writableDatabase.delete(
            "media",
            "substr(trim(uri),1,CAST(? AS INTEGER))=? AND MIN(MAX(COALESCE(scanned,0),0),$now)<CAST(? AS INTEGER)",
            arrayOf(
                prefix.length.toString(),prefix,
                scanStartedAt.coerceIn(0L,now).toString()
            )
        )
    }
    fun items(query:String="", type:String="all"): List<MediaItem> {
        val cleanQuery=query.trim()
        return storedMedia()
            .filter{entry->
                (cleanQuery.isEmpty()||
                    entry.name.contains(cleanQuery,ignoreCase=true))&&
                when(type){
                    "video"->entry.mime.startsWith("video/")
                    "audio"->entry.mime.startsWith("audio/")
                    else->true
                }
            }
            .sortedWith(
                compareByDescending<LocalMediaPolicy.Entry>{it.modified}
                    .thenByDescending{it.id}
            )
            .map{it.toMediaItem()}
    }
    fun recentVideos(limit:Int=12):List<MediaItem> =
        items(type="video").take(limit.coerceIn(1,100))
    fun estimatedIndexBytes():Long {
        val local=readableDatabase.rawQuery("SELECT COALESCE(SUM(LENGTH(CAST(COALESCE(name,'') AS BLOB))+LENGTH(CAST(COALESCE(uri,'') AS BLOB))+LENGTH(CAST(COALESCE(mime,'') AS BLOB))+LENGTH(CAST(COALESCE(hash,'') AS BLOB))+32),0) FROM media",null).use{if(it.moveToFirst())it.getLong(0)else 0L}
        val remote=readableDatabase.rawQuery("SELECT COALESCE(SUM(LENGTH(CAST(COALESCE(account_url,'') AS BLOB))+LENGTH(CAST(COALESCE(path,'') AS BLOB))+LENGTH(CAST(COALESCE(name,'') AS BLOB))+LENGTH(CAST(COALESCE(modified,'') AS BLOB))+LENGTH(CAST(COALESCE(mime,'') AS BLOB))+LENGTH(CAST(COALESCE(hash,'') AS BLOB))+48),0) FROM remote_inventory",null).use{if(it.moveToFirst())it.getLong(0)else 0L}
        return local+remote
    }
    fun count()=storedMedia().size
    fun totalSize()=storedMedia().sumOf{it.size}
    // Aggregate twin of items() for Insights, over the same canonical
    // storedMedia() rows items() maps (twin collapse, blank-name uri
    // fallback, floored size, lower-cased mime): a raw SQL aggregate
    // over media would resurrect the pre-canonicalisation totals, so
    // the fold runs on canonical entries in one pass with no MediaItem
    // mapping or sort. entry.mime is already trimmed/lower-cased with
    // parameters stripped by LocalMediaPolicy.canonicalMime, so the
    // startsWith tests are exactly Insights' mimeSpelling tests.
    fun libraryTotals():LibraryTotals{
        var files=0;var bytes=0L;var videos=0;var audio=0
        for(entry in storedMedia()){
            files++;bytes+=entry.size
            if(entry.mime.startsWith("video/"))videos++
            else if(entry.mime.startsWith("audio/"))audio++
        }
        return LibraryTotals(files,bytes,videos,audio)
    }
    // Same hash identity as DuplicateDetectionEngine (P12): raw/prefixed/JSON
    // spellings of one digest group together, "null"/"{}" never groups.
    fun dupes(): List<List<MediaItem>> = items().mapNotNull { item -> DuplicateDetectionEngine.duplicateHashKey(item.hash)?.let { it to item } }.groupBy({ it.first }, { it.second }).values.filter { it.size>1 }
    fun remove(uri:String) {
        val clean=LocalMediaPolicy.canonicalUri(uri)
        if(clean.isBlank())return
        writableDatabase.delete("media","trim(uri)=?",arrayOf(clean))
    }
    // ActivityLogPolicy.canonical at write, read, export and both
    // restore paths: restored rows get the same secret redaction as
    // live AppLog entries, a future time cannot pin a row at the top
    // of the log, blank rows are dropped, and an incremental restore
    // no longer duplicates the whole log on every run.
    fun operation(action:String,detail:String) { val now=System.currentTimeMillis();ActivityLogPolicy.canonical(action,detail,now,now)?.let{entry->writableDatabase.insert("operations",null,ContentValues().apply { put("action",entry.action);put("detail",entry.detail);put("time",entry.time) })} }
    // limit caps the SQL window exactly as the fixed LIMIT 200 did
    // (canonical filtering still runs after it, so a blank/redacted row
    // inside the window is dropped, not backfilled); the default keeps
    // logs() byte-identical. One formatter per call, not per row.
    fun logs(limit:Int=200):List<String> { val x=mutableListOf<String>();val now=System.currentTimeMillis();val format=java.text.SimpleDateFormat("MM-dd HH:mm",java.util.Locale.getDefault());readableDatabase.rawQuery("SELECT action,detail,time FROM operations ORDER BY MIN(MAX(time,0),$now) DESC, id DESC LIMIT ?",arrayOf(limit.coerceIn(0,200).toString())).use{while(it.moveToNext())ActivityLogPolicy.canonical(it.getString(0).orEmpty(),it.getString(1).orEmpty(),it.getLong(2),now)?.let{entry->x+="${format.format(java.util.Date(entry.time))} • ${entry.action} • ${entry.detail}"}}; return x }
    fun clearLogs(){writableDatabase.delete("operations",null,null)}
    fun activitySnapshot():JSONArray{val rows=JSONArray();val now=System.currentTimeMillis();val seen=mutableSetOf<ActivityLogPolicy.Entry>();readableDatabase.rawQuery("SELECT action,detail,time FROM operations ORDER BY MIN(MAX(time,0),$now), id",null).use{while(it.moveToNext())ActivityLogPolicy.canonical(it.getString(0).orEmpty(),it.getString(1).orEmpty(),it.getLong(2),now)?.let{entry->if(seen.add(entry))rows.put(JSONObject().put("action",entry.action).put("detail",entry.detail).put("time",entry.time))}};return rows}
    // Backup export honours the current diagnostic-logging setting; the raw
    // snapshot above stays for the in-app activity timeline.
    fun exportableActivitySnapshot():JSONArray=
        if(BackupPrivacyExportPolicy.decide(recentHistoryEnabled(),SettingsRepository(appContext).read().diagnosticLoggingEnabled).activity)activitySnapshot() else JSONArray()
    private fun insertRestoredActivity(db:SQLiteDatabase,root:JSONObject,clearFirst:Boolean){
        if(clearFirst)db.delete("operations",null,null)
        val now=System.currentTimeMillis()
        val seen=mutableListOf<ActivityLogPolicy.Entry>()
        if(!clearFirst)db.rawQuery("SELECT action,detail,time FROM operations",null).use{while(it.moveToNext())ActivityLogPolicy.canonical(it.getString(0).orEmpty(),it.getString(1).orEmpty(),it.getLong(2),now)?.let{entry->seen+=entry}}
        val rows=root.optJSONArray("activity")?:JSONArray()
        // One compiled INSERT rebound per restored row instead of a fresh
        // ContentValues and SQL build per row; clearFirst, the single
        // now, canonical entry, dedupe (seen updated before insert) and
        // insertOrThrow failure semantics (executeInsert throws) are
        // unchanged.
        db.compileStatement("INSERT INTO operations(action,detail,time) VALUES(?,?,?)").use{statement->
            for(i in 0 until rows.length()){
                val x=rows.optJSONObject(i)?:continue
                // A missing time stays 0 = unknown; restore used to invent
                // "now" for it, claiming the event just happened.
                val rawTime=x.optLong("time",0L)
                val entry=ActivityLogPolicy.canonical(x.optString("action"),x.optString("detail"),rawTime,now)?:continue
                // A future time clamps to a different "now" on every
                // restore, so exact-triple dedupe alone re-added the same
                // future-dated row each time; match it by action/detail.
                val duplicate=entry in seen||(rawTime>now&&seen.any{
                    it.action==entry.action&&it.detail==entry.detail&&it.time>0L
                })
                if(duplicate)continue
                seen+=entry
                statement.clearBindings()
                statement.bindString(1,entry.action);statement.bindString(2,entry.detail);statement.bindLong(3,entry.time)
                statement.executeInsert()
            }
        }
    }
    // Stored source rows of one canonical account: SQL trim/rtrim only
    // reached padding and a trailing slash, never a host-case or
    // default-port spelling ("https://EXAMPLE.com:443/") that
    // canonicalUrl now folds onto the same identity, so matching runs
    // in Kotlin over the stored spellings and writes go by id.
    private fun sourceIds(db:SQLiteDatabase,clean:String):List<Long>{
        if(clean.isBlank())return emptyList()
        return db.rawQuery("SELECT id,url FROM sources ORDER BY id",null).use{cursor->buildList{while(cursor.moveToNext())if(SourceAccountPolicy.canonicalUrl(cursor.getString(1).orEmpty())==clean)add(cursor.getLong(0))}}
    }
    fun saveSource(url:String,token:String,path:String="/"){
        val clean=SourceAccountPolicy.canonicalUrl(url);if(!SourceAccountPolicy.isValidUrl(clean))return
        val db=writableDatabase;db.transaction{
            // Re-saving must not REPLACE the row: that reset protected/
            // active/tier and changed the id of an existing account.
            val ids=sourceIds(db,clean)
            if(ids.isNotEmpty()){
                // Heal the spelling on the first twin only; rewriting
                // every twin to the same url would break UNIQUE(url),
                // and so would healing when a later twin already
                // stores the canonical spelling exactly.
                val canonicalStored=db.rawQuery("SELECT 1 FROM sources WHERE url=? AND id<>? LIMIT 1",arrayOf(clean,ids.first().toString())).use{it.moveToFirst()}
                db.update("sources",ContentValues().apply{if(!canonicalStored)put("url",clean);put("token","");put("path",SourceAccountPolicy.canonicalPath(path))},"id=?",arrayOf(ids.first().toString()))
                if(ids.size>1)ids.forEach{db.update("sources",ContentValues().apply{put("token","")},"id=?",arrayOf(it.toString()))}
            }else{
                db.insertWithOnConflict("sources",null,ContentValues().apply{put("url",clean);put("token","");put("path",SourceAccountPolicy.canonicalPath(path));put("synced",0);put("account_name",SourceAccountPolicy.hostOf(clean));put("tier","FULL")},SQLiteDatabase.CONFLICT_IGNORE)
            }
        }
    }
    fun sources():List<Pair<String,String>> = accounts().map{it.baseUrl to ""}
    fun accounts():List<AccountProfile>{
        val byUrl=linkedMapOf<String,AccountProfile>()
        readableDatabase.rawQuery("SELECT id,account_name,url,tier,protected,active FROM sources ORDER BY id",null).use{cursor->
            while(cursor.moveToNext()){
                val url=SourceAccountPolicy.canonicalUrl(cursor.getString(2).orEmpty())
                if(!SourceAccountPolicy.isValidUrl(url))continue
                val name=SourceAccountPolicy.canonicalName(cursor.getString(1).orEmpty(),url)
                val completed=AccountSafety.isCompleted(name)
                // SourceAccountPolicy.canonicalTier(name,tier) inlined
                // verbatim (trim/upper, TEMP else FULL) so the completed
                // flag computed for protection is reused by tierFor
                // instead of running the completed regex a second time
                // per account; keep in sync with canonicalTier.
                val rawTier=cursor.getString(3).orEmpty().trim().uppercase()
                val profile=AccountProfile(cursor.getLong(0),name,url,AccountTokenKey.current(url),AccountSafety.tierFor(name,if(rawTier=="TEMP")"TEMP" else "FULL",completed),cursor.getInt(4)!=0||completed,cursor.getInt(5)!=0)
                val twin=byUrl[url]
                byUrl[url]=if(twin==null)profile else twin.copy(protected=twin.protected||profile.protected,active=twin.active||profile.active)
            }
        }
        return byUrl.values.sortedBy{it.name.lowercase()}
    }
    fun setAccount(url:String,name:String,tier:String,protected:Boolean){val clean=SourceAccountPolicy.canonicalUrl(url);val cleanName=SourceAccountPolicy.canonicalName(name,clean);val db=writableDatabase;sourceIds(db,clean).forEach{db.update("sources",ContentValues().apply{put("account_name",cleanName);put("tier",SourceAccountPolicy.canonicalTier(cleanName,tier));put("protected",if(protected||AccountSafety.isCompleted(cleanName))1 else 0)},"id=?",arrayOf(it.toString()))}}
    fun activateAccount(url:String){val clean=SourceAccountPolicy.canonicalUrl(url);val db=writableDatabase;db.transaction{val ids=sourceIds(db,clean);if(ids.isNotEmpty()){db.execSQL("UPDATE sources SET active=0");ids.forEach{db.update("sources",ContentValues().apply{put("active",1)},"id=?",arrayOf(it.toString()))}}}}
    fun removeAccount(url:String):Boolean{val db=writableDatabase;val ids=sourceIds(db,SourceAccountPolicy.canonicalUrl(url));return ids.count{db.delete("sources","id=?",arrayOf(it.toString()))>0}>0}
    // Prompt 14 identity: the same folder arrived as "/Movies" from one
    // screen and "/Movies/" from another, and the same account arrived
    // in another URL spelling (trailing slash, scheme/host case, the
    // default port written out, padding) after re-adding or restoring
    // it, and UNIQUE(account_url,path) treated them as different
    // favorites/recent rows: duplicates on screen, isFavorite answering
    // false for a favorited folder, and removal/rename missing the twin.
    // Writes, lookups, restore and the v25 twin migration now share the
    // one canonical account identity AccountTokenKey already defines
    // (a different host, non-default port or base path stays a
    // different account); the root "/" stays "/" and a blank path
    // stays blank.
    private fun normalizedAccount(account:String):String=AccountTokenKey.normalize(account)
    // Stored spellings of one canonical account in a table: SQL
    // trim/rtrim only reaches padding and a trailing slash, never a
    // host-case or default-port spelling ("https://EXAMPLE.com:443/")
    // that canonicalAccount now folds onto the same identity, so
    // matching runs in Kotlin over the distinct stored spellings.
    private fun storedAccountSpellings(db:SQLiteDatabase,table:String,cleanAccount:String,canonical:(String)->String):List<String>{
        if(cleanAccount.isBlank())return emptyList()
        val out=mutableListOf<String>()
        db.rawQuery("SELECT DISTINCT account_url FROM $table",null).use{cursor->while(cursor.moveToNext()){val stored=cursor.getString(0).orEmpty();if(canonical(stored)==cleanAccount)out+=stored}}
        return out
    }
    private fun deleteStoredAccountSpellings(db:SQLiteDatabase,table:String,cleanAccount:String,canonical:(String)->String){
        storedAccountSpellings(db,table,cleanAccount,canonical).forEach{spelling->db.delete(table,"account_url=?",arrayOf(spelling))}
    }
    private fun normalizedEntryPath(path:String):String{
        val trimmed=path.trim()
        if(trimmed.isBlank())return trimmed
        // Repeated slashes and "." segments are the same folder spelled
        // another way ("//Movies//Series/", "/Movies/./Series" from a
        // restored backup or a joined path): collapse them so they do
        // not twin against "/Movies/Series". ".." is kept as written
        // (never resolved into a different folder), a leading slash is
        // preserved, a relative path stays relative, and names like
        // ".hidden" or "..." are untouched.
        val segments=trimmed.split('/').filter{it.isNotEmpty()&&it!="."}
        return when{
            segments.isEmpty()->if(trimmed.startsWith('/'))"/" else trimmed
            trimmed.startsWith('/')->"/"+segments.joinToString("/")
            else->segments.joinToString("/")
        }
    }
    // Prompt 14 blank label: a favorite added or restored with an empty
    // label showed as a nameless row (recent files already fell back to
    // the file name on read; favorites never did). The display label is
    // now derived in one place -- the typed label trimmed, else the last
    // path segment, else the path itself for the root -- and applied on
    // write, on restore, and on read so rows stored blank earlier heal
    // on screen without a migration. A custom rename is untouched.
    private fun favoriteLabel(label:String,entryPath:String):String=
        label.trim().ifBlank{entryPath.substringAfterLast('/').ifBlank{entryPath}}
    // Prompt 14 blank kind: re-adding or restoring a favorite with no kind
    // captured overwrote "file"/"video/mp4" with blank, so the row then
    // opened as if its file path were a folder (FavoriteOpenTarget). A
    // blank kind means "not captured", never a real kind: keep the stored
    // one, and trim a captured kind like the label. With no stored kind
    // the blank stays blank -- file vs folder is never guessed.
    private fun favoriteKind(kind:String,existingKind:String):String=
        kind.trim().ifBlank{existingKind.trim()}
    fun favorite(account:String,path:String,label:String,kind:String,addedAt:Long=System.currentTimeMillis()){
        val accountUrl=normalizedAccount(account);val entryPath=normalizedEntryPath(path)
        // Prompt 14 blank identity: a row with no account or no path
        // (a partial/hand-edited backup, or a caller with no active
        // account yet) can never be opened, shows nameless, counts as
        // an orphan forever, and exports back into every backup.
        // Blank identity is not a favorite/recent entry: skip it on
        // write and on restore instead of storing a dead row.
        if(accountUrl.isBlank()||entryPath.isBlank())return
        val db=writableDatabase
        val existing=db.rawQuery("SELECT label,added_at,kind FROM favorites WHERE account_url=? AND path=?",arrayOf(accountUrl,entryPath)).use{if(it.moveToFirst())Triple(it.getString(0),it.getLong(1),it.getString(2).orEmpty())else null}
        // Re-adding with no label captured must not erase a custom name.
        val keptLabel=label.ifBlank{existing?.first.orEmpty()}
        db.insertWithOnConflict("favorites",null,ContentValues().apply{put("account_url",accountUrl);put("path",entryPath);put("label",favoriteLabel(keptLabel,entryPath));put("kind",favoriteKind(kind,existing?.third.orEmpty()));put("added_at",if(existing!=null&&existing.second>0)saneAddedAt(existing.second) else saneAddedAt(addedAt))},SQLiteDatabase.CONFLICT_REPLACE)
    }
    fun favorites():List<Triple<String,String,String>>{val a=mutableListOf<Triple<String,String,String>>();readableDatabase.rawQuery("SELECT account_url,path,label FROM favorites ORDER BY label COLLATE NOCASE",null).use{while(it.moveToNext())a+=Triple(it.getString(0),it.getString(1),favoriteLabel(it.getString(2).orEmpty(),it.getString(1)))};return a}
    fun favoriteEntries():List<FavoriteEntry>{val out=mutableListOf<FavoriteEntry>();readableDatabase.rawQuery("SELECT account_url,path,label,kind,added_at FROM favorites ORDER BY label COLLATE NOCASE",null).use{while(it.moveToNext())out+=FavoriteEntry(it.getString(0),it.getString(1),favoriteLabel(it.getString(2).orEmpty(),it.getString(1)),it.getString(3),saneAddedAt(it.getLong(4)))};return out}
    fun removeFavorite(account:String,path:String){writableDatabase.delete("favorites","account_url=? AND path=?",arrayOf(normalizedAccount(account),normalizedEntryPath(path)))}
    // Prompt 14 rename: a favorite's label is the file/folder name captured
    // when it was added, with no way to give it a recognisable name (two
    // accounts can hold identically named folders). Renaming touches only
    // the label of the exact account+path row: path, kind and added_at are
    // preserved, a blank name changes nothing, and the result says whether
    // a row actually changed so the UI toast can be honest. The label is
    // already exported/restored with backups, so a custom name survives.
    fun renameFavorite(account:String,path:String,newLabel:String):Boolean{
        val label=newLabel.trim()
        if(label.isBlank())return false
        return writableDatabase.update("favorites",ContentValues().apply{put("label",label)},"account_url=? AND path=?",arrayOf(normalizedAccount(account),normalizedEntryPath(path)))>0
    }
    // Prompt 14: menus always offered "Add favorite" even for an existing
    // favorite, with no way to tell or undo from there. isFavorite lets the
    // menu label itself honestly; toggleFavorite flips and reports the new
    // state so the toast can match what actually happened.
    fun isFavorite(account:String,path:String):Boolean=readableDatabase.rawQuery("SELECT 1 FROM favorites WHERE account_url=? AND path=? LIMIT 1",arrayOf(normalizedAccount(account),normalizedEntryPath(path))).use{it.moveToFirst()}
    fun toggleFavorite(account:String,path:String,label:String,kind:String):Boolean{
        if(normalizedAccount(account).isBlank()||normalizedEntryPath(path).isBlank())return false
        return if(isFavorite(account,path)){removeFavorite(account,path);false}
        else{favorite(account,path,label,kind);true}
    }
    // Prompt 14 recent history: reads show the newest 50, so storage is
    // pruned to the same newest 50 on every add instead of growing forever
    // with rows the user can never see. Ties on the same millisecond break
    // by row id so ordering is deterministic.
    // Prompt 14 opened sanity: a restored/hand-edited opened time in the
    // far future (or negative) used to pin that row at the top of the
    // recent list forever -- newer real openings could never pass it and
    // pruning kept it while evicting real rows -- or bury it at the
    // bottom to be pruned first. An opening cannot be in the future or
    // before the epoch, so clamp to [0, now] on restore, and order/prune/
    // report by the clamped value so rows stored before this heal too.
    private fun saneOpened(opened:Long,now:Long=System.currentTimeMillis()):Long=opened.coerceIn(0L,now)
    // Prompt 14 added-at sanity, the favorite twin of saneOpened: a
    // restored/hand-edited future added_at pinned its row at the top of
    // the "newest added" sort forever and exported back into every
    // backup, while a negative value is not a real stamp either. Future
    // clamps to now; negative becomes 0 = unknown (never fabricated),
    // so unknown rows still sort last. Applied on write, restore, twin
    // merge, and read, so rows stored before this heal without a
    // migration.
    private fun saneAddedAt(addedAt:Long,now:Long=System.currentTimeMillis()):Long=
        if(addedAt<=0L)0L else addedAt.coerceAtMost(now)
    // Prompt 12 last-run sanity: a restored/hand-edited last_run_at in
    // the future made the rule card claim a run that has not happened
    // yet (and preview re-saved it verbatim), while 0/negative printed
    // a 1970 date instead of "never run". The column is nullable, so
    // non-positive becomes null = never run (never fabricated) and a
    // future stamp clamps to now. Applied on save, update, restore,
    // and read, so rows stored before this heal without a migration
    // and export healed.
    private fun saneLastRunAt(lastRunAt:Long?,now:Long=System.currentTimeMillis()):Long?=
        if(lastRunAt==null||lastRunAt<=0L)null else lastRunAt.coerceAtMost(now)
    // Prompt 12 item-result updated-at sanity, the per-item twin of
    // saneLastRunAt: a restored/hand-edited future updated_at claimed
    // an item result from a run that has not happened yet and was
    // re-exported into every backup, while a missing/negative stamp
    // was silently replaced with "now" on restore. The column is NOT
    // NULL, so non-positive/missing becomes 0 = unknown (never
    // fabricated, like favorite added_at) and a future stamp clamps
    // to now. Applied on restore, read, and export, so rows stored
    // before this heal without a migration.
    private fun saneItemResultUpdatedAt(updatedAt:Long,now:Long=System.currentTimeMillis()):Long=
        if(updatedAt<=0L)0L else updatedAt.coerceAtMost(now)
    private fun pruneRecent(table:String){val now=System.currentTimeMillis();writableDatabase.execSQL("DELETE FROM $table WHERE id NOT IN (SELECT id FROM $table ORDER BY MIN(MAX(opened,0),$now) DESC, id DESC LIMIT 50)")}
    fun addRecent(account:String,path:String){if(!recentHistoryEnabled())return;val accountUrl=normalizedAccount(account);val entryPath=normalizedEntryPath(path);if(accountUrl.isBlank()||entryPath.isBlank())return;writableDatabase.insertWithOnConflict("recent_locations",null,ContentValues().apply{put("account_url",accountUrl);put("path",entryPath);put("opened",System.currentTimeMillis())},SQLiteDatabase.CONFLICT_REPLACE);pruneRecent("recent_locations")}
    fun recent():List<Triple<String,String,Long>>{val a=mutableListOf<Triple<String,String,Long>>();val now=System.currentTimeMillis();readableDatabase.rawQuery("SELECT account_url,path,opened FROM recent_locations ORDER BY MIN(MAX(opened,0),$now) DESC, id DESC LIMIT 50",null).use{while(it.moveToNext())a+=Triple(it.getString(0),it.getString(1),saneOpened(it.getLong(2),now))};return a}
    // Prompt 14 blank recent-file label/kind: re-adding or restoring a
    // recent file with no label/kind captured overwrote the stored
    // "video/mp4" with blank (read then fell back to generic "file")
    // and stored a nameless row that export carried on. Blank means
    // "not captured": keep the stored value, trim a captured one, and
    // with nothing stored fall back to the path name / "file" (this
    // table holds files by definition, unlike favorites). Applied on
    // write, restore, twin collapse, and read so old blank rows heal.
    private fun recentFileLabel(label:String,existingLabel:String,entryPath:String):String=
        label.trim().ifBlank{existingLabel.trim()}.ifBlank{entryPath.substringAfterLast('/').ifBlank{entryPath}}
    private fun recentFileKind(kind:String,existingKind:String):String=
        kind.trim().ifBlank{existingKind.trim()}.ifBlank{"file"}
    fun addRecentFile(account:String,path:String,label:String=path.substringAfterLast('/'),kind:String="file"){
        if(!recentHistoryEnabled())return
        val accountUrl=normalizedAccount(account);val entryPath=normalizedEntryPath(path)
        if(accountUrl.isBlank()||entryPath.isBlank())return
        val db=writableDatabase
        val existing=db.rawQuery("SELECT label,kind FROM recent_files WHERE account_url=? AND path=?",arrayOf(accountUrl,entryPath)).use{if(it.moveToFirst())it.getString(0).orEmpty() to it.getString(1).orEmpty() else null}
        db.insertWithOnConflict("recent_files",null,ContentValues().apply{put("account_url",accountUrl);put("path",entryPath);put("opened",System.currentTimeMillis());put("label",recentFileLabel(label,existing?.first.orEmpty(),entryPath));put("kind",recentFileKind(kind,existing?.second.orEmpty()))},SQLiteDatabase.CONFLICT_REPLACE);pruneRecent("recent_files")
    }
    fun recentFiles():List<Triple<String,String,Long>>{val a=mutableListOf<Triple<String,String,Long>>();val now=System.currentTimeMillis();readableDatabase.rawQuery("SELECT account_url,path,opened FROM recent_files ORDER BY MIN(MAX(opened,0),$now) DESC, id DESC LIMIT 50",null).use{while(it.moveToNext())a+=Triple(it.getString(0),it.getString(1),saneOpened(it.getLong(2),now))};return a}
    fun recentFileEntries():List<RecentFileEntry>{val out=mutableListOf<RecentFileEntry>();val now=System.currentTimeMillis();readableDatabase.rawQuery("SELECT account_url,path,opened,label,kind FROM recent_files ORDER BY MIN(MAX(opened,0),$now) DESC, id DESC LIMIT 50",null).use{while(it.moveToNext())out+=RecentFileEntry(it.getString(0),it.getString(1),saneOpened(it.getLong(2),now),recentFileLabel(it.getString(3).orEmpty(),"",it.getString(1)),recentFileKind(it.getString(4).orEmpty(),""))};return out}
    @Synchronized fun clearRecentHistory(){val db=writableDatabase;db.transaction{db.delete("recent_files",null,null);db.delete("recent_locations",null,null)}}
    fun removeRecentFile(account:String,path:String){writableDatabase.delete("recent_files","account_url=? AND path=?",arrayOf(normalizedAccount(account),normalizedEntryPath(path)))}
    // A stale recent folder could only be removed by clearing all history;
    // files already had single removal. This gives folders the same.
    fun removeRecentLocation(account:String,path:String){writableDatabase.delete("recent_locations","account_url=? AND path=?",arrayOf(normalizedAccount(account),normalizedEntryPath(path)))}
    // Prompt 14 orphans: removing an account leaves its favorites and
    // recent rows behind, unopenable and removable only one by one.
    // Cleanup is explicit (never automatic on account removal, so
    // re-adding the same account URL restores them): the UI shows
    // orphanFavoriteRecentCount first and confirms before removing.
    // Account identity here is the canonical one (AccountTokenKey), not
    // the raw spelling: an account re-added as "https://A.example:443/"
    // is the same account whose favorites were stored under
    // "https://a.example", and a raw NOT IN comparison counted those
    // rows as orphans and deleted them on cleanup.
    private fun orphanRowIds(db:SQLiteDatabase,table:String,existing:Set<String>):List<Long>{
        val ids=mutableListOf<Long>()
        db.rawQuery("SELECT id,account_url FROM $table",null).use{while(it.moveToNext())if(AccountTokenKey.normalize(it.getString(1).orEmpty()) !in existing)ids+=it.getLong(0)}
        return ids
    }
    private fun normalizedExistingAccounts(existingAccounts:Collection<String>):Set<String> =
        existingAccounts.filter{it.isNotBlank()}.map{AccountTokenKey.normalize(it)}.toSet()
    fun orphanFavoriteRecentCount(existingAccounts:Collection<String>):Int{
        val existing=normalizedExistingAccounts(existingAccounts)
        return listOf("favorites","recent_files","recent_locations").sumOf{table->orphanRowIds(readableDatabase,table,existing).size}
    }
    @Synchronized fun removeOrphanFavoritesAndRecent(existingAccounts:Collection<String>):Int{
        val existing=normalizedExistingAccounts(existingAccounts)
        val db=writableDatabase;return db.transaction{
            var removed=0
            listOf("favorites","recent_files","recent_locations").forEach{table->
                orphanRowIds(db,table,existing).forEach{id->removed+=db.delete(table,"id=?",arrayOf(id.toString()))}
            }
            removed
        }
    }
    // P0-04: account-scope rows go through one compiled INSERT OR IGNORE
    // rebound per url (CONFLICT_IGNORE semantics, canonical/blank/duplicate
    // filtering and order unchanged); no statement is compiled when there
    // are no urls.
    fun newTask(type:String,source:String,target:String,total:Int,resumePayload:String="",accountUrls:Collection<String> = emptyList(),accountScopeKnown:Boolean=accountUrls.isNotEmpty()):Long{val database=writableDatabase;return database.transaction{val now=System.currentTimeMillis();val id=database.insert("operation_queue",null,ContentValues().apply{put("type",type.trim());put("source",source);put("target",target);put("total",total.coerceAtLeast(0));put("completed",0);put("status","Waiting");put("error","");put("created",now);put("updated",now);put("resume_payload",resumePayload);put("account_scope_known",if(accountScopeKnown)1 else 0)});val urls=accountUrls.map{OperationTaskPolicy.canonicalAccount(it)}.filter{it.isNotBlank()}.distinct();if(urls.isNotEmpty())database.compileStatement("INSERT OR IGNORE INTO operation_accounts(operation_id,account_url) VALUES(?,?)").use{statement->urls.forEach{url->statement.clearBindings();statement.bindLong(1,id);statement.bindString(2,url);statement.executeInsert()}};id}}
    private fun backfillOperationAccounts(database:SQLiteDatabase){
        val rows=mutableListOf<Pair<Long,String>>()
        database.rawQuery("SELECT id,resume_payload FROM operation_queue",null).use{while(it.moveToNext())rows+=it.getLong(0) to (it.getString(1)?:"")}
        if(rows.isEmpty())return
        // P0-04: the upgrade backfill walks every queued operation, so its
        // per-url insert and per-operation scope update reuse two compiled
        // statements instead of building ContentValues and SQL text per row.
        // INSERT OR IGNORE keeps CONFLICT_IGNORE semantics exactly (a
        // duplicate or NOT NULL row is skipped, never thrown), the update
        // result stays ignored, canonical/blank/duplicate filtering and
        // row/url order are unchanged, and the scope is still marked known
        // whenever the raw payload urls are non-empty. Both tables are
        // created immediately before this call in onUpgrade.
        database.compileStatement("INSERT OR IGNORE INTO operation_accounts(operation_id,account_url) VALUES(?,?)").use{insert->
            database.compileStatement("UPDATE operation_queue SET account_scope_known=1 WHERE id=?").use{markKnown->
                rows.forEach{(id,payload)->
                    val urls=OperationAccountScope.fromResumePayload(payload)
                    if(urls.isNotEmpty()){
                        urls.map{OperationTaskPolicy.canonicalAccount(it)}.filter{it.isNotBlank()}.distinct().forEach{url->insert.clearBindings();insert.bindLong(1,id);insert.bindString(2,url);insert.executeInsert()}
                        markKnown.clearBindings();markKnown.bindLong(1,id);markKnown.executeUpdateDelete()
                    }
                }
            }
        }
    }
    fun operationScopeKnown(operationId:Long):Boolean=readableDatabase.rawQuery("SELECT account_scope_known FROM operation_queue WHERE id=?",arrayOf(operationId.toString())).use{it.moveToFirst()&&it.getInt(0)!=0}
    fun operationAccounts(operationId:Long):List<String>{val out=mutableListOf<String>();readableDatabase.rawQuery("SELECT account_url FROM operation_accounts WHERE operation_id=? ORDER BY account_url",arrayOf(operationId.toString())).use{while(it.moveToNext())out+=OperationTaskPolicy.canonicalAccount(it.getString(0).orEmpty())};return out.filter{it.isNotBlank()}.distinct().sorted()}
    fun operationCountForAccount(accountUrl:String):Int?{
        val database=readableDatabase
        val hasUnknown=database.rawQuery("SELECT COUNT(*) FROM operation_queue WHERE account_scope_known=0",null).use{it.moveToFirst()&&it.getInt(0)>0}
        if(hasUnknown)return null
        val cleanAccount=OperationTaskPolicy.canonicalAccount(accountUrl)
        val operationIds=mutableSetOf<Long>()
        database.rawQuery("SELECT operation_id,account_url FROM operation_accounts",null).use{cursor->while(cursor.moveToNext())if(OperationTaskPolicy.canonicalAccount(cursor.getString(1).orEmpty())==cleanAccount)operationIds+=cursor.getLong(0)}
        return operationIds.size
    }
    fun updateTask(id:Long,status:String,completed:Int?=null,error:String?=null){val v=ContentValues().apply{put("status",OperationTaskPolicy.canonicalStatus(status));put("updated",System.currentTimeMillis());completed?.let{put("completed",it.coerceAtLeast(0))};error?.let{put("error",it)}};writableDatabase.update("operation_queue",v,"id=?",arrayOf(id.toString()))}
    /** Atomically records a successful retry and makes its failed origin non-retryable. */
    fun completeRetriedTask(retryId:Long,originId:Long,total:Int){
        val database=writableDatabase
        database.transaction{
            val retryUpdated=database.update("operation_queue",ContentValues().apply{put("status","Completed");put("completed",total.coerceAtLeast(0));put("updated",System.currentTimeMillis());put("error","")},"id=?",arrayOf(retryId.toString()))
            check(retryUpdated==1){"Retry task $retryId no longer exists"}
            val originUpdated=database.update("operation_queue",ContentValues().apply{put("status","Retried");put("updated",System.currentTimeMillis());put("error","Superseded by successful retry #$retryId")},"id=?",arrayOf(originId.toString()))
            check(originUpdated==1){"Original task $originId no longer exists"}
        }
    }
    fun tasks():List<FileOperation>{val now=System.currentTimeMillis();val out=mutableListOf<FileOperation>();readableDatabase.rawQuery("SELECT id,type,source,target,total,completed,status,error,created,updated,resume_payload FROM operation_queue ORDER BY id DESC LIMIT 200",null).use{while(it.moveToNext())out+=OperationTaskPolicy.canonical(FileOperation(it.getLong(0),it.getString(1)?:"",it.getString(2)?:"",it.getString(3)?:"",it.getInt(4),it.getInt(5),it.getString(6)?:"",it.getString(7)?:"",it.getLong(8),it.getLong(9),it.getString(10)?:""),now=now)};return out}
    /**
     * Same newest-200 rows, order and OperationTaskPolicy canonical
     * form as tasks(), without materializing resume_payload: the
     * operations center re-reads this list every 900 ms while a task
     * is active and renders none of the payload (retry state is
     * re-read by id through OperationQueue), so carrying up to 200
     * payload strings per refresh was pure allocation. Canonicalisation
     * never touches resumePayload, so this is tasks() with
     * resumePayload="" exactly; callers that need it must use tasks().
     */
    fun tasksForDisplay():List<FileOperation>{val now=System.currentTimeMillis();val out=mutableListOf<FileOperation>();readableDatabase.rawQuery("SELECT id,type,source,target,total,completed,status,error,created,updated FROM operation_queue ORDER BY id DESC LIMIT 200",null).use{while(it.moveToNext())out+=OperationTaskPolicy.canonical(FileOperation(it.getLong(0),it.getString(1)?:"",it.getString(2)?:"",it.getString(3)?:"",it.getInt(4),it.getInt(5),it.getString(6)?:"",it.getString(7)?:"",it.getLong(8),it.getLong(9)),now=now)};return out}
    // OperationTaskPolicy spellings: a stored " running " is the
    // same interrupted task as "Running" and must not survive
    // startup recovery as a phantom active row.
    fun markInterruptedTasks(){writableDatabase.execSQL("UPDATE operation_queue SET status='Failed',error='App closed before the operation finished; check the remote files before retrying',updated=? WHERE lower(trim(status)) IN ('waiting','running','paused')",arrayOf(System.currentTimeMillis()))}
    // ClipboardPolicy.canonical at save and read, so a stored
    // " move " still cuts, an unknown operation pastes nothing
    // instead of copying, and the signed raw URL is never persisted
    // or read back (paste re-resolves from account + path).
    fun saveClipboard(account:String,path:String,operation:String,items:List<RemoteEntry>){val db=writableDatabase;db.transaction{
            db.delete("app_clipboard",null,null);val now=System.currentTimeMillis()
            ClipboardPolicy.canonical(ClipboardSnapshot(account,path,operation,now,items),now)?.let{clip->
                // One compiled INSERT rebound per item instead of a fresh
                // ContentValues and SQL build per row; same canonical
                // snapshot, columns, order, single created stamp, url=""
                // (the signed raw URL is never persisted), and null hash
                // stays null. item_order is the distinct index into the
                // just-emptied table, so no conflict path is reachable.
                db.compileStatement("INSERT INTO app_clipboard(item_order,source_account,source_path,operation,created,name,path,is_dir,size,modified,url,type,hash) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?)").use{statement->
                    clip.items.forEachIndexed{index,item->
                        statement.clearBindings()
                        statement.bindLong(1,index.toLong());statement.bindString(2,clip.sourceAccount);statement.bindString(3,clip.sourcePath)
                        statement.bindString(4,clip.operation);statement.bindLong(5,now);statement.bindString(6,item.name)
                        statement.bindString(7,item.path);statement.bindLong(8,if(item.isDir)1L else 0L)
                        statement.bindLong(9,item.size);statement.bindString(10,item.modified);statement.bindString(11,"")
                        statement.bindLong(12,item.type.toLong())
                        if(item.hash==null)statement.bindNull(13) else statement.bindString(13,item.hash)
                        statement.executeInsert()
                    }
                }
            }
        }
    }
    fun clipboard():ClipboardSnapshot?{runCatching{writableDatabase.execSQL("UPDATE app_clipboard SET url='' WHERE url<>''")};val items=mutableListOf<RemoteEntry>();var account="";var path="/";var operation="COPY";var created=0L;readableDatabase.rawQuery("SELECT source_account,source_path,operation,created,name,path,is_dir,size,modified,url,type,hash FROM app_clipboard ORDER BY item_order",null).use{while(it.moveToNext()){account=it.getString(0)?:"";path=it.getString(1)?:"/";operation=it.getString(2)?:"COPY";created=it.getLong(3);items+=RemoteEntry(it.getString(4)?:"",it.getString(5)?:"",it.getInt(6)!=0,it.getLong(7),it.getString(8)?:"","",it.getInt(10),it.getString(11))}};return if(items.isEmpty())null else ClipboardPolicy.canonical(ClipboardSnapshot(account,path,operation,created,items))}
    fun clearClipboard(){writableDatabase.delete("app_clipboard",null,null)}
    // SavedBatchCommandPolicy.canonical at every boundary (save/read
    // and both restore paths below), so a raw restored mode/pattern
    // heals on first read and is never re-exported; an unknown mode
    // or blank pattern fails inert instead of numbering/inserting.
    private fun batchCommandValues(command:SavedBatchCommand):ContentValues{
        val c=SavedBatchCommandPolicy.canonical(command)
        return ContentValues().apply{put("name",c.name);put("mode",c.mode);put("first_arg",c.first);put("second_arg",c.second);put("created",System.currentTimeMillis())}
    }
    fun saveBatchCommand(name:String,mode:Int,first:String,second:String):Long=writableDatabase.insert("saved_batch_commands",null,batchCommandValues(SavedBatchCommand(0L,name,mode,first,second)))
    fun batchCommands():List<SavedBatchCommand>{val out=mutableListOf<SavedBatchCommand>();readableDatabase.rawQuery("SELECT id,name,mode,first_arg,second_arg FROM saved_batch_commands ORDER BY name COLLATE NOCASE",null).use{while(it.moveToNext())out+=SavedBatchCommandPolicy.canonical(SavedBatchCommand(it.getLong(0),it.getString(1).orEmpty(),it.getInt(2),it.getString(3).orEmpty(),it.getString(4).orEmpty()))};return out}
    // Both restore paths share this insert so blank/duplicate restored
    // names get one identifiable unique name per command, exactly as
    // restored automation rules already do.
    private fun insertRestoredBatchCommands(db:SQLiteDatabase,root:JSONObject){
        val commands=root.optJSONArray("savedBatchCommands")?:JSONArray()
        val taken=mutableSetOf<String>()
        // One compiled INSERT rebound per restored row instead of a fresh
        // ContentValues and SQL build per row; the unique restored name,
        // SavedBatchCommandPolicy.canonical values, per-row created stamp
        // and insertOrThrow failure semantics (executeInsert throws on
        // constraint failure) are exactly the current ones.
        db.compileStatement("INSERT INTO saved_batch_commands(name,mode,first_arg,second_arg,created) VALUES(?,?,?,?,?)").use{statement->
            for(i in 0 until commands.length()){
                val x=commands.optJSONObject(i)?:continue
                val name=SavedBatchCommandPolicy.uniqueRestoredName(x.optString("name"),taken,LanguageManager.rtl(appContext))
                val c=SavedBatchCommandPolicy.canonical(SavedBatchCommand(0L,name,x.optInt("mode"),x.optString("first"),x.optString("second")))
                statement.clearBindings()
                statement.bindString(1,c.name);statement.bindLong(2,c.mode.toLong())
                statement.bindString(3,c.first);statement.bindString(4,c.second)
                statement.bindLong(5,System.currentTimeMillis())
                statement.executeInsert()
            }
        }
    }
    fun removeBatchCommand(id:Long){writableDatabase.delete("saved_batch_commands","id=?",arrayOf(id.toString()))}
    fun saveAutomationRule(rule:AutomationRule):Long=writableDatabase.insert("automation_rules",null,ContentValues().apply{put("name",AutomationRuleManagement.canonicalRuleName(rule.name));put("extension",OrganizationRuleEngine.canonicalExtension(rule.extension));put("contains_text",OrganizationRuleEngine.canonicalContainsText(rule.containsText));put("target_path",OrganizationRuleEngine.canonicalRulePath(rule.targetPath));put("move",if(rule.move)1 else 0);put("created",System.currentTimeMillis());put("enabled",if(rule.enabled)1 else 0);put("priority",AutomationRuleManagement.canonicalPriority(rule.priority));put("min_size_bytes",rule.minSizeBytes);put("max_size_bytes",rule.maxSizeBytes);put("modified_before",rule.modifiedBeforeMillis);put("modified_after",rule.modifiedAfterMillis);put("path_prefix",OrganizationRuleEngine.canonicalRulePath(rule.pathPrefix));put("account_url",OrganizationRuleEngine.canonicalAccountUrl(rule.accountUrl));put("last_run_at",saneLastRunAt(rule.lastRunAtMillis));put("last_result",AutomationRuleRunTexts.canonicalLastResult(rule.lastResult))})
    fun updateAutomationRule(rule:AutomationRule){writableDatabase.update("automation_rules",ContentValues().apply{put("name",AutomationRuleManagement.canonicalRuleName(rule.name));put("extension",OrganizationRuleEngine.canonicalExtension(rule.extension));put("contains_text",OrganizationRuleEngine.canonicalContainsText(rule.containsText));put("target_path",OrganizationRuleEngine.canonicalRulePath(rule.targetPath));put("move",if(rule.move)1 else 0);put("enabled",if(rule.enabled)1 else 0);put("priority",AutomationRuleManagement.canonicalPriority(rule.priority));put("min_size_bytes",rule.minSizeBytes);put("max_size_bytes",rule.maxSizeBytes);put("modified_before",rule.modifiedBeforeMillis);put("modified_after",rule.modifiedAfterMillis);put("path_prefix",OrganizationRuleEngine.canonicalRulePath(rule.pathPrefix));put("account_url",OrganizationRuleEngine.canonicalAccountUrl(rule.accountUrl));put("last_run_at",saneLastRunAt(rule.lastRunAtMillis));put("last_result",AutomationRuleRunTexts.canonicalLastResult(rule.lastResult))},"id=?",arrayOf(rule.id.toString()))}
    fun updateAutomationRuleRun(id:Long,result:String,at:Long=System.currentTimeMillis()){writableDatabase.update("automation_rules",ContentValues().apply{put("last_run_at",saneLastRunAt(at)?:System.currentTimeMillis());put("last_result",AutomationRuleRunTexts.canonicalLastResult(result))},"id=?",arrayOf(id.toString()))}
    fun updateAutomationRulePreview(id:Long,result:String){writableDatabase.update("automation_rules",ContentValues().apply{put("last_result",AutomationRuleRunTexts.canonicalLastResult(result))},"id=?",arrayOf(id.toString()))}
    fun automationRules():List<AutomationRule>{val out=mutableListOf<AutomationRule>();readableDatabase.rawQuery("SELECT id,name,extension,contains_text,target_path,move,enabled,priority,min_size_bytes,max_size_bytes,modified_before,modified_after,path_prefix,account_url,last_run_at,last_result FROM automation_rules ORDER BY priority DESC,name COLLATE NOCASE,id",null).use{while(it.moveToNext())out+=AutomationRule(it.getLong(0),AutomationRuleManagement.canonicalRuleName(it.getString(1).orEmpty()),OrganizationRuleEngine.canonicalExtension(it.getString(2).orEmpty()),OrganizationRuleEngine.canonicalContainsText(it.getString(3).orEmpty()),OrganizationRuleEngine.canonicalRulePath(it.getString(4).orEmpty()),it.getInt(5)!=0,it.getInt(6)!=0,AutomationRuleManagement.canonicalPriority(it.getInt(7)),if(it.isNull(8))null else it.getLong(8),if(it.isNull(9))null else it.getLong(9),if(it.isNull(10))null else it.getLong(10),if(it.isNull(11))null else it.getLong(11),OrganizationRuleEngine.canonicalRulePath(it.getString(12).orEmpty()),OrganizationRuleEngine.canonicalAccountUrl(it.getString(13).orEmpty()),saneLastRunAt(if(it.isNull(14))null else it.getLong(14)),AutomationRuleRunTexts.canonicalLastResult(it.getString(15).orEmpty()))};return out}
    // Prompt 12: per-item rule results were only ever removed with their
    // rule, so every run added rows forever and backups carried them all,
    // although results are only reachable from an operation and tasks()
    // shows the newest 200. Keep results for the newest 200 operations
    // (by their latest row), pruning once per newly seen operation so a
    // run recording thousands of items does not rescan on every item.
    @Volatile private var lastPrunedRuleResultOperation:Long=Long.MIN_VALUE
    // Item status is written/read/exported through canonicalItemStatus
    // so a restored " completed " counts and labels like the live form.
    fun recordAutomationRuleItemResult(ruleId:Long,operationId:Long,itemPath:String,status:String,error:String=""){
        writableDatabase.insertWithOnConflict("automation_rule_item_results",null,ContentValues().apply{
            put("rule_id",ruleId);put("operation_id",operationId);put("item_path",normalizedEntryPath(itemPath));put("status",AutomationRuleRunTexts.canonicalItemStatus(status));put("error",AutomationRuleRunTexts.canonicalItemError(error));put("updated_at",System.currentTimeMillis())
        },SQLiteDatabase.CONFLICT_REPLACE)
        if(operationId!=lastPrunedRuleResultOperation){
            lastPrunedRuleResultOperation=operationId
            writableDatabase.execSQL("DELETE FROM automation_rule_item_results WHERE operation_id NOT IN (SELECT operation_id FROM automation_rule_item_results GROUP BY operation_id ORDER BY MAX(id) DESC LIMIT 200)")
        }
    }
    // Prompt 12 item-path spelling: "//Movies//a.mkv" and
    // "/Movies/./a.mkv" are the same item as "/Movies/a.mkv", but the
    // UNIQUE(operation_id,item_path) identity compared spellings, so a
    // merged/hand-edited backup (or a joined live path) kept both
    // twins and the card counted one file twice. Recording and
    // restore now write the canonical normalizedEntryPath identity
    // favorites/recents already share, so CONFLICT_REPLACE collapses
    // twins last-write-wins; reading dedupes by that identity (last
    // row wins) so twins stored before this heal on screen and in
    // the counts without a migration. ".." and ".hidden" are kept
    // as written, exactly as in normalizedEntryPath.
    fun automationRuleItemResults(operationId:Long):List<AutomationRuleItemResult>{
        val byPath=LinkedHashMap<String,AutomationRuleItemResult>()
        readableDatabase.rawQuery("SELECT rule_id,operation_id,item_path,status,error,updated_at FROM automation_rule_item_results WHERE operation_id=? ORDER BY id",arrayOf(operationId.toString())).use{
            while(it.moveToNext()){
                val path=normalizedEntryPath(it.getString(2))
                byPath.remove(path)
                byPath[path]=AutomationRuleItemResult(it.getLong(0),it.getLong(1),path,AutomationRuleRunTexts.canonicalItemStatus(it.getString(3)),AutomationRuleRunTexts.canonicalItemError(it.getString(4).orEmpty()),saneItemResultUpdatedAt(it.getLong(5)))
            }
        }
        return byPath.values.toList()
    }
    // Prompt 12: deleting a rule left its per-item results behind forever
    // (no foreign-key cascade); they resurfaced in backups as orphans.
    // Remove both in one transaction, scoped to this rule only.
    fun removeAutomationRule(id:Long){val db=writableDatabase;db.transaction{db.delete("automation_rule_item_results","rule_id=?",arrayOf(id.toString()));db.delete("automation_rules","id=?",arrayOf(id.toString()))}}
    private fun workflowValues(workflow:SavedWorkflow,includeCreated:Boolean=true):ContentValues{
        val w=SavedWorkflowPolicy.canonical(workflow)
        return ContentValues().apply{put("name",w.name);put("extension",w.extension);put("contains_text",w.containsText);put("rename_mode",w.renameMode);put("first_arg",w.first);put("second_arg",w.second);put("action",w.action);put("target_path",w.targetPath);if(includeCreated)put("created",System.currentTimeMillis())}
    }
    fun saveWorkflow(workflow:SavedWorkflow):Long=writableDatabase.insert("batch_workflows",null,workflowValues(workflow))
    fun updateWorkflow(workflow:SavedWorkflow){writableDatabase.update("batch_workflows",workflowValues(workflow,includeCreated=false),"id=?",arrayOf(workflow.id.toString()))}
    fun workflows():List<SavedWorkflow>{val out=mutableListOf<SavedWorkflow>();readableDatabase.rawQuery("SELECT id,name,extension,contains_text,rename_mode,first_arg,second_arg,action,target_path FROM batch_workflows ORDER BY name COLLATE NOCASE",null).use{while(it.moveToNext())out+=SavedWorkflowPolicy.canonical(SavedWorkflow(it.getLong(0),it.getString(1).orEmpty(),it.getString(2).orEmpty(),it.getString(3).orEmpty(),it.getInt(4),it.getString(5).orEmpty(),it.getString(6).orEmpty(),it.getString(7).orEmpty(),it.getString(8).orEmpty()))};return out}
    fun removeWorkflow(id:Long){writableDatabase.delete("batch_workflows","id=?",arrayOf(id.toString()))}
    // Both restore paths share this insert so blank/duplicate restored
    // workflow names get one identifiable unique name per workflow,
    // exactly as restored automation rules already do.
    private fun insertRestoredWorkflows(db:SQLiteDatabase,root:JSONObject){
        val workflows=root.optJSONArray("batchWorkflows")?:JSONArray()
        val taken=mutableSetOf<String>()
        // One compiled INSERT rebound per restored row instead of a fresh
        // ContentValues and SQL build per row; the unique restored name,
        // SavedWorkflowPolicy.canonical values (workflowValues with
        // includeCreated=true), per-row created stamp and insertOrThrow
        // failure semantics (executeInsert throws) are unchanged.
        db.compileStatement("INSERT INTO batch_workflows(name,extension,contains_text,rename_mode,first_arg,second_arg,action,target_path,created) VALUES(?,?,?,?,?,?,?,?,?)").use{statement->
            for(i in 0 until workflows.length()){
                val x=workflows.optJSONObject(i)?:continue
                val name=SavedWorkflowPolicy.uniqueRestoredName(x.optString("name"),taken,LanguageManager.rtl(appContext))
                val w=SavedWorkflowPolicy.canonical(SavedWorkflow(0L,name,x.optString("extension"),x.optString("contains"),x.optInt("renameMode",-1),x.optString("first"),x.optString("second"),x.optString("action","NONE"),x.optString("target")))
                statement.clearBindings()
                statement.bindString(1,w.name);statement.bindString(2,w.extension)
                statement.bindString(3,w.containsText);statement.bindLong(4,w.renameMode.toLong())
                statement.bindString(5,w.first);statement.bindString(6,w.second)
                statement.bindString(7,w.action);statement.bindString(8,w.targetPath)
                statement.bindLong(9,System.currentTimeMillis())
                statement.executeInsert()
            }
        }
    }
    private fun remoteInventoryValues(entry:RemoteInventoryPolicy.Entry,scanned:Long,mime:String=mimeForName(entry.name),addedAt:Long=0L):ContentValues=ContentValues().apply{
        put("account_url",entry.account);put("path",entry.path);put("name",entry.name)
        put("is_dir",if(entry.isDirectory)1 else 0);put("size",entry.size)
        put("modified",entry.modified);put("mime",mime)
        put("hash",entry.hash?:"");put("thumb",entry.thumbnail);put("scanned",scanned)
        put("added_at",addedAt.coerceAtLeast(0L))
    }
    // Item 79: known added_at stamps already stored for one account,
    // keyed by canonical path, captured before a write path deletes
    // or REPLACE-overwrites rows so the original stamp survives.
    // Twin spellings merge to the earliest known stamp; unknown
    // (0/negative) rows are absent, so their next sighting stamps.
    private fun remoteInventoryAddedAtByPath(db:SQLiteDatabase,cleanAccount:String,now:Long):MutableMap<String,Long>{
        val out=mutableMapOf<String,Long>()
        db.rawQuery("SELECT account_url,path,added_at FROM remote_inventory",null).use{cursor->
            while(cursor.moveToNext()){
                if(RemoteInventoryPolicy.canonicalAccount(cursor.getString(0).orEmpty())!=cleanAccount)continue
                val path=RemoteInventoryPolicy.canonicalPath(cursor.getString(1).orEmpty())
                if(path.isBlank())continue
                val known=RemoteInventoryAddedAtPolicy.sane(cursor.getLong(2),now)
                if(known>0L){val old=out[path];if(old==null||known<old)out[path]=known}
            }
        }
        return out
    }
    private fun remoteInventoryAddedAtByKey(db:SQLiteDatabase,now:Long):MutableMap<String,Long>{
        val out=mutableMapOf<String,Long>()
        db.rawQuery("SELECT account_url,path,added_at FROM remote_inventory",null).use{cursor->
            while(cursor.moveToNext()){
                val account=RemoteInventoryPolicy.canonicalAccount(cursor.getString(0).orEmpty())
                val path=RemoteInventoryPolicy.canonicalPath(cursor.getString(1).orEmpty())
                if(account.isBlank()||path.isBlank())continue
                val known=RemoteInventoryAddedAtPolicy.sane(cursor.getLong(2),now)
                if(known>0L){val key=account+"\n"+path;val old=out[key];if(old==null||known<old)out[key]=known}
            }
        }
        return out
    }
    fun saveRemoteInventory(account:String,items:List<FileItem>){val db=writableDatabase;db.transaction{
        val now=System.currentTimeMillis();val existingAddedAt=remoteInventoryAddedAtByPath(db,RemoteInventoryPolicy.canonicalAccount(account),now)
        // One compiled INSERT OR REPLACE rebound per canonical entry
        // instead of a fresh ContentValues per row; bound values are
        // remoteInventoryValues verbatim (hash ?: "", thumb, per-row
        // scanned stamp, item-79 added_at stamp captured above),
        // canonical-null rows still skipped, and a SQLiteException
        // maps to the same IllegalStateException the
        // insertWithOnConflict -1 produced.
        if(items.isNotEmpty())db.compileStatement("INSERT OR REPLACE INTO remote_inventory(account_url,path,name,is_dir,size,modified,mime,hash,scanned,thumb,added_at) VALUES(?,?,?,?,?,?,?,?,?,?,?)").use{statement->
            items.forEach{item->val entry=RemoteInventoryPolicy.canonical(account,item)?:return@forEach
                val addedAt=RemoteInventoryAddedAtPolicy.stamp(existingAddedAt[entry.path],now);existingAddedAt[entry.path]=addedAt
                statement.clearBindings()
                statement.bindString(1,entry.account);statement.bindString(2,entry.path)
                statement.bindString(3,entry.name);statement.bindLong(4,if(entry.isDirectory)1L else 0L)
                statement.bindLong(5,entry.size);statement.bindString(6,entry.modified)
                statement.bindString(7,mimeForName(entry.name));statement.bindString(8,entry.hash?:"")
                statement.bindLong(9,System.currentTimeMillis())
                if(entry.thumbnail==null)statement.bindNull(10) else statement.bindString(10,entry.thumbnail)
                statement.bindLong(11,addedAt.coerceAtLeast(0L))
                try{statement.executeInsert()}catch(e:SQLiteException){throw IllegalStateException("Failed to restore remote inventory row: ${entry.path}")}
            }
        }
    }}
    fun replaceRemoteInventory(account:String,items:List<FileItem>){val db=writableDatabase;db.transaction{
        val now=System.currentTimeMillis();val existingAddedAt=remoteInventoryAddedAtByPath(db,RemoteInventoryPolicy.canonicalAccount(account),now)
        deleteStoredAccountSpellings(db,"remote_inventory",RemoteInventoryPolicy.canonicalAccount(account),RemoteInventoryPolicy::canonicalAccount)
        // Same compiled INSERT OR REPLACE as saveRemoteInventory, with
        // this path's failure semantics preserved exactly: the
        // insertWithOnConflict -1 was ignored and the loop continued,
        // so a SQLiteException is swallowed per row here too. The
        // item-79 added_at stamp was captured before the delete above.
        if(items.isNotEmpty())db.compileStatement("INSERT OR REPLACE INTO remote_inventory(account_url,path,name,is_dir,size,modified,mime,hash,scanned,thumb,added_at) VALUES(?,?,?,?,?,?,?,?,?,?,?)").use{statement->
            items.forEach{item->val entry=RemoteInventoryPolicy.canonical(account,item)?:return@forEach
                val addedAt=RemoteInventoryAddedAtPolicy.stamp(existingAddedAt[entry.path],now);existingAddedAt[entry.path]=addedAt
                statement.clearBindings()
                statement.bindString(1,entry.account);statement.bindString(2,entry.path)
                statement.bindString(3,entry.name);statement.bindLong(4,if(entry.isDirectory)1L else 0L)
                statement.bindLong(5,entry.size);statement.bindString(6,entry.modified)
                statement.bindString(7,mimeForName(entry.name));statement.bindString(8,entry.hash?:"")
                statement.bindLong(9,System.currentTimeMillis())
                if(entry.thumbnail==null)statement.bindNull(10) else statement.bindString(10,entry.thumbnail)
                statement.bindLong(11,addedAt.coerceAtLeast(0L))
                try{statement.executeInsert()}catch(e:SQLiteException){}
            }
        }
    }}
    /** Commit only a fully fetched inventory. A failed or cancelled scan never touches the live index. */
    // Prompt 12 scan_stage: the commit boundary canonicalises like
    // every read does. Raw writes staged twin spellings of one path
    // ("//Movies//a.mkv" beside "/Movies/a.mkv") and copied both into
    // remote_inventory, a padded/trailing-slash account orphaned the
    // whole commit from remoteInventory(baseUrl), and replace=true
    // deleted only the exact account spelling, so stored twin-account
    // rows survived a full scan and kept being re-exported. Blank
    // names lost their video mime, negative sizes and whitespace
    // hashes were stored as-is, and the diff counted raw spellings
    // against canonical before-paths. Entries now collapse by
    // canonical path (last wins, as checkpoint items do), stage and
    // publish canonically, and a full replace clears every spelling
    // of the account from stage and inventory.
    @Synchronized fun commitRemoteScan(account:String,items:List<FileItem>,replace:Boolean,folderFingerprints:Map<String,String> = emptyMap()):InventoryDiff{
        val cleanAccount=RemoteInventoryPolicy.canonicalAccount(account)
        val byPath=linkedMapOf<String,RemoteInventoryPolicy.Entry>()
        items.forEach{item->RemoteInventoryPolicy.canonical(cleanAccount,item)?.let{byPath[it.path]=it}}
        val entries=byPath.values.toList()
        val before=remoteInventoryAllSpellings(cleanAccount).associateBy{it.path}
        val seen=entries.mapTo(HashSet()){it.path}
        var changed=0;var added=0
        // P0 fingerprint-once: the item fingerprint is computed once per
        // canonical entry and reused for the diff and the fingerprint
        // row below; the row mime is likewise computed once. The
        // fingerprint mime still derives from toFileItem().name and the
        // row mime from entry.name, exactly as before, and the
        // fingerprint material/algorithm is unchanged (see
        // inventoryFingerprintHex).
        val mimes=entries.map{mimeForName(it.name)}
        val fingerprints=entries.map{entry->val item=entry.toFileItem();inventoryFingerprintHex(item,mimeForName(item.name))}
        entries.forEachIndexed{index,entry->
            val old=before[entry.path]
            if(old==null)added++
            else if(inventoryFingerprint(old)!=fingerprints[index])changed++
        }
        val deleted=if(replace)before.keys.count{it !in seen} else 0
        val db=writableDatabase;val now=System.currentTimeMillis()
        db.transaction{
            deleteStoredAccountSpellings(db,"scan_stage",cleanAccount,RemoteInventoryPolicy::canonicalAccount)
            val existingAddedAt=remoteInventoryAddedAtByPath(db,cleanAccount,now)
            // P0-04 compiled insert: one INSERT OR REPLACE rebound per
            // canonical entry instead of a fresh ContentValues/SQL text
            // per staged row. Bound values are exactly
            // remoteInventoryValues (entry.account, hash?:"", thumb,
            // scanned=now, precomputed mime) and REPLACE semantics are
            // unchanged. Unlike the old-base patch, current main throws
            // on a failed stage row, so executeInsert's SQLiteException
            // maps to that same IllegalStateException, not ignored.
            if(entries.isNotEmpty())db.compileStatement("INSERT OR REPLACE INTO scan_stage(account_url,path,name,is_dir,size,modified,mime,hash,scanned,thumb) VALUES(?,?,?,?,?,?,?,?,?,?)").use{statement->
                entries.forEachIndexed{index,entry->
                    statement.clearBindings()
                    statement.bindString(1,entry.account);statement.bindString(2,entry.path);statement.bindString(3,entry.name)
                    statement.bindLong(4,if(entry.isDirectory)1L else 0L);statement.bindLong(5,entry.size)
                    statement.bindString(6,entry.modified);statement.bindString(7,mimes[index])
                    statement.bindString(8,entry.hash?:"");statement.bindLong(9,now)
                    if(entry.thumbnail==null)statement.bindNull(10) else statement.bindString(10,entry.thumbnail)
                    try{statement.executeInsert()}catch(e:SQLiteException){
                        throw IllegalStateException("Failed to stage scan row: ${entry.path}")
                    }
                }
            }
            if(replace)deleteStoredAccountSpellings(db,"remote_inventory",cleanAccount,RemoteInventoryPolicy::canonicalAccount)
            db.execSQL("INSERT OR REPLACE INTO remote_inventory(account_url,path,name,is_dir,size,modified,mime,hash,scanned,thumb) SELECT account_url,path,name,is_dir,size,modified,mime,hash,scanned,thumb FROM scan_stage WHERE account_url=?",arrayOf(cleanAccount))
            // Item 79: the publish above resets added_at to the column
            // default, so restamp in the same transaction: a known
            // original stamp is preserved, a first sighting (or a
            // pre-column unknown row) stamps now.
            if(entries.isNotEmpty())db.compileStatement("UPDATE remote_inventory SET added_at=? WHERE account_url=? AND path=?").use{statement->
                entries.forEach{entry->
                    statement.clearBindings()
                    statement.bindLong(1,RemoteInventoryAddedAtPolicy.stamp(existingAddedAt[entry.path],now))
                    statement.bindString(2,entry.account);statement.bindString(3,entry.path)
                    statement.executeUpdateDelete()
                }
            }
            deleteStoredAccountSpellings(db,"inventory_fingerprints",cleanAccount,InventoryFingerprintPolicy::canonicalAccount)
            // P0-04 compiled insert: item and folder fingerprints share
            // one INSERT OR REPLACE, rebound per row in the original
            // order. Canonicalisation still runs per row first, a
            // canonical null still skips that row silently, bound
            // values are the canonical entry's fields (exactly
            // fingerprintValues). A failed insert propagates exactly as
            // insertWithOnConflict did on main (result ignored, but the
            // SQLiteException was not), rolling the commit back whole.
            if(entries.isNotEmpty()||folderFingerprints.isNotEmpty())db.compileStatement("INSERT OR REPLACE INTO inventory_fingerprints(account_url,path,fingerprint,algorithm,created) VALUES(?,?,?,?,?)").use{statement->
                entries.forEachIndexed{index,entry->
                    InventoryFingerprintPolicy.canonical(cleanAccount,entry.path,fingerprints[index],InventoryFingerprintPolicy.ITEM_ALGORITHM,now,now)?.let{fp->
                        statement.clearBindings()
                        statement.bindString(1,fp.account);statement.bindString(2,fp.path)
                        statement.bindString(3,fp.fingerprint);statement.bindString(4,fp.algorithm)
                        statement.bindLong(5,fp.created)
                        statement.executeInsert()
                    }
                }
                folderFingerprints.forEach{(path,fingerprint)->
                    InventoryFingerprintPolicy.canonical(cleanAccount,InventoryFingerprintPolicy.folderPath(path),fingerprint,InventoryFingerprintPolicy.FOLDER_ALGORITHM,now,now)?.let{fp->
                        statement.clearBindings()
                        statement.bindString(1,fp.account);statement.bindString(2,fp.path)
                        statement.bindString(3,fp.fingerprint);statement.bindString(4,fp.algorithm)
                        statement.bindLong(5,fp.created)
                        statement.executeInsert()
                    }
                }
            }
            db.delete("scan_stage","account_url=?",arrayOf(cleanAccount))
        }
        return InventoryDiff(added,changed,deleted)
    }
    /**
     * Atomically replaces one completed Path Scan root and its inventory/folder fingerprints.
     * Rows and fingerprints outside the requested root are preserved. The root directory row
     * itself is preserved for compatibility with the previous Path Scan pruning behavior.
     */
    @Synchronized fun commitRemotePathScan(
        account:String,
        root:String,
        items:List<FileItem>,
        folderFingerprints:Map<String,String>
    ):InventoryDiff{
        // Prompt 12 Path Scan publish: canonicalise like every read.
        // A root spelled "//Movies//" rejected its own canonical
        // children, twin item spellings double-counted the diff and
        // published twice, and the prune deleted only the exact
        // account spelling and canonical path prefix, so stored
        // twin-account / twin-path rows under the root survived every
        // Path Scan and kept being re-exported -- the fingerprint
        // prune below already deletes by canonical identity, the
        // inventory prune now does the same. The root row itself and
        // sibling roots stay untouched, as before.
        val cleanAccount=RemoteInventoryPolicy.canonicalAccount(account)
        val normalizedRoot=RemoteInventoryPolicy.canonicalPath(root).ifBlank{"/"}
        val itemPrefix=if(normalizedRoot=="/")"/" else "$normalizedRoot/"
        fun withinRoot(path:String)=path==normalizedRoot||path.startsWith(itemPrefix)
        val byPath=linkedMapOf<String,RemoteInventoryPolicy.Entry>()
        items.forEach{item->
            val entry=RemoteInventoryPolicy.canonical(cleanAccount,item)
            require(entry!=null&&withinRoot(entry.path)){"Path Scan item is outside its root"}
            byPath[entry.path]=entry
        }
        val entries=byPath.values.toList()
        require(folderFingerprints.keys.all{withinRoot(RemoteInventoryPolicy.canonicalPath(it))}){"Path Scan fingerprint is outside its root"}

        val before=remoteInventoryAllSpellings(cleanAccount).associateBy{it.path}
        val existingUnderRoot=before.keys.filter{it.startsWith(itemPrefix)}.toSet()
        val foundByPath=entries.associateBy{it.path}
        val added=entries.count{it.path !in before}
        // P0 fingerprint-once: as in commitRemoteScan, the item
        // fingerprint is computed once per canonical entry and reused
        // for the modified count and the fingerprint row below; the
        // published row mime is likewise computed once, with the same
        // name sources as before.
        val mimes=entries.map{mimeForName(it.name)}
        val fingerprints=entries.map{entry->val item=entry.toFileItem();inventoryFingerprintHex(item,mimeForName(item.name))}
        var modified=0
        entries.forEachIndexed{index,entry->val old=before[entry.path];if(old!=null&&inventoryFingerprint(old)!=fingerprints[index])modified++}
        val deleted=existingUnderRoot.count{it !in foundByPath}
        val db=writableDatabase
        val now=System.currentTimeMillis()
        db.transaction{
            val staleRowIds=mutableListOf<Long>()
            val existingAddedAt=remoteInventoryAddedAtByPath(db,cleanAccount,now)
            db.rawQuery(
                "SELECT rowid,account_url,path FROM remote_inventory",
                null
            ).use{cursor->
                while(cursor.moveToNext()){
                    if(RemoteInventoryPolicy.canonicalAccount(cursor.getString(1).orEmpty())!=cleanAccount)continue
                    val storedPath=RemoteInventoryPolicy.canonicalPath(cursor.getString(2).orEmpty())
                    if(storedPath.startsWith(itemPrefix))staleRowIds+=cursor.getLong(0)
                }
            }
            staleRowIds.forEach{rowId->db.delete("remote_inventory","rowid=?",arrayOf(rowId.toString()))}
            // P0-04 compiled insert: one INSERT OR REPLACE rebound per
            // canonical entry instead of a fresh ContentValues/SQL text
            // per row. Bound values are exactly remoteInventoryValues
            // (entry.account, hash?:"", thumb, scanned=now, precomputed
            // mime), REPLACE semantics and the failure message are
            // unchanged; executeInsert's SQLiteException maps to the
            // IllegalStateException the -1 result used to raise.
            if(entries.isNotEmpty())db.compileStatement("INSERT OR REPLACE INTO remote_inventory(account_url,path,name,is_dir,size,modified,mime,hash,scanned,thumb,added_at) VALUES(?,?,?,?,?,?,?,?,?,?,?)").use{statement->
                entries.forEachIndexed{index,entry->
                    statement.clearBindings()
                    statement.bindString(1,entry.account);statement.bindString(2,entry.path);statement.bindString(3,entry.name)
                    statement.bindLong(4,if(entry.isDirectory)1L else 0L);statement.bindLong(5,entry.size)
                    statement.bindString(6,entry.modified);statement.bindString(7,mimes[index])
                    statement.bindString(8,entry.hash?:"");statement.bindLong(9,now)
                    if(entry.thumbnail==null)statement.bindNull(10) else statement.bindString(10,entry.thumbnail)
                    statement.bindLong(11,RemoteInventoryAddedAtPolicy.stamp(existingAddedAt[entry.path],now))
                    try{statement.executeInsert()}catch(e:SQLiteException){
                        throw IllegalStateException("Failed to publish Path Scan inventory row: ${entry.path}")
                    }
                }
            }
            // Remove item and folder fingerprints under this root, including orphaned folder
            // fingerprints. Keep the root's own inventory row/fingerprint and all sibling roots.
            // Delete by canonical identity so restored twin spellings
            // (padded account, "folder://Movies/") under this root do
            // not survive the prune as orphans. The root's own item
            // row/fingerprint stays, as before.
            val staleFingerprintIds=mutableListOf<Long>()
            db.rawQuery(
                "SELECT rowid,account_url,path,fingerprint,algorithm,created FROM inventory_fingerprints",
                null
            ).use{cursor->
                while(cursor.moveToNext()){
                    val entry=InventoryFingerprintPolicy.canonical(
                        cursor.getString(1).orEmpty(),cursor.getString(2).orEmpty(),
                        cursor.getString(3).orEmpty(),cursor.getString(4).orEmpty(),
                        cursor.getLong(5),now
                    )?:continue
                    if(entry.account!=cleanAccount)continue
                    val under=if(entry.isFolder){
                        entry.folderPath==normalizedRoot||
                            entry.folderPath.startsWith(itemPrefix)
                    }else{
                        entry.path.startsWith(itemPrefix)
                    }
                    if(under)staleFingerprintIds+=cursor.getLong(0)
                }
            }
            staleFingerprintIds.forEach{rowId->
                db.delete("inventory_fingerprints","rowid=?",arrayOf(rowId.toString()))
            }
            // P0-04 compiled insert: item and folder fingerprints share
            // one INSERT OR REPLACE, rebound per row in the original
            // order. Canonicalisation still runs per row first and the
            // bound values are the canonical entry's fields (exactly
            // fingerprintValues), with the original failure messages;
            // a canonical null still throws before any insert for that
            // row, as before.
            if(entries.isNotEmpty()||folderFingerprints.isNotEmpty())db.compileStatement("INSERT OR REPLACE INTO inventory_fingerprints(account_url,path,fingerprint,algorithm,created) VALUES(?,?,?,?,?)").use{statement->
                entries.forEachIndexed{index,entry->
                    val fp=InventoryFingerprintPolicy.canonical(
                        cleanAccount,entry.path,fingerprints[index],
                        InventoryFingerprintPolicy.ITEM_ALGORITHM,now,now
                    )?:throw IllegalStateException(
                        "Failed to publish Path Scan item fingerprint: ${entry.path}"
                    )
                    statement.clearBindings()
                    statement.bindString(1,fp.account);statement.bindString(2,fp.path)
                    statement.bindString(3,fp.fingerprint);statement.bindString(4,fp.algorithm)
                    statement.bindLong(5,fp.created)
                    try{statement.executeInsert()}catch(e:SQLiteException){
                        throw IllegalStateException("Failed to publish Path Scan item fingerprint: ${entry.path}")
                    }
                }
                folderFingerprints.forEach{(path,fingerprint)->
                    val entry=InventoryFingerprintPolicy.canonical(
                        cleanAccount,InventoryFingerprintPolicy.folderPath(path),fingerprint,
                        InventoryFingerprintPolicy.FOLDER_ALGORITHM,now,now
                    )?:throw IllegalStateException(
                        "Failed to publish Path Scan folder fingerprint: $path"
                    )
                    statement.clearBindings()
                    statement.bindString(1,entry.account);statement.bindString(2,entry.path)
                    statement.bindString(3,entry.fingerprint);statement.bindString(4,entry.algorithm)
                    statement.bindLong(5,entry.created)
                    try{statement.executeInsert()}catch(e:SQLiteException){
                        throw IllegalStateException("Failed to publish Path Scan folder fingerprint: $path")
                    }
                }
            }
        }
        return InventoryDiff(added,modified,deleted)
    }
    // Prompt 12 fingerprints: reads canonicalise stored rows so a
    // restored padded account / twin path spelling / wrong-kind
    // algorithm still answers the smart-scan lookup, and twins count
    // once. Newest created wins a twin pair.
    private fun fingerprintValues(entry:InventoryFingerprintPolicy.Entry):ContentValues=
        ContentValues().apply{
            put("account_url",entry.account);put("path",entry.path)
            put("fingerprint",entry.fingerprint);put("algorithm",entry.algorithm)
            put("created",entry.created)
        }
    private fun storedFingerprints(
        account:String?,db:SQLiteDatabase=readableDatabase
    ):List<InventoryFingerprintPolicy.Entry>{
        val now=System.currentTimeMillis()
        val byIdentity=linkedMapOf<Pair<String,String>,InventoryFingerprintPolicy.Entry>()
        val cleanAccount=account?.let{InventoryFingerprintPolicy.canonicalAccount(it)}
        db.rawQuery("SELECT account_url,path,fingerprint,algorithm,created FROM inventory_fingerprints",null).use{cursor->
            while(cursor.moveToNext()){
                val entry=InventoryFingerprintPolicy.canonical(
                    cursor.getString(0).orEmpty(),cursor.getString(1).orEmpty(),
                    cursor.getString(2).orEmpty(),cursor.getString(3).orEmpty(),
                    cursor.getLong(4),now
                )?:continue
                if(cleanAccount!=null&&entry.account!=cleanAccount)continue
                val key=entry.account to entry.path
                val old=byIdentity[key]
                if(old==null||entry.created>=old.created)byIdentity[key]=entry
            }
        }
        return byIdentity.values.toList()
    }
    fun folderFingerprint(account:String,path:String):String?{
        val target=InventoryFingerprintPolicy.folderPath(path)
        if(target.isBlank())return null
        return storedFingerprints(account).firstOrNull{
            it.path==target&&
                it.algorithm==InventoryFingerprintPolicy.FOLDER_ALGORITHM
        }?.fingerprint
    }
    fun folderFingerprintsUnder(account:String,folder:String):Map<String,String>{
        val base=RemoteInventoryPolicy.canonicalPath(folder).ifBlank{"/"}
        val out=linkedMapOf<String,String>()
        storedFingerprints(account).forEach{entry->
            if(entry.isFolder&&
                entry.algorithm==InventoryFingerprintPolicy.FOLDER_ALGORITHM&&
                (base=="/"||entry.folderPath.startsWith("$base/"))
            )out[entry.folderPath]=entry.fingerprint
        }
        return out
    }
    // Same canonical-entry rule as the counters: the literal
    // account_url/substr(path) match missed rows stored under a
    // padded account or a doubled-slash path, so a SMART scan that
    // skipped an unchanged folder silently dropped those deeper
    // entries from the retained subtree. Canonical entries collapse
    // twins first; direct children stay excluded (the caller adds
    // the fresh direct listing itself).
    fun remoteSubtree(account:String,folder:String):List<FileItem>{
        val base=RemoteInventoryPolicy.canonicalPath(folder).ifBlank{"/"}
        val prefix=if(base=="/")"/" else "$base/"
        return canonicalRemoteEntries(account).filter{
            it.path.startsWith(prefix)&&remoteSubtreeIsNested(it.path,prefix)
        }
    }
    fun fingerprintCount(account:String):Int=storedFingerprints(account).size
    fun cachedSubtreeFolderCount(account:String,folder:String):Int=
        folderFingerprintsUnder(account,folder).size
    fun cachedSubtreeRequestCount(account:String,folder:String,pageSize:Int=100):Int{
        val dirs=folderFingerprintsUnder(account,folder).keys
        if(dirs.isEmpty())return 0
        // Path column only, counted in one pass below: loading the whole
        // inventory as FileItems and rescanning it once per retained folder
        // made a SMART skip quadratic in folders x inventory size.
        val paths=mutableListOf<String>()
        readableDatabase.rawQuery("SELECT path FROM remote_inventory WHERE account_url=?",arrayOf(account)).use{while(it.moveToNext())paths+=it.getString(0).orEmpty()}
        return cachedSubtreeRequestCountFromPaths(dirs.toList(),paths,pageSize)
    }
    fun updateScanTelemetry(id:Long,requests:Int,foldersSkipped:Int,requestsAvoided:Int,retries:Int){writableDatabase.update("scan_runs",ContentValues().apply{put("requests_made",requests.coerceAtLeast(0));put("folders_skipped",foldersSkipped.coerceAtLeast(0));put("requests_avoided",requestsAvoided.coerceAtLeast(0));put("retry_count",retries.coerceAtLeast(0))},"id=?",arrayOf(id.toString()))}
    fun totalRemoteSize(account:String):Long=canonicalRemoteEntries(account).filter{!it.isDirectory}.sumOf{it.size}
    // Prompt 14 restore identity: backup rows used to be inserted raw, so a
    // backup holding "/Movies" and "/Movies/" (or an account URL with its
    // trailing slash) restored as twin favorites/recent rows that the
    // normalised lookups then missed. Restores now write through the same
    // normalised identity as favorite()/addRecent(): twins collapse to one
    // row, a favorite keeps the earliest known added_at (0 = unknown, never
    // fabricated), and a recent row keeps the latest opened time with the
    // label/kind of that newest sighting.
    private fun insertRestoredFavorite(db:SQLiteDatabase,account:String,path:String,label:String,kind:String,addedAt:Long){
        val accountUrl=normalizedAccount(account);val entryPath=normalizedEntryPath(path)
        if(accountUrl.isBlank()||entryPath.isBlank())return
        val existing=db.rawQuery("SELECT label,added_at,kind FROM favorites WHERE account_url=? AND path=?",arrayOf(accountUrl,entryPath)).use{if(it.moveToFirst())Triple(it.getString(0),it.getLong(1),it.getString(2).orEmpty())else null}
        val mergedAddedAt=listOf(saneAddedAt(existing?.second?:0L),saneAddedAt(addedAt)).filter{it>0}.minOrNull()?:0L
        insertRestoreRow(db,"favorites",ContentValues().apply{
            put("account_url",accountUrl);put("path",entryPath)
            put("label",favoriteLabel(label.ifBlank{existing?.first.orEmpty()},entryPath));put("kind",favoriteKind(kind,existing?.third.orEmpty()));put("added_at",mergedAddedAt)
        },SQLiteDatabase.CONFLICT_REPLACE)
    }
    private fun insertRestoredRecentLocation(db:SQLiteDatabase,account:String,path:String,opened:Long){
        val accountUrl=normalizedAccount(account);val entryPath=normalizedEntryPath(path)
        if(accountUrl.isBlank()||entryPath.isBlank())return
        val existing=db.rawQuery("SELECT opened FROM recent_locations WHERE account_url=? AND path=?",arrayOf(accountUrl,entryPath)).use{if(it.moveToFirst())it.getLong(0)else null}
        insertRestoreRow(db,"recent_locations",ContentValues().apply{
            put("account_url",accountUrl);put("path",entryPath);put("opened",saneOpened(maxOf(existing?:opened,opened)))
        },SQLiteDatabase.CONFLICT_REPLACE)
    }
    private fun insertRestoredRecentFile(db:SQLiteDatabase,account:String,path:String,opened:Long,label:String,kind:String){
        val accountUrl=normalizedAccount(account);val entryPath=normalizedEntryPath(path)
        if(accountUrl.isBlank()||entryPath.isBlank())return
        val existing=db.rawQuery("SELECT opened,label,kind FROM recent_files WHERE account_url=? AND path=?",arrayOf(accountUrl,entryPath)).use{if(it.moveToFirst())Triple(it.getLong(0),it.getString(1),it.getString(2))else null}
        val incomingIsNewest=existing==null||saneOpened(opened)>=saneOpened(existing.first)
        insertRestoreRow(db,"recent_files",ContentValues().apply{
            put("account_url",accountUrl);put("path",entryPath);put("opened",saneOpened(maxOf(existing?.first?:opened,opened)))
            put("label",recentFileLabel(if(incomingIsNewest)label else existing?.second.orEmpty(),if(incomingIsNewest)existing?.second.orEmpty() else label,entryPath))
            put("kind",recentFileKind(if(incomingIsNewest)kind else existing?.third.orEmpty(),if(incomingIsNewest)existing?.third.orEmpty() else kind))
        },SQLiteDatabase.CONFLICT_REPLACE)
    }
    /** Replace only user collections explicitly selected for backup restore; account credentials remain untouched. */
    // Prompt 12 restored-rule sanity: the editor validates before saving,
    // but a restored/hand-edited rule bypassed it -- an enabled rule with
    // no real condition, a padded target, or a dead account condition
    // restored as enabled and then silently matched nothing on every run
    // (matchingFiles refuses invalid rules), looking exactly like a
    // working rule that found nothing. Restore such a rule disabled, so
    // its card says so and opening the editor shows the validation error
    // to fix; a valid restored rule keeps its stored enabled state.
    // Validation uses the ORIGINAL stored name, not the card name:
    // a blank-named rule gets an identifiable fallback title, but
    // that invented name must not make it valid-and-enabled.
    private fun restoredRuleEnabled(item:JSONObject,originalName:String):Boolean{
        if(!item.optBoolean("enabled",true))return false
        fun nullableLong(key:String):Long?=if(item.has(key)&&!item.isNull(key))item.optLong(key) else null
        val rule=AutomationRule(
            id=0L,name=originalName,extension=item.optString("extension"),
            containsText=item.optString("contains"),targetPath=item.optString("target"),
            move=item.optBoolean("move"),enabled=true,priority=item.optInt("priority",0),
            minSizeBytes=nullableLong("minSizeBytes"),maxSizeBytes=nullableLong("maxSizeBytes"),
            modifiedBeforeMillis=nullableLong("modifiedBeforeMillis"),
            modifiedAfterMillis=nullableLong("modifiedAfterMillis"),
            pathPrefix=item.optString("pathPrefix"),accountUrl=item.optString("accountUrl")
        )
        return OrganizationRuleEngine.validate(rule).isEmpty()
    }
    // Prompt 12 restored rule ids: a backup carrying the same rule id
    // twice (merged/hand-edited backups) hit the PRIMARY KEY on the
    // second insertOrThrow and rolled back the whole restore; a stored
    // id of 0 or negative also collides with the unsaved-rule sentinel
    // and can never own item results (which require ruleId > 0). The
    // first positive id keeps its identity (item results attach to it);
    // duplicates, missing, and non-positive ids get fresh ids above
    // every id reserved in the backup, so a fresh id can never collide
    // with a later explicit one either.
    private fun restoredRuleIdAllocator(rules:JSONArray):(JSONObject)->Long{
        val reserved=mutableSetOf<Long>()
        for(i in 0 until rules.length()){val id=rules.optJSONObject(i)?.optLong("id",0L)?:0L;if(id>0L)reserved+=id}
        val taken=mutableSetOf<Long>()
        var next=(reserved.maxOrNull()?:0L)+1L
        return {item->
            val id=item.optLong("id",0L)
            if(id>0L&&taken.add(id))id else{while(next in taken)next++;taken+=next;next++}
        }
    }
    // Prompt 12 restored rule priorities: move() renormalises priorities
    // to size..1, but restore copied them raw, so a merged/hand-edited
    // backup could bring duplicates (visible order then decided by the
    // name tie-break, not the user's), negatives, or absurd values the
    // card prints verbatim ("Priority -5"). Restore now assigns size..1
    // in the order the raw values would have shown (priority desc, then
    // restored name, then allocated id - OrganizationRuleEngine.ordered),
    // so the visible order is preserved and priorities are canonical.
    // Both restore paths share this insert; returns the restored ids.
    private fun insertRestoredAutomationRules(db:SQLiteDatabase,root:JSONObject):Set<Long>{
        val rules=root.optJSONArray("automationRules")?:JSONArray()
        val entries=mutableListOf<JSONObject>()
        for(i in 0 until rules.length())rules.optJSONObject(i)?.let{entries+=it}
        val takenRuleNames=mutableSetOf<String>();val allocateRuleId=restoredRuleIdAllocator(rules)
        val names=entries.map{AutomationRuleManagement.uniqueRestoredName(it.optString("name"),takenRuleNames,LanguageManager.rtl(appContext))}
        val ids=entries.map{allocateRuleId(it)}
        val priorities=IntArray(entries.size)
        entries.indices.sortedWith(
            compareByDescending<Int>{entries[it].optInt("priority",0)}
                .thenBy{names[it].lowercase(java.util.Locale.ROOT)}
                .thenBy{ids[it]}
        ).forEachIndexed{position,index->priorities[index]=entries.size-position}
        // One compiled INSERT rebound per restored rule instead of a
        // fresh ContentValues and SQL build per row. Allocated ids,
        // unique names, reassigned priorities, canonical fields,
        // restoredRuleEnabled validation, per-row created stamp and
        // insertOrThrow failure semantics (executeInsert throws) are
        // unchanged, evaluated in the same order as the puts were.
        // Conditional columns bind NULL when absent: min/max/modified/
        // last_run_at are nullable with no DEFAULT, so NULL is exactly
        // what omission stored (and what a null saneLastRunAt stored).
        db.compileStatement("INSERT INTO automation_rules(id,name,extension,contains_text,target_path,move,created,enabled,priority,min_size_bytes,max_size_bytes,modified_before,modified_after,path_prefix,account_url,last_run_at,last_result) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)").use{statement->
            entries.forEachIndexed{index,x->
                statement.clearBindings()
                statement.bindLong(1,ids[index])
                statement.bindString(2,names[index]);statement.bindString(3,OrganizationRuleEngine.canonicalExtension(x.optString("extension")))
                statement.bindString(4,OrganizationRuleEngine.canonicalContainsText(x.optString("contains")));statement.bindString(5,OrganizationRuleEngine.canonicalRulePath(x.optString("target")))
                statement.bindLong(6,if(x.optBoolean("move"))1L else 0L);statement.bindLong(7,System.currentTimeMillis())
                statement.bindLong(8,if(restoredRuleEnabled(x,x.optString("name")))1L else 0L);statement.bindLong(9,priorities[index].toLong())
                if(x.has("minSizeBytes")&&!x.isNull("minSizeBytes"))statement.bindLong(10,x.optLong("minSizeBytes"))else statement.bindNull(10)
                if(x.has("maxSizeBytes")&&!x.isNull("maxSizeBytes"))statement.bindLong(11,x.optLong("maxSizeBytes"))else statement.bindNull(11)
                if(x.has("modifiedBeforeMillis")&&!x.isNull("modifiedBeforeMillis"))statement.bindLong(12,x.optLong("modifiedBeforeMillis"))else statement.bindNull(12)
                if(x.has("modifiedAfterMillis")&&!x.isNull("modifiedAfterMillis"))statement.bindLong(13,x.optLong("modifiedAfterMillis"))else statement.bindNull(13)
                statement.bindString(14,OrganizationRuleEngine.canonicalRulePath(x.optString("pathPrefix")));statement.bindString(15,OrganizationRuleEngine.canonicalAccountUrl(x.optString("accountUrl")))
                val lastRunAt=if(x.has("lastRunAtMillis")&&!x.isNull("lastRunAtMillis"))saneLastRunAt(x.optLong("lastRunAtMillis"))else null
                if(lastRunAt!=null)statement.bindLong(16,lastRunAt)else statement.bindNull(16)
                statement.bindString(17,AutomationRuleRunTexts.canonicalLastResult(x.optString("lastResult")))
                statement.executeInsert()
            }
        }
        return ids.toSet()
    }
    // Prompt 12 orphan item results: a backup whose item results point
    // at a rule that is not in the backup (rule deleted before export,
    // merged/hand-edited backup) restored those rows anyway. No rule
    // card can ever show them, removeAutomationRule can never reach
    // them, and every later backup re-exports them forever. Skip a
    // result whose rule was not restored; results for restored rules
    // keep the existing strict shape check. A merged/hand-edited backup
    // can also carry the same (operation_id, item_path) twice, which
    // insertOrThrow turned into a rolled-back whole restore on the
    // UNIQUE constraint; live recording already resolves that pair
    // with CONFLICT_REPLACE (last write wins), so restore does too.
    private fun insertRestoredRuleItemResults(db:SQLiteDatabase,root:JSONObject,restoredRuleIds:Set<Long>){
        val itemResults=root.optJSONArray("automationRuleItemResults")?:JSONArray()
        // One compiled INSERT OR REPLACE rebound per restored row instead
        // of a fresh ContentValues and SQL build per row; the orphan-rule
        // skip, strict shape check, normalizedEntryPath identity,
        // canonical status/error, sane updated_at and last-write-wins
        // REPLACE on UNIQUE(operation_id,item_path) are unchanged. A
        // failed insert propagates exactly as insertWithOnConflict did
        // on main (its result was ignored, but the SQLiteException was
        // not), so the surrounding restore transaction still rolls
        // back whole instead of committing a partial restore.
        db.compileStatement("INSERT OR REPLACE INTO automation_rule_item_results(rule_id,operation_id,item_path,status,error,updated_at) VALUES(?,?,?,?,?,?)").use{statement->
            for(i in 0 until itemResults.length()){
                val item=itemResults.optJSONObject(i)?:continue
                val ruleId=item.optLong("ruleId")
                if(ruleId !in restoredRuleIds)continue
                val operationId=item.optLong("operationId")
                val itemPath=normalizedEntryPath(item.optString("itemPath"))
                require(operationId>0L&&itemPath.isNotBlank()){ "Invalid automation rule item result in backup" }
                statement.clearBindings()
                statement.bindLong(1,ruleId);statement.bindLong(2,operationId);statement.bindString(3,itemPath)
                statement.bindString(4,AutomationRuleRunTexts.canonicalItemStatus(item.optString("status")));statement.bindString(5,AutomationRuleRunTexts.canonicalItemError(item.optString("error")))
                statement.bindLong(6,saneItemResultUpdatedAt(item.optLong("updatedAt",0L)))
                statement.executeInsert()
            }
        }
    }
    private fun restoreAccountMetadata(db:SQLiteDatabase,item:JSONObject):Long?{
        val url=SourceAccountPolicy.canonicalUrl(item.optString("url"))
        if(!SourceAccountPolicy.isValidUrl(url))return null
        val name=SourceAccountPolicy.canonicalName(item.optString("name"),url)
        val ids=sourceIds(db,url)
        val exists=ids.isNotEmpty()&&db.rawQuery("SELECT protected FROM sources WHERE id IN (${ids.joinToString(",")})",null).use{cursor->var any=false;while(cursor.moveToNext())if(cursor.getInt(0)!=0)any=true;any}
        val values=ContentValues().apply{
            put("account_name",name)
            put("tier",SourceAccountPolicy.canonicalTier(name,item.optString("tier","FULL")))
            put("protected",if(exists||item.optBoolean("protected")||AccountSafety.isCompleted(name))1 else 0)
        }
        if(ids.isNotEmpty()){
            if(ids.count{db.update("sources",values,"id=?",arrayOf(it.toString()))>0}<1)throw IllegalStateException("Failed to update account metadata for $url")
            if(sourceIds(db,url).isEmpty())throw IllegalStateException("Failed to restore account metadata for $url")
            return null
        }
        val inserted=db.insertWithOnConflict("sources",null,ContentValues(values).apply{
            put("url",url);put("token","");put("path","/");put("synced",0);put("active",0)
        },SQLiteDatabase.CONFLICT_IGNORE)
        if(inserted==-1L){
            val conflictExists=sourceIds(db,url).isNotEmpty()
            if(!conflictExists)throw IllegalStateException("Failed to restore account metadata for $url")
            return null
        }
        return inserted
    }
    /** Captures every local source field in memory only; credentials never enter a backup file. */
    fun accountRestoreSnapshot():List<AccountRestoreState>{
        val snapshot=mutableListOf<AccountRestoreState>()
        readableDatabase.rawQuery(
            "SELECT url,token,path,synced,account_name,tier,protected,active FROM sources ORDER BY id",
            null,
        ).use{cursor->
            while(cursor.moveToNext()){
                snapshot+=AccountRestoreState(
                    url=cursor.getString(0),
                    token="",
                    path=cursor.getString(2),
                    synced=cursor.getInt(3),
                    accountName=cursor.getString(4).orEmpty(),
                    tier=cursor.getString(5).orEmpty(),
                    protected=cursor.getInt(6),
                    active=cursor.getInt(7),
                )
            }
        }
        return snapshot
    }
    /**
     * Rolls back account rows created by this restore and restores the exact pre-restore
     * local source fields. The in-memory snapshot is never serialized or exported.
     */
    fun rollbackRestoredAccounts(snapshot:List<AccountRestoreState>,insertedAccountIds:Set<Long>){
        val db=writableDatabase
        db.transaction{
            insertedAccountIds.forEach{id->
                db.delete(
                    "sources",
                    "id=? AND COALESCE(token,'')='' AND COALESCE(path,'/')='/' AND COALESCE(synced,0)=0 AND COALESCE(active,0)=0",
                    arrayOf(id.toString()),
                )
            }
            snapshot.forEach{account->
                val exists=db.rawQuery("SELECT 1 FROM sources WHERE url=? LIMIT 1",arrayOf(account.url)).use{it.moveToFirst()}
                if(exists){
                    val values=ContentValues().apply{
                        put("token","")
                        if(account.path==null)putNull("path") else put("path",account.path)
                        put("synced",account.synced)
                        put("account_name",account.accountName)
                        put("tier",account.tier)
                        put("protected",account.protected)
                        put("active",account.active)
                    }
                    if(db.update("sources",values,"url=?",arrayOf(account.url))!=1){
                        throw IllegalStateException("Failed to restore local account state for ${account.url}")
                    }
                }else{
                    throw IllegalStateException("Pre-restore account disappeared during rollback: ${account.url}")
                }
            }
        }
    }
    private fun insertRestoreRow(db:SQLiteDatabase,table:String,values:ContentValues,conflict:Int=SQLiteDatabase.CONFLICT_ABORT){
        if(db.insertWithOnConflict(table,null,values,conflict)==-1L)throw IllegalStateException("Failed to restore row in $table")
    }
    /** Replace only user collections explicitly selected for backup restore; account credentials remain untouched. */
    fun replaceBackupCollections(root:JSONObject,groups:Set<String>):Set<Long>{
        val db=writableDatabase
        val insertedAccountIds=linkedSetOf<Long>()
        db.transaction{
            if("accounts" in groups){
                val rows=root.optJSONArray("accounts")?:JSONArray()
                for(i in 0 until rows.length())rows.optJSONObject(i)?.let{item->restoreAccountMetadata(db,item)?.let{insertedAccountIds.add(it)}}
            }
            if("favorites" in groups){
                db.delete("favorites",null,null)
                val rows=root.optJSONArray("favorites")?:JSONArray()
                for(i in 0 until rows.length()){
                    val x=rows.optJSONObject(i)?:continue
                    insertRestoredFavorite(db,x.optString("account"),x.optString("path"),x.optString("label"),x.optString("kind","folder"),x.optLong("addedAt",0L))
                }
            }
            if("paths" in groups){
                db.delete("recent_locations",null,null);db.delete("recent_files",null,null)
                val rows=root.optJSONArray("recent")?:JSONArray()
                for(i in 0 until rows.length()){
                    val x=rows.optJSONObject(i)?:continue
                    insertRestoredRecentLocation(db,x.optString("account"),x.optString("path"),x.optLong("opened",System.currentTimeMillis()))
                }
                val files=root.optJSONArray("recentFiles")?:JSONArray()
                for(i in 0 until files.length()){
                    val x=files.optJSONObject(i)?:continue
                    val filePath=x.optString("path")
                    insertRestoredRecentFile(db,x.optString("account"),filePath,x.optLong("opened",System.currentTimeMillis()),x.optString("label",normalizedEntryPath(filePath).substringAfterLast('/')),x.optString("kind","file"))
                }
            }
            if("saved" in groups){
                db.delete("saved_batch_commands",null,null);db.delete("automation_rules",null,null)
                db.delete("batch_workflows",null,null);db.delete("automation_rule_item_results",null,null)
                insertRestoredBatchCommands(db,root)
                insertRestoredRuleItemResults(db,root,insertRestoredAutomationRules(db,root))
                insertRestoredWorkflows(db,root)
            }
            if("scan" in groups){
                db.delete("scan_runs",null,null);db.delete("inventory_fingerprints",null,null)
                insertRestoredFingerprints(db,root)
                insertRestoredScanRuns(db,root,strict=true)
            }
            if("activity" in groups)insertRestoredActivity(db,root,clearFirst=true)
        }
        return insertedAccountIds
    }
    // Prompt 12 scan runs: both restore paths share this insert so a
    // restored active status becomes Failed (no checkpoint travels
    // with a backup), spellings/times/counts/error canonicalise via
    // ScanRunPolicy, and the exported telemetry counts are carried
    // instead of silently resetting to 0. The strict path keeps its
    // old contract: a blank account/mode fails the whole restore.
    // Prompt 12 remote inventory: restored cloud rows write through
    // RemoteInventoryPolicy, so padded accounts and path spellings
    // collapse onto the identity remoteInventory(baseUrl) reads.
    private fun insertRestoredRemoteInventory(db:SQLiteDatabase,root:JSONObject,preservedAddedAt:Map<String,Long> = emptyMap()){
        val now=System.currentTimeMillis()
        val existingAddedAt=remoteInventoryAddedAtByKey(db,now)
        // Item 79: a replacing restore deletes remote_inventory before
        // this insert runs, so its caller captures the stored stamps
        // first and passes them here; the earliest known stamp wins,
        // exactly as when the rows were still present.
        for((key,stamp) in preservedAddedAt){
            val known=RemoteInventoryAddedAtPolicy.sane(stamp,now)
            if(known>0L){val old=existingAddedAt[key];if(old==null||known<old)existingAddedAt[key]=known}
        }
        val inventories=root.optJSONArray("remoteInventories")?:JSONArray()
        for(i in 0 until inventories.length()){
            val inv=inventories.optJSONObject(i)?:continue
            val account=inv.optString("accountUrl")
            if(RemoteInventoryPolicy.canonicalAccount(account).isBlank())continue
            val rows=inv.optJSONArray("files")?:JSONArray()
            for(j in 0 until rows.length()){
                val item=rows.optJSONObject(j)?:continue
                val entry=RemoteInventoryPolicy.canonical(
                    account,item.optString("name"),item.optString("path"),
                    item.optBoolean("directory"),item.optLong("size"),
                    item.optString("modified"),item.optString("hash")
                )?:continue
                val addedKey=entry.account+"\n"+entry.path
                val addedAt=RemoteInventoryAddedAtPolicy.resolve(existingAddedAt[addedKey],item.optLong("addedAt",0L),now)
                existingAddedAt[addedKey]=addedAt
                insertRestoreRow(db,"remote_inventory",remoteInventoryValues(entry,System.currentTimeMillis(),addedAt=addedAt),SQLiteDatabase.CONFLICT_REPLACE)
            }
        }
    }
    // Prompt 12 fingerprints: both restore paths share this insert;
    // spellings collapse onto the identity folderFingerprint reads,
    // a missing/wrong-kind algorithm resolves to the path kind, and
    // the old strict contract stays: a blank identity fails restore.
    private fun insertRestoredFingerprints(db:SQLiteDatabase,root:JSONObject){
        val fingerprints=root.optJSONArray("fingerprints")?:JSONArray()
        val now=System.currentTimeMillis()
        // One compiled INSERT OR REPLACE rebound per restored row instead
        // of a fresh ContentValues and SQL build per row; the single now,
        // canonical entry, strict require and REPLACE on the
        // (account_url,path) primary key are unchanged. insertRestoreRow
        // mapped a -1 result to IllegalStateException, so a
        // SQLiteException from executeInsert maps to the same exception
        // and message.
        db.compileStatement("INSERT OR REPLACE INTO inventory_fingerprints(account_url,path,fingerprint,algorithm,created) VALUES(?,?,?,?,?)").use{statement->
            for(i in 0 until fingerprints.length()){
                val item=fingerprints.optJSONObject(i)?:continue
                val entry=InventoryFingerprintPolicy.canonical(
                    item.optString("account"),item.optString("path"),
                    item.optString("fingerprint"),item.optString("algorithm"),
                    item.optLong("created",now),now
                )
                require(entry!=null){ "Invalid inventory fingerprint in backup" }
                statement.clearBindings()
                statement.bindString(1,entry.account);statement.bindString(2,entry.path)
                statement.bindString(3,entry.fingerprint);statement.bindString(4,entry.algorithm)
                statement.bindLong(5,entry.created)
                try{statement.executeInsert()}catch(e:SQLiteException){throw IllegalStateException("Failed to restore row in inventory_fingerprints")}
            }
        }
    }
    private fun insertRestoredScanRuns(db:SQLiteDatabase,root:JSONObject,strict:Boolean){
        val runs=root.optJSONArray("scanRuns")?:JSONArray()
        // One compiled INSERT rebound per restored row instead of a fresh
        // ContentValues and SQL build per row; ScanRunPolicy.canonical
        // (restored=true), the strict/skip contract, all fourteen current
        // columns and insertOrThrow failure semantics (executeInsert
        // throws) are unchanged.
        db.compileStatement("INSERT INTO scan_runs(account_url,mode,started,finished,item_count,status,error,added_count,modified_count,deleted_count,requests_made,folders_skipped,requests_avoided,retry_count) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)").use{statement->
            for(i in 0 until runs.length()){
                val x=runs.optJSONObject(i)?:continue
                val run=ScanRunPolicy.canonical(
                    x.optString("account"),x.optString("mode"),
                    x.optLong("started"),x.optLong("finished"),x.optInt("items"),
                    x.optString("status","Completed"),x.optString("error"),
                    x.optInt("added"),x.optInt("modified"),x.optInt("deleted"),
                    x.optInt("requestsMade"),x.optInt("foldersSkipped"),
                    x.optInt("requestsAvoided"),x.optInt("retries"),
                    restored=true
                )
                if(run==null){
                    require(!strict){ "Invalid scan run in backup" }
                    continue
                }
                statement.clearBindings()
                statement.bindString(1,run.account);statement.bindString(2,run.mode)
                statement.bindLong(3,run.started);statement.bindLong(4,run.finished)
                statement.bindLong(5,run.items.toLong());statement.bindString(6,run.status)
                statement.bindString(7,run.error);statement.bindLong(8,run.added.toLong())
                statement.bindLong(9,run.modified.toLong());statement.bindLong(10,run.deleted.toLong())
                statement.bindLong(11,run.requestsMade.toLong())
                statement.bindLong(12,run.foldersSkipped.toLong())
                statement.bindLong(13,run.requestsAvoided.toLong())
                statement.bindLong(14,run.retries.toLong())
                statement.executeInsert()
            }
        }
    }
    // Canonical scan rows for one account, newest first. The account
    // match trims padding/trailing slashes so rows stored before
    // canonical writes still answer lastScan(baseUrl); scan_runs is
    // one row per scan, so the expression match stays cheap.
    private fun scanRunsFor(account:String,db:SQLiteDatabase=readableDatabase):List<Pair<Long,ScanRunPolicy.Run>>{
        val clean=ScanRunPolicy.canonicalAccount(account)
        if(clean.isBlank())return emptyList()
        val out=mutableListOf<Pair<Long,ScanRunPolicy.Run>>()
        db.rawQuery("SELECT id,account_url,mode,started,finished,item_count,status,error,added_count,modified_count,deleted_count,requests_made,folders_skipped,requests_avoided,retry_count FROM scan_runs ORDER BY id DESC",null).use{cursor->
            while(cursor.moveToNext()){
                ScanRunPolicy.canonical(cursor.getString(1).orEmpty(),cursor.getString(2).orEmpty(),cursor.getLong(3),cursor.getLong(4),cursor.getInt(5),cursor.getString(6).orEmpty(),cursor.getString(7).orEmpty(),cursor.getInt(8),cursor.getInt(9),cursor.getInt(10),cursor.getInt(11),cursor.getInt(12),cursor.getInt(13),cursor.getInt(14))?.takeIf{it.account==clean}?.let{out+=cursor.getLong(0) to it}
            }
        }
        return out
    }
    fun scanTelemetry(runId:Long):String?=readableDatabase.rawQuery("SELECT account_url,mode,started,finished,item_count,status,error,added_count,modified_count,deleted_count,requests_made,folders_skipped,requests_avoided,retry_count FROM scan_runs WHERE id=?",arrayOf(runId.toString())).use{if(!it.moveToFirst())null else ScanRunPolicy.canonical(it.getString(0).orEmpty(),it.getString(1).orEmpty(),it.getLong(2),it.getLong(3),it.getInt(4),it.getString(5).orEmpty(),it.getString(6).orEmpty(),it.getInt(7),it.getInt(8),it.getInt(9),it.getInt(10),it.getInt(11),it.getInt(12),it.getInt(13))?.let{run->listOf(run.requestsMade,run.foldersSkipped,run.requestsAvoided,run.retries,run.status,run.error,run.started,run.finished,run.items).joinToString("|")}}
    fun scanHistory(limit:Int=20):List<String>{val now=System.currentTimeMillis();val out=mutableListOf<String>();readableDatabase.rawQuery("SELECT account_url,mode,started,finished,item_count,status,error,added_count,modified_count,deleted_count,requests_made,folders_skipped,requests_avoided,retry_count FROM scan_runs ORDER BY MIN(MAX(started,0),$now) DESC,id DESC LIMIT ?",arrayOf(limit.coerceIn(1,100).toString())).use{cursor->while(cursor.moveToNext()){ScanRunPolicy.canonical(cursor.getString(0).orEmpty(),cursor.getString(1).orEmpty(),cursor.getLong(2),cursor.getLong(3),cursor.getInt(4),cursor.getString(5).orEmpty(),cursor.getString(6).orEmpty(),cursor.getInt(7),cursor.getInt(8),cursor.getInt(9),cursor.getInt(10),cursor.getInt(11),cursor.getInt(12),cursor.getInt(13),now=now)?.let{run->out.add(listOf(run.account,run.mode,run.started.toString(),run.items.toString(),run.status,run.error,run.added.toString(),run.modified.toString(),run.deleted.toString(),run.requestsMade.toString(),run.foldersSkipped.toString(),run.requestsAvoided.toString(),run.retries.toString()).joinToString("|"))}}};return out}
    fun scanRunSnapshot():JSONArray{val rows=JSONArray();val now=System.currentTimeMillis();readableDatabase.rawQuery("SELECT account_url,mode,started,finished,item_count,status,error,added_count,modified_count,deleted_count,requests_made,folders_skipped,requests_avoided,retry_count FROM scan_runs ORDER BY id",null).use{cursor->while(cursor.moveToNext()){ScanRunPolicy.canonical(cursor.getString(0).orEmpty(),cursor.getString(1).orEmpty(),cursor.getLong(2),cursor.getLong(3),cursor.getInt(4),cursor.getString(5).orEmpty(),cursor.getString(6).orEmpty(),cursor.getInt(7),cursor.getInt(8),cursor.getInt(9),cursor.getInt(10),cursor.getInt(11),cursor.getInt(12),cursor.getInt(13),now=now)?.let{run->rows.put(JSONObject().put("account",run.account).put("mode",run.mode).put("started",run.started).put("finished",run.finished).put("items",run.items).put("status",run.status).put("error",run.error).put("added",run.added).put("modified",run.modified).put("deleted",run.deleted).put("requestsMade",run.requestsMade).put("foldersSkipped",run.foldersSkipped).put("requestsAvoided",run.requestsAvoided).put("retries",run.retries))}}};return rows}
    fun fingerprintSnapshot():JSONArray{val rows=JSONArray();storedFingerprints(null).forEach{entry->rows.put(JSONObject().put("account",entry.account).put("path",entry.path).put("fingerprint",entry.fingerprint).put("algorithm",entry.algorithm).put("created",entry.created))};return rows}
    // BackupHistoryPolicy.canonical at write and read, so a padded
    // " prerestore " or an unknown status never counts as the latest
    // successful backup, a future created never pins lastBackup (or
    // the incremental "since" baseline taken from it), and a '|' in
    // the destination cannot shift the pipe fields MainActivity
    // splits by index. A blank id mints one UUID here, at write
    // time only; reads never invent identity.
    fun recordBackup(id:String,created:Long,size:Long,sha256:String,destination:String,status:String="Completed"){val entry=BackupHistoryPolicy.canonical(id,created,size,sha256,destination,status);writableDatabase.insert("backup_history",null,ContentValues().apply{put("backup_id",entry.id.ifBlank{java.util.UUID.randomUUID().toString()});put("created",entry.created);put("size",entry.size);put("sha256",entry.sha256);put("destination",entry.destination);put("status",entry.status)})}
    private fun storedBackupHistory(limit:Int):List<BackupHistoryPolicy.Entry>{val now=System.currentTimeMillis();val out=mutableListOf<BackupHistoryPolicy.Entry>();readableDatabase.rawQuery("SELECT backup_id,created,size,sha256,destination,status FROM backup_history ORDER BY MIN(MAX(created,0),$now) DESC,id DESC LIMIT ?",arrayOf(limit.coerceIn(1,50).toString())).use{cursor->while(cursor.moveToNext())out+=BackupHistoryPolicy.canonical(cursor.getString(0).orEmpty(),cursor.getLong(1),cursor.getLong(2),cursor.getString(3).orEmpty(),cursor.getString(4).orEmpty(),cursor.getString(5).orEmpty(),now=now)};return out}
    fun lastBackup():String?=storedBackupHistory(1).firstOrNull()?.toPipeString()
    fun backupHistoryList(limit:Int=12):List<String> =storedBackupHistory(limit).map{it.toPipeString()}
    fun latestBackupTime():Long{val now=System.currentTimeMillis();var latest=0L;readableDatabase.rawQuery("SELECT created,status FROM backup_history",null).use{cursor->while(cursor.moveToNext()){val entry=BackupHistoryPolicy.canonical("",cursor.getLong(0),0L,"","",cursor.getString(1).orEmpty(),now=now);if(entry.isSuccessful&&entry.created>latest)latest=entry.created}};return latest}
    fun remoteScannedIndex():Map<String,Long>{val now=System.currentTimeMillis();val out=HashMap<String,Long>();readableDatabase.rawQuery("SELECT account_url,path,COALESCE(scanned,0) FROM remote_inventory",null).use{cursor->while(cursor.moveToNext()){val account=RemoteInventoryPolicy.canonicalAccount(cursor.getString(0).orEmpty());val path=RemoteInventoryPolicy.canonicalPath(cursor.getString(1).orEmpty());if(account.isBlank()||path.isBlank())continue;val key=account+"\n"+path;val scanned=cursor.getLong(2).coerceIn(0L,now);if(scanned>(out[key]?:-1L))out[key]=scanned}};return out}
    fun localScannedIndex():Map<String,Long> =storedMedia().associate{it.uri to it.scanned}
    // Item 79: known added_at stamps keyed "account\npath" (the
    // remoteScannedIndex key shape), future stamps clamped to now,
    // unknown rows absent. MainActivity wiring reads this beside
    // remoteInventory(account) for a "recently added" sort.
    fun remoteInventoryAddedAtIndex():Map<String,Long> =
        remoteInventoryAddedAtByKey(readableDatabase,System.currentTimeMillis())
    // Item 79: inventory rows in "recently added" order (newest
    // stamp first, unknown last, name/path/account tie-break), for
    // one account or every account when [account] is null. Twin
    // spellings collapse exactly as remoteInventory collapses them.
    fun remoteInventoryRecentlyAdded(account:String?=null):List<RemoteInventoryAddedAtPolicy.Row>{
        val accounts=if(account==null)canonicalRemoteAccounts()
            else listOf(RemoteInventoryPolicy.canonicalAccount(account)).filter{it.isNotBlank()}
        val index=remoteInventoryAddedAtIndex()
        val rows=accounts.flatMap{acc->
            remoteInventoryAllSpellings(acc).map{item->
                RemoteInventoryAddedAtPolicy.Row(acc,item.name,item.path,index[acc+"\n"+item.path]?:0L)
            }
        }
        return RemoteInventoryAddedAtPolicy.sortedRecentlyAdded(rows,System.currentTimeMillis())
    }
    private fun inventoryFingerprint(item:FileItem):String=inventoryFingerprintHex(item,mimeForName(item.name))
    // The public inventory read must agree with the counters, sizes,
    // subtree and recent-videos reads: rows stored under a twin
    // account spelling (padded / trailing slash) are the same
    // account, so reading only the canonical spelling hid indexed
    // files from every MainActivity surface built on this list
    // (library, compare, duplicates) while the counters counted
    // them. Canonical spelling wins a twin pair, as elsewhere.
    fun remoteInventory(account:String):List<FileItem> =canonicalRemoteEntries(account)
    // Exact stored-account read for export, which must reach rows
    // stored under a padded spelling to re-export them canonically.
    private fun remoteInventoryStored(storedAccount:String):List<FileItem>{val byPath=linkedMapOf<String,FileItem>();readableDatabase.rawQuery("SELECT name,path,is_dir,size,modified,mime,hash,thumb FROM remote_inventory WHERE account_url=?",arrayOf(storedAccount)).use{cursor->while(cursor.moveToNext()){val entry=RemoteInventoryPolicy.canonical(storedAccount,cursor.getString(0).orEmpty(),cursor.getString(1).orEmpty(),cursor.getInt(2)!=0,cursor.getLong(3),cursor.getString(4).orEmpty(),cursor.getString(6),cursor.getString(7))?:continue;byPath[entry.path]=entry.toFileItem()}};return byPath.values.toList()}
    // Every stored spelling of one account, collapsed by canonical
    // path: a scan commit's diff and prune must see twin-account
    // rows a full replace is about to clear, not only the canonical
    // spelling remoteInventory reads.
    private fun remoteInventoryAllSpellings(cleanAccount:String):List<FileItem>{
        val byPath=linkedMapOf<String,FileItem>()
        val stored=mutableListOf<String>()
        stored+=storedAccountSpellings(readableDatabase,"remote_inventory",cleanAccount,RemoteInventoryPolicy::canonicalAccount)
        // Canonical spelling last so it wins a twin pair.
        stored.sortedBy{it==cleanAccount}.forEach{spelling->remoteInventoryStored(spelling).forEach{byPath[it.path]=it}}
        return byPath.values.toList()
    }
    // Counters must agree with the canonical inventory every other
    // read returns: a stored twin spelling (padded account, doubled
    // slashes) is the same entry, not a second one, and a row the
    // canonical policy rejects (blank account/path) is not an entry
    // at all. Literal COUNT(*) missed padded-account rows entirely
    // in per-account counts and double-counted twins globally.
    private fun canonicalRemoteAccounts():List<String>{
        val out=linkedSetOf<String>()
        readableDatabase.rawQuery("SELECT DISTINCT account_url FROM remote_inventory",null).use{cursor->while(cursor.moveToNext()){val account=RemoteInventoryPolicy.canonicalAccount(cursor.getString(0).orEmpty());if(account.isNotBlank())out+=account}}
        return out.toList()
    }
    private fun canonicalRemoteEntries(account:String?):List<FileItem>{
        if(account==null)return canonicalRemoteAccounts().flatMap{remoteInventoryAllSpellings(it)}
        val cleanAccount=RemoteInventoryPolicy.canonicalAccount(account)
        return if(cleanAccount.isBlank())emptyList() else remoteInventoryAllSpellings(cleanAccount)
    }
    fun remoteCount(account:String):Int=canonicalRemoteEntries(account).size
    fun remoteFileCount(account:String?=null):Int=canonicalRemoteEntries(account).count{!it.isDirectory}
    fun remoteFolderCount(account:String?=null):Int=canonicalRemoteEntries(account).count{it.isDirectory}
    // Same canonical-entry rule as the counters above: literal SUM
    // missed padded-account rows per account, double-summed twin
    // spellings globally, and counted one file stored twice under
    // twin spellings as its own duplicate.
    fun totalRemoteSizeAll():Long=canonicalRemoteEntries(null).filter{!it.isDirectory}.sumOf{it.size}
    fun remoteDuplicateCountAll():Int=canonicalRemoteEntries(null).filter{!it.isDirectory}.mapNotNull{DuplicateDetectionEngine.duplicateHashKey(it.hash)}.groupingBy{it}.eachCount().values.sumOf{(it-1).coerceAtLeast(0)}
    fun localDuplicateCount():Int=dupes().sumOf{it.size-1}
    // Same canonical-account rule as the counters: the literal
    // account_url match missed videos stored under a padded
    // account spelling, and the SQL video pre-filter missed a
    // padded path/name ("a.mkv ") the canonical read recognises.
    // Every stored spelling is read newest-scanned first (future
    // scanned times clamp to now, as before), twins collapse to
    // their newest sighting, and the video test runs on the
    // canonical name.
    fun recentRemoteVideos(account:String,limit:Int=12):List<FileItem>{
        val cleanAccount=RemoteInventoryPolicy.canonicalAccount(account)
        if(cleanAccount.isBlank())return emptyList()
        val byPath=linkedMapOf<String,FileItem>()
        readableDatabase.rawQuery(
            "SELECT account_url,name,path,is_dir,size,modified,mime,hash,thumb FROM remote_inventory ORDER BY MIN(MAX(COALESCE(scanned,0),0),${System.currentTimeMillis()}) DESC,(account_url=?) DESC,path ASC",
            arrayOf(cleanAccount)
        ).use{cursor->
            while(cursor.moveToNext()&&byPath.size<limit.coerceIn(1,100)){
                if(RemoteInventoryPolicy.canonicalAccount(cursor.getString(0).orEmpty())!=cleanAccount)continue
                val entry=RemoteInventoryPolicy.canonical(cleanAccount,cursor.getString(1).orEmpty(),cursor.getString(2).orEmpty(),cursor.getInt(3)!=0,cursor.getLong(4),cursor.getString(5).orEmpty(),cursor.getString(7),cursor.getString(8))?:continue
                if(!entry.isDirectory&&mimeForName(entry.name).startsWith("video/")){
                    byPath.putIfAbsent(entry.path,entry.toFileItem())
                }
            }
        }
        return byPath.values.toList()
    }
    fun clearRemoteInventory(account:String){deleteStoredAccountSpellings(writableDatabase,"remote_inventory",RemoteInventoryPolicy.canonicalAccount(account),RemoteInventoryPolicy::canonicalAccount)}
    fun hasActiveScan(account:String):Boolean=scanRunsFor(account).any{it.second.isActive}
    fun clearRemoteIndex(account:String){
        val db=writableDatabase
        db.transaction{
            if(scanRunsFor(account,db).any{it.second.isActive})throw IllegalStateException("Cannot delete an index while a scan is active")
            val cleanAccount=ScanRunPolicy.canonicalAccount(account)
            val runIds=mutableListOf<Long>()
            db.rawQuery("SELECT id,account_url FROM scan_runs",null).use{cursor->while(cursor.moveToNext())if(ScanRunPolicy.canonicalAccount(cursor.getString(1).orEmpty())==cleanAccount)runIds+=cursor.getLong(0)}
            db.rawQuery("SELECT run_id,account_url FROM remote_scan_checkpoint",null).use{cursor->while(cursor.moveToNext())if(RemoteScanCheckpointPolicy.canonicalAccount(cursor.getString(1).orEmpty())==cleanAccount&&cursor.getLong(0) !in runIds)runIds+=cursor.getLong(0)}
            runIds.forEach{runId->
                val args=arrayOf(runId.toString())
                listOf("remote_scan_pending","remote_scan_visited","remote_scan_page_items","remote_scan_items","remote_scan_fingerprints").forEach{table->db.delete(table,"run_id=?",args)}
                db.delete("remote_scan_checkpoint","run_id=?",args)
            }
            deleteStoredAccountSpellings(db,"remote_inventory",cleanAccount,RemoteInventoryPolicy::canonicalAccount)
            deleteStoredAccountSpellings(db,"scan_stage",cleanAccount,RemoteInventoryPolicy::canonicalAccount)
            deleteStoredAccountSpellings(db,"inventory_fingerprints",cleanAccount,InventoryFingerprintPolicy::canonicalAccount)
            deleteStoredAccountSpellings(db,"temporary_scan",cleanAccount,TemporaryScanPolicy::canonicalAccount)
            deleteStoredAccountSpellings(db,"scan_runs",cleanAccount,ScanRunPolicy::canonicalAccount)
        }
    }
    // Removal must reach every stored spelling of the entry: the
    // literal path match missed a twin row ("//Movies//a.mkv",
    // "/Movies/./a.mkv", a padded or relative spelling), so a file
    // deleted on the server -- or pruned as a duplicate -- kept
    // answering the counters and the public inventory forever.
    // Rows are matched by canonical path and deleted by rowid, the
    // same identity every read collapses to; a blank account/path
    // removes nothing instead of matching blank stored rows.
    private fun removeRemoteInventoryMatching(account:String,path:String,tree:Boolean){
        val cleanAccount=RemoteInventoryPolicy.canonicalAccount(account)
        val cleanPath=RemoteInventoryPolicy.canonicalPath(path)
        if(cleanAccount.isBlank()||cleanPath.isBlank())return
        val db=writableDatabase
        val rowIds=mutableListOf<Long>()
        db.rawQuery("SELECT rowid,account_url,path FROM remote_inventory",null).use{cursor->
            while(cursor.moveToNext()){
                if(RemoteInventoryPolicy.canonicalAccount(cursor.getString(1).orEmpty())!=cleanAccount)continue
                val stored=RemoteInventoryPolicy.canonicalPath(cursor.getString(2).orEmpty())
                if(stored==cleanPath||(tree&&stored.startsWith(if(cleanPath=="/")"/" else "$cleanPath/")))rowIds+=cursor.getLong(0)
            }
        }
        rowIds.forEach{rowId->db.delete("remote_inventory","rowid=?",arrayOf(rowId.toString()))}
    }
    fun removeRemoteInventory(account:String,path:String)=removeRemoteInventoryMatching(account,path,tree=false)
    fun removeRemoteInventoryTree(account:String,path:String)=removeRemoteInventoryMatching(account,path,tree=true)
    fun beginScan(account:String,mode:String):Long=writableDatabase.insert("scan_runs",null,ContentValues().apply{put("account_url",ScanRunPolicy.canonicalAccount(account));put("mode",ScanRunPolicy.canonicalMode(mode).ifBlank{"FULL"});put("started",System.currentTimeMillis());put("status","Running")})
    fun finishScan(id:Long,count:Int,status:String,error:String="",diff:InventoryDiff=InventoryDiff()){writableDatabase.update("scan_runs",ContentValues().apply{put("finished",System.currentTimeMillis());put("item_count",count.coerceAtLeast(0));put("status",ScanRunPolicy.canonicalStatus(status));put("error",ScanRunPolicy.canonicalError(error));put("added_count",diff.added.coerceAtLeast(0));put("modified_count",diff.modified.coerceAtLeast(0));put("deleted_count",diff.deleted.coerceAtLeast(0))} ,"id=?",arrayOf(id.toString()))}
    private fun scanRunLine(run:ScanRunPolicy.Run):String=listOf(run.mode,run.started.toString(),run.items.toString(),run.status,run.error,run.added.toString(),run.modified.toString(),run.deleted.toString()).joinToString("|")
    fun lastScan(account:String):String?=scanRunsFor(account).firstOrNull()?.second?.let{scanRunLine(it)}
    fun lastIndexedScan(account:String):String?=scanRunsFor(account).firstOrNull{it.second.mode!="TEMP"}?.second?.let{scanRunLine(it)}
    /** True only when this account has at least one completed non-temporary indexed scan. */
    fun hasSuccessfulIndexedScan(account:String):Boolean=scanRunsFor(account).any{it.second.isSuccessfulIndexed}
    /** Returns the finished time and item count of the last successful non-temporary index scan. */
    fun lastSuccessfulIndexedScan(account:String):Pair<Long,Int>?=scanRunsFor(account).firstOrNull{it.second.isSuccessfulIndexed}?.second?.let{it.finished to it.items}
    fun exportSnapshot():JSONObject{val root=JSONObject().put("format","samavod-library-backup").put("version",1).put("createdAt",System.currentTimeMillis());val local=JSONArray();items().forEach{local.put(JSONObject().put("name",it.name).put("uri",it.uri).put("size",it.size).put("mime",it.mime).put("modified",it.modified).put("hash",it.hash))};root.put("localFiles",local);val accountRows=JSONArray();accounts().forEach{accountRows.put(JSONObject().put("name",it.name).put("url",it.baseUrl).put("tier",it.tier).put("protected",it.protected))};root.put("accounts",accountRows);val cloud=JSONArray();val addedAtIndex=remoteInventoryAddedAtIndex();val cloudByAccount=linkedMapOf<String,LinkedHashMap<String,FileItem>>();readableDatabase.rawQuery("SELECT DISTINCT account_url FROM remote_inventory",null).use{cursor->while(cursor.moveToNext()){val storedAccount=cursor.getString(0).orEmpty();val account=RemoteInventoryPolicy.canonicalAccount(storedAccount);if(account.isBlank())continue;val byPath=cloudByAccount.getOrPut(account){linkedMapOf()};remoteInventoryStored(storedAccount).forEach{item->byPath[item.path]=item}}};cloudByAccount.toSortedMap().forEach{(account,byPath)->val files=JSONArray();byPath.values.sortedBy{it.path}.forEach{item->files.put(JSONObject().put("name",item.name).put("path",item.path).put("directory",item.isDirectory).put("size",item.size).put("modified",item.modified).put("hash",item.hash?:"").put("addedAt",addedAtIndex[account+"\n"+item.path]?:0L))};cloud.put(JSONObject().put("accountUrl",account).put("files",files))};root.put("remoteInventories",cloud);val fav=JSONArray();favoriteEntries().forEach{fav.put(JSONObject().put("account",it.account).put("path",it.path).put("label",it.label).put("kind",it.kind).put("addedAt",it.addedAt))};root.put("favorites",fav);val recentRows=JSONArray();if(BackupPrivacyExportPolicy.decide(recentHistoryEnabled(),SettingsRepository(appContext).read().diagnosticLoggingEnabled).recent)recent().forEach{(account,path,opened)->recentRows.put(JSONObject().put("account",account).put("path",path).put("opened",opened))};root.put("recent",recentRows);val recentFilesArray=JSONArray();if(BackupPrivacyExportPolicy.decide(recentHistoryEnabled(),SettingsRepository(appContext).read().diagnosticLoggingEnabled).recent)recentFileEntries().forEach{item->recentFilesArray.put(JSONObject().put("account",item.account).put("path",item.path).put("opened",item.opened).put("label",item.label).put("kind",item.kind))};root.put("recentFiles",recentFilesArray);val commands=JSONArray();batchCommands().forEach{commands.put(JSONObject().put("name",it.name).put("mode",it.mode).put("first",it.first).put("second",it.second))};root.put("savedBatchCommands",commands);val rules=JSONArray();automationRules().forEach{rules.put(JSONObject().put("id",it.id).put("name",it.name).put("extension",it.extension).put("contains",it.containsText).put("target",it.targetPath).put("move",it.move).put("enabled",it.enabled).put("priority",it.priority).put("minSizeBytes",it.minSizeBytes).put("maxSizeBytes",it.maxSizeBytes).put("modifiedBeforeMillis",it.modifiedBeforeMillis).put("modifiedAfterMillis",it.modifiedAfterMillis).put("pathPrefix",it.pathPrefix).put("accountUrl",it.accountUrl).put("lastRunAtMillis",it.lastRunAtMillis).put("lastResult",it.lastResult))};root.put("automationRules",rules);val itemResults=JSONArray();readableDatabase.rawQuery("SELECT rule_id,operation_id,item_path,status,error,updated_at FROM automation_rule_item_results ORDER BY id",null).use{while(it.moveToNext()){itemResults.put(JSONObject().put("ruleId",it.getLong(0)).put("operationId",it.getLong(1)).put("itemPath",normalizedEntryPath(it.getString(2))).put("status",AutomationRuleRunTexts.canonicalItemStatus(it.getString(3))).put("error",AutomationRuleRunTexts.canonicalItemError(it.getString(4).orEmpty())).put("updatedAt",saneItemResultUpdatedAt(it.getLong(5))))}};root.put("automationRuleItemResults",itemResults);val workflows=JSONArray();workflows().forEach{workflows.put(JSONObject().put("name",it.name).put("extension",it.extension).put("contains",it.containsText).put("renameMode",it.renameMode).put("first",it.first).put("second",it.second).put("action",it.action).put("target",it.targetPath))};root.put("batchWorkflows",workflows);root.put("activity",exportableActivitySnapshot());return root}
    /** Exact replacement for selected non-secret data groups, wrapped in one SQLite transaction. */
    fun restoreSnapshotReplacing(root:JSONObject,groups:Set<String>):Set<Long>{
        val db=writableDatabase
        return db.transaction{
            // Item 79: capture stored added_at stamps before the cloud
            // delete below empties remote_inventory, so a replacing
            // restore from an old backup without addedAt keeps the
            // stored stamp instead of stamping arrival time.
            val preservedAddedAt=if("cloud" in groups)remoteInventoryAddedAtByKey(db,System.currentTimeMillis()) else emptyMap()
            if("device" in groups)db.delete("media",null,null)
            if("cloud" in groups)db.delete("remote_inventory",null,null)
            if("favorites" in groups)db.delete("favorites",null,null)
            if("paths" in groups){db.delete("recent_locations",null,null);db.delete("recent_files",null,null)}
            if("saved" in groups){db.delete("saved_batch_commands",null,null);db.delete("automation_rules",null,null);db.delete("batch_workflows",null,null);db.delete("automation_rule_item_results",null,null)}
            if("scan" in groups){db.delete("scan_runs",null,null);db.delete("inventory_fingerprints",null,null)}
            if("activity" in groups)db.delete("operations",null,null)
            restoreSnapshot(root,groups,preservedAddedAt)
        }
    }
    fun restoreSnapshot(root:JSONObject,groups:Set<String> = setOf("device","accounts","cloud","favorites","paths","saved","scan"),preservedAddedAt:Map<String,Long> = emptyMap()):Set<Long>{
        val db=writableDatabase
        val insertedAccountIds=linkedSetOf<Long>()
        fun included(group:String)=group in groups
        return db.transaction{
            if(included("device")){
                val rows=root.optJSONArray("localFiles")?:JSONArray()
                // One compiled INSERT OR REPLACE rebound per restored local
                // file instead of put() building a fresh ContentValues and
                // SQL text per row. Same skip rules, values, defaults, and
                // per-row scanned stamp, evaluated in the same order. The
                // per-row synchronized(this) keeps put()'s monitor
                // granularity exactly (other @Synchronized writers still
                // interleave between rows, never inside one), and a
                // SQLiteException maps to the same IllegalStateException
                // put() threw when insertWithOnConflict returned -1.
                db.compileStatement("INSERT OR REPLACE INTO media(name,uri,size,mime,modified,hash,scanned) VALUES(?,?,?,?,?,?,?)").use{statement->
                    for(i in 0 until rows.length()){
                        val item=rows.optJSONObject(i)?:continue
                        val scannedAt=System.currentTimeMillis()
                        val entry=LocalMediaPolicy.canonical(
                            0L,item.optString("name"),item.optString("uri"),
                            item.optLong("size"),
                            item.optString("mime","application/octet-stream"),
                            item.optLong("modified"),item.optString("hash"),
                            scannedAt,scannedAt
                        )?:continue
                        synchronized(this){
                            statement.clearBindings()
                            statement.bindString(1,entry.name);statement.bindString(2,entry.uri)
                            statement.bindLong(3,entry.size);statement.bindString(4,entry.mime)
                            statement.bindLong(5,entry.modified);statement.bindString(6,entry.hash)
                            statement.bindLong(7,entry.scanned)
                            try{statement.executeInsert()}catch(e:SQLiteException){throw IllegalStateException("Failed to restore or persist media row")}
                        }
                    }
                }
            }
            if(included("accounts")){
                val rows=root.optJSONArray("accounts")?:JSONArray()
                for(i in 0 until rows.length()){val item=rows.optJSONObject(i)?:continue;restoreAccountMetadata(db,item)?.let{insertedAccountIds.add(it)}}
            }
            if(included("cloud"))insertRestoredRemoteInventory(db,root,preservedAddedAt)
            if(included("favorites")){val rows=root.optJSONArray("favorites")?:JSONArray();for(i in 0 until rows.length()){val item=rows.optJSONObject(i)?:continue;insertRestoredFavorite(db,item.optString("account"),item.optString("path"),item.optString("label"),item.optString("kind","folder"),item.optLong("addedAt",0L))}}
            if(included("paths")){
                val recentRows=root.optJSONArray("recent")?:JSONArray();for(i in 0 until recentRows.length()){val item=recentRows.optJSONObject(i)?:continue;insertRestoredRecentLocation(db,item.optString("account"),item.optString("path"),item.optLong("opened",System.currentTimeMillis()))}
                val recentFileRows=root.optJSONArray("recentFiles")?:JSONArray();for(i in 0 until recentFileRows.length()){val item=recentFileRows.optJSONObject(i)?:continue;val filePath=item.optString("path");insertRestoredRecentFile(db,item.optString("account"),filePath,item.optLong("opened",System.currentTimeMillis()),item.optString("label",normalizedEntryPath(filePath).substringAfterLast('/')),item.optString("kind","file"))}
            }
            if(included("saved")){
                insertRestoredBatchCommands(db,root)
                insertRestoredRuleItemResults(db,root,insertRestoredAutomationRules(db,root))
                insertRestoredWorkflows(db,root)
            }
            if(included("activity"))insertRestoredActivity(db,root,clearFirst=root.optString("backupKind")!="Incremental")
            if(included("scan")){
                insertRestoredFingerprints(db,root)
                insertRestoredScanRuns(db,root,strict=false)
            }
            insertedAccountIds
        }
    }
    private fun mimeForName(name:String):String=LocalMediaPolicy.mimeForName(name)
    // Restored after the canonicalisation merge dropped these main
    // entry points; semantics follow the canonical readers above.
    fun account(url:String):AccountProfile?{
        val wanted=AccountTokenKey.normalize(url)
        return accounts().firstOrNull{AccountTokenKey.normalize(it.baseUrl)==wanted}
    }
    fun removeAll(uris:List<String>){
        if(uris.isEmpty())return
        writableDatabase.compileStatement("DELETE FROM media WHERE trim(uri)=?").use{statement->
            uris.forEach{uri->
                statement.clearBindings()
                statement.bindString(1,LocalMediaPolicy.canonicalUri(uri))
                statement.executeUpdateDelete()
            }
        }
    }
    fun removeRemoteInventoryAll(rows:List<Pair<String,String>>){
        if(rows.isEmpty())return
        rows.forEach{(account,path)->removeRemoteInventory(account,path)}
    }
    fun taskById(id:Long):FileOperation?=
        tasks().firstOrNull{it.id==id}

}

/**
 * Requests a cached subtree would have needed, from retained folder paths and
 * inventory paths. Direct children are counted in a single pass over [paths]
 * instead of rescanning every path for every folder; the parent rule and the
 * per-folder page rounding (including duplicate folders counting twice) are
 * exactly the ones the previous quadratic count used.
 */
internal fun cachedSubtreeRequestCountFromPaths(dirs:List<String>,paths:List<String>,pageSize:Int):Int{
    if(dirs.isEmpty())return 0
    val wanted=dirs.toHashSet();val direct=HashMap<String,Int>()
    for(path in paths){
        val parent=path.substringBeforeLast('/').ifBlank{"/"}
        if(parent in wanted)direct[parent]=(direct[parent]?:0)+1
    }
    return dirs.sumOf{dir->(((direct[dir]?:0)+pageSize-1)/pageSize).coerceAtLeast(1)}
}

/**
 * SAMAVOD-META-SHA256-v1 inventory fingerprint, streamed field by field.
 * The digest input is byte-for-byte the legacy material
 * (path, name, isDirectory, size, modified, hash, mime joined by U+001F, UTF-8),
 * so fingerprints already stored in the database stay valid.
 */
internal fun inventoryFingerprintHex(item:FileItem,mime:String):String{
    val digest=java.security.MessageDigest.getInstance("SHA-256")
    val separator=byteArrayOf(0x1f)
    val fields=arrayOf(item.path,item.name,item.isDirectory.toString(),item.size.toString(),item.modified,item.hash.orEmpty(),mime)
    fields.forEachIndexed{index,field->
        if(index>0)digest.update(separator)
        digest.update(field.toByteArray(Charsets.UTF_8))
    }
    val bytes=digest.digest()
    val hex="0123456789abcdef"
    val out=CharArray(bytes.size*2)
    bytes.forEachIndexed{index,byte->
        val value=byte.toInt() and 0xff
        out[index*2]=hex[value ushr 4]
        out[index*2+1]=hex[value and 0x0f]
    }
    return String(out)
}

/**
 * Whether [path] sits below a direct child of the folder [prefix] ends at,
 * i.e. the part after [prefix] still contains a '/'. The previous code built
 * that remainder with removePrefix for every canonical inventory entry under
 * the folder (a fresh string per row on every SMART skip) only to search it;
 * scanning from the prefix end in place answers the same question with no
 * allocation. Paths that do not start with [prefix] keep the old removePrefix
 * meaning (the whole path is the remainder), so the result is identical for
 * every input, not only for entries the prefix filter can return.
 */
internal fun remoteSubtreeIsNested(path:String,prefix:String):Boolean=
    if(path.startsWith(prefix))path.indexOf('/',prefix.length)>=0 else path.contains('/')
