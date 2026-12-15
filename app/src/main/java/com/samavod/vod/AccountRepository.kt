package com.samavod.vod

class AccountRepository(private val db:ScanDatabase,private val vault:SecureStore){
    fun all()=db.accounts()
    fun save(name:String,url:String,token:String,tier:String="FULL",protected:Boolean=false):AccountProfile{
        val normalized=url.trim().trimEnd('/');Connection.requireSecureUrl(normalized);require(name.isNotBlank()){"Enter an account name"}
        val detectedTier=AccountSafety.tierFor(name,tier);val effectiveProtection=protected||AccountSafety.isCompleted(name);val key="openlist_${normalized.hashCode()}";vault.put(key,token);db.saveSource(normalized,"");db.setAccount(normalized,name.trim(),detectedTier,effectiveProtection);return db.accounts().first{it.baseUrl==normalized}
    }
    fun token(account:AccountProfile)=vault.get(account.tokenKey).orEmpty()
    fun activate(account:AccountProfile){db.activateAccount(account.baseUrl)}
    fun remove(account:AccountProfile):Boolean{val removed=db.removeAccount(account.baseUrl);if(removed)try{vault.remove(account.tokenKey)}catch(_:Exception){};return removed}
}
