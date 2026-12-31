package dev.builderapp

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import java.text.DateFormat
import java.util.*

val LocalIndonesian = staticCompositionLocalOf { false }
@Composable fun tr(en: String, id: String) = if (LocalIndonesian.current) id else en
@Composable fun date(time: Long): String {
    val locale = if (LocalIndonesian.current) Locale.forLanguageTag("id-ID") else Locale.ENGLISH
    return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale).format(Date(time))
}
fun bytes(n: Long) = when {
    n >= 1048576 -> "%.1f MiB".format(n / 1048576.0)
    n >= 1024 -> "%.1f KiB".format(n / 1024.0)
    else -> "$n B"
}
val ink @Composable get() = MaterialTheme.colorScheme
val type @Composable get() = MaterialTheme.typography
val amber @Composable get() = if (ink.background.luminance() < .5f) Color(0xfffbbf24) else Color(0xff885000)
val code = TextStyle(fontFamily = FontFamily(Font(R.font.jetbrainsmono)), fontSize = 12.sp, lineHeight = 18.sp)
private val inter = FontFamily(Font(R.font.inter))
val fonts = Typography(
    labelLarge = TextStyle(fontFamily = inter, fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 19.sp),
    labelMedium = TextStyle(fontFamily = inter, fontSize = 13.sp),
    titleLarge = TextStyle(fontFamily = inter, fontSize = 19.sp, fontWeight = FontWeight.Medium),
    headlineSmall = TextStyle(fontFamily = inter, fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Medium),
    titleMedium = TextStyle(fontFamily = inter, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontFamily = inter, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = inter, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = inter, fontSize = 13.sp, lineHeight = 19.sp),
    labelSmall = TextStyle(fontFamily = inter, fontSize = 12.sp, lineHeight = 16.sp)
)
val night = darkColorScheme(
    background = Color(0xff0c0e12), surface = Color(0xff14171c), surfaceContainer = Color(0xff1b1f26),
    surfaceContainerHigh = Color(0xff1b1f26), surfaceVariant = Color(0xff1b1f26),
    outlineVariant = Color(0xff282d35), primary = Color(0xff42d9a0), onPrimary = Color(0xff08231b),
    onSurface = Color(0xfff1f3f5), onBackground = Color(0xfff1f3f5), onSurfaceVariant = Color(0xffacb8c6),
    error = Color(0xfff87171), surfaceTint = Color.Transparent,
    secondaryContainer = Color(0xff1b1f26), onSecondaryContainer = Color(0xff42d9a0)
)
val day = lightColorScheme(
    background = Color(0xfff5f6f8), surface = Color.White, surfaceContainer = Color(0xffebeff3),
    outlineVariant = Color(0xffdce1e7), primary = Color(0xff006b4a), onSurfaceVariant = Color(0xff475965),
    surfaceTint = Color.Transparent, secondaryContainer = Color(0xffe3eee9), onSecondaryContainer = Color(0xff006b4a)
)

// Original 24-unit stroke icons share a single optical weight.
enum class Glyph(val path: String) {
    Home("M3 10L12 3L21 10V21H15V14H9V21H3Z"),
    Folder("M3 20V5H10L12 8H21V20ZM3 11H21"),
    Build("M6 4L20 12L6 20Z"),
    Box("M3 7L12 2L21 7V17L12 22L3 17ZM3 7L12 12L21 7M12 12V22M8 5L17 10"),
    Settings("M10 2H14L15 5L17 6L20 5L22 9L19.5 11V13L22 15L20 19L17 18L15 19L14 22H10L9 19L7 18L4 19L2 15L4.5 13V11L2 9L4 5L7 6L9 5ZM16 12A4 4 0 1 1 8 12A4 4 0 1 1 16 12"),
    History("M3 4V10H9M3 10A9 9 0 1 1 4 17M12 7V12L16 14"),
    Plus("M4 12H20M12 4V20"), Import("M12 3V15M7 10L12 15L17 10M3 15V20H21V15"),
    Next("M9 6L15 12L9 18"), Back("M20 12H4L11 5M4 12L11 19"),
    Down("M6 9L12 15L18 9"), Check("M4 12L10 18L21 6"),
    Lock("M5 10H19V21H5ZM8 10V7A4 4 0 0 1 16 7V10M12 14V17"),
    Code("M7 6L2 12L7 18M17 6L22 12L17 18M14 3L10 21"),
    Console("M3 4H21V20H3ZM7 9L10 12L7 15M13 15H17"),
    Disk("M3 15L6 5H18L21 15V20H3ZM3 14H21M16 17H17"),
    Device("M6 2H18V22H6ZM11 18H13"), Info("M21 12A9 9 0 1 1 3 12A9 9 0 1 1 21 12M12 11V16M12 7V7.4"),
    Theme("M20 15A9 9 0 0 1 9 4A9 9 0 1 0 20 15Z"),
    Search("M17 10A7 7 0 1 1 3 10A7 7 0 1 1 17 10M15 15L21 21"),
    Sort("M4 6H20M4 12H15M4 18H10"), More("M5 12H6M11 12H12M17 12H18"),
    Close("M6 6L18 18M6 18L18 6"), Language("M3 5H14M8 2V5M12 5Q11 13 3 16M5 9L11 15M12 21L17 10L22 21M14 17H20");
    val vector by lazy {
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
            .addPath(PathParser().parsePathString(path).toNodes(), stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.55f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round).build()
    }
}
@Composable fun Mark(icon: Glyph, label: String? = null, color: Color = LocalContentColor.current, size: Int = 21) =
    Icon(icon.vector, label, Modifier.size(size.dp), tint = color)

@Composable fun Hint(text: String, color: Color = ink.onSurfaceVariant) =
    Text(text, color = color, style = type.bodySmall)

@Composable fun Section(text: String, link: String? = null, click: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), style = type.titleMedium)
        if (link != null) TextButton(click) { Text(link) }
    }
}
@Composable fun Group(content: @Composable ColumnScope.() -> Unit) {
    Pane(content = content)
}
@Composable fun Entry(icon: Glyph, title: String, note: String = "", action: (() -> Unit)? = null,
                      color: Color = ink.onSurfaceVariant, end: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().then(if (action != null) Modifier.clickable(onClick = action) else Modifier)
        .heightIn(min = 54.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Mark(icon, color = color)
        Column(Modifier.weight(1f)) {
            Text(title, style = type.bodyLarge)
            if (note.isNotBlank()) Hint(note)
        }
        if (end != null) end() else if (action != null) Mark(Glyph.Next, color = ink.onSurfaceVariant, size = 16)
    }
}
@Composable fun Expand(icon: Glyph, title: String, note: String = "", body: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Entry(icon, title, note, { open = !open }) { Mark(if (open) Glyph.Down else Glyph.Next, tr("Details","Detail")) }
    AnimatedVisibility(open) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), content = body)
    }
}
@Composable fun Primary(label: String, icon: Glyph, enabled: Boolean = true, click: () -> Unit) {
    Button(click, Modifier.fillMaxWidth().heightIn(min = 50.dp), enabled, shape = RoundedCornerShape(50), border = edge()) {
        Mark(icon); Spacer(Modifier.width(9.dp)); Text(label)
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable fun Actions(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), content = { content() })
}
@Composable fun Stack(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}
