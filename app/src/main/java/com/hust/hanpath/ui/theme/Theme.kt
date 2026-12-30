package com.hust.hanpath.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.hust.hanpath.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Hệ thiết kế HanPath đưa vào Material 3 (Bài 6 phần 2): màu theo vai trò (color roles),
 * thang chữ (typography, font Nunito trong res/font) và hình dạng (shape) đặt một chỗ. Quy tắc: docs/DESIGN.md.
 *
 * Bản 1.6: nền trắng + bảng pastel của bộ Figma "Language Learning App UI Kit"
 * (Translate Teal #23C9B6, Flashcard Peach #FFCEB8, Pronunciation Purple #A99AFF, Accent Coral #FF8C82,
 * Level Progress Lime #D8FFB3, Dialog White Smoke #F7F7F7).
 *  - Pastel chỉ làm NỀN mảng (thẻ theo chủ đề, ô đáp án đúng/sai, cột biểu đồ); chữ trên pastel luôn màu mực (7–15:1).
 *  - Màu hành động là tím đậm #5B4BD6 (tím phát âm làm đậm) với chữ trắng 6,1:1, đạt WCAG AA.
 *  - Chữ báo đúng/sai trên nền trắng dùng bản đậm (#0A7C70, #C9372C ≥ 5:1), không dùng pastel.
 *  - Viền 2dp xám, bóng cứng 3dp đổ xuống; khi nhấn, khối lún xuống đúng bằng độ cao của bóng.
 */

private val White = Color(0xFFFFFFFF)
private val Ink = Color(0xFF1C1C1E)
private val Purple = Color(0xFF5B4BD6)
private val PurpleLight = Color(0xFFA99AFF)
private val Teal = Color(0xFF23C9B6)
private val Peach = Color(0xFFFFCEB8)
private val Coral = Color(0xFFFF8C82)
private val Lime = Color(0xFFD8FFB3)
private val Smoke = Color(0xFFF7F7F7)
private val MutedLight = Color(0xFF6B6B70)
private val MutedDark = Color(0xFFA1A1A6)
private val Night = Color(0xFF121214)
private val NightSurface = Color(0xFF1C1C1F)
private val NightText = Color(0xFFF2F2F5)

private val LightColors = lightColorScheme(
    primary = Purple,
    onPrimary = White,
    primaryContainer = Color(0xFFEFECFF),
    onPrimaryContainer = Ink,
    secondary = Teal,
    onSecondary = Ink,
    // Phần chưa kéo của Slider dùng secondaryContainer: để tím nhạt cho cùng tông với nút tím.
    secondaryContainer = Color(0xFFE6E1FF),
    onSecondaryContainer = Ink,
    tertiary = Coral,
    onTertiary = Ink,
    error = Color(0xFFC9372C),
    onError = White,
    errorContainer = Color(0xFFFFECEA),
    onErrorContainer = Ink,
    background = White,
    onBackground = Ink,
    surface = White,
    onSurface = Ink,
    surfaceVariant = Smoke,
    onSurfaceVariant = MutedLight,
    surfaceContainer = White,
    // Viền ô nhập (OutlinedTextField) dùng outline: ≥ 3:1 trên nền trắng theo WCAG 1.4.11 (audit 1.6).
    outline = Color(0xFF8E8E96),
    outlineVariant = Color(0xFFEAEAEC)
)

private val DarkColors = darkColorScheme(
    primary = PurpleLight,
    onPrimary = Ink,
    primaryContainer = Color(0xFF2A2547),
    onPrimaryContainer = NightText,
    secondary = Teal,
    onSecondary = Ink,
    secondaryContainer = Color(0xFF332C5C),
    onSecondaryContainer = NightText,
    tertiary = Coral,
    onTertiary = Ink,
    error = Coral,
    onError = Ink,
    errorContainer = Color(0xFF3A2222),
    onErrorContainer = NightText,
    background = Night,
    onBackground = NightText,
    surface = NightSurface,
    onSurface = NightText,
    surfaceVariant = Color(0xFF2A2A2E),
    onSurfaceVariant = MutedDark,
    surfaceContainer = Night,
    outline = Color(0xFF7C7C84),
    outlineVariant = Color(0xFF333337)
)

/**
 * Màu phụ ngoài ColorScheme của Material: viền/bóng, màu đúng/sai, màu chữ trên nền tô,
 * các nền dịu theo ý nghĩa, và bảng pastel theo chủ đề ([pastelSoft] để tô nền, [pastel] cho hình và cột biểu đồ).
 */
@Immutable
data class HanPathColors(
    /** Viền và bóng cứng của mọi khối (xám nhạt). */
    val line: Color,
    /** Chữ trên nền tô sáng (pastel, nút xanh/san hô). */
    val ink: Color,
    /** Nền của thứ đang được chọn: tab, chip, ô đáp án vừa chọn, bước đề đang làm. */
    val highlight: Color,
    /** Nền báo đúng / sai (pastel, chữ mực). */
    val ok: Color,
    val bad: Color,
    /** Chữ và icon báo đúng / sai trên nền trắng (bản đậm, ≥ 5:1). */
    val okText: Color,
    val badText: Color,
    val muted: Color,
    /** Nền xám rất nhạt cho khối phụ (ô chữ Hán, câu mẫu). */
    val highlightSoft: Color,
    val okSoft: Color,
    val badSoft: Color,
    val accentSoft: Color,
    /** Nền nhạt thứ năm của bảng (lime). */
    val skySoft: Color,
    /** Nền tròn phía sau linh vật Bao. */
    val mascotBackdrop: Color,
    /** Cột biểu đồ của các ngày khác hôm nay: luôn khác hẳn màu tím của cột hôm nay, ở cả sáng và tối. */
    val chartBar: Color,
    /** 5 màu pastel theo chủ đề: tím, xanh ngọc, đào, san hô, lime (cùng thứ tự với [pastelSoft]). */
    val pastel: List<Color>,
    val pastelSoft: List<Color>
)

private val LightSoft = listOf(Color(0xFFEFECFF), Color(0xFFDFF7F3), Color(0xFFFFF0E8), Color(0xFFFFECEA), Color(0xFFF1FFE2))
private val DarkSoft = listOf(Color(0xFF2A2547), Color(0xFF12332F), Color(0xFF3A2A22), Color(0xFF3A2222), Color(0xFF243319))
private val Pastel = listOf(PurpleLight, Teal, Peach, Coral, Lime)

private val LightExtra = HanPathColors(
    line = Color(0xFFE4E4E8), ink = Ink, highlight = Color(0xFFE6E1FF), ok = Teal, bad = Coral,
    okText = Color(0xFF0A7C70), badText = Color(0xFFC9372C), muted = MutedLight,
    highlightSoft = Smoke, okSoft = LightSoft[1], badSoft = LightSoft[3], accentSoft = LightSoft[2], skySoft = LightSoft[4],
    mascotBackdrop = LightSoft[0], chartBar = PurpleLight, pastel = Pastel, pastelSoft = LightSoft
)
private val DarkExtra = HanPathColors(
    line = Color(0xFF3A3A3F), ink = Ink, highlight = Color(0xFF332C5C), ok = Teal, bad = Coral,
    okText = Teal, badText = Coral, muted = MutedDark,
    highlightSoft = Color(0xFF242428), okSoft = DarkSoft[1], badSoft = DarkSoft[3], accentSoft = DarkSoft[2], skySoft = DarkSoft[4],
    mascotBackdrop = Color(0xFFE6E1FF), chartBar = Color(0xFF4A4080), pastel = Pastel, pastelSoft = DarkSoft
)

val LocalHanPathColors = staticCompositionLocalOf { LightExtra }

/** Bộ góc bo duy nhất của app (shape lock). Thứ tự từ nhỏ tới lớn theo vai trò. */
object HanPathShapes {
    val tag = RoundedCornerShape(percent = 50)
    val input = RoundedCornerShape(12.dp)
    val control = RoundedCornerShape(14.dp)
    val card = RoundedCornerShape(16.dp)
    val sheet = RoundedCornerShape(24.dp)
}

private val FriendlyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = HanPathShapes.input,
    medium = HanPathShapes.control,
    large = HanPathShapes.card,
    extraLarge = HanPathShapes.sheet
)

/** Font Nunito (bo tròn, có đủ dấu tiếng Việt), 4 độ đậm đặt trong res/font. Chữ Hán dùng font hệ thống. */
val Nunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold)
)

private val base = Typography()

/** Thang chữ M3 dùng Nunito: tiêu đề lớn đậm 800, tiêu đề và nhãn 700, thân bài 400. */
private val HanPathTypography = Typography(
    displaySmall = base.displaySmall.copy(fontFamily = Nunito, fontWeight = FontWeight.ExtraBold),
    headlineLarge = base.headlineLarge.copy(fontFamily = Nunito, fontWeight = FontWeight.ExtraBold),
    headlineMedium = base.headlineMedium.copy(fontFamily = Nunito, fontWeight = FontWeight.ExtraBold),
    headlineSmall = base.headlineSmall.copy(fontFamily = Nunito, fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontFamily = Nunito, fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontFamily = Nunito, fontWeight = FontWeight.Bold),
    titleSmall = base.titleSmall.copy(fontFamily = Nunito, fontWeight = FontWeight.Bold),
    bodyLarge = base.bodyLarge.copy(fontFamily = Nunito),
    bodyMedium = base.bodyMedium.copy(fontFamily = Nunito),
    bodySmall = base.bodySmall.copy(fontFamily = Nunito),
    labelLarge = base.labelLarge.copy(fontFamily = Nunito, fontWeight = FontWeight.Bold),
    labelMedium = base.labelMedium.copy(fontFamily = Nunito, fontWeight = FontWeight.Bold),
    labelSmall = base.labelSmall.copy(fontFamily = Nunito, fontWeight = FontWeight.Bold)
)

/** Cỡ chữ Hán: tối thiểu 20sp trong bài tập (quy tắc của bản web). */
object HanziStyle {
    val display = TextStyle(fontSize = 72.sp, lineHeight = 84.sp, fontWeight = FontWeight.Normal)
    val large = TextStyle(fontSize = 40.sp, lineHeight = 48.sp, fontWeight = FontWeight.Normal)
    val medium = TextStyle(fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.Normal)
    val body = TextStyle(fontSize = 20.sp, lineHeight = 30.sp, fontWeight = FontWeight.Normal)
}

@Composable
fun HanPathTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val extra = if (darkTheme) DarkExtra else LightExtra
    CompositionLocalProvider(LocalHanPathColors provides extra) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = HanPathTypography,
            shapes = FriendlyShapes,
            content = content
        )
    }
}

/** Truy cập nhanh màu phụ: HanPathTheme.colors.line */
object HanPathTheme {
    val colors: HanPathColors
        @Composable get() = LocalHanPathColors.current
}
