package com.hust.hanpath.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hust.hanpath.R
import com.hust.hanpath.platform.SpeechPlayer
import com.hust.hanpath.ui.preview.HanPathPreviews
import com.hust.hanpath.ui.preview.PreviewSurface
import com.hust.hanpath.ui.theme.HanPathMotion
import com.hust.hanpath.ui.theme.HanPathShapes
import com.hust.hanpath.ui.theme.HanPathTheme
import com.hust.hanpath.ui.theme.rememberReduceMotion

/** Bộ phát âm dùng chung cho mọi màn hình (null trong @Preview). */
val LocalSpeechPlayer = staticCompositionLocalOf<SpeechPlayer?> { null }

/** Độ lệch của bóng cứng. Khi nhấn, khối dịch xuống đúng bằng độ lệch này nên trông như lún vào trang. */
val NeoShadow = 3.dp

/**
 * Khối nổi: bóng cứng xám đổ xuống dưới, nền, viền xám nhạt, cùng một hình bo góc (bản 1.5).
 * Thứ tự Modifier quan trọng (Bài 6 phần 2): vẽ bóng trước, rồi cắt góc và tô nền, rồi viền.
 */
fun Modifier.neoBox(
    background: Color,
    line: Color,
    shadow: Dp = NeoShadow,
    border: Dp = 2.dp,
    shape: Shape = HanPathShapes.card
): Modifier = this
    .drawBehind {
        if (shadow > 0.dp) {
            val s = shadow.toPx()
            translate(0f, s) { drawOutline(shape.createOutline(size, layoutDirection, this), line) }
        }
    }
    .clip(shape)
    .background(background)
    .border(border, line, shape)

/**
 * Mức "lún" khi nhấn (0 = nổi, 1 = lún hẳn). Lò xo cứng nên phản hồi gần như tức thì,
 * và khi thả tay khối bật lên lại chứ không nhảy cóc.
 */
@Composable
private fun pressDepth(pressed: Boolean): Float {
    val depth by animateFloatAsState(if (pressed) 1f else 0f, HanPathMotion.press(), label = "press")
    return depth
}

/**
 * Thẻ nội dung. Quy tắc chung của app: **chỉ thứ bấm được mới nổi lên** (có bóng cứng).
 * Có [onClick] thì cả thẻ là vùng bấm, nổi lên và lún xuống khi nhấn; không có thì thẻ phẳng, chỉ có viền.
 * Nhờ vậy nhìn bóng là biết chỗ nào bấm được (nút, ô đáp án, thẻ bài học), chỗ nào chỉ để đọc.
 */
@Composable
fun NeoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    background: Color = MaterialTheme.colorScheme.surface,
    shadow: Dp = if (onClick != null) NeoShadow else 0.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val line = HanPathTheme.colors.line
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val depth = if (onClick != null) pressDepth(pressed) else 0f
    val shift = with(LocalDensity.current) { shadow.toPx() }
    // Màu nền bán trong suốt được trộn sẵn với màu bề mặt, để bóng phía sau không lộ ra.
    val solid = background.compositeOver(MaterialTheme.colorScheme.surface)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { translationY = shift * depth }
            .neoBox(solid, line, shadow * (1f - depth))
            .then(
                if (onClick != null) Modifier.clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = onClickLabel,
                    onClick = onClick
                ) else Modifier
            )
            .padding(contentPadding),
        content = content
    )
}

enum class NeoButtonKind { PRIMARY, SECONDARY, SUCCESS, DANGER }

/**
 * Nút bấm cao tối thiểu 52dp (Bài 4: vùng chạm ≥ 48dp). Mỗi màn hình chỉ nên có một nút PRIMARY (màu cam).
 * Khi nhấn, nút lún xuống bằng độ lệch của bóng; khi tắt, nút phẳng và không có bóng.
 */
@Composable
fun NeoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: NeoButtonKind = NeoButtonKind.PRIMARY,
    enabled: Boolean = true,
    @DrawableRes icon: Int? = null
) {
    val colors = HanPathTheme.colors
    val container = when {
        !enabled -> MaterialTheme.colorScheme.surfaceVariant
        kind == NeoButtonKind.PRIMARY -> MaterialTheme.colorScheme.primary
        kind == NeoButtonKind.SECONDARY -> MaterialTheme.colorScheme.surface
        kind == NeoButtonKind.SUCCESS -> colors.ok
        else -> colors.bad
    }
    val content = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        kind == NeoButtonKind.SECONDARY -> MaterialTheme.colorScheme.onSurface
        kind == NeoButtonKind.PRIMARY -> MaterialTheme.colorScheme.onPrimary
        else -> colors.ink
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val depth = pressDepth(pressed && enabled)
    val shift = with(LocalDensity.current) { NeoShadow.toPx() }
    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .graphicsLayer { translationY = shift * depth }
            .neoBox(
                background = container,
                line = if (enabled) colors.line else MaterialTheme.colorScheme.outlineVariant,
                shadow = if (enabled) NeoShadow * (1f - depth) else 0.dp,
                shape = HanPathShapes.control
            )
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = content, textAlign = TextAlign.Center)
    }
}

/** Nhãn nhỏ hình viên thuốc (cấp HSK, điểm, trạng thái…). [icon] là hình vector nhỏ đứng trước chữ. */
@Composable
fun Tag(
    text: String,
    modifier: Modifier = Modifier,
    background: Color = HanPathTheme.colors.highlight,
    @DrawableRes icon: Int? = null
) {
    // Nền sáng (vàng, xanh, trắng) dùng chữ mực; nền tối (thẻ ở giao diện tối) dùng chữ sáng.
    val fg = if (background.luminance() > 0.4f) HanPathTheme.colors.ink else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = modifier
            .clip(HanPathShapes.tag)
            .background(background)
            .border(1.5.dp, HanPathTheme.colors.line, HanPathShapes.tag)
            .padding(start = if (icon != null) 6.dp else 10.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = fg)
    }
}

/**
 * Hình dán (sticker) vẽ tay trong res/drawable/st_*.xml, sinh từ docs/design/stickers/stickers.py.
 * Dùng thay emoji: cùng nét viền mực với linh vật Bao, có viền giấy nên nổi cả trên nền tối.
 * Mặc định là hình trang trí (TalkBack bỏ qua); truyền [description] khi hình mang nghĩa riêng.
 */
@Composable
fun Sticker(
    @DrawableRes res: Int,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    description: String? = null
) {
    Image(
        painter = painterResource(res),
        contentDescription = description,
        modifier = modifier.size(size).then(if (description == null) Modifier.clearAndSetSemantics { } else Modifier)
    )
}

/**
 * Tiêu đề mục, dùng một mẫu cho mọi màn: chữ titleLarge, [sticker] (hình dán 32dp) tuỳ chọn ở đầu,
 * [meta] (số mục, chữ nhỏ) tuỳ chọn ở cuối. Đánh dấu heading để TalkBack nhảy giữa các mục.
 */
@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    @DrawableRes sticker: Int? = null,
    meta: String? = null,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 40.dp).padding(top = 12.dp).semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (sticker != null) {
            StickerBadge(sticker, size = 40.dp)
            Spacer(Modifier.width(10.dp))
        }
        Text(text = text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (meta != null) Text(meta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        action?.invoke()
    }
}

/** Tiêu đề màn hình của các tab (Học, Luyện thi, Tra cứu, Tiến độ): cùng cỡ chữ, cùng khoảng cách. */
@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f).semantics { heading() })
        action?.invoke()
    }
}

/** Ba cỡ hình dán dùng trong app (không đặt cỡ tuỳ ý). */
object StickerSize {
    /** Đầu tiêu đề mục, số liệu nhỏ. */
    val SECTION = 32.dp
    /** Đầu một dòng trong danh sách, dải phản hồi. */
    val ROW = 36.dp
    /** Khối việc chính (khối vàng), thẻ bài học. */
    val HERO = 56.dp
}

/** Thanh tiến độ hình viên thuốc; phần đã đạt chạy tới giá trị mới thay vì nhảy (báo đổi trạng thái). */
@Composable
fun NeoProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    label: String? = null
) {
    val target = progress.coerceIn(0f, 1f)
    val p by animateFloatAsState(target, HanPathMotion.state(HanPathMotion.SLOW), label = "progress")
    val description = label ?: stringResource(R.string.common_percent, (target * 100).toInt())
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(HanPathShapes.tag)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.5.dp, HanPathTheme.colors.line, HanPathShapes.tag)
            .semantics { stateDescription = description }
    ) {
        if (p > 0.001f) {
            Box(
                Modifier
                    .fillMaxWidth(p)
                    .fillMaxHeight()
                    .clip(HanPathShapes.tag)
                    .background(color)
                    .border(1.5.dp, HanPathTheme.colors.line, HanPathShapes.tag)
            )
        }
    }
}

/** Nút loa: đọc to [text]. Có mô tả nội dung cho TalkBack (Bài 4). */
@Composable
fun SpeakButton(
    text: String,
    modifier: Modifier = Modifier,
    isWord: Boolean = true,
    slow: Boolean = false
) {
    val player = LocalSpeechPlayer.current
    IconButton(
        onClick = {
            if (isWord) player?.speakWord(text, slow) else player?.speak(text, slow)
        },
        modifier = modifier.size(48.dp)
    ) {
        Icon(
            painter = painterResource(if (slow) R.drawable.ic_slow else R.drawable.ic_volume),
            contentDescription = if (slow) stringResource(R.string.common_doc_cham, text) else stringResource(R.string.common_phat_am, text)
        )
    }
}

/** Trạng thái một lựa chọn trắc nghiệm. */
enum class OptionState { IDLE, PICKED, CORRECT, WRONG, DIMMED }

/**
 * Ô đáp án trắc nghiệm. [badge] là chữ cái A/B/C/D ở đầu dòng.
 * Khi chấm: màu đổi có hiệu ứng (animateColorAsState), ô sai lắc ngang một lần, ô đúng nảy nhẹ;
 * dấu tích / dấu chéo ở cuối dòng để người mù màu cũng phân biệt được.
 */
@Composable
fun OptionButton(
    text: String,
    state: OptionState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isHanzi: Boolean = false,
    badge: String? = null
) {
    val colors = HanPathTheme.colors
    val target = when (state) {
        OptionState.IDLE, OptionState.DIMMED -> MaterialTheme.colorScheme.surface
        OptionState.PICKED -> colors.highlight
        OptionState.CORRECT -> colors.ok
        OptionState.WRONG -> colors.bad
    }
    val bg by animateColorAsState(target, HanPathMotion.state(), label = "option-bg")
    // Chữ theo nền: nền trắng/nhạt → màu chữ thường; pastel xanh (đúng) / san hô (sai) → chữ màu mực.
    val fg = when (state) {
        OptionState.CORRECT -> colors.ink
        OptionState.WRONG -> colors.ink
        else -> MaterialTheme.colorScheme.onSurface
    }
    val stateText = when (state) {
        OptionState.CORRECT -> stringResource(R.string.common_dap_an_dung)
        OptionState.WRONG -> stringResource(R.string.common_dap_an_sai)
        OptionState.PICKED -> stringResource(R.string.common_dang_chon)
        else -> ""
    }

    // Rung ngang khi chọn sai, nảy nhẹ khi đúng: chỉ chạy một lần lúc đổi trạng thái.
    val reduceMotion = rememberReduceMotion()
    val shake = remember { Animatable(0f) }
    val pop = remember { Animatable(1f) }
    LaunchedEffect(state) {
        if (reduceMotion) return@LaunchedEffect
        when (state) {
            OptionState.WRONG -> for (x in listOf(10f, -8f, 6f, -4f, 0f)) shake.animateTo(x, HanPathMotion.state(55))
            OptionState.CORRECT -> {
                pop.animateTo(1.03f, HanPathMotion.state(HanPathMotion.FAST))
                pop.animateTo(1f, HanPathMotion.celebrate())
            }
            else -> Unit
        }
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val depth = pressDepth(pressed && enabled)
    val shift = with(LocalDensity.current) { NeoShadow.toPx() }
    val raised = state == OptionState.IDLE && enabled
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .graphicsLayer {
                translationX = shake.value * density
                translationY = shift * depth
                scaleX = pop.value
                scaleY = pop.value
            }
            .neoBox(bg, colors.line, shadow = if (raised) NeoShadow * (1f - depth) else 0.dp, shape = HanPathShapes.control)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { if (stateText.isNotEmpty()) stateDescription = stateText }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (badge != null) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (state == OptionState.IDLE || state == OptionState.DIMMED) colors.highlightSoft else Color.White.copy(alpha = 0.6f))
                    .border(1.5.dp, colors.line, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                val neutral = state == OptionState.IDLE || state == OptionState.DIMMED
                Text(badge, style = MaterialTheme.typography.labelLarge, color = if (neutral) MaterialTheme.colorScheme.onSurface else fg)
            }
        }
        Text(
            text = text,
            color = fg.copy(alpha = if (state == OptionState.DIMMED) 0.55f else 1f),
            style = if (isHanzi) MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Normal, fontFamily = null)
            else MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        when (state) {
            OptionState.CORRECT -> Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = fg, modifier = Modifier.size(24.dp))
            OptionState.WRONG -> Icon(painterResource(R.drawable.ic_close), contentDescription = null, tint = fg, modifier = Modifier.size(24.dp))
            else -> Unit
        }
    }
}

/** Đang tải: Bao đọc sách, kèm lời nhắn. Không dùng vòng xoay toàn màn hình. */
@Composable
fun LoadingBox(modifier: Modifier = Modifier, message: String = stringResource(R.string.common_dang_tai)) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Mascot(MascotPose.READ, size = 120.dp, idle = true)
        Spacer(Modifier.height(12.dp))
        Text(message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    }
}

/**
 * Trạng thái rỗng / lỗi: Bao (tuỳ chọn) + tiêu đề + lời giải thích + một hành động để thoát ra.
 */
@Composable
fun MessageBox(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    pose: MascotPose? = null
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (pose != null) Mascot(pose, size = 132.dp, entrance = true)
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(max = 420.dp)
        )
        if (actionLabel != null && onAction != null) {
            NeoButton(actionLabel, onAction)
        }
    }
}

/**
 * Số chạy từ 0 lên [target] một lần khi hiện ra (báo "số liệu vừa cập nhật").
 * Trong @Preview hoặc khi người dùng tắt hiệu ứng: trả về ngay số thật.
 */
@Composable
fun rememberCountUp(target: Int): Int {
    val animate = !LocalInspectionMode.current && !rememberReduceMotion()
    var started by remember { mutableStateOf(!animate) }
    LaunchedEffect(Unit) { started = true }
    val shown by animateIntAsState(if (started) target else 0, HanPathMotion.state(HanPathMotion.SLOW * 2), label = "count")
    return shown
}

/**
 * Một con số kèm nhãn, đặt cạnh nhau trong một hàng số liệu (không đóng khung riêng từng ô).
 * [sticker] là hình dán nhỏ đứng trước số.
 */
@Composable
fun Metric(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
    @DrawableRes sticker: Int? = null,
    suffix: String = "",
    /** true: hình dán nằm trên con số (dùng khi ba số chung một hàng hẹp). */
    stacked: Boolean = false
) {
    val shown = rememberCountUp(value)
    val semantics = Modifier.clearAndSetSemantics { contentDescription = "$label: $value$suffix" }
    val number: @Composable () -> Unit = {
        Text("$shown$suffix", style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
    }
    if (stacked) {
        Column(modifier.then(semantics)) {
            if (sticker != null) {
                StickerBadge(sticker, size = 40.dp)
                Spacer(Modifier.height(6.dp))
            }
            number()
        }
    } else {
        Row(modifier.then(semantics), verticalAlignment = Alignment.CenterVertically) {
            if (sticker != null) {
                StickerBadge(sticker, size = 40.dp)
                Spacer(Modifier.width(8.dp))
            }
            Column { number() }
        }
    }
}

/** Bảng mẫu các thành phần giao diện dùng chung (design system nhỏ của app). */
@HanPathPreviews
@Composable
internal fun ComponentsPreview() {
    PreviewSurface {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                NeoButton(stringResource(R.string.common_tiep), onClick = {}, modifier = Modifier.weight(1f))
                NeoButton(stringResource(R.string.common_quay_lai), onClick = {}, kind = NeoButtonKind.SECONDARY, modifier = Modifier.weight(1f))
            }
            OptionButton("học sinh", OptionState.CORRECT, onClick = {}, badge = "A")
            OptionButton("giáo viên", OptionState.WRONG, onClick = {}, badge = "B")
            OptionButton("xin chào", OptionState.IDLE, onClick = {}, badge = "C")
            NeoProgressBar(0.6f)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Tag("HSK 1")
                Tag("9/10", background = HanPathTheme.colors.ok, icon = R.drawable.ic_star_filled)
                Sticker(R.drawable.st_hello, size = StickerSize.ROW)
                Sticker(R.drawable.st_listen, size = StickerSize.ROW)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Metric(4, stringResource(R.string.common_ngay_lien_tiep), Modifier.weight(1f), sticker = R.drawable.st_streak)
                Metric(120, stringResource(R.string.common_tu_da_hoc), Modifier.weight(1f), sticker = R.drawable.st_words)
            }
        }
    }
}
