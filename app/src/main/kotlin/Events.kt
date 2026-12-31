package dev.builderapp

import java.time.LocalTime
import java.time.format.DateTimeFormatter

enum class Phase { Prepare, Compile, Package, Sign, Verify }

fun eventPhase(event: String): Phase? = when (event.trim()) {
    "DEX", "> Task :compileKotlin", "> Task :compileResources", "> Task :dexKotlin" -> Phase.Compile
    "AndroidManifest.xml", "> Task :packageDebug", "> Task :assembleDebug" -> Phase.Package
    "APK Signature Scheme v2" -> Phase.Sign
    "ApkVerifier" -> Phase.Verify
    else -> null
}

// Termux publishes snapshots. Only stamp newly observed lines, never each poll.
class Transcript(private val header: String) {
    private var previous = emptyList<String>()
    private val lines = mutableListOf<String>()
    fun update(snapshot: String): String {
        val current = snapshot.trimEnd().lines()
        val common = (0 until minOf(previous.size, current.size))
            .firstOrNull { previous[it] != current[it] } ?: minOf(previous.size, current.size)
        lines.subList(common, lines.size).clear()
        val stamp = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
        current.drop(common).forEach { lines.add("[$stamp] $it") }
        previous = current
        return header + "\n" + lines.joinToString("\n").takeLast(65536)
    }
}
