package dev.builderapp

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties.*
import java.security.KeyPairGenerator
import java.security.KeyStore

fun Context.device(): Device {
    val info = ActivityManager.MemoryInfo()
    getSystemService(ActivityManager::class.java).getMemoryInfo(info)
    return Device(Build.SUPPORTED_ABIS.first(), Build.VERSION.SDK_INT, android.os.StatFs(filesDir.path).availableBytes, info.availMem)
}

fun sampleKey(): KeyStore.PrivateKeyEntry {
    val alias = "builderapp-sample"
    val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    if (!store.containsAlias(alias)) {
        val spec = KeyGenParameterSpec.Builder(alias, PURPOSE_SIGN or PURPOSE_VERIFY)
            .setKeySize(2048).setDigests(DIGEST_SHA256, DIGEST_SHA512)
            .setSignaturePaddings(SIGNATURE_PADDING_RSA_PKCS1).build()
        KeyPairGenerator.getInstance(KEY_ALGORITHM_RSA, "AndroidKeyStore").apply {
            initialize(spec)
            generateKeyPair()
        }
    }
    return store.getEntry(alias, null) as KeyStore.PrivateKeyEntry
}
