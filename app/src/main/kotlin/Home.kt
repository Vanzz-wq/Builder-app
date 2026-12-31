package dev.builderapp

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun status(reason: Blocker?) = when (reason) {
    null -> tr("Sample compiler available • experimental", "Kompiler contoh tersedia • eksperimental")
    Blocker.NO_RELEASE -> tr("Release signing is unavailable.", "Penandatanganan rilis belum tersedia.")
    Blocker.NO_SANDBOX -> tr("Only Pocket can use the reviewed Gradle recipe. Other imported scripts are blocked.",
        "Hanya Pocket yang dapat memakai resep Gradle yang ditinjau. Skrip impor lain diblokir.")
    Blocker.RESOURCES -> tr("Free storage or RAM is too low.", "Penyimpanan atau RAM tidak cukup.")
    Blocker.DEVICE -> tr("Sample requires ARM64 and Android 8+.", "Contoh memerlukan ARM64 dan Android 8+.")
}

@Composable
fun Home(vm: Studio, device: Device, projects: List<Project>, history: List<Run>, reserve: Int,
         go: (Page) -> Unit, detail: (Run) -> Unit) {
    val usage by vm.usage.collectAsState()
    val reason = device.blocker(false, false, reserve)
    Group {
        Row(Modifier.fillMaxWidth().clickable { go(Page.Setup) }.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tr("Local environment","Lingkungan lokal"), style = type.titleMedium)
                Hint(if (reason == null) tr("Hello ready · Pocket needs Termux","Hello siap · Pocket perlu Termux") else status(reason))
                Hint(bytes(usage) + tr(" used"," digunakan") + if (device.free > 0)
                    " · " + bytes(device.free) + tr(" free"," tersedia") else "")
            }
            StackMark(Modifier.size(72.dp))
        }
    }
    ImportActions(vm, go)
    Section(tr("Recent projects","Proyek terbaru"), tr("See all","Lihat semua")) { go(Page.Projects) }
    if (projects.isEmpty()) Pane { Entry(Glyph.Code, tr("Start with Hello","Mulai dengan Hello"),
        tr("Built-in sample · No downloads","Contoh bawaan · Tanpa unduhan"), { if (!vm.busy.value) { vm.open(null); go(Page.Build) } }) }
    else Group { projects.take(3).forEach { key(it.id) { ProjectRow(vm, it, go) } } }
    Section(tr("Latest activity","Aktivitas terbaru"), Page.History.title()) { go(Page.History) }
    if (history.isEmpty()) Hint(tr("Your first build will appear here.","Kompilasi pertama akan muncul di sini."))
    else history.take(2).forEach { ActivityRow(vm, it, detail) }
    Spacer(Modifier.height(6.dp))
    HorizontalDivider()
    Entry(Glyph.Lock, tr("Builds stay on this device","Kompilasi tetap di perangkat ini"), action = { go(Page.Privacy) })
}

@Composable fun DeviceCheck(vm: Studio, device: Device, reserve: Int) {
    Section(tr("Device check","Pemeriksaan perangkat"), tr("Refresh","Perbarui")) { vm.work {} }
    Group {
        Entry(Glyph.Device, "${device.abi} · API ${device.api}", status(device.blocker(false, false, reserve)))
        Entry(Glyph.Disk, bytes(device.free) + tr(" free"," tersedia"), bytes(device.memory) + tr(" RAM available"," RAM tersedia"))
    }
}

@Composable fun Intro(vm: Studio, device: Device, reserve: Int, go: (Page) -> Unit) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    fun finish(page: Page) { vm.set("intro", "done"); step = 0; go(page) }
    Section("${step + 1} / 3", tr("Skip","Lewati")) { finish(Page.Home) }
    LinearProgressIndicator({ (step + 1) / 3f }, Modifier.fillMaxWidth())
    AnimatedContent(step, label = "welcome") { index ->
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Spacer(Modifier.height(20.dp))
            if (index == 0) StackMark(Modifier.size(94.dp))
            else Mark(if (index == 1) Glyph.Lock else Glyph.Box, color = ink.primary, size = 76)
            Text(listOf(tr("Build on your phone","Kompilasi di ponsel"),
                tr("Your code stays local","Kode tetap lokal"), tr("Prepare your tools","Siapkan alat"))[index],
                style = type.headlineSmall)
            Text(listOf(tr("Try Hello offline, or import a supported project and choose Debug APK.",
                "Coba Hello secara luring atau impor proyek yang didukung dan pilih Debug APK."),
                tr("No account or uploads. Review imported code before installing any APK.",
                    "Tanpa akun atau unggahan. Tinjau kode impor sebelum memasang APK."),
                tr("Pocket needs a local Termux worker and initial downloads. Hello uses the built-in assembler.",
                    "Pocket perlu pekerja Termux lokal dan unduhan awal. Hello memakai perakit bawaan."))[index])
            if (index == 2) DeviceCheck(vm, device, reserve)
        }
    }
    Primary(if (step == 2) Page.Setup.title() else tr("Continue","Lanjut"), Glyph.Next) {
        if (step == 2) finish(Page.Setup) else step++
    }
}
