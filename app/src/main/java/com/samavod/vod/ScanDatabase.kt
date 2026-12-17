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
data class FavoriteEntry(val account:String,val path:String,val label:String,val kind:String)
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

class ScanDatabase(c: Context) : SQLiteOpenHelper(c, "samavod.db", null, 23) {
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
        db.execSQL("CREATE TABLE favorites(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, label TEXT NOT NULL, kind TEXT NOT NULL, UNIQUE(account_url,path))")
        db.execSQL("CREATE TABLE recent_locations(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, opened INTEGER NOT NULL, UNIQUE(account_url,path))")
        db.execSQL("CREATE TABLE recent_files(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, opened INTEGER NOT NULL, label TEXT NOT NULL DEFAULT '', kind TEXT NOT NULL DEFAULT 'file', UNIQUE(account_url,path))")
        db.execSQL("CREATE TABLE operation_queue(id INTEGER PRIMARY KEY, type TEXT, source TEXT, target TEXT, total INTEGER, completed INTEGER, status TEXT, error TEXT, created INTEGER, updated INTEGER, resume_payload TEXT NOT NULL DEFAULT '', account_scope_known INTEGER NOT NULL DEFAULT 1)");db.execSQL("CREATE TABLE operation_accounts(operation_id INTEGER NOT NULL, account_url TEXT NOT NULL, PRIMARY KEY(operation_id,account_url))");db.execSQL("CREATE INDEX idx_operation_accounts_account ON operation_accounts(account_url)")
        db.execSQL("CREATE TABLE remote_inventory(account_url TEXT NOT NULL, path TEXT NOT NULL, name TEXT, is_dir INTEGER, size INTEGER, modified TEXT, mime TEXT, hash TEXT, scanned INTEGER, thumb TEXT, PRIMARY KEY(account_url,path))")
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
            db.execSQL("UPDATE scan_runs SET status='Interrupted',error='App restarted; scan can resume from its saved folder and page' WHERE status='Running' AND finished=0 AND id IN (SELECT run_id FROM remote_scan_checkpoint)")
            db.execSQL("UPDATE scan_runs SET status='Failed',finished=?,error='App stopped before a resumable scan checkpoint was saved' WHERE status='Running' AND finished=0 AND id NOT IN (SELECT run_id FROM remote_scan_checkpoint)",arrayOf(System.currentTimeMillis()))
        }
    }
    fun resumableScan():ResumableScan?=readableDatabase.rawQuery("SELECT r.id,r.account_url,r.mode,c.root,COALESCE(NULLIF(r.current_path,''),NULLIF(c.active_path,''),c.root),r.status,r.item_count FROM scan_runs r JOIN remote_scan_checkpoint c ON c.run_id=r.id WHERE r.status IN ('Running','Paused','Interrupted') AND r.finished=0 ORDER BY r.started DESC LIMIT 1",null).use{if(it.moveToFirst())ResumableScan(it.getLong(0),it.getString(1),it.getString(2),it.getString(3),it.getString(4).orEmpty(),it.getString(5),it.getInt(6))else null}
    fun noteScanInterrupted(id:Long,error:String){writableDatabase.update("scan_runs",ContentValues().apply{put("status","Interrupted");put("error",error.take(300))},"id=? AND finished=0",arrayOf(id.toString()))}
    fun supersedeUnfinishedScans(except:Long){val ids=mutableListOf<Long>();readableDatabase.rawQuery("SELECT id FROM scan_runs WHERE finished=0 AND id<>?",arrayOf(except.toString())).use{while(it.moveToNext())ids+=it.getLong(0)};ids.forEach{finishScan(it,0,"Cancelled","Replaced by a newer scan");clearRemoteScanCheckpoint(it)}}
    @Synchronized fun replaceTemporaryScan(account:String,root:String,items:List<FileItem>){val db=writableDatabase;db.transaction{db.delete("temporary_scan","account_url=?",arrayOf(account));val now=System.currentTimeMillis();items.forEach{item->db.insertWithOnConflict("temporary_scan",null,ContentValues().apply{put("account_url",account);put("path",item.path);put("name",item.name);put("is_dir",if(item.isDirectory)1 else 0);put("size",item.size);put("modified",item.modified);put("hash",item.hash);put("thumb",VodThumbnailPolicy.persistableThumbnail(item.thumbnail));put("root",root);put("created",now)},SQLiteDatabase.CONFLICT_REPLACE)}}}
    fun temporaryScan(account:String):List<FileItem>{val out=mutableListOf<FileItem>();readableDatabase.rawQuery("SELECT name,path,is_dir,size,modified,hash FROM temporary_scan WHERE account_url=? ORDER BY path",arrayOf(account)).use{while(it.moveToNext())out+=FileItem(it.getString(0)?:"",it.getString(1)?:"",it.getInt(2)!=0,it.getLong(3),it.getString(4).orEmpty(),hash=it.getString(5),thumbnail=it.getString(6))};return out}
    fun liveScanTelemetry(id:Long):String?=readableDatabase.rawQuery("SELECT status,item_count,current_path,started,requests_made,folders_skipped,requests_avoided,retry_count,mode,account_url FROM scan_runs WHERE id=?",arrayOf(id.toString())).use{if(!it.moveToFirst())return null;val account=it.getString(9);val mode=it.getString(8);val baseline=readableDatabase.rawQuery("SELECT item_count FROM scan_runs WHERE account_url=? AND mode=? AND status='Completed' AND id<>? ORDER BY id DESC LIMIT 1",arrayOf(account,mode,id.toString())).use{c->if(c.moveToFirst())c.getInt(0)else 0};listOf(it.getString(0),it.getInt(1).toString(),it.getString(2).orEmpty(),it.getLong(3).toString(),it.getInt(4).toString(),it.getInt(5).toString(),it.getInt(6).toString(),it.getInt(7).toString(),baseline.toString()).joinToString("|")}
    fun updateScanProgress(id:Long,count:Int,path:String){writableDatabase.update("scan_runs",ContentValues().apply{put("item_count",count);put("current_path",path)},"id=? AND finished=0",arrayOf(id.toString()))}
    fun setScanStatus(id:Long,status:String){writableDatabase.update("scan_runs",ContentValues().apply{put("status",status)},"id=? AND finished=0",arrayOf(id.toString()))}
    fun beginRemoteScanFolder(runId:Long,path:String){
        val db=writableDatabase
        db.execSQL("UPDATE remote_scan_checkpoint SET active_path=?,next_page=1,page_total=0,first_page_fingerprint='' WHERE run_id=? AND active_path<>?",arrayOf<Any?>(path,runId,path))
    }
    fun remoteScanPageCursor(runId:Long):RemoteScanPageCursor=readableDatabase.rawQuery("SELECT active_path,next_page,page_total,first_page_fingerprint FROM remote_scan_checkpoint WHERE run_id=?",arrayOf(runId.toString())).use{if(it.moveToFirst())RemoteScanPageCursor(it.getString(0).orEmpty(),it.getInt(1).coerceAtLeast(1),it.getInt(2),it.getString(3).orEmpty())else RemoteScanPageCursor("",1,0,"")}
    @Synchronized fun saveRemoteScanPage(runId:Long,path:String,page:Int,total:Int,firstPageFingerprint:String,items:List<FileItem>){
        val db=writableDatabase;db.transaction{
            items.forEach{item->db.insertWithOnConflict("remote_scan_page_items",null,ContentValues().apply{put("run_id",runId);put("folder_path",path);put("page_num",page);put("item_path",item.path);put("name",item.name);put("is_dir",if(item.isDirectory)1 else 0);put("size",item.size);put("modified",item.modified);put("mime",mimeForName(item.name));put("hash",item.hash);put("thumb",VodThumbnailPolicy.persistableThumbnail(item.thumbnail))},SQLiteDatabase.CONFLICT_REPLACE)}
            db.execSQL("UPDATE remote_scan_checkpoint SET active_path=?,next_page=?,page_total=?,first_page_fingerprint=CASE WHEN ?=1 THEN ? ELSE first_page_fingerprint END WHERE run_id=?",arrayOf<Any?>(path,page+1,total,page,firstPageFingerprint,runId))
        }
    }
    fun remoteScanPageItems(runId:Long,path:String):List<FileItem>{val out=mutableListOf<FileItem>();readableDatabase.rawQuery("SELECT name,item_path,is_dir,size,modified,hash,thumb FROM remote_scan_page_items WHERE run_id=? AND folder_path=? ORDER BY page_num,item_path",arrayOf(runId.toString(),path)).use{while(it.moveToNext()){val itemPath=it.getString(1).orEmpty();out+=FileItem(it.getString(0)?:itemPath.substringAfterLast('/'),itemPath,it.getInt(2)!=0,it.getLong(3),it.getString(4).orEmpty(),hash=it.getString(5),thumbnail=it.getString(6))}};return out}
    @Synchronized fun resetRemoteScanPages(runId:Long,path:String){val db=writableDatabase;db.transaction{db.delete("remote_scan_page_items","run_id=? AND folder_path=?",arrayOf(runId.toString(),path));db.execSQL("UPDATE remote_scan_checkpoint SET active_path=?,next_page=1,page_total=0,first_page_fingerprint='' WHERE run_id=?",arrayOf<Any?>(path,runId))}}
    @Synchronized fun beginRemoteScanCheckpoint(runId:Long,account:String,mode:String,root:String){
        val db=writableDatabase
        db.rawQuery("SELECT account_url,mode,root FROM remote_scan_checkpoint WHERE run_id=?",arrayOf(runId.toString())).use{if(it.moveToFirst()){if(it.getString(0)!=account||it.getString(1)!=mode||it.getString(2)!=root)throw IllegalStateException("Scan checkpoint does not match this run");return}}
        db.transaction{db.insert("remote_scan_checkpoint",null,ContentValues().apply{put("run_id",runId);put("account_url",account);put("mode",mode);put("root",root);put("created",System.currentTimeMillis())});db.insert("remote_scan_pending",null,ContentValues().apply{put("run_id",runId);put("path",root)})}
    }
    fun nextRemoteScanFolder(runId:Long):String?=readableDatabase.rawQuery("SELECT path FROM remote_scan_pending WHERE run_id=? ORDER BY id LIMIT 1",arrayOf(runId.toString())).use{if(it.moveToFirst())it.getString(0)else null}
    @Synchronized fun recordRemoteScanFolder(runId:Long,path:String,items:List<FileItem>,children:List<String>,fingerprint:String,retainedFingerprints:Map<String,String>){
        val db=writableDatabase;db.transaction{
            items.forEach{item->db.insertWithOnConflict("remote_scan_items",null,ContentValues().apply{put("run_id",runId);put("path",item.path);put("name",item.name);put("is_dir",if(item.isDirectory)1 else 0);put("size",item.size);put("modified",item.modified);put("mime",mimeForName(item.name));put("hash",item.hash);put("thumb",VodThumbnailPolicy.persistableThumbnail(item.thumbnail))},SQLiteDatabase.CONFLICT_REPLACE)}
            db.insertWithOnConflict("remote_scan_visited",null,ContentValues().apply{put("run_id",runId);put("path",path)},SQLiteDatabase.CONFLICT_REPLACE)
            db.delete("remote_scan_pending","run_id=? AND path=?",arrayOf(runId.toString(),path));db.delete("remote_scan_page_items","run_id=? AND folder_path=?",arrayOf(runId.toString(),path));db.execSQL("UPDATE remote_scan_checkpoint SET active_path='',next_page=1,page_total=0,first_page_fingerprint='' WHERE run_id=?",arrayOf(runId))
            // One statement per child instead of a visited SELECT plus a
            // conditional insert: the row lands in pending exactly when the
            // child was not visited, and OR IGNORE keeps the UNIQUE(run_id,
            // path) dedupe (already-pending or repeated children) as before.
            children.forEach{child->db.execSQL("INSERT OR IGNORE INTO remote_scan_pending(run_id,path) SELECT ?,? WHERE NOT EXISTS(SELECT 1 FROM remote_scan_visited WHERE run_id=? AND path=?)",arrayOf<Any?>(runId,child,runId,child))}
            val all=LinkedHashMap<String,String>();all[path]=fingerprint;all.putAll(retainedFingerprints);all.forEach{(folder,value)->db.insertWithOnConflict("remote_scan_fingerprints",null,ContentValues().apply{put("run_id",runId);put("path","folder:$folder");put("fingerprint",value)},SQLiteDatabase.CONFLICT_REPLACE)}
        }
    }
    fun remoteScanCheckpointItems(runId:Long):List<FileItem>{
        val out=mutableListOf<FileItem>()
        readableDatabase.rawQuery("SELECT name,path,is_dir,size,modified,hash,thumb FROM remote_scan_items WHERE run_id=?",arrayOf(runId.toString())).use{cursor->
            while(cursor.moveToNext()){
                val path=cursor.getString(1).orEmpty()
                val name=cursor.getString(0)?:path.substringAfterLast('/')
                out+=FileItem(name,path,cursor.getInt(2)!=0,cursor.getLong(3),cursor.getString(4).orEmpty(),hash=cursor.getString(5),thumbnail=cursor.getString(6))
            }
        }
        return out
    }
    fun remoteScanCheckpointFingerprints(runId:Long):Map<String,String>{val out=linkedMapOf<String,String>();readableDatabase.rawQuery("SELECT path,fingerprint FROM remote_scan_fingerprints WHERE run_id=?",arrayOf(runId.toString())).use{while(it.moveToNext())out[it.getString(0).removePrefix("folder:")]=it.getString(1)};return out}
    fun remoteScanCheckpointCount(runId:Long):Int=readableDatabase.rawQuery("SELECT COUNT(*) FROM remote_scan_items WHERE run_id=?",arrayOf(runId.toString())).use{if(it.moveToFirst())it.getInt(0)else 0}
    @Synchronized fun clearRemoteScanCheckpoint(runId:Long){val db=writableDatabase;listOf("remote_scan_pending","remote_scan_visited","remote_scan_page_items","remote_scan_items","remote_scan_fingerprints","remote_scan_checkpoint").forEach{db.delete(it,"run_id=?",arrayOf(runId.toString()))}}
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {if(oldVersion<2){db.execSQL("ALTER TABLE sources ADD COLUMN account_name TEXT NOT NULL DEFAULT ''");db.execSQL("ALTER TABLE sources ADD COLUMN tier TEXT NOT NULL DEFAULT 'FULL'");db.execSQL("ALTER TABLE sources ADD COLUMN protected INTEGER NOT NULL DEFAULT 0");db.execSQL("ALTER TABLE sources ADD COLUMN active INTEGER NOT NULL DEFAULT 0");db.execSQL("CREATE TABLE IF NOT EXISTS favorites(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, label TEXT NOT NULL, kind TEXT NOT NULL, UNIQUE(account_url,path))");db.execSQL("CREATE TABLE IF NOT EXISTS recent_locations(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, opened INTEGER NOT NULL, UNIQUE(account_url,path))");db.execSQL("CREATE TABLE IF NOT EXISTS operation_queue(id INTEGER PRIMARY KEY, type TEXT, source TEXT, target TEXT, total INTEGER, completed INTEGER, status TEXT, error TEXT, created INTEGER, updated INTEGER)")};if(oldVersion<3)db.execSQL("CREATE TABLE IF NOT EXISTS remote_inventory(account_url TEXT NOT NULL, path TEXT NOT NULL, name TEXT, is_dir INTEGER, size INTEGER, modified TEXT, mime TEXT, hash TEXT, scanned INTEGER, PRIMARY KEY(account_url,path))");if(oldVersion<4)db.execSQL("CREATE TABLE IF NOT EXISTS scan_runs(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, mode TEXT NOT NULL, started INTEGER NOT NULL, finished INTEGER NOT NULL DEFAULT 0, item_count INTEGER NOT NULL DEFAULT 0, status TEXT NOT NULL, error TEXT NOT NULL DEFAULT '')");if(oldVersion<5)db.execSQL("CREATE TABLE IF NOT EXISTS app_clipboard(item_order INTEGER PRIMARY KEY, source_account TEXT NOT NULL, source_path TEXT NOT NULL, operation TEXT NOT NULL, created INTEGER NOT NULL, name TEXT NOT NULL, path TEXT NOT NULL, is_dir INTEGER NOT NULL, size INTEGER NOT NULL, modified TEXT NOT NULL, url TEXT NOT NULL DEFAULT '', type INTEGER NOT NULL DEFAULT 0, hash TEXT)");if(oldVersion<6)db.execSQL("CREATE TABLE IF NOT EXISTS saved_batch_commands(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,mode INTEGER NOT NULL,first_arg TEXT NOT NULL,second_arg TEXT NOT NULL DEFAULT '',created INTEGER NOT NULL)");if(oldVersion<7)db.execSQL("CREATE TABLE IF NOT EXISTS automation_rules(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,extension TEXT NOT NULL DEFAULT '',contains_text TEXT NOT NULL DEFAULT '',target_path TEXT NOT NULL,move INTEGER NOT NULL DEFAULT 0,created INTEGER NOT NULL)");if(oldVersion<8)db.execSQL("ALTER TABLE operation_queue ADD COLUMN resume_payload TEXT NOT NULL DEFAULT ''");if(oldVersion<9)db.execSQL("CREATE TABLE recent_files(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, opened INTEGER NOT NULL, UNIQUE(account_url,path))");if(oldVersion<10)db.execSQL("CREATE TABLE batch_workflows(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,extension TEXT NOT NULL DEFAULT '',contains_text TEXT NOT NULL DEFAULT '',rename_mode INTEGER NOT NULL DEFAULT -1,first_arg TEXT NOT NULL DEFAULT '',second_arg TEXT NOT NULL DEFAULT '',action TEXT NOT NULL DEFAULT 'NONE',target_path TEXT NOT NULL DEFAULT '',created INTEGER NOT NULL)");if(oldVersion<11)createScanSupport(db);if(oldVersion<12){db.execSQL("ALTER TABLE scan_runs ADD COLUMN added_count INTEGER NOT NULL DEFAULT 0");db.execSQL("ALTER TABLE scan_runs ADD COLUMN modified_count INTEGER NOT NULL DEFAULT 0");db.execSQL("ALTER TABLE scan_runs ADD COLUMN deleted_count INTEGER NOT NULL DEFAULT 0")};if(oldVersion<13)createRemoteScanCheckpointSupport(db);if(oldVersion<14)createRemoteScanPageSupport(db);if(oldVersion<15)createScanTelemetrySupport(db);if(oldVersion<16)createScanTelemetrySupport(db);if(oldVersion<17)createTemporaryScanSupport(db);if(oldVersion<18){db.execSQL("ALTER TABLE operation_queue ADD COLUMN account_scope_known INTEGER NOT NULL DEFAULT 0");db.execSQL("CREATE TABLE IF NOT EXISTS operation_accounts(operation_id INTEGER NOT NULL, account_url TEXT NOT NULL, PRIMARY KEY(operation_id,account_url))");db.execSQL("CREATE INDEX IF NOT EXISTS idx_operation_accounts_account ON operation_accounts(account_url)");backfillOperationAccounts(db)};if(oldVersion<19){db.execSQL("ALTER TABLE automation_rules ADD COLUMN enabled INTEGER NOT NULL DEFAULT 1");db.execSQL("ALTER TABLE automation_rules ADD COLUMN priority INTEGER NOT NULL DEFAULT 0");db.execSQL("ALTER TABLE automation_rules ADD COLUMN min_size_bytes INTEGER");db.execSQL("ALTER TABLE automation_rules ADD COLUMN max_size_bytes INTEGER");db.execSQL("ALTER TABLE automation_rules ADD COLUMN modified_before INTEGER");db.execSQL("ALTER TABLE automation_rules ADD COLUMN modified_after INTEGER");db.execSQL("ALTER TABLE automation_rules ADD COLUMN path_prefix TEXT NOT NULL DEFAULT ''");db.execSQL("ALTER TABLE automation_rules ADD COLUMN account_url TEXT NOT NULL DEFAULT ''");db.execSQL("ALTER TABLE automation_rules ADD COLUMN last_run_at INTEGER");db.execSQL("ALTER TABLE automation_rules ADD COLUMN last_result TEXT NOT NULL DEFAULT ''")};if(oldVersion<20){db.execSQL("CREATE TABLE IF NOT EXISTS automation_rule_item_results(id INTEGER PRIMARY KEY AUTOINCREMENT,rule_id INTEGER NOT NULL,operation_id INTEGER NOT NULL,item_path TEXT NOT NULL,status TEXT NOT NULL,error TEXT NOT NULL DEFAULT '',updated_at INTEGER NOT NULL,UNIQUE(operation_id,item_path))");db.execSQL("CREATE INDEX IF NOT EXISTS idx_rule_item_results_rule ON automation_rule_item_results(rule_id,operation_id)")};if(oldVersion<21)upgradeRecentFiles(db);if(oldVersion<22)zeroSourceTokens(db);if(oldVersion<23)addThumbnailColumns(db)}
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
    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {zeroSourceTokens(db)}
    private fun zeroSourceTokens(db:SQLiteDatabase){val exists=db.rawQuery("SELECT 1 FROM sqlite_master WHERE type='table' AND name='sources'",null).use{it.moveToFirst()};if(exists)db.execSQL("UPDATE sources SET token=''")}
    private fun upgradeRecentFiles(db:SQLiteDatabase){
        db.execSQL("CREATE TABLE IF NOT EXISTS recent_files(id INTEGER PRIMARY KEY, account_url TEXT NOT NULL, path TEXT NOT NULL, opened INTEGER NOT NULL, UNIQUE(account_url,path))")
        val columns=mutableSetOf<String>()
        db.rawQuery("PRAGMA table_info(recent_files)",null).use{while(it.moveToNext())columns+=it.getString(1)}
        if("label" !in columns)db.execSQL("ALTER TABLE recent_files ADD COLUMN label TEXT NOT NULL DEFAULT ''")
        if("kind" !in columns)db.execSQL("ALTER TABLE recent_files ADD COLUMN kind TEXT NOT NULL DEFAULT 'file'")
    }
    @Synchronized fun put(name:String, uri:String, size:Long, mime:String, modified:Long, hash:String, scannedAt:Long=System.currentTimeMillis()) {
        val v=ContentValues().apply { put("name",name); put("uri",uri); put("size",size); put("mime",mime); put("modified",modified); put("hash",hash); put("scanned",scannedAt) }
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
                synchronized(this){
                    statement.clearBindings()
                    statement.bindString(1,item.name)
                    statement.bindString(2,item.uri)
                    statement.bindLong(3,item.size)
                    statement.bindString(4,item.mime)
                    statement.bindLong(5,item.modified)
                    statement.bindString(6,item.hash)
                    statement.bindLong(7,System.currentTimeMillis())
                    try{statement.executeInsert()}catch(error:android.database.sqlite.SQLiteException){
                        throw IllegalStateException("Failed to restore or persist media row",error)
                    }
                }
            }
        }
    }

    /** Remove stale cache rows only beneath the selected SAF tree after a complete scan. */
    @Synchronized fun pruneLocalTree(treeUri:String, scanStartedAt:Long):Int {
        val prefix=treeUri.trimEnd('/')+"/document/"
        return writableDatabase.delete(
            "media",
            "substr(uri,1,?)=? AND scanned<?",
            arrayOf(prefix.length.toString(),prefix,scanStartedAt.toString())
        )
    }
    fun items(query:String="", type:String="all"): List<MediaItem> {
        val out=mutableListOf<MediaItem>(); val where=StringBuilder("name LIKE ?"); val args=mutableListOf("%$query%")
        if(type=="video" || type=="audio") { where.append(" AND mime LIKE ?"); args.add(if(type=="video") "video/%" else "audio/%") }
        readableDatabase.rawQuery("SELECT id,name,uri,size,mime,modified,hash FROM media WHERE $where ORDER BY modified DESC",args.toTypedArray()).use { while(it.moveToNext()) out+=MediaItem(it.getLong(0),it.getString(1)?:"",it.getString(2)?:"",it.getLong(3),it.getString(4)?:"",it.getLong(5),it.getString(6)?:"") }
        return out
    }
    fun recentVideos(limit:Int=12):List<MediaItem>{val out=mutableListOf<MediaItem>();readableDatabase.rawQuery("SELECT id,name,uri,size,mime,modified,hash FROM media WHERE mime LIKE 'video/%' ORDER BY modified DESC LIMIT ?",arrayOf(limit.coerceIn(1,100).toString())).use{while(it.moveToNext())out+=MediaItem(it.getLong(0),it.getString(1)?:"",it.getString(2)?:"",it.getLong(3),it.getString(4)?:"",it.getLong(5),it.getString(6)?:"")};return out}
    fun estimatedIndexBytes():Long {
        val local=readableDatabase.rawQuery("SELECT COALESCE(SUM(LENGTH(CAST(COALESCE(name,'') AS BLOB))+LENGTH(CAST(COALESCE(uri,'') AS BLOB))+LENGTH(CAST(COALESCE(mime,'') AS BLOB))+LENGTH(CAST(COALESCE(hash,'') AS BLOB))+32),0) FROM media",null).use{if(it.moveToFirst())it.getLong(0)else 0L}
        val remote=readableDatabase.rawQuery("SELECT COALESCE(SUM(LENGTH(CAST(COALESCE(account_url,'') AS BLOB))+LENGTH(CAST(COALESCE(path,'') AS BLOB))+LENGTH(CAST(COALESCE(name,'') AS BLOB))+LENGTH(CAST(COALESCE(modified,'') AS BLOB))+LENGTH(CAST(COALESCE(mime,'') AS BLOB))+LENGTH(CAST(COALESCE(hash,'') AS BLOB))+48),0) FROM remote_inventory",null).use{if(it.moveToFirst())it.getLong(0)else 0L}
        return local+remote
    }
    fun count()=readableDatabase.rawQuery("SELECT COUNT(*) FROM media",null).use { if(it.moveToFirst())it.getInt(0) else 0 }
    fun totalSize()=readableDatabase.rawQuery("SELECT COALESCE(SUM(size),0) FROM media",null).use { if(it.moveToFirst())it.getLong(0) else 0L }
    fun dupes(): List<List<MediaItem>> = items().filter { it.hash.isNotBlank() }.groupBy { it.hash }.values.filter { it.size>1 }
    fun remove(uri:String) { writableDatabase.delete("media","uri=?",arrayOf(uri)) }

    /** P0-04: [remove] for a whole delta with one compiled DELETE rebound per uri, in the same order. */
    fun removeAll(uris:List<String>){
        if(uris.isEmpty())return
        writableDatabase.compileStatement("DELETE FROM media WHERE uri=?").use{statement->
            uris.forEach{uri->
                statement.clearBindings()
                statement.bindString(1,uri)
                statement.executeUpdateDelete()
            }
        }
    }
    fun operation(action:String,detail:String) { writableDatabase.insert("operations",null,ContentValues().apply { put("action",action);put("detail",detail);put("time",System.currentTimeMillis()) }) }
    fun logs():List<String> {
        // One formatter for the whole page (P0-04): the previous form built
        // a SimpleDateFormat (pattern compile + locale symbols) for every
        // one of the up-to-200 rows, and Insights/AppLog call this on each
        // refresh. Same pattern, same default locale, same row text/order.
        val format=java.text.SimpleDateFormat("MM-dd HH:mm",java.util.Locale.getDefault())
        val x=ArrayList<String>(200)
        readableDatabase.rawQuery("SELECT action,detail,time FROM operations ORDER BY time DESC, id DESC LIMIT 200",null).use{
            while(it.moveToNext())x+="${format.format(java.util.Date(it.getLong(2)))} • ${it.getString(0)} • ${it.getString(1)}"
        }
        return x
    }
    fun clearLogs(){writableDatabase.delete("operations",null,null)}
    fun activitySnapshot():JSONArray{val rows=JSONArray();readableDatabase.rawQuery("SELECT action,detail,time FROM operations ORDER BY time",null).use{while(it.moveToNext())rows.put(JSONObject().put("action",it.getString(0)).put("detail",it.getString(1)).put("time",it.getLong(2)))};return rows}
    fun saveSource(url:String,token:String,path:String="/"){writableDatabase.insertWithOnConflict("sources",null,ContentValues().apply{put("url",url);put("token","");put("path",path);put("synced",0);put("account_name",url.removePrefix("https://").removePrefix("http://").substringBefore('/'));put("tier","FULL")},SQLiteDatabase.CONFLICT_REPLACE)}
    fun sources():List<Pair<String,String>> {val a=mutableListOf<Pair<String,String>>();readableDatabase.rawQuery("SELECT url,token FROM sources",null).use{while(it.moveToNext())a+=it.getString(0) to ""};return a}
    fun accounts():List<AccountProfile>{val a=mutableListOf<AccountProfile>();readableDatabase.rawQuery("SELECT id,account_name,url,tier,protected,active FROM sources ORDER BY account_name COLLATE NOCASE",null).use{while(it.moveToNext())a+=accountProfile(it)};return a}
    /**
     * Single-account lookup by its unique url. Callers that need one saved
     * account (saving it, resuming its scan) previously materialized every
     * account through accounts() -- a SHA-256 token key and two safety
     * regexes per row -- then searched the list. Same row mapping, one row.
     */
    fun account(url:String):AccountProfile?=readableDatabase.rawQuery("SELECT id,account_name,url,tier,protected,active FROM sources WHERE url=?",arrayOf(url)).use{if(it.moveToFirst())accountProfile(it) else null}
    private fun accountProfile(cursor:android.database.Cursor):AccountProfile{val name=cursor.getString(1);val completed=AccountSafety.isCompleted(name);return AccountProfile(cursor.getLong(0),name,cursor.getString(2),AccountTokenKey.current(cursor.getString(2)),AccountSafety.tierFor(name,cursor.getString(3)),cursor.getInt(4)!=0||completed,cursor.getInt(5)!=0)}
    fun setAccount(url:String,name:String,tier:String,protected:Boolean){writableDatabase.update("sources",ContentValues().apply{put("account_name",name);put("tier",tier);put("protected",if(protected)1 else 0)},"url=?",arrayOf(url))}
    fun activateAccount(url:String){writableDatabase.transaction{writableDatabase.execSQL("UPDATE sources SET active=0");writableDatabase.update("sources",ContentValues().apply{put("active",1)},"url=?",arrayOf(url))}}
    fun removeAccount(url:String):Boolean{ return writableDatabase.delete("sources","url=?",arrayOf(url))>0 }
    fun favorite(account:String,path:String,label:String,kind:String){writableDatabase.insertWithOnConflict("favorites",null,ContentValues().apply{put("account_url",account);put("path",path);put("label",label);put("kind",kind)},SQLiteDatabase.CONFLICT_REPLACE)}
    fun favorites():List<Triple<String,String,String>>{val a=mutableListOf<Triple<String,String,String>>();readableDatabase.rawQuery("SELECT account_url,path,label FROM favorites ORDER BY label COLLATE NOCASE",null).use{while(it.moveToNext())a+=Triple(it.getString(0),it.getString(1),it.getString(2))};return a}
    fun favoriteEntries():List<FavoriteEntry>{val out=mutableListOf<FavoriteEntry>();readableDatabase.rawQuery("SELECT account_url,path,label,kind FROM favorites ORDER BY label COLLATE NOCASE",null).use{while(it.moveToNext())out+=FavoriteEntry(it.getString(0),it.getString(1),it.getString(2),it.getString(3))};return out}
    fun removeFavorite(account:String,path:String){writableDatabase.delete("favorites","account_url=? AND path=?",arrayOf(account,path))}
    fun addRecent(account:String,path:String){if(!recentHistoryEnabled())return;writableDatabase.insertWithOnConflict("recent_locations",null,ContentValues().apply{put("account_url",account);put("path",path);put("opened",System.currentTimeMillis())},SQLiteDatabase.CONFLICT_REPLACE)}
    fun recent():List<Triple<String,String,Long>>{val a=mutableListOf<Triple<String,String,Long>>();readableDatabase.rawQuery("SELECT account_url,path,opened FROM recent_locations ORDER BY opened DESC LIMIT 50",null).use{while(it.moveToNext())a+=Triple(it.getString(0),it.getString(1),it.getLong(2))};return a}
    fun addRecentFile(account:String,path:String,label:String=path.substringAfterLast('/'),kind:String="file"){if(!recentHistoryEnabled())return;writableDatabase.insertWithOnConflict("recent_files",null,ContentValues().apply{put("account_url",account);put("path",path);put("opened",System.currentTimeMillis());put("label",label);put("kind",kind)},SQLiteDatabase.CONFLICT_REPLACE)}
    fun recentFiles():List<Triple<String,String,Long>>{val a=mutableListOf<Triple<String,String,Long>>();readableDatabase.rawQuery("SELECT account_url,path,opened FROM recent_files ORDER BY opened DESC LIMIT 50",null).use{while(it.moveToNext())a+=Triple(it.getString(0),it.getString(1),it.getLong(2))};return a}
    fun recentFileEntries():List<RecentFileEntry>{val out=mutableListOf<RecentFileEntry>();readableDatabase.rawQuery("SELECT account_url,path,opened,label,kind FROM recent_files ORDER BY opened DESC LIMIT 50",null).use{while(it.moveToNext())out+=RecentFileEntry(it.getString(0),it.getString(1),it.getLong(2),it.getString(3).orEmpty().ifBlank{it.getString(1).substringAfterLast('/')},it.getString(4).orEmpty().ifBlank{"file"})};return out}
    @Synchronized fun clearRecentHistory(){val db=writableDatabase;db.transaction{db.delete("recent_files",null,null);db.delete("recent_locations",null,null)}}
    fun removeRecentFile(account:String,path:String){writableDatabase.delete("recent_files","account_url=? AND path=?",arrayOf(account,path))}
    fun newTask(type:String,source:String,target:String,total:Int,resumePayload:String="",accountUrls:Collection<String> = emptyList(),accountScopeKnown:Boolean=accountUrls.isNotEmpty()):Long{val database=writableDatabase;return database.transaction{val now=System.currentTimeMillis();val id=database.insert("operation_queue",null,ContentValues().apply{put("type",type);put("source",source);put("target",target);put("total",total);put("completed",0);put("status","Waiting");put("error","");put("created",now);put("updated",now);put("resume_payload",resumePayload);put("account_scope_known",if(accountScopeKnown)1 else 0)});accountUrls.filter{it.isNotBlank()}.distinct().forEach{url->database.insertWithOnConflict("operation_accounts",null,ContentValues().apply{put("operation_id",id);put("account_url",url)},SQLiteDatabase.CONFLICT_IGNORE)};id}}
    private fun backfillOperationAccounts(database:SQLiteDatabase){
        val rows=mutableListOf<Pair<Long,String>>()
        database.rawQuery("SELECT id,resume_payload FROM operation_queue",null).use{while(it.moveToNext())rows+=it.getLong(0) to (it.getString(1)?:"")}
        rows.forEach{(id,payload)->
            val urls=OperationAccountScope.fromResumePayload(payload)
            if(urls.isNotEmpty()){
                urls.forEach{url->database.insertWithOnConflict("operation_accounts",null,ContentValues().apply{put("operation_id",id);put("account_url",url)},SQLiteDatabase.CONFLICT_IGNORE)}
                database.update("operation_queue",ContentValues().apply{put("account_scope_known",1)},"id=?",arrayOf(id.toString()))
            }
        }
    }
    fun operationScopeKnown(operationId:Long):Boolean=readableDatabase.rawQuery("SELECT account_scope_known FROM operation_queue WHERE id=?",arrayOf(operationId.toString())).use{it.moveToFirst()&&it.getInt(0)!=0}
    fun operationAccounts(operationId:Long):List<String>{val out=mutableListOf<String>();readableDatabase.rawQuery("SELECT account_url FROM operation_accounts WHERE operation_id=? ORDER BY account_url",arrayOf(operationId.toString())).use{while(it.moveToNext())out+=it.getString(0)};return out}
    fun operationCountForAccount(accountUrl:String):Int?{
        val database=readableDatabase
        val hasUnknown=database.rawQuery("SELECT COUNT(*) FROM operation_queue WHERE account_scope_known=0",null).use{it.moveToFirst()&&it.getInt(0)>0}
        if(hasUnknown)return null
        return database.rawQuery("SELECT COUNT(DISTINCT operation_id) FROM operation_accounts WHERE account_url=?",arrayOf(accountUrl)).use{if(it.moveToFirst())it.getInt(0)else 0}
    }
    fun updateTask(id:Long,status:String,completed:Int?=null,error:String?=null){val v=ContentValues().apply{put("status",status);put("updated",System.currentTimeMillis());completed?.let{put("completed",it)};error?.let{put("error",it)}};writableDatabase.update("operation_queue",v,"id=?",arrayOf(id.toString()))}
    /** Atomically records a successful retry and makes its failed origin non-retryable. */
    fun completeRetriedTask(retryId:Long,originId:Long,total:Int){
        val database=writableDatabase
        database.transaction{
            val retryUpdated=database.update("operation_queue",ContentValues().apply{put("status","Completed");put("completed",total);put("updated",System.currentTimeMillis());put("error","")},"id=?",arrayOf(retryId.toString()))
            check(retryUpdated==1){"Retry task $retryId no longer exists"}
            val originUpdated=database.update("operation_queue",ContentValues().apply{put("status","Retried");put("updated",System.currentTimeMillis());put("error","Superseded by successful retry #$retryId")},"id=?",arrayOf(originId.toString()))
            check(originUpdated==1){"Original task $originId no longer exists"}
        }
    }
    fun tasks():List<FileOperation>{val out=mutableListOf<FileOperation>();readableDatabase.rawQuery("SELECT id,type,source,target,total,completed,status,error,created,updated,resume_payload FROM operation_queue ORDER BY id DESC LIMIT 200",null).use{while(it.moveToNext())out+=FileOperation(it.getLong(0),it.getString(1)?:"",it.getString(2)?:"",it.getString(3)?:"",it.getInt(4),it.getInt(5),it.getString(6)?:"",it.getString(7)?:"",it.getLong(8),it.getLong(9),it.getString(10)?:"")};return out}
    /**
     * Single-row lookup with exactly the visibility tasks() had: only the
     * newest 200 rows are visible, so an older id still resolves to null
     * (callers' retry/pause semantics are unchanged), but one row is
     * materialized instead of up to 200 including resume payloads.
     */
    fun taskById(id:Long):FileOperation?=readableDatabase.rawQuery("SELECT id,type,source,target,total,completed,status,error,created,updated,resume_payload FROM operation_queue WHERE id=? AND id IN (SELECT id FROM operation_queue ORDER BY id DESC LIMIT 200)",arrayOf(id.toString())).use{if(it.moveToFirst())FileOperation(it.getLong(0),it.getString(1)?:"",it.getString(2)?:"",it.getString(3)?:"",it.getInt(4),it.getInt(5),it.getString(6)?:"",it.getString(7)?:"",it.getLong(8),it.getLong(9),it.getString(10)?:"")else null}
    fun markInterruptedTasks(){writableDatabase.execSQL("UPDATE operation_queue SET status='Failed',error='App closed before the operation finished; check the remote files before retrying',updated=? WHERE status IN ('Waiting','Running','Paused')",arrayOf(System.currentTimeMillis()))}
    fun saveClipboard(account:String,path:String,operation:String,items:List<RemoteEntry>){val db=writableDatabase;db.transaction{db.delete("app_clipboard",null,null);val now=System.currentTimeMillis();items.forEachIndexed{index,item->db.insert("app_clipboard",null,ContentValues().apply{put("item_order",index);put("source_account",account);put("source_path",path);put("operation",operation);put("created",now);put("name",item.name);put("path",item.path);put("is_dir",if(item.isDir)1 else 0);put("size",item.size);put("modified",item.modified);put("url",item.url);put("type",item.type);put("hash",item.hash);put("thumb",VodThumbnailPolicy.persistableThumbnail(item.thumbnail))})}}}
    fun clipboard():ClipboardSnapshot?{val items=mutableListOf<RemoteEntry>();var account="";var path="/";var operation="COPY";var created=0L;readableDatabase.rawQuery("SELECT source_account,source_path,operation,created,name,path,is_dir,size,modified,url,type,hash FROM app_clipboard ORDER BY item_order",null).use{while(it.moveToNext()){account=it.getString(0)?:"";path=it.getString(1)?:"/";operation=it.getString(2)?:"COPY";created=it.getLong(3);items+=RemoteEntry(it.getString(4)?:"",it.getString(5)?:"",it.getInt(6)!=0,it.getLong(7),it.getString(8)?:"",it.getString(9)?:"",it.getInt(10),it.getString(11))}};return if(items.isEmpty())null else ClipboardSnapshot(account,path,operation,created,items)}
    fun clearClipboard(){writableDatabase.delete("app_clipboard",null,null)}
    fun saveBatchCommand(name:String,mode:Int,first:String,second:String):Long=writableDatabase.insert("saved_batch_commands",null,ContentValues().apply{put("name",name);put("mode",mode);put("first_arg",first);put("second_arg",second);put("created",System.currentTimeMillis())})
    fun batchCommands():List<SavedBatchCommand>{val out=mutableListOf<SavedBatchCommand>();readableDatabase.rawQuery("SELECT id,name,mode,first_arg,second_arg FROM saved_batch_commands ORDER BY name COLLATE NOCASE",null).use{while(it.moveToNext())out+=SavedBatchCommand(it.getLong(0),it.getString(1),it.getInt(2),it.getString(3),it.getString(4))};return out}
    fun removeBatchCommand(id:Long){writableDatabase.delete("saved_batch_commands","id=?",arrayOf(id.toString()))}
    fun saveAutomationRule(rule:AutomationRule):Long=writableDatabase.insert("automation_rules",null,ContentValues().apply{put("name",rule.name);put("extension",rule.extension);put("contains_text",rule.containsText);put("target_path",rule.targetPath);put("move",if(rule.move)1 else 0);put("created",System.currentTimeMillis());put("enabled",if(rule.enabled)1 else 0);put("priority",rule.priority);put("min_size_bytes",rule.minSizeBytes);put("max_size_bytes",rule.maxSizeBytes);put("modified_before",rule.modifiedBeforeMillis);put("modified_after",rule.modifiedAfterMillis);put("path_prefix",rule.pathPrefix);put("account_url",rule.accountUrl);put("last_run_at",rule.lastRunAtMillis);put("last_result",rule.lastResult)})
    fun updateAutomationRule(rule:AutomationRule){writableDatabase.update("automation_rules",ContentValues().apply{put("name",rule.name);put("extension",rule.extension);put("contains_text",rule.containsText);put("target_path",rule.targetPath);put("move",if(rule.move)1 else 0);put("enabled",if(rule.enabled)1 else 0);put("priority",rule.priority);put("min_size_bytes",rule.minSizeBytes);put("max_size_bytes",rule.maxSizeBytes);put("modified_before",rule.modifiedBeforeMillis);put("modified_after",rule.modifiedAfterMillis);put("path_prefix",rule.pathPrefix);put("account_url",rule.accountUrl);put("last_run_at",rule.lastRunAtMillis);put("last_result",rule.lastResult)},"id=?",arrayOf(rule.id.toString()))}
    fun updateAutomationRuleRun(id:Long,result:String,at:Long=System.currentTimeMillis()){writableDatabase.update("automation_rules",ContentValues().apply{put("last_run_at",at);put("last_result",result)},"id=?",arrayOf(id.toString()))}
    fun updateAutomationRulePreview(id:Long,result:String){writableDatabase.update("automation_rules",ContentValues().apply{put("last_result",result)},"id=?",arrayOf(id.toString()))}
    fun automationRules():List<AutomationRule>{val out=mutableListOf<AutomationRule>();readableDatabase.rawQuery("SELECT id,name,extension,contains_text,target_path,move,enabled,priority,min_size_bytes,max_size_bytes,modified_before,modified_after,path_prefix,account_url,last_run_at,last_result FROM automation_rules ORDER BY priority DESC,name COLLATE NOCASE,id",null).use{while(it.moveToNext())out+=AutomationRule(it.getLong(0),it.getString(1),it.getString(2),it.getString(3),it.getString(4),it.getInt(5)!=0,it.getInt(6)!=0,it.getInt(7),if(it.isNull(8))null else it.getLong(8),if(it.isNull(9))null else it.getLong(9),if(it.isNull(10))null else it.getLong(10),if(it.isNull(11))null else it.getLong(11),it.getString(12),it.getString(13),if(it.isNull(14))null else it.getLong(14),it.getString(15))};return out}
    fun recordAutomationRuleItemResult(ruleId:Long,operationId:Long,itemPath:String,status:String,error:String=""){
        writableDatabase.insertWithOnConflict("automation_rule_item_results",null,ContentValues().apply{
            put("rule_id",ruleId);put("operation_id",operationId);put("item_path",itemPath);put("status",status);put("error",error);put("updated_at",System.currentTimeMillis())
        },SQLiteDatabase.CONFLICT_REPLACE)
    }
    fun automationRuleItemResults(operationId:Long):List<AutomationRuleItemResult>{
        val out=mutableListOf<AutomationRuleItemResult>()
        readableDatabase.rawQuery("SELECT rule_id,operation_id,item_path,status,error,updated_at FROM automation_rule_item_results WHERE operation_id=? ORDER BY id",arrayOf(operationId.toString())).use{
            while(it.moveToNext())out+=AutomationRuleItemResult(it.getLong(0),it.getLong(1),it.getString(2),it.getString(3),it.getString(4),it.getLong(5))
        }
        return out
    }
    fun removeAutomationRule(id:Long){writableDatabase.delete("automation_rules","id=?",arrayOf(id.toString()))}
    fun saveWorkflow(workflow:SavedWorkflow):Long=writableDatabase.insert("batch_workflows",null,ContentValues().apply{put("name",workflow.name);put("extension",workflow.extension);put("contains_text",workflow.containsText);put("rename_mode",workflow.renameMode);put("first_arg",workflow.first);put("second_arg",workflow.second);put("action",workflow.action);put("target_path",workflow.targetPath);put("created",System.currentTimeMillis())})
    fun updateWorkflow(workflow:SavedWorkflow){writableDatabase.update("batch_workflows",ContentValues().apply{put("name",workflow.name);put("extension",workflow.extension);put("contains_text",workflow.containsText);put("rename_mode",workflow.renameMode);put("first_arg",workflow.first);put("second_arg",workflow.second);put("action",workflow.action);put("target_path",workflow.targetPath)},"id=?",arrayOf(workflow.id.toString()))}
    fun workflows():List<SavedWorkflow>{val out=mutableListOf<SavedWorkflow>();readableDatabase.rawQuery("SELECT id,name,extension,contains_text,rename_mode,first_arg,second_arg,action,target_path FROM batch_workflows ORDER BY name COLLATE NOCASE",null).use{while(it.moveToNext())out+=SavedWorkflow(it.getLong(0),it.getString(1),it.getString(2),it.getString(3),it.getInt(4),it.getString(5),it.getString(6),it.getString(7),it.getString(8))};return out}
    fun removeWorkflow(id:Long){writableDatabase.delete("batch_workflows","id=?",arrayOf(id.toString()))}
    fun saveRemoteInventory(account:String,items:List<FileItem>){val db=writableDatabase;db.transaction{items.forEach{item->if(db.insertWithOnConflict("remote_inventory",null,ContentValues().apply{put("account_url",account);put("path",item.path);put("name",item.name);put("is_dir",if(item.isDirectory)1 else 0);put("size",item.size);put("modified",item.modified);put("mime",mimeForName(item.name));put("hash",item.hash);put("thumb",VodThumbnailPolicy.persistableThumbnail(item.thumbnail));put("scanned",System.currentTimeMillis())},SQLiteDatabase.CONFLICT_REPLACE)==-1L)throw IllegalStateException("Failed to restore remote inventory row: ${item.path}")}}}
    fun replaceRemoteInventory(account:String,items:List<FileItem>){val db=writableDatabase;db.transaction{db.delete("remote_inventory","account_url=?",arrayOf(account));items.forEach{item->db.insertWithOnConflict("remote_inventory",null,ContentValues().apply{put("account_url",account);put("path",item.path);put("name",item.name);put("is_dir",if(item.isDirectory)1 else 0);put("size",item.size);put("modified",item.modified);put("mime",mimeForName(item.name));put("hash",item.hash);put("thumb",VodThumbnailPolicy.persistableThumbnail(item.thumbnail));put("scanned",System.currentTimeMillis())},SQLiteDatabase.CONFLICT_REPLACE)}}}
    /** Commit only a fully fetched inventory. A failed or cancelled scan never touches the live index. */
    @Synchronized fun commitRemoteScan(account:String,items:List<FileItem>,replace:Boolean,folderFingerprints:Map<String,String> = emptyMap()):InventoryDiff{val db=writableDatabase;val before=remoteInventory(account).associateBy{it.path};val seen=items.mapTo(HashSet()){it.path};var changed=0;var added=0;var deleted=0;db.transaction{db.delete("scan_stage","account_url=?",arrayOf(account));val now=System.currentTimeMillis();items.forEach{item->val fp=inventoryFingerprint(item);val old=before[item.path];if(old==null)added++ else if(inventoryFingerprint(old)!=fp)changed++;val v=ContentValues().apply{put("account_url",account);put("path",item.path);put("name",item.name);put("is_dir",if(item.isDirectory)1 else 0);put("size",item.size);put("modified",item.modified);put("mime",mimeForName(item.name));put("hash",item.hash);put("thumb",VodThumbnailPolicy.persistableThumbnail(item.thumbnail));put("scanned",now)};db.insertWithOnConflict("scan_stage",null,v,SQLiteDatabase.CONFLICT_REPLACE)};deleted=if(replace)before.keys.count{it !in seen} else 0;if(replace)db.delete("remote_inventory","account_url=?",arrayOf(account));db.execSQL("INSERT OR REPLACE INTO remote_inventory(account_url,path,name,is_dir,size,modified,mime,hash,thumb,scanned) SELECT account_url,path,name,is_dir,size,modified,mime,hash,thumb,scanned FROM scan_stage WHERE account_url=?",arrayOf(account));db.delete("inventory_fingerprints","account_url=?",arrayOf(account));items.forEach{item->db.insertWithOnConflict("inventory_fingerprints",null,ContentValues().apply{put("account_url",account);put("path",item.path);put("fingerprint",inventoryFingerprint(item));put("algorithm","SAMAVOD-META-SHA256-v1");put("created",now)},SQLiteDatabase.CONFLICT_REPLACE)};folderFingerprints.forEach{(path,fingerprint)->db.insertWithOnConflict("inventory_fingerprints",null,ContentValues().apply{put("account_url",account);put("path","folder:$path");put("fingerprint",fingerprint);put("algorithm","SAMAVOD-FOLDER-META-SHA256-v1");put("created",now)},SQLiteDatabase.CONFLICT_REPLACE)};db.delete("scan_stage","account_url=?",arrayOf(account))};return InventoryDiff(added,changed,deleted)}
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
        val normalizedRoot=root.trim().trimEnd('/').ifBlank{"/"}
        val itemPrefix=if(normalizedRoot=="/")"/" else "$normalizedRoot/"
        val folderRoot="folder:$normalizedRoot"
        val folderPrefix="folder:$itemPrefix"
        fun withinRoot(path:String)=path==normalizedRoot||path.startsWith(itemPrefix)
        require(items.all{withinRoot(it.path)}){"Path Scan item is outside its root"}
        require(folderFingerprints.keys.all{withinRoot(it)}){"Path Scan fingerprint is outside its root"}

        val before=remoteInventory(account).associateBy{it.path}
        val existingUnderRoot=before.keys.filter{it.startsWith(itemPrefix)}.toSet()
        val foundByPath=items.associateBy{it.path}
        val added=items.count{it.path !in before}
        val modified=items.count{item->before[item.path]?.let{inventoryFingerprint(it)!=inventoryFingerprint(item)}==true}
        val deleted=existingUnderRoot.count{it !in foundByPath}
        val db=writableDatabase
        val now=System.currentTimeMillis()
        db.transaction{
            db.delete(
                "remote_inventory",
                "account_url=? AND substr(path,1,?)=?",
                arrayOf(account,itemPrefix.length.toString(),itemPrefix)
            )
            items.forEach{item->
                val row=ContentValues().apply{
                    put("account_url",account);put("path",item.path);put("name",item.name)
                    put("is_dir",if(item.isDirectory)1 else 0);put("size",item.size)
                    put("modified",item.modified);put("mime",mimeForName(item.name))
                    put("hash",item.hash);put("thumb",VodThumbnailPolicy.persistableThumbnail(item.thumbnail));put("scanned",now)
                }
                if(db.insertWithOnConflict("remote_inventory",null,row,SQLiteDatabase.CONFLICT_REPLACE)==-1L){
                    throw IllegalStateException("Failed to publish Path Scan inventory row: ${item.path}")
                }
            }
            // Remove item and folder fingerprints under this root, including orphaned folder
            // fingerprints. Keep the root's own inventory row/fingerprint and all sibling roots.
            db.delete(
                "inventory_fingerprints",
                "account_url=? AND (substr(path,1,?)=? OR path=? OR substr(path,1,?)=?)",
                arrayOf(account,itemPrefix.length.toString(),itemPrefix,folderRoot,folderPrefix.length.toString(),folderPrefix)
            )
            items.forEach{item->
                val row=ContentValues().apply{
                    put("account_url",account);put("path",item.path)
                    put("fingerprint",inventoryFingerprint(item))
                    put("algorithm","SAMAVOD-META-SHA256-v1");put("created",now)
                }
                if(db.insertWithOnConflict("inventory_fingerprints",null,row,SQLiteDatabase.CONFLICT_REPLACE)==-1L){
                    throw IllegalStateException("Failed to publish Path Scan item fingerprint: ${item.path}")
                }
            }
            folderFingerprints.forEach{(path,fingerprint)->
                val row=ContentValues().apply{
                    put("account_url",account);put("path","folder:$path");put("fingerprint",fingerprint)
                    put("algorithm","SAMAVOD-FOLDER-META-SHA256-v1");put("created",now)
                }
                if(db.insertWithOnConflict("inventory_fingerprints",null,row,SQLiteDatabase.CONFLICT_REPLACE)==-1L){
                    throw IllegalStateException("Failed to publish Path Scan folder fingerprint: $path")
                }
            }
        }
        return InventoryDiff(added,modified,deleted)
    }
    fun folderFingerprint(account:String,path:String):String?=readableDatabase.rawQuery("SELECT fingerprint FROM inventory_fingerprints WHERE account_url=? AND path=? AND algorithm='SAMAVOD-FOLDER-META-SHA256-v1'",arrayOf(account,"folder:$path")).use{if(it.moveToFirst())it.getString(0)else null}
    fun folderFingerprintsUnder(account:String,folder:String):Map<String,String>{val base=folder.trimEnd('/').ifBlank{"/"};val prefix=if(base=="/")"folder:/" else "folder:$base/";val out=linkedMapOf<String,String>();readableDatabase.rawQuery("SELECT path,fingerprint FROM inventory_fingerprints WHERE account_url=? AND substr(path,1,?)=? AND algorithm='SAMAVOD-FOLDER-META-SHA256-v1'",arrayOf(account,prefix.length.toString(),prefix)).use{while(it.moveToNext())out[it.getString(0).removePrefix("folder:")]=it.getString(1)};return out}
    fun remoteSubtree(account:String,folder:String):List<FileItem>{val base=folder.trimEnd('/').ifBlank{ "/" };val prefix=if(base=="/")"/" else "$base/";val out=mutableListOf<FileItem>();readableDatabase.rawQuery("SELECT name,path,is_dir,size,modified,mime,hash,thumb FROM remote_inventory WHERE account_url=? AND substr(path,1,?)=?",arrayOf(account,prefix.length.toString(),prefix)).use{while(it.moveToNext()){val path=it.getString(1)?:"";val relative=path.removePrefix(prefix);if(relative.contains('/'))out+=FileItem(it.getString(0)?:"",path,it.getInt(2)!=0,it.getLong(3),it.getString(4)?:"",hash=it.getString(6),thumbnail=it.getString(7))}};return out}
    fun fingerprintCount(account:String):Int=readableDatabase.rawQuery("SELECT COUNT(*) FROM inventory_fingerprints WHERE account_url=?",arrayOf(account)).use{if(it.moveToFirst())it.getInt(0)else 0}
    fun cachedSubtreeFolderCount(account:String,folder:String):Int{val base=folder.trimEnd('/').ifBlank{"/"};val prefix=if(base=="/")"folder:/" else "folder:$base/";return readableDatabase.rawQuery("SELECT COUNT(*) FROM inventory_fingerprints WHERE account_url=? AND substr(path,1,?)=? AND algorithm='SAMAVOD-FOLDER-META-SHA256-v1'",arrayOf(account,prefix.length.toString(),prefix)).use{if(it.moveToFirst())it.getInt(0)else 0}}
    fun cachedSubtreeRequestCount(account:String,folder:String,pageSize:Int=100):Int{
        val base=folder.trimEnd('/').ifBlank{"/"};val prefix=if(base=="/")"folder:/" else "folder:$base/";val dirs=mutableListOf<String>()
        readableDatabase.rawQuery("SELECT substr(path,8) FROM inventory_fingerprints WHERE account_url=? AND substr(path,1,?)=? AND algorithm='SAMAVOD-FOLDER-META-SHA256-v1'",arrayOf(account,prefix.length.toString(),prefix)).use{while(it.moveToNext())dirs+=it.getString(0)}
        if(dirs.isEmpty())return 0
        // Path column only, counted in one pass below: loading the whole
        // inventory as FileItems and rescanning it once per retained folder
        // made a SMART skip quadratic in folders x inventory size.
        val paths=mutableListOf<String>()
        readableDatabase.rawQuery("SELECT path FROM remote_inventory WHERE account_url=?",arrayOf(account)).use{while(it.moveToNext())paths+=it.getString(0).orEmpty()}
        return cachedSubtreeRequestCountFromPaths(dirs,paths,pageSize)
    }
    fun updateScanTelemetry(id:Long,requests:Int,foldersSkipped:Int,requestsAvoided:Int,retries:Int){writableDatabase.update("scan_runs",ContentValues().apply{put("requests_made",requests);put("folders_skipped",foldersSkipped);put("requests_avoided",requestsAvoided);put("retry_count",retries)},"id=?",arrayOf(id.toString()))}
    fun totalRemoteSize(account:String):Long=readableDatabase.rawQuery("SELECT COALESCE(SUM(size),0) FROM remote_inventory WHERE account_url=? AND is_dir=0",arrayOf(account)).use{if(it.moveToFirst())it.getLong(0)else 0L}
    /** Replace only user collections explicitly selected for backup restore; account credentials remain untouched. */
    private fun restoreAccountMetadata(db:SQLiteDatabase,item:JSONObject):Long?{
        val url=item.optString("url").trimEnd('/')
        if(!url.startsWith("http"))return null
        val name=item.optString("name",url)
        val exists=db.rawQuery("SELECT protected FROM sources WHERE url=? LIMIT 1",arrayOf(url)).use{cursor->if(cursor.moveToFirst())cursor.getInt(0)!=0 else false}
        val values=ContentValues().apply{
            put("account_name",name)
            put("tier",item.optString("tier","FULL"))
            put("protected",if(exists||item.optBoolean("protected")||AccountSafety.isCompleted(name))1 else 0)
        }
        val accountExists=db.rawQuery("SELECT 1 FROM sources WHERE url=? LIMIT 1",arrayOf(url)).use{it.moveToFirst()}
        if(accountExists){
            if(db.update("sources",values,"url=?",arrayOf(url))!=1)throw IllegalStateException("Failed to update account metadata for $url")
            val stillExists=db.rawQuery("SELECT 1 FROM sources WHERE url=? LIMIT 1",arrayOf(url)).use{it.moveToFirst()}
            if(!stillExists)throw IllegalStateException("Failed to restore account metadata for $url")
            return null
        }
        val inserted=db.insertWithOnConflict("sources",null,ContentValues(values).apply{
            put("url",url);put("token","");put("path","/");put("synced",0);put("active",0)
        },SQLiteDatabase.CONFLICT_IGNORE)
        if(inserted==-1L){
            val conflictExists=db.rawQuery("SELECT 1 FROM sources WHERE url=? LIMIT 1",arrayOf(url)).use{it.moveToFirst()}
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
                // One compiled INSERT OR REPLACE rebound per restored row
                // instead of a fresh ContentValues and SQL build per row;
                // same columns, values, defaults, and REPLACE semantics.
                // The old -1-to-throw path is unreachable: every NOT NULL
                // column binds a non-null value and REPLACE resolves the
                // only conflict (UNIQUE(account_url,path)).
                db.compileStatement("INSERT OR REPLACE INTO favorites(account_url,path,label,kind) VALUES(?,?,?,?)").use{statement->
                    for(i in 0 until rows.length()){
                        val x=rows.optJSONObject(i)?:continue
                        statement.clearBindings()
                        statement.bindString(1,x.optString("account"));statement.bindString(2,x.optString("path"))
                        statement.bindString(3,x.optString("label"));statement.bindString(4,x.optString("kind","folder"))
                        statement.executeInsert()
                    }
                }
            }
            if("paths" in groups){
                db.delete("recent_locations",null,null);db.delete("recent_files",null,null)
                val rows=root.optJSONArray("recent")?:JSONArray()
                db.compileStatement("INSERT OR REPLACE INTO recent_locations(account_url,path,opened) VALUES(?,?,?)").use{statement->
                    for(i in 0 until rows.length()){
                        val x=rows.optJSONObject(i)?:continue
                        statement.clearBindings()
                        statement.bindString(1,x.optString("account"));statement.bindString(2,x.optString("path"))
                        statement.bindLong(3,x.optLong("opened",System.currentTimeMillis()))
                        statement.executeInsert()
                    }
                }
                val files=root.optJSONArray("recentFiles")?:JSONArray()
                db.compileStatement("INSERT OR REPLACE INTO recent_files(account_url,path,opened,label,kind) VALUES(?,?,?,?,?)").use{statement->
                    for(i in 0 until files.length()){
                        val x=files.optJSONObject(i)?:continue
                        val filePath=x.optString("path")
                        statement.clearBindings()
                        statement.bindString(1,x.optString("account"));statement.bindString(2,filePath)
                        statement.bindLong(3,x.optLong("opened",System.currentTimeMillis()))
                        statement.bindString(4,x.optString("label",filePath.substringAfterLast('/')))
                        statement.bindString(5,x.optString("kind","file"))
                        statement.executeInsert()
                    }
                }
            }
            if("saved" in groups){
                db.delete("saved_batch_commands",null,null);db.delete("automation_rules",null,null)
                db.delete("batch_workflows",null,null);db.delete("automation_rule_item_results",null,null)
                val commands=root.optJSONArray("savedBatchCommands")?:JSONArray()
                // One compiled INSERT rebound per restored row instead of a
                // fresh ContentValues and SQL build per row; same columns,
                // values, per-row created stamp, and insertOrThrow failure
                // semantics (executeInsert throws on constraint failure).
                db.compileStatement("INSERT INTO saved_batch_commands(name,mode,first_arg,second_arg,created) VALUES(?,?,?,?,?)").use{statement->
                    for(i in 0 until commands.length()){
                        val x=commands.optJSONObject(i)?:continue
                        statement.clearBindings()
                        statement.bindString(1,x.optString("name"));statement.bindLong(2,x.optInt("mode").toLong())
                        statement.bindString(3,x.optString("first"));statement.bindString(4,x.optString("second"))
                        statement.bindLong(5,System.currentTimeMillis())
                        statement.executeInsert()
                    }
                }
                // One compiled INSERT rebound per restored rule instead of a
                // fresh ContentValues and SQL build per row. Conditional
                // columns bind NULL when absent: id is INTEGER PRIMARY KEY
                // AUTOINCREMENT (NULL auto-assigns, as omission did) and the
                // nullable bound columns have no DEFAULT, so NULL is exactly
                // what omission stored. Same values, defaults, per-row
                // created stamp, and insertOrThrow failure semantics
                // (executeInsert throws on constraint failure).
                val rules=root.optJSONArray("automationRules")?:JSONArray()
                db.compileStatement("INSERT INTO automation_rules(id,name,extension,contains_text,target_path,move,created,enabled,priority,min_size_bytes,max_size_bytes,modified_before,modified_after,path_prefix,account_url,last_run_at,last_result) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)").use{statement->
                    for(i in 0 until rules.length()){
                        val x=rules.optJSONObject(i)?:continue
                        statement.clearBindings()
                        if(x.has("id"))statement.bindLong(1,x.optLong("id"))else statement.bindNull(1)
                        statement.bindString(2,x.optString("name"));statement.bindString(3,x.optString("extension"))
                        statement.bindString(4,x.optString("contains"));statement.bindString(5,x.optString("target"))
                        statement.bindLong(6,if(x.optBoolean("move"))1L else 0L);statement.bindLong(7,System.currentTimeMillis())
                        statement.bindLong(8,if(x.optBoolean("enabled",true))1L else 0L);statement.bindLong(9,x.optInt("priority",0).toLong())
                        if(x.has("minSizeBytes")&&!x.isNull("minSizeBytes"))statement.bindLong(10,x.optLong("minSizeBytes"))else statement.bindNull(10)
                        if(x.has("maxSizeBytes")&&!x.isNull("maxSizeBytes"))statement.bindLong(11,x.optLong("maxSizeBytes"))else statement.bindNull(11)
                        if(x.has("modifiedBeforeMillis")&&!x.isNull("modifiedBeforeMillis"))statement.bindLong(12,x.optLong("modifiedBeforeMillis"))else statement.bindNull(12)
                        if(x.has("modifiedAfterMillis")&&!x.isNull("modifiedAfterMillis"))statement.bindLong(13,x.optLong("modifiedAfterMillis"))else statement.bindNull(13)
                        statement.bindString(14,x.optString("pathPrefix"));statement.bindString(15,x.optString("accountUrl"))
                        if(x.has("lastRunAtMillis")&&!x.isNull("lastRunAtMillis"))statement.bindLong(16,x.optLong("lastRunAtMillis"))else statement.bindNull(16)
                        statement.bindString(17,x.optString("lastResult"))
                        statement.executeInsert()
                    }
                }
                val itemResults=root.optJSONArray("automationRuleItemResults")?:JSONArray()
                db.compileStatement("INSERT INTO automation_rule_item_results(rule_id,operation_id,item_path,status,error,updated_at) VALUES(?,?,?,?,?,?)").use{statement->
                    for(i in 0 until itemResults.length()){
                        val item=itemResults.optJSONObject(i)?:continue
                        val ruleId=item.optLong("ruleId");val operationId=item.optLong("operationId")
                        val itemPath=item.optString("itemPath")
                        require(ruleId>0L&&operationId>0L&&itemPath.isNotBlank()){ "Invalid automation rule item result in backup" }
                        statement.clearBindings()
                        statement.bindLong(1,ruleId);statement.bindLong(2,operationId);statement.bindString(3,itemPath)
                        statement.bindString(4,item.optString("status"));statement.bindString(5,item.optString("error"))
                        statement.bindLong(6,item.optLong("updatedAt",System.currentTimeMillis()))
                        statement.executeInsert()
                    }
                }
                val workflows=root.optJSONArray("batchWorkflows")?:JSONArray()
                db.compileStatement("INSERT INTO batch_workflows(name,extension,contains_text,rename_mode,first_arg,second_arg,action,target_path,created) VALUES(?,?,?,?,?,?,?,?,?)").use{statement->
                    for(i in 0 until workflows.length()){
                        val x=workflows.optJSONObject(i)?:continue
                        statement.clearBindings()
                        statement.bindString(1,x.optString("name"));statement.bindString(2,x.optString("extension"))
                        statement.bindString(3,x.optString("contains"));statement.bindLong(4,x.optInt("renameMode",-1).toLong())
                        statement.bindString(5,x.optString("first"));statement.bindString(6,x.optString("second"))
                        statement.bindString(7,x.optString("action","NONE"));statement.bindString(8,x.optString("target"))
                        statement.bindLong(9,System.currentTimeMillis())
                        statement.executeInsert()
                    }
                }
            }
            if("scan" in groups){
                db.delete("scan_runs",null,null);db.delete("inventory_fingerprints",null,null)
                val fingerprints=root.optJSONArray("fingerprints")?:JSONArray()
                // One compiled INSERT OR REPLACE rebound per restored row
                // instead of a fresh ContentValues and SQL build per row;
                // same columns, values, defaults, and replace-on-conflict.
                // Every NOT NULL column is bound non-null after the require
                // below, so the old -1-to-IllegalState path was unreachable.
                db.compileStatement("INSERT OR REPLACE INTO inventory_fingerprints(account_url,path,fingerprint,algorithm,created) VALUES(?,?,?,?,?)").use{statement->
                    for(i in 0 until fingerprints.length()){
                        val x=fingerprints.optJSONObject(i)?:continue
                        val account=x.optString("account");val path=x.optString("path");val fp=x.optString("fingerprint")
                        require(account.isNotBlank()&&path.isNotBlank()&&fp.isNotBlank()){ "Invalid inventory fingerprint in backup" }
                        statement.clearBindings()
                        statement.bindString(1,account);statement.bindString(2,path);statement.bindString(3,fp)
                        statement.bindString(4,x.optString("algorithm","SAMAVOD-META-SHA256-v1"))
                        statement.bindLong(5,x.optLong("created",System.currentTimeMillis()))
                        statement.executeInsert()
                    }
                }
                val runs=root.optJSONArray("scanRuns")?:JSONArray()
                db.compileStatement("INSERT INTO scan_runs(account_url,mode,started,finished,item_count,status,error,added_count,modified_count,deleted_count) VALUES(?,?,?,?,?,?,?,?,?,?)").use{statement->
                    for(i in 0 until runs.length()){
                        val x=runs.optJSONObject(i)?:continue
                        val account=x.optString("account");val mode=x.optString("mode")
                        require(account.isNotBlank()&&mode.isNotBlank()){ "Invalid scan run in backup" }
                        statement.clearBindings()
                        statement.bindString(1,account);statement.bindString(2,mode);statement.bindLong(3,x.optLong("started"))
                        statement.bindLong(4,x.optLong("finished"));statement.bindLong(5,x.optInt("items").toLong())
                        statement.bindString(6,x.optString("status","Completed"));statement.bindString(7,x.optString("error"))
                        statement.bindLong(8,x.optInt("added").toLong());statement.bindLong(9,x.optInt("modified").toLong())
                        statement.bindLong(10,x.optInt("deleted").toLong())
                        statement.executeInsert()
                    }
                }
            }
            if("activity" in groups){
                db.delete("operations",null,null)
                val rows=root.optJSONArray("activity")?:JSONArray()
                db.compileStatement("INSERT INTO operations(action,detail,time) VALUES(?,?,?)").use{statement->
                    for(i in 0 until rows.length()){
                        val x=rows.optJSONObject(i)?:continue
                        statement.clearBindings()
                        statement.bindString(1,x.optString("action"));statement.bindString(2,x.optString("detail"))
                        statement.bindLong(3,x.optLong("time",System.currentTimeMillis()))
                        statement.executeInsert()
                    }
                }
            }
        }
        return insertedAccountIds
    }
    fun scanTelemetry(runId:Long):String?=readableDatabase.rawQuery("SELECT requests_made,folders_skipped,requests_avoided,retry_count,status,error,started,finished,item_count FROM scan_runs WHERE id=?",arrayOf(runId.toString())).use{if(it.moveToFirst())listOf(it.getInt(0),it.getInt(1),it.getInt(2),it.getInt(3),it.getString(4),it.getString(5),it.getLong(6),it.getLong(7),it.getInt(8)).joinToString("|")else null}
    fun scanHistory(limit:Int=20):List<String>{val out=mutableListOf<String>();readableDatabase.rawQuery("SELECT account_url,mode,started,item_count,status,error,added_count,modified_count,deleted_count,requests_made,folders_skipped,requests_avoided,retry_count FROM scan_runs ORDER BY started DESC LIMIT ?",arrayOf(limit.coerceIn(1,100).toString())).use{while(it.moveToNext())out.add(listOf(it.getString(0),it.getString(1),it.getLong(2).toString(),it.getInt(3).toString(),it.getString(4),it.getString(5),it.getInt(6).toString(),it.getInt(7).toString(),it.getInt(8).toString(),it.getInt(9).toString(),it.getInt(10).toString(),it.getInt(11).toString(),it.getInt(12).toString()).joinToString("|"))};return out}
    fun scanRunSnapshot():JSONArray{val rows=JSONArray();readableDatabase.rawQuery("SELECT account_url,mode,started,finished,item_count,status,error,added_count,modified_count,deleted_count,requests_made,folders_skipped,requests_avoided,retry_count FROM scan_runs ORDER BY id",null).use{while(it.moveToNext())rows.put(JSONObject().put("account",it.getString(0)).put("mode",it.getString(1)).put("started",it.getLong(2)).put("finished",it.getLong(3)).put("items",it.getInt(4)).put("status",it.getString(5)).put("error",it.getString(6)).put("added",it.getInt(7)).put("modified",it.getInt(8)).put("deleted",it.getInt(9)).put("requestsMade",it.getInt(10)).put("foldersSkipped",it.getInt(11)).put("requestsAvoided",it.getInt(12)).put("retries",it.getInt(13)))};return rows}
    fun fingerprintSnapshot():JSONArray{val rows=JSONArray();readableDatabase.rawQuery("SELECT account_url,path,fingerprint,algorithm,created FROM inventory_fingerprints",null).use{while(it.moveToNext())rows.put(JSONObject().put("account",it.getString(0)).put("path",it.getString(1)).put("fingerprint",it.getString(2)).put("algorithm",it.getString(3)).put("created",it.getLong(4)))};return rows}
    fun recordBackup(id:String,created:Long,size:Long,sha256:String,destination:String,status:String="Completed"){writableDatabase.insert("backup_history",null,ContentValues().apply{put("backup_id",id);put("created",created);put("size",size);put("sha256",sha256);put("destination",destination);put("status",status)})}
    fun lastBackup():String?=readableDatabase.rawQuery("SELECT backup_id,created,size,sha256,destination,status FROM backup_history ORDER BY created DESC LIMIT 1",null).use{if(it.moveToFirst())listOf(it.getString(0),it.getLong(1).toString(),it.getLong(2).toString(),it.getString(3),it.getString(4),it.getString(5)).joinToString("|")else null}
    fun backupHistoryList(limit:Int=12):List<String>{val out=mutableListOf<String>();readableDatabase.rawQuery("SELECT backup_id,created,size,sha256,destination,status FROM backup_history ORDER BY created DESC LIMIT ?",arrayOf(limit.coerceIn(1,50).toString())).use{while(it.moveToNext())out+=listOf(it.getString(0),it.getLong(1).toString(),it.getLong(2).toString(),it.getString(3),it.getString(4),it.getString(5)).joinToString("|")};return out}
    fun latestBackupTime():Long=readableDatabase.rawQuery("SELECT COALESCE(MAX(created),0) FROM backup_history WHERE status NOT IN ('Failed','PreRestore')",null).use{if(it.moveToFirst())it.getLong(0)else 0L}
    fun remoteScannedIndex():Map<String,Long>{val out=HashMap<String,Long>();readableDatabase.rawQuery("SELECT account_url,path,COALESCE(scanned,0) FROM remote_inventory",null).use{while(it.moveToNext())out[it.getString(0)+"\n"+it.getString(1)]=it.getLong(2)};return out}
    fun localScannedIndex():Map<String,Long>{val out=HashMap<String,Long>();readableDatabase.rawQuery("SELECT uri,COALESCE(scanned,0) FROM media",null).use{while(it.moveToNext())out[it.getString(0).orEmpty()]=it.getLong(1)};return out}
    private fun inventoryFingerprint(item:FileItem):String{val raw=listOf(item.path,item.name,item.isDirectory.toString(),item.size.toString(),item.modified,item.hash.orEmpty(),mimeForName(item.name)).joinToString("\u001f");return java.security.MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it)}}
    fun remoteInventory(account:String):List<FileItem>{val out=mutableListOf<FileItem>();readableDatabase.rawQuery("SELECT name,path,is_dir,size,modified,hash,thumb FROM remote_inventory WHERE account_url=?",arrayOf(account)).use{while(it.moveToNext())out+=FileItem(it.getString(0)?:"",it.getString(1)?:"",it.getInt(2)!=0,it.getLong(3),it.getString(4)?:"",hash=it.getString(5),thumbnail=it.getString(6))};return out}
    fun remoteCount(account:String):Int=readableDatabase.rawQuery("SELECT COUNT(*) FROM remote_inventory WHERE account_url=?",arrayOf(account)).use{if(it.moveToFirst())it.getInt(0)else 0}
    fun remoteFileCount(account:String?=null):Int{val sql=if(account==null)"SELECT COUNT(*) FROM remote_inventory WHERE is_dir=0" else "SELECT COUNT(*) FROM remote_inventory WHERE account_url=? AND is_dir=0";return readableDatabase.rawQuery(sql,if(account==null)null else arrayOf(account)).use{if(it.moveToFirst())it.getInt(0)else 0}}
    fun remoteFolderCount(account:String?=null):Int{val sql=if(account==null)"SELECT COUNT(*) FROM remote_inventory WHERE is_dir=1" else "SELECT COUNT(*) FROM remote_inventory WHERE account_url=? AND is_dir=1";return readableDatabase.rawQuery(sql,if(account==null)null else arrayOf(account)).use{if(it.moveToFirst())it.getInt(0)else 0}}
    fun totalRemoteSizeAll():Long=readableDatabase.rawQuery("SELECT COALESCE(SUM(size),0) FROM remote_inventory WHERE is_dir=0",null).use{if(it.moveToFirst())it.getLong(0)else 0L}
    fun remoteDuplicateCountAll():Int=readableDatabase.rawQuery("SELECT COALESCE(SUM(n-1),0) FROM (SELECT COUNT(*) n FROM remote_inventory WHERE hash IS NOT NULL AND hash<>'' AND is_dir=0 GROUP BY hash HAVING COUNT(*)>1)",null).use{if(it.moveToFirst())it.getInt(0)else 0}
    fun localDuplicateCount():Int=readableDatabase.rawQuery("SELECT COALESCE(SUM(n-1),0) FROM (SELECT COUNT(*) n FROM media WHERE hash IS NOT NULL AND hash<>'' GROUP BY hash HAVING COUNT(*)>1)",null).use{if(it.moveToFirst())it.getInt(0)else 0}
    fun recentRemoteVideos(account:String,limit:Int=12):List<FileItem>{val out=mutableListOf<FileItem>();readableDatabase.rawQuery("SELECT name,path,is_dir,size,modified,hash,thumb FROM remote_inventory WHERE account_url=? AND mime LIKE 'video/%' ORDER BY scanned DESC LIMIT ?",arrayOf(account,limit.coerceIn(1,100).toString())).use{while(it.moveToNext())out+=FileItem(it.getString(0)?:"",it.getString(1)?:"",it.getInt(2)!=0,it.getLong(3),it.getString(4)?:"",hash=it.getString(5),thumbnail=it.getString(6))};return out}
    fun clearRemoteInventory(account:String){writableDatabase.delete("remote_inventory","account_url=?",arrayOf(account))}
    fun hasActiveScan(account:String):Boolean=readableDatabase.rawQuery("SELECT 1 FROM scan_runs WHERE account_url=? AND finished=0 AND status IN ('Running','Paused','Interrupted') LIMIT 1",arrayOf(account)).use{it.moveToFirst()}
    fun clearRemoteIndex(account:String){
        val db=writableDatabase
        db.transaction{
            if(db.rawQuery("SELECT 1 FROM scan_runs WHERE account_url=? AND finished=0 AND status IN ('Running','Paused','Interrupted') LIMIT 1",arrayOf(account)).use{it.moveToFirst()})throw IllegalStateException("Cannot delete an index while a scan is active")
            // P0-04: the run scope (this account's scan runs plus any
            // checkpoint run ids recorded for the account, exactly the
            // set the old code materialized with a quadratic contains
            // check) is deleted with one statement per table instead of
            // six deletes per run. The checkpoint table itself uses the
            // equivalent account_url form for its own rows, so no delete
            // reads the table it is deleting from. Same tables, same
            // rows, same surrounding transaction; there are no triggers
            // or foreign keys on these tables, so deleting table by
            // table instead of run by run changes no final state.
            val runScope="run_id IN (SELECT id FROM scan_runs WHERE account_url=? UNION SELECT run_id FROM remote_scan_checkpoint WHERE account_url=?)"
            listOf("remote_scan_pending","remote_scan_visited","remote_scan_page_items","remote_scan_items","remote_scan_fingerprints").forEach{table->
                db.delete(table,runScope,arrayOf(account,account))
            }
            db.delete("remote_scan_checkpoint","run_id IN (SELECT id FROM scan_runs WHERE account_url=?) OR account_url=?",arrayOf(account,account))
            db.delete("remote_inventory","account_url=?",arrayOf(account))
            db.delete("scan_stage","account_url=?",arrayOf(account))
            db.delete("inventory_fingerprints","account_url=?",arrayOf(account))
            db.delete("temporary_scan","account_url=?",arrayOf(account))
            db.delete("scan_runs","account_url=?",arrayOf(account))
        }
    }
    fun removeRemoteInventory(account:String,path:String){writableDatabase.delete("remote_inventory","account_url=? AND path=?",arrayOf(account,path))}
    /** P0-04: [removeRemoteInventory] for a whole delta with one compiled DELETE rebound per (account,path), in the same order. */
    fun removeRemoteInventoryAll(rows:List<Pair<String,String>>){
        if(rows.isEmpty())return
        writableDatabase.compileStatement("DELETE FROM remote_inventory WHERE account_url=? AND path=?").use{statement->
            rows.forEach{(account,path)->
                statement.clearBindings()
                statement.bindString(1,account)
                statement.bindString(2,path)
                statement.executeUpdateDelete()
            }
        }
    }
    fun removeRemoteInventoryTree(account:String,path:String){writableDatabase.delete("remote_inventory","account_url=? AND (path=? OR substr(path,1,length(?)+1)=?||'/')",arrayOf(account,path,path,path))}
    fun beginScan(account:String,mode:String):Long=writableDatabase.insert("scan_runs",null,ContentValues().apply{put("account_url",account);put("mode",mode);put("started",System.currentTimeMillis());put("status","Running")})
    fun finishScan(id:Long,count:Int,status:String,error:String="",diff:InventoryDiff=InventoryDiff()){writableDatabase.update("scan_runs",ContentValues().apply{put("finished",System.currentTimeMillis());put("item_count",count);put("status",status);put("error",error);put("added_count",diff.added);put("modified_count",diff.modified);put("deleted_count",diff.deleted)} ,"id=?",arrayOf(id.toString()))}
    fun lastScan(account:String):String?=readableDatabase.rawQuery("SELECT mode,started,item_count,status,error,added_count,modified_count,deleted_count FROM scan_runs WHERE account_url=? ORDER BY id DESC LIMIT 1",arrayOf(account)).use{if(it.moveToFirst())"${it.getString(0)}|${it.getLong(1)}|${it.getInt(2)}|${it.getString(3)}|${it.getString(4)}|${it.getInt(5)}|${it.getInt(6)}|${it.getInt(7)}" else null}
    fun lastIndexedScan(account:String):String?=readableDatabase.rawQuery("SELECT mode,started,item_count,status,error,added_count,modified_count,deleted_count FROM scan_runs WHERE account_url=? AND mode!='TEMP' ORDER BY id DESC LIMIT 1",arrayOf(account)).use{if(it.moveToFirst())"${it.getString(0)}|${it.getLong(1)}|${it.getInt(2)}|${it.getString(3)}|${it.getString(4)}|${it.getInt(5)}|${it.getInt(6)}|${it.getInt(7)}" else null}
    /** True only when this account has at least one completed non-temporary indexed scan. */
    fun hasSuccessfulIndexedScan(account:String):Boolean=readableDatabase.rawQuery("SELECT 1 FROM scan_runs WHERE account_url=? AND mode!='TEMP' AND status='Completed' LIMIT 1",arrayOf(account)).use{it.moveToFirst()}
    /** Returns the finished time and item count of the last successful non-temporary index scan. */
    fun lastSuccessfulIndexedScan(account:String):Pair<Long,Int>?=readableDatabase.rawQuery("SELECT finished,item_count FROM scan_runs WHERE account_url=? AND mode!='TEMP' AND status='Completed' ORDER BY id DESC LIMIT 1",arrayOf(account)).use{if(it.moveToFirst())it.getLong(0) to it.getInt(1) else null}
    fun exportSnapshot():JSONObject{val root=JSONObject().put("format","samavod-library-backup").put("version",1).put("createdAt",System.currentTimeMillis());val local=JSONArray();items().forEach{local.put(JSONObject().put("name",it.name).put("uri",it.uri).put("size",it.size).put("mime",it.mime).put("modified",it.modified).put("hash",it.hash))};root.put("localFiles",local);val accountRows=JSONArray();accounts().forEach{accountRows.put(JSONObject().put("name",it.name).put("url",it.baseUrl).put("tier",it.tier).put("protected",it.protected))};root.put("accounts",accountRows);val cloud=JSONArray()
        // P0-04: the remote inventories were read with one DISTINCT query
        // plus one remoteInventory query (and a FileItem list) per account.
        // One scan ordered by the (account_url,path) primary key visits the
        // same accounts in the same order with the same rows and fields, so
        // the exported grouping is unchanged while the query count no longer
        // grows with accounts. File order inside an account becomes path
        // order; the old per-account query had no ORDER BY, so that order
        // was unspecified index order and no consumer depends on it
        // (restore inserts by key, delta comparison maps by path).
        var cloudAccount:String?=null
        var cloudFiles:JSONArray?=null
        readableDatabase.rawQuery("SELECT account_url,name,path,is_dir,size,modified,hash FROM remote_inventory ORDER BY account_url,path",null).use{cursor->
            while(cursor.moveToNext()){
                val account=cursor.getString(0)
                if(account!=cloudAccount){
                    cloudAccount=account
                    cloudFiles=JSONArray()
                    cloud.put(JSONObject().put("accountUrl",account).put("files",cloudFiles))
                }
                cloudFiles!!.put(JSONObject().put("name",cursor.getString(1)?:"").put("path",cursor.getString(2)?:"").put("directory",cursor.getInt(3)!=0).put("size",cursor.getLong(4)).put("modified",cursor.getString(5)?:"").put("hash",cursor.getString(6)?:""))
            }
        }
        root.put("remoteInventories",cloud);val fav=JSONArray();favoriteEntries().forEach{fav.put(JSONObject().put("account",it.account).put("path",it.path).put("label",it.label).put("kind",it.kind))};root.put("favorites",fav);val recentRows=JSONArray();recent().forEach{(account,path,opened)->recentRows.put(JSONObject().put("account",account).put("path",path).put("opened",opened))};root.put("recent",recentRows);val recentFilesArray=JSONArray();recentFileEntries().forEach{item->recentFilesArray.put(JSONObject().put("account",item.account).put("path",item.path).put("opened",item.opened).put("label",item.label).put("kind",item.kind))};root.put("recentFiles",recentFilesArray);val commands=JSONArray();batchCommands().forEach{commands.put(JSONObject().put("name",it.name).put("mode",it.mode).put("first",it.first).put("second",it.second))};root.put("savedBatchCommands",commands);val rules=JSONArray();automationRules().forEach{rules.put(JSONObject().put("id",it.id).put("name",it.name).put("extension",it.extension).put("contains",it.containsText).put("target",it.targetPath).put("move",it.move).put("enabled",it.enabled).put("priority",it.priority).put("minSizeBytes",it.minSizeBytes).put("maxSizeBytes",it.maxSizeBytes).put("modifiedBeforeMillis",it.modifiedBeforeMillis).put("modifiedAfterMillis",it.modifiedAfterMillis).put("pathPrefix",it.pathPrefix).put("accountUrl",it.accountUrl).put("lastRunAtMillis",it.lastRunAtMillis).put("lastResult",it.lastResult))};root.put("automationRules",rules);val itemResults=JSONArray();readableDatabase.rawQuery("SELECT rule_id,operation_id,item_path,status,error,updated_at FROM automation_rule_item_results ORDER BY id",null).use{while(it.moveToNext()){itemResults.put(JSONObject().put("ruleId",it.getLong(0)).put("operationId",it.getLong(1)).put("itemPath",it.getString(2)).put("status",it.getString(3)).put("error",it.getString(4)).put("updatedAt",it.getLong(5)))}};root.put("automationRuleItemResults",itemResults);val workflows=JSONArray();workflows().forEach{workflows.put(JSONObject().put("name",it.name).put("extension",it.extension).put("contains",it.containsText).put("renameMode",it.renameMode).put("first",it.first).put("second",it.second).put("action",it.action).put("target",it.targetPath))};root.put("batchWorkflows",workflows);root.put("activity",activitySnapshot());return root}
    /** Exact replacement for selected non-secret data groups, wrapped in one SQLite transaction. */
    fun restoreSnapshotReplacing(root:JSONObject,groups:Set<String>):Set<Long>{
        val db=writableDatabase
        return db.transaction{
            if("device" in groups)db.delete("media",null,null)
            if("cloud" in groups)db.delete("remote_inventory",null,null)
            if("favorites" in groups)db.delete("favorites",null,null)
            if("paths" in groups){db.delete("recent_locations",null,null);db.delete("recent_files",null,null)}
            if("saved" in groups){db.delete("saved_batch_commands",null,null);db.delete("automation_rules",null,null);db.delete("batch_workflows",null,null);db.delete("automation_rule_item_results",null,null)}
            if("scan" in groups){db.delete("scan_runs",null,null);db.delete("inventory_fingerprints",null,null)}
            if("activity" in groups)db.delete("operations",null,null)
            restoreSnapshot(root,groups)
        }
    }
    fun restoreSnapshot(root:JSONObject,groups:Set<String> = setOf("device","accounts","cloud","favorites","paths","saved","scan")):Set<Long>{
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
                        val uri=item.optString("uri")
                        if(uri.isBlank()||uri=="null")continue
                        val name=item.optString("name")
                        val size=item.optLong("size")
                        val mime=item.optString("mime","application/octet-stream")
                        val modified=item.optLong("modified")
                        val hash=item.optString("hash")
                        val scannedAt=System.currentTimeMillis()
                        synchronized(this){
                            statement.clearBindings()
                            statement.bindString(1,name);statement.bindString(2,uri)
                            statement.bindLong(3,size);statement.bindString(4,mime)
                            statement.bindLong(5,modified);statement.bindString(6,hash)
                            statement.bindLong(7,scannedAt)
                            try{statement.executeInsert()}catch(e:SQLiteException){throw IllegalStateException("Failed to restore or persist media row")}
                        }
                    }
                }
            }
            if(included("accounts")){
                val rows=root.optJSONArray("accounts")?:JSONArray()
                for(i in 0 until rows.length()){val item=rows.optJSONObject(i)?:continue;restoreAccountMetadata(db,item)?.let{insertedAccountIds.add(it)}}
            }
            // One compiled INSERT OR REPLACE per table rebound per restored
            // row instead of a fresh ContentValues and SQL build per row;
            // same columns, values, defaults, per-row stamps, and REPLACE
            // semantics. The old -1-to-throw path is unreachable: every
            // NOT NULL column binds a non-null value and REPLACE resolves
            // the only conflicts (the UNIQUE/PRIMARY KEY pairs).
            if(included("cloud")){
                val inventories=root.optJSONArray("remoteInventories")?:JSONArray()
                db.compileStatement("INSERT OR REPLACE INTO remote_inventory(account_url,path,name,is_dir,size,modified,mime,hash,scanned) VALUES(?,?,?,?,?,?,?,?,?)").use{statement->
                    for(i in 0 until inventories.length()){
                        val inv=inventories.optJSONObject(i)?:continue;val account=inv.optString("accountUrl");if(account.isBlank())continue
                        val rows=inv.optJSONArray("files")?:JSONArray()
                        for(j in 0 until rows.length()){
                            val item=rows.optJSONObject(j)?:continue;val path=item.optString("path");if(path.isBlank())continue
                            statement.clearBindings()
                            statement.bindString(1,account);statement.bindString(2,path);statement.bindString(3,item.optString("name"))
                            statement.bindLong(4,if(item.optBoolean("directory"))1L else 0L);statement.bindLong(5,item.optLong("size"))
                            statement.bindString(6,item.optString("modified"));statement.bindString(7,mimeForName(item.optString("name")))
                            statement.bindString(8,item.optString("hash"));statement.bindLong(9,System.currentTimeMillis())
                            statement.executeInsert()
                        }
                    }
                }
            }
            if(included("favorites")){
                val rows=root.optJSONArray("favorites")?:JSONArray()
                db.compileStatement("INSERT OR REPLACE INTO favorites(account_url,path,label,kind) VALUES(?,?,?,?)").use{statement->
                    for(i in 0 until rows.length()){
                        val item=rows.optJSONObject(i)?:continue
                        statement.clearBindings()
                        statement.bindString(1,item.optString("account"));statement.bindString(2,item.optString("path"))
                        statement.bindString(3,item.optString("label"));statement.bindString(4,item.optString("kind","folder"))
                        statement.executeInsert()
                    }
                }
            }
            if(included("paths")){
                val recentRows=root.optJSONArray("recent")?:JSONArray()
                db.compileStatement("INSERT OR REPLACE INTO recent_locations(account_url,path,opened) VALUES(?,?,?)").use{statement->
                    for(i in 0 until recentRows.length()){
                        val item=recentRows.optJSONObject(i)?:continue
                        statement.clearBindings()
                        statement.bindString(1,item.optString("account"));statement.bindString(2,item.optString("path"))
                        statement.bindLong(3,item.optLong("opened",System.currentTimeMillis()))
                        statement.executeInsert()
                    }
                }
                val recentFileRows=root.optJSONArray("recentFiles")?:JSONArray()
                db.compileStatement("INSERT OR REPLACE INTO recent_files(account_url,path,opened,label,kind) VALUES(?,?,?,?,?)").use{statement->
                    for(i in 0 until recentFileRows.length()){
                        val item=recentFileRows.optJSONObject(i)?:continue;val filePath=item.optString("path")
                        statement.clearBindings()
                        statement.bindString(1,item.optString("account"));statement.bindString(2,filePath)
                        statement.bindLong(3,item.optLong("opened",System.currentTimeMillis()))
                        statement.bindString(4,item.optString("label",filePath.substringAfterLast('/')))
                        statement.bindString(5,item.optString("kind","file"))
                        statement.executeInsert()
                    }
                }
            }
            if(included("saved")){
                val commands=root.optJSONArray("savedBatchCommands")?:JSONArray();for(i in 0 until commands.length()){val item=commands.optJSONObject(i)?:continue;db.insertOrThrow("saved_batch_commands",null,ContentValues().apply{put("name",item.optString("name"));put("mode",item.optInt("mode"));put("first_arg",item.optString("first"));put("second_arg",item.optString("second"));put("created",System.currentTimeMillis())})}
                val rules=root.optJSONArray("automationRules")?:JSONArray();for(i in 0 until rules.length()){val item=rules.optJSONObject(i)?:continue;db.insertOrThrow("automation_rules",null,ContentValues().apply{if(item.has("id"))put("id",item.optLong("id"));put("name",item.optString("name"));put("extension",item.optString("extension"));put("contains_text",item.optString("contains"));put("target_path",item.optString("target"));put("move",if(item.optBoolean("move"))1 else 0);put("created",System.currentTimeMillis());put("enabled",if(item.optBoolean("enabled",true))1 else 0);put("priority",item.optInt("priority",0));if(item.has("minSizeBytes")&&!item.isNull("minSizeBytes"))put("min_size_bytes",item.optLong("minSizeBytes"));if(item.has("maxSizeBytes")&&!item.isNull("maxSizeBytes"))put("max_size_bytes",item.optLong("maxSizeBytes"));if(item.has("modifiedBeforeMillis")&&!item.isNull("modifiedBeforeMillis"))put("modified_before",item.optLong("modifiedBeforeMillis"));if(item.has("modifiedAfterMillis")&&!item.isNull("modifiedAfterMillis"))put("modified_after",item.optLong("modifiedAfterMillis"));put("path_prefix",item.optString("pathPrefix"));put("account_url",item.optString("accountUrl"));if(item.has("lastRunAtMillis")&&!item.isNull("lastRunAtMillis"))put("last_run_at",item.optLong("lastRunAtMillis"));put("last_result",item.optString("lastResult"))})}
                val itemResults=root.optJSONArray("automationRuleItemResults")?:JSONArray()
                for(i in 0 until itemResults.length()){
                    val item=itemResults.optJSONObject(i)?:continue
                    val ruleId=item.optLong("ruleId")
                    val operationId=item.optLong("operationId")
                    val itemPath=item.optString("itemPath")
                    require(ruleId>0L&&operationId>0L&&itemPath.isNotBlank()){ "Invalid automation rule item result in backup" }
                    db.insertOrThrow("automation_rule_item_results",null,ContentValues().apply{
                        put("rule_id",ruleId)
                        put("operation_id",operationId)
                        put("item_path",itemPath)
                        put("status",item.optString("status"))
                        put("error",item.optString("error"))
                        put("updated_at",item.optLong("updatedAt",System.currentTimeMillis()))
                    })
                }
                val workflows=root.optJSONArray("batchWorkflows")?:JSONArray();for(i in 0 until workflows.length()){val item=workflows.optJSONObject(i)?:continue;db.insertOrThrow("batch_workflows",null,ContentValues().apply{put("name",item.optString("name"));put("extension",item.optString("extension"));put("contains_text",item.optString("contains"));put("rename_mode",item.optInt("renameMode",-1));put("first_arg",item.optString("first"));put("second_arg",item.optString("second"));put("action",item.optString("action","NONE"));put("target_path",item.optString("target"));put("created",System.currentTimeMillis())})}
            }
            if(included("activity")){val incremental=root.optString("backupKind")=="Incremental";if(!incremental)db.delete("operations",null,null);val rows=root.optJSONArray("activity")?:JSONArray();for(i in 0 until rows.length()){val item=rows.optJSONObject(i)?:continue;db.insertOrThrow("operations",null,ContentValues().apply{put("action",item.optString("action"));put("detail",item.optString("detail"));put("time",item.optLong("time",System.currentTimeMillis()))})}
            }
            if(included("scan")){
                val fingerprints=root.optJSONArray("fingerprints")?:JSONArray();for(i in 0 until fingerprints.length()){val item=fingerprints.optJSONObject(i)?:continue;val account=item.optString("account");val path=item.optString("path");val value=item.optString("fingerprint");require(account.isNotBlank()&&path.isNotBlank()&&value.isNotBlank()){ "Invalid inventory fingerprint in backup" };insertRestoreRow(db,"inventory_fingerprints",ContentValues().apply{put("account_url",account);put("path",path);put("fingerprint",value);put("algorithm",item.optString("algorithm","SAMAVOD-META-SHA256-v1"));put("created",item.optLong("created",System.currentTimeMillis()))},SQLiteDatabase.CONFLICT_REPLACE)}
                val runs=root.optJSONArray("scanRuns")?:JSONArray();for(i in 0 until runs.length()){val item=runs.optJSONObject(i)?:continue;val account=item.optString("account");val mode=item.optString("mode");if(account.isBlank()||mode.isBlank())continue;db.insertOrThrow("scan_runs",null,ContentValues().apply{put("account_url",account);put("mode",mode);put("started",item.optLong("started"));put("finished",item.optLong("finished"));put("item_count",item.optInt("items"));put("status",item.optString("status","Completed"));put("error",item.optString("error"));put("added_count",item.optInt("added"));put("modified_count",item.optInt("modified"));put("deleted_count",item.optInt("deleted"))})}
            }
            insertedAccountIds
        }
    }
    private fun mimeForName(name:String):String=when(name.substringAfterLast('.',"").lowercase()){"mkv","mp4","avi","mov","wmv","flv","webm","m4v","ts","mpg","mpeg"->"video/*";"srt","ass","ssa","vtt","sub"->"text/*";"mp3","aac","flac","wav","m4a"->"audio/*";else->"application/octet-stream"}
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
