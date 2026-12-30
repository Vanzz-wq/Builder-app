import dev.builderapp.engine.compileSample
import dev.builderapp.engine.Pocket
import dev.builderapp.engine.signDebug
import java.security.MessageDigest
import org.junit.Test
import org.junit.Assert.*
import java.io.File
import java.security.KeyStore
import java.util.zip.ZipFile

class SampleTest {
    @Test fun signedSample() {
        val dir = File("build/sample").apply { mkdirs() }
        val store = File(dir, "test.p12").apply { delete() }
        val result = ProcessBuilder(File(System.getProperty("java.home"), "bin/keytool").path,
            "-genkeypair", "-alias", "test", "-keystore", store.path, "-storepass", "temporary",
            "-storetype", "PKCS12", "-keyalg", "RSA", "-keysize", "2048", "-dname", "CN=Test")
            .inheritIO().start().waitFor()
        assertEquals(0, result)
        val keys = KeyStore.getInstance("PKCS12")
        val pass = "temporary".toCharArray()
        store.inputStream().use { keys.load(it, pass) }
        val key = keys.getEntry("test", KeyStore.PasswordProtection(pass)) as KeyStore.PrivateKeyEntry
        System.getProperty("pocketApk")?.let { path ->
            val input = File(path)
            val hash = MessageDigest.getInstance("SHA-256").digest(input.readBytes())
                .joinToString("") { "%02x".format(it) }
            Pocket.verify(input, hash)
            signDebug(input, File(dir, "pocket.apk"), key) {}
        }
        val apk = File(dir, "hello.apk")
        val source = File("../../sample-projects/hello/main.builder").readText()
        compileSample(source, apk, key) {}
        ZipFile(apk).use { assertNotNull(it.getEntry("classes.dex")) }
        assertThrows(IllegalArgumentException::class.java) { compileSample("exec bad", apk, key) {} }
        assertThrows(InterruptedException::class.java) {
            compileSample(source, File(dir, "cancel.apk"), key) { throw InterruptedException() }
        }
        assertFalse(File(dir, "cancel.apk").exists())
    }
}
