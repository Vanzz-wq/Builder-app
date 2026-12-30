package dev.builderapp

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun Tools(vm: Studio, online: Boolean) {
    val busy by vm.busy.collectAsStateWithLifecycle()
    val verified by vm.verified.collectAsStateWithLifecycle()
    val tools = vm.tools
    Panel(tr("Included","Bawaan")) {
        Text("dexlib2 2.5.2  ·  apksig 8.9.2")

    }
    val check = picker(android.content.Intent.ACTION_OPEN_DOCUMENT_TREE, null, localOnly = false) { vm.diagnose(it) }
    Panel("Pocket · Termux") {
        Text(tr("ARM64 · 1 GiB free · 1.5 GiB available RAM. Start worker.py serve, then choose the BuilderApp folder in Termux.",
            "ARM64 · 1 GiB ruang kosong · 1,5 GiB RAM tersedia. Jalankan worker.py serve, lalu pilih folder BuilderApp di Termux."))
        OutlinedButton({ check("") }, enabled = !busy) { Text(tr("Check worker", "Periksa pekerja")) }
    }
    Panel("D8 / R8  ·  ${tools.version}") {
        Text(tr("Optional cache only. This JAR cannot enable Gradle builds. Downloads directly from Google Maven.",
            "Hanya cache opsional. JAR ini tidak mengaktifkan Gradle. Unduh langsung dari Google Maven."))
        Text("${tools.file.length()} / ${tools.size} B · BSD-3-Clause")
        Text("SHA-256  " + tools.digest)
        if (verified != null) Text(if (verified == true) tr("Verified","Terverifikasi") else tr("Missing or invalid","Tidak ada atau rusak"))
        if (!online) Text(tr("Disable offline mode in Settings to download.", "Nonaktifkan mode luring di Setelan untuk mengunduh."))
        Actions {
            OutlinedButton({ vm.install() }, enabled = online && !busy) {
                Text(tr("Download / repair","Unduh / perbaiki"))
            }
            TextButton({ vm.work { vm.verified.value = tools.verified() } }, enabled = !busy) {
                Text(tr("Verify","Periksa"))
            }
            TextButton({ vm.work { tools.remove(); vm.verified.value = null } }, enabled = !busy) {
                Text(tr("Remove","Hapus"))
            }
        }
    }
}

@Composable
fun Settings(vm: Studio, online: Boolean, reserve: Int, theme: String?, language: String?) {
    val busy by vm.busy.collectAsStateWithLifecycle()
    Panel(tr("Appearance", "Tampilan")) {
        Actions {
            listOf("System","Light","Dark").forEachIndexed { i, option ->
                FilterChip((theme ?: "System") == option, { vm.set("theme", option) },
                    { Text(tr(option, listOf("Sistem","Terang","Gelap")[i])) })
            }
        }
        Actions {
            listOf("Auto","EN","ID").forEach { option ->
                FilterChip((language ?: "Auto") == option, { vm.set("language", option) }, { Text(option) })
            }
        }
    }
    Panel(tr("Build limits","Batas kompilasi")) {
        FilterChip(!online, { vm.set("online", if (online) "no" else "yes") },
            { Text(tr("Offline mode","Mode luring")) }, enabled = !busy)
        Text(tr("Minimum free storage • one job at a time", "Ruang kosong minimum • satu tugas sekaligus"))
        Actions {
            listOf(64, 128, 256).forEach {
                FilterChip(reserve == it, { vm.set("reserve", it.toString()) }, { Text("$it MiB") })
            }
        }
    }
    Panel(tr("Storage & privacy","Penyimpanan dan privasi")) {
        Text(tr("Internal app storage only. Choose an export location each time. Uninstalling removes private data and the debug key.",
            "Hanya penyimpanan internal aplikasi. Pilih lokasi setiap ekspor. Menghapus aplikasi menghapus data pribadi dan kunci debug."))
        Text(tr("No telemetry or cloud backup. Only manual tool downloads use the network. Other apps control shared copies.",
            "Tanpa telemetri atau cadangan awan. Hanya unduhan alat manual memakai jaringan. Salinan yang dibagikan dikelola aplikasi lain."))
    }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Panel(tr("Open-source licenses","Lisensi sumber terbuka")) {
        Text("BuilderApp · MIT\nKotlin, AndroidX, apksig · Apache 2.0\ndexlib2 · BSD\nR8 · BSD-3-Clause + LICENSE")
        listOf("MIT", "Apache", "dexlib2").forEach { file ->
            var expanded by remember { mutableStateOf(false) }
            TextButton({ expanded = !expanded }) { Text(file) }
            if (expanded) Text(remember { ctx.assets.open("$file.txt").bufferedReader().use { it.readText() } })
        }
    }
}
