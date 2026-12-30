package dev.builderapp.engine

import com.android.apksig.KeyConfig
import com.android.apksig.ApkSigner
import com.android.apksig.ApkVerifier
import org.jf.dexlib2.Opcode.*
import org.jf.dexlib2.Opcodes
import org.jf.dexlib2.immutable.*
import org.jf.dexlib2.immutable.instruction.*
import org.jf.dexlib2.immutable.reference.*
import org.jf.dexlib2.writer.io.MemoryDataStore
import org.jf.dexlib2.writer.pool.DexPool
import java.io.File
import java.security.KeyStore
import java.security.cert.X509Certificate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

// Compile a closed, two-instruction language. No project scripts or native programs run.
private fun dex(name: String, message: String): ByteArray {
    val owner = "L" + PACKAGE.replace('.', '/') + "/$name;"
    val parent = "Landroid/app/Activity;"
    val view = "Landroid/widget/TextView;"
    val bundle = "Landroid/os/Bundle;"
    fun invoke(op: org.jf.dexlib2.Opcode, type: String, method: String, receiver: Int,
               arg: Int = 0, parameter: String? = null) =
        ImmutableInstruction35c(op, if (parameter == null) 1 else 2, receiver, arg, 0, 0, 0,
            ImmutableMethodReference(type, method, listOfNotNull(parameter), "V"))

    val init = ImmutableMethod(owner, "<init>", emptyList(), "V", 0x10001, null, null,
        ImmutableMethodImplementation(1, listOf(
            invoke(INVOKE_DIRECT, parent, "<init>", 0),
            ImmutableInstruction10x(RETURN_VOID)
        ), null, null))
    // v0 is the TextView, v1 the literal, v2 this and v3 the saved state.
    val create = ImmutableMethod(owner, "onCreate", listOf(ImmutableMethodParameter(bundle, emptySet(), null)),
        "V", 1, null, null, ImmutableMethodImplementation(4, listOf(
            invoke(INVOKE_SUPER, parent, "onCreate", 2, 3, bundle),
            ImmutableInstruction21c(NEW_INSTANCE, 0, ImmutableTypeReference(view)),
            invoke(INVOKE_DIRECT, view, "<init>", 0, 2, "Landroid/content/Context;"),
            ImmutableInstruction21c(CONST_STRING, 1, ImmutableStringReference(message)),
            invoke(INVOKE_VIRTUAL, view, "setText", 0, 1, "Ljava/lang/CharSequence;"),
            invoke(INVOKE_VIRTUAL, parent, "setContentView", 2, 0, "Landroid/view/View;"),
            ImmutableInstruction10x(RETURN_VOID)
        ), null, null))
    val activity = ImmutableClassDef(owner, 1, parent, emptyList(), null, null, null, listOf(init, create))
    val store = MemoryDataStore()
    DexPool.writeTo(store, ImmutableDexFile(Opcodes.forApi(26), listOf(activity)))
    return store.data
}

fun compileSample(source: String, output: File, key: KeyStore.PrivateKeyEntry, stage: (String) -> Unit) {
    val lines = source.trim().lines()
    require(lines.size == 2 && lines.last().startsWith("text "))
    val name = Regex("activity ([A-Z][a-zA-Z0-9]{0,40})").matchEntire(lines.first())?.groupValues?.get(1)
        ?: error("Invalid activity")
    val message = lines.last().removePrefix("text ")
    require(message.length in 1..256)
    val temp = File.createTempFile("unsigned", ".apk", output.parentFile)
    try {
        stage("DEX")
        val code = dex(name, message)
        stage("AndroidManifest.xml")
        ZipOutputStream(temp.outputStream()).use { zip ->
            for ((path, bytes) in listOf("AndroidManifest.xml" to manifest(name), "classes.dex" to code)) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        signDebug(temp, output, key, stage)
    } finally {
        temp.delete()
    }
}

fun signDebug(temp: File, output: File, key: KeyStore.PrivateKeyEntry, stage: (String) -> Unit) {
    val signed = File.createTempFile("signed", ".apk", output.parentFile)
    try {
        stage("APK Signature Scheme v2")
        val signer = ApkSigner.SignerConfig.Builder("debug", KeyConfig.Jca(key.privateKey),
            listOf(key.certificate as X509Certificate)).build()
        ApkSigner.Builder(listOf(signer)).setInputApk(temp).setOutputApk(signed)
            .setMinSdkVersion(26).setV1SigningEnabled(false).setV2SigningEnabled(true)
            .setV3SigningEnabled(false).setV4SigningEnabled(false).build().sign()
        stage("ApkVerifier")
        val result = ApkVerifier.Builder(signed).setMinCheckedPlatformVersion(26).build().verify()
        check(result.isVerified) { result.errors.toString() }
        stage("SHA-256 / RSA • APK v2")
        check(signed.renameTo(output))
    } finally {
        signed.delete()
    }
}
