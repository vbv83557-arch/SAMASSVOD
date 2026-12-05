package com.samavod.vod

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class SecureStore(private val context:Context) {
    private fun key():SecretKey {val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}; (ks.getKey("samavod.aes",null) as? SecretKey)?.let{return it};return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply{init(KeyGenParameterSpec.Builder("samavod.aes",KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())}.generateKey()}
    fun put(name:String,value:String){val cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key());val bytes=cipher.iv+cipher.doFinal(value.toByteArray());context.getSharedPreferences("vault",0).edit().putString(name,Base64.encodeToString(bytes,Base64.NO_WRAP)).apply()}
    fun get(name:String):String?=try{val b=Base64.decode(context.getSharedPreferences("vault",0).getString(name,null),Base64.NO_WRAP);val cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key(),javax.crypto.spec.GCMParameterSpec(128,b.copyOfRange(0,12)));String(cipher.doFinal(b.copyOfRange(12,b.size)))}catch(_:Exception){null}
}
