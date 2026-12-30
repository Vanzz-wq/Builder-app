package dev.builderapp

import androidx.compose.material3.*
import androidx.compose.runtime.*

@Composable
fun status(reason: Blocker?) = when (reason) {
    null -> tr("Sample compiler available • experimental", "Kompiler contoh tersedia • eksperimental")
    Blocker.NO_RELEASE -> tr("Release signing is unavailable.", "Penandatanganan rilis belum tersedia.")
    Blocker.NO_SANDBOX -> tr("Gradle scripts can run arbitrary code. No verified Android JDK, AAPT2 or sandbox. Import is read-only.",
        "Skrip Gradle dapat menjalankan kode berbahaya. JDK Android, AAPT2 dan isolasi belum terverifikasi. Impor hanya untuk dibaca.")
    Blocker.RESOURCES -> tr("Free storage or RAM is too low.", "Penyimpanan atau RAM tidak cukup.")
    Blocker.DEVICE -> tr("Sample requires ARM64 and Android 8+.", "Contoh memerlukan ARM64 dan Android 8+.")
}

@Composable
fun Home(vm: Studio, device: Device, projects: List<Project>, intro: Boolean, reserve: Int, go: (Page) -> Unit) {
    val usage by vm.usage.collectAsState()
    Text(tr("Projects stay in this app. No account, uploads or cloud builds.",
        "Proyek tersimpan di aplikasi ini. Tanpa akun, unggahan atau kompilasi awan."))
    Panel("${device.abi}  /  API ${device.api}") {
        Text("${device.free shr 20} MiB " + tr("free", "tersedia") + " · ${device.memory shr 20} MiB RAM")
        Text(tr("Private files", "Berkas pribadi") + " · ${usage / 1024} KiB")
        Text(status(device.blocker(false, false, reserve)))
        Text(tr("Hello uses the included DEX assembler. No download required. Full Gradle builds are unavailable.",
            "Hello memakai perakit DEX bawaan. Tidak perlu unduhan. Gradle belum tersedia."))
        TextButton({ vm.work {} }) { Text(tr("Refresh device check","Periksa lagi")) }
    }
    if (intro) {
        Text(tr("Start with Hello, choose Debug, then review the result in History. Optional tools are managed in Tools.",
            "Mulai dari Hello, pilih Debug, lalu lihat Riwayat. Kelola komponen opsional di Alat."))
        Button({ vm.set("intro", "done") }) { Text(tr("Get started","Mulai")) }
    } else {
        Actions {
            Button({ go(Page.Projects) }) { Text(tr("Import project","Impor proyek")) }
            OutlinedButton({ vm.open(null); go(Page.Workspace) }) { Text(tr("Try Hello","Coba Hello")) }
        }
        Panel(tr("Recent projects", "Proyek terbaru")) {
            if (projects.isEmpty()) Text(tr("Import an Android ZIP or folder.", "Impor ZIP atau folder Android."))
            projects.take(4).forEach { p ->
                TextButton({ vm.open(p); go(Page.Workspace) }) { Text(p.name) }
            }
        }
    }
}
