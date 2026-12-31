package dev.builderapp

import android.content.Intent
import androidx.compose.ui.semantics.*
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable fun Tools(vm: Studio, online: Boolean, go: (Page) -> Unit) {
    val busy by vm.busy.collectAsStateWithLifecycle()
    val verified by vm.verified.collectAsStateWithLifecycle()
    val worker by vm.worker.collectAsStateWithLifecycle()
    val tools = vm.tools
    Primary(tr("Environment setup","Siapkan lingkungan"), Glyph.Settings) { go(Page.Setup) }
    Section(tr("Included","Bawaan"))
    Group {
        Expand(Glyph.Code, "DEX · dexlib2", "2.5.2 · Hello") { Hint("BSD · Hello") }
        HorizontalDivider()
        Expand(Glyph.Lock, tr("APK signing","Penandatanganan APK"), "apksig 8.9.2 · Debug") {
            Hint("Apache 2.0 · Android Keystore · RSA / APK v2")
        }
    }
    Section("Pocket · Termux")
    Group {
        Expand(Glyph.Console, tr("Local worker","Pekerja lokal"),
            if (worker.isBlank()) tr("Not checked","Belum diperiksa") else tr("Last check passed","Pemeriksaan terakhir berhasil")) {
            WorkerCheck(vm)
        }
        val external = tr("Requires Termux","Perlu Termux")
        listOf("Java" to "OpenJDK 21", "Kotlin" to "2.1.20", "Gradle" to "8.11.1",
            "Android SDK" to "35", "AAPT2 / zipalign" to "ARM64", "D8" to "8.9.35").forEach { (name, target) ->
            HorizontalDivider()
            Expand(Glyph.Box, name, "$target · $external") {
                Hint(tr("Reference target. Check actual versions in the worker report.",
                    "Target acuan. Periksa versi sebenarnya di laporan pekerja."))
                TextButton({ go(Page.Setup) }) { Text(Page.Setup.title()) }
            }
        }
    }
    Section(tr("Optional cache","Cache opsional"))
    Group {
        Expand(Glyph.Disk, "D8 / R8 · ${tools.version}", bytes(tools.size)) {
            AnimatedContent(verified, label = "integrity") { result ->
                Text(when (result) {
                    true -> tr("Checksum verified","Checksum terverifikasi")
                    false -> tr("Missing or invalid","Tidak ada atau rusak")
                    null -> tr("Not checked","Belum diperiksa")
                })
            }
            Hint(tr("Google Maven cache only. This JAR cannot run Gradle or configure Termux.",
                "Hanya cache Google Maven. JAR ini tidak menjalankan Gradle atau menyiapkan Termux."))
            SelectionContainer { Text("BSD-3-Clause\nSHA-256 ${tools.digest}", style = code) }
            if (!online) Hint(tr("Disable offline mode in Settings to download.","Nonaktifkan mode luring di Setelan untuk mengunduh."))
            Actions {
                OutlinedButton({ vm.install() }, enabled = online && !busy) { Text(tr("Download / retry","Unduh / coba lagi")) }
                TextButton({ vm.work { vm.verified.value = tools.verified() } }, enabled = !busy) { Text(tr("Verify","Periksa")) }
                TextButton({ vm.clearCache() }, enabled = !busy) { Text(tr("Remove","Hapus")) }
            }
        }
    }
}

@Composable private fun WorkerCheck(vm: Studio) {
    val worker by vm.worker.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val check = picker(Intent.ACTION_OPEN_DOCUMENT_TREE, null, localOnly = false) { vm.diagnose(it) }
    OutlinedButton({ check("") }, enabled = !busy) { Text(tr("Check worker","Periksa pekerja")) }
    if (worker.isNotBlank()) SelectionContainer { Text(worker, style = code) }
}

@Composable fun Setup(vm: Studio, device: Device, reserve: Int) {
    DeviceCheck(vm, device, reserve)
    Section(tr("Choose a compiler","Pilih kompiler"))
    Hint(tr("Hello runs offline without setup. For Pocket, Termux runs Kotlin tools locally in a second Android app.",
        "Hello berjalan luring tanpa persiapan. Untuk Pocket, Termux menjalankan alat Kotlin di aplikasi Android kedua."))
    val reason = device.pocketBlocker(false)
    if (reason != null) Hint(status(reason), amber)
    Hint(tr("Pocket needs ARM64, 1 GiB free after setup and 1.5 GiB available RAM.",
        "Pocket perlu ARM64, 1 GiB ruang kosong setelah persiapan dan 1,5 GiB RAM tersedia."))
    var step by rememberSaveable { mutableIntStateOf(0) }
    Section("Pocket · ${step + 1} / 3")
    AnimatedContent(step, label = "instructions") { index ->
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (index) {
                0 -> {
                    Text(tr("Install official Termux. In Termux, download the packages and open the matching BuilderApp source revision.",
                        "Pasang Termux resmi. Di Termux, unduh paket dan buka revisi sumber BuilderApp yang sesuai."))
                    SelectionContainer { Text("pkg update\npkg install git python openjdk-21 gradle aapt curl unzip\ngit clone https://github.com/Vanzz-wq/Builder-app.git\ncd Builder-app", style = code) }
                }
                1 -> {
                    Text(tr("Follow docs/device-testing.md in the matching checkout to set BUILDER_ANDROID_JAR to a licensed SDK 35 android.jar. Download dependencies once in Termux.",
                        "Ikuti docs/device-testing.md di revisi yang sesuai untuk mengatur BUILDER_ANDROID_JAR ke android.jar SDK 35 berlisensi. Unduh dependensi sekali di Termux."))
                    SelectionContainer { Text("python tools/termux/worker.py setup", style = code) }
                }
                else -> {
                    Text(tr("Run the worker offline. Keep Termux open, then choose Termux → BuilderApp in the picker.",
                        "Jalankan pekerja luring. Biarkan Termux terbuka lalu pilih Termux → BuilderApp."))
                    SelectionContainer { Text("python tools/termux/worker.py serve", style = code) }
                    WorkerCheck(vm)
                }
            }
        }
    }
    Actions {
        if (step > 0) TextButton({ step-- }) { Text(tr("Previous","Sebelumnya")) }
        if (step < 2) Button({ step++ }) { Text(tr("Next","Lanjut")) }
    }
}

@Composable fun Privacy() {
    Entry(Glyph.Lock, tr("On this device","Di perangkat ini"))
    Text(tr("Projects, logs, keys and APKs live in private storage. No analytics, automatic uploads or cloud backup. Uninstalling deletes private files and keys.",
        "Proyek, log, kunci dan APK disimpan secara pribadi. Tanpa analitik, unggahan otomatis atau cadangan awan. Menghapus aplikasi menghapus berkas pribadi dan kunci."))
    Text(tr("Pocket copies MainActivity.kt to Termux after confirmation. Other apps control copies you export or share. Review source before installing.",
        "Pocket menyalin MainActivity.kt ke Termux setelah konfirmasi. Aplikasi lain mengelola salinan yang diekspor atau dibagikan. Tinjau kode sebelum memasang."))
    Text(tr("Only manual tool downloads use the network in BuilderApp. Termux manages its own network access and caches.",
        "Hanya unduhan alat manual memakai jaringan di BuilderApp. Termux mengelola jaringan dan cache sendiri."))
}

@Composable fun Settings(vm: Studio, online: Boolean, reserve: Int, theme: String?, language: String?, go: (Page) -> Unit) {
    val busy by vm.busy.collectAsStateWithLifecycle()
    val usage by vm.usage.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    Section(tr("Interface","Antarmuka"))
    Group {
        Choice(Glyph.Theme, tr("Appearance","Tampilan"), theme ?: "System",
            mapOf("System" to tr("System","Sistem"), "Light" to tr("Light","Terang"), "Dark" to tr("Dark","Gelap"))) { vm.set("theme", it) }
        HorizontalDivider()
        Choice(Glyph.Box, tr("Glass quality","Kualitas kaca"), LocalGlass.current,
            mapOf("Auto" to tr("Adaptive","Adaptif"), "Lite" to tr("Frosted","Buram"),
                "Solid" to tr("Solid","Padat"))) { vm.set("glass", it) }
        val motionLabel = tr("Reduce motion","Kurangi gerakan")
        Entry(Glyph.Device, motionLabel) {
            Switch(LocalStill.current, { vm.set("motion", if (it) "off" else "on") },
                Modifier.semantics { contentDescription = motionLabel })
        }
        Choice(Glyph.Language, tr("Language","Bahasa"), language ?: "Auto",
            mapOf("Auto" to tr("System","Sistem"), "EN" to "English", "ID" to "Bahasa Indonesia")) { vm.set("language", it) }
    }
    Section(tr("Build preferences","Preferensi kompilasi"))
    Group {
        Entry(Glyph.Device, tr("Offline mode","Mode luring"), tr("BuilderApp downloads","Unduhan BuilderApp")) {
            Switch(!online, { vm.set("online", if (it) "no" else "yes") }, enabled = !busy)
        }
        Choice(Glyph.Disk, tr("Hello storage reserve","Cadangan ruang Hello"), reserve.toString(),
            listOf(64,128,256).associate { it.toString() to "$it MiB" }) { vm.set("reserve", it) }
        Entry(Glyph.Box, Page.Setup.title(), "Termux · Pocket", { go(Page.Setup) })
    }
    Section(tr("Storage & security","Penyimpanan dan keamanan"))
    Group {
        Expand(Glyph.Disk, tr("Private files","Berkas pribadi"), bytes(usage)) {
            Hint(tr("Remove only the optional R8 download. Projects, outputs and keys are kept.",
                "Hanya menghapus unduhan R8 opsional. Proyek, hasil dan kunci tetap disimpan."))
            TextButton({ vm.clearCache() }, enabled = !busy) { Text(tr("Clear R8 cache","Hapus cache R8")) }
        }
        Entry(Glyph.Lock, Page.Privacy.title(), action = { go(Page.Privacy) })
        Expand(Glyph.Lock, tr("Signing keys","Kunci tanda tangan"), "Android Keystore") {
            Hint(tr("Separate local debug keys for Hello and Pocket. Release signing is unavailable.",
                "Kunci debug lokal terpisah untuk Hello dan Pocket. Penandatanganan rilis belum tersedia."))
        }
    }
    Section(tr("About","Tentang"))
    Group {
        Entry(Glyph.Info, "BuilderApp · 0.2.0-alpha.3", tr("Replay introduction","Ulangi pengantar"), { go(Page.Intro) })
        Expand(Glyph.Code, tr("Open-source licenses","Lisensi sumber terbuka")) {
            Hint("Inter + JetBrains Mono · OFL 1.1\nBuilderApp · MIT\nKotlin, AndroidX, apksig · Apache 2.0\ndexlib2 · BSD\nR8 · BSD-3-Clause")
            listOf("MIT", "Apache", "dexlib2", "inter", "jetbrainsmono").forEach { file ->
                Expand(Glyph.Info, file) { Text(remember { ctx.assets.open("$file.txt").bufferedReader().use { it.readText() } }) }
            }
        }
    }
}

@Composable private fun Choice(icon: Glyph, title: String, value: String, options: Map<String,String>, select: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Entry(icon, title, options[value].orEmpty(), { open = true })
    if (open) GlassDialog({ open = false }, title = { Text(title, style = type.titleMedium) }, text = {
        Column {
            options.forEach { (key, label) ->
                Entry(if (key == value) Glyph.Check else icon, label, action = { select(key); open = false }) {}
            }
        }
    }, confirmButton = { TextButton({ open = false }) { Text(tr("Cancel","Batal")) } })
}
