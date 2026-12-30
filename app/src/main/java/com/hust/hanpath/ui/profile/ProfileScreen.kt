package com.hust.hanpath.ui.profile

import com.hust.hanpath.ui.components.SkeletonPage
import com.hust.hanpath.ui.components.RowGroup
import com.hust.hanpath.ui.components.NavRow
import com.hust.hanpath.ui.components.StickerBadge
import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hust.hanpath.R
import com.hust.hanpath.data.local.ExamResultEntity
import com.hust.hanpath.data.prefs.MAX_NAME
import com.hust.hanpath.data.prefs.ThemeMode
import com.hust.hanpath.data.prefs.UserPreferences
import com.hust.hanpath.domain.curriculum.Curriculum
import com.hust.hanpath.domain.srs.Skill
import com.hust.hanpath.domain.stats.Achievement
import com.hust.hanpath.domain.stats.AchievementInput
import com.hust.hanpath.domain.stats.AchievementKind
import com.hust.hanpath.domain.stats.Achievements
import com.hust.hanpath.platform.SpeechPlayer
import com.hust.hanpath.ui.AppViewModelProvider
import com.hust.hanpath.ui.components.Entrance
import com.hust.hanpath.ui.components.ExpandableSection
import com.hust.hanpath.ui.components.FloatingSticker
import com.hust.hanpath.ui.components.HanPathTopBar
import com.hust.hanpath.ui.components.LocalSpeechPlayer
import com.hust.hanpath.ui.components.Metric
import com.hust.hanpath.ui.components.NeoButton
import com.hust.hanpath.ui.components.NeoButtonKind
import com.hust.hanpath.ui.components.NeoCard
import com.hust.hanpath.ui.components.NeoProgressBar
import com.hust.hanpath.ui.components.ProgressRing
import com.hust.hanpath.ui.components.SectionTitle
import com.hust.hanpath.ui.components.Sticker
import com.hust.hanpath.ui.components.labelRes
import com.hust.hanpath.ui.components.levelName
import com.hust.hanpath.ui.components.levelSticker
import com.hust.hanpath.ui.components.levelTint
import com.hust.hanpath.ui.components.rememberEntranceState
import com.hust.hanpath.ui.learn.LevelCardState
import com.hust.hanpath.ui.preview.HanPathPreviews
import com.hust.hanpath.ui.preview.PreviewSurface
import com.hust.hanpath.ui.progress.ProgressStats
import com.hust.hanpath.ui.progress.ProgressUiState
import com.hust.hanpath.ui.progress.ProgressViewModel
import com.hust.hanpath.ui.theme.HanPathShapes
import com.hust.hanpath.ui.theme.HanPathTheme
import kotlin.math.roundToInt

/** Ảnh đại diện có sẵn (vẽ bằng docs/design/stickers/stickers.py): khoá lưu trong DataStore, hình, tên đọc cho TalkBack. */
enum class Avatar(val key: String, @param:DrawableRes val res: Int, @param:StringRes val label: Int) {
    PANDA("panda", R.drawable.st_av_panda, R.string.avatar_panda),
    CAT("cat", R.drawable.st_av_cat, R.string.avatar_cat),
    FOX("fox", R.drawable.st_av_fox, R.string.avatar_fox),
    RABBIT("rabbit", R.drawable.st_av_rabbit, R.string.avatar_rabbit),
    TIGER("tiger", R.drawable.st_av_tiger, R.string.avatar_tiger),
    OWL("owl", R.drawable.st_av_owl, R.string.avatar_owl),
    FROG("frog", R.drawable.st_av_frog, R.string.avatar_frog),
    KOALA("koala", R.drawable.st_av_koala, R.string.avatar_koala);

    companion object {
        fun of(key: String): Avatar = entries.firstOrNull { it.key == key } ?: PANDA
    }
}

/** Ảnh đại diện trong vòng tròn nền pastel (mỗi con vật một màu nền cố định). */
@Composable
fun AvatarImage(key: String, size: Dp, modifier: Modifier = Modifier) {
    val avatar = Avatar.of(key)
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(HanPathTheme.colors.pastelSoft[avatar.ordinal % 5])
            .border(2.dp, HanPathTheme.colors.line, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Sticker(avatar.res, size = size * 0.86f, description = stringResource(avatar.label))
    }
}

/** Hình huy chương và chữ của từng thành tích. */
@DrawableRes
fun AchievementKind.sticker(): Int = when (this) {
    AchievementKind.FIRST_WORD -> R.drawable.st_bd_first_word
    AchievementKind.WORDS_100 -> R.drawable.st_bd_words_100
    AchievementKind.WORDS_500 -> R.drawable.st_bd_words_500
    AchievementKind.STREAK_3 -> R.drawable.st_bd_streak_3
    AchievementKind.STREAK_7 -> R.drawable.st_bd_streak_7
    AchievementKind.STREAK_30 -> R.drawable.st_bd_streak_30
    AchievementKind.REVIEWS_500 -> R.drawable.st_bd_reviews_500
    AchievementKind.FIRST_EXAM -> R.drawable.st_bd_first_exam
    AchievementKind.PERFECT_EXAM -> R.drawable.st_bd_perfect
    AchievementKind.BOOKMARKS_10 -> R.drawable.st_bd_bookmarks
}

@StringRes
fun AchievementKind.titleRes(): Int = when (this) {
    AchievementKind.FIRST_WORD -> R.string.ach_first_word
    AchievementKind.WORDS_100 -> R.string.ach_words_100
    AchievementKind.WORDS_500 -> R.string.ach_words_500
    AchievementKind.STREAK_3 -> R.string.ach_streak_3
    AchievementKind.STREAK_7 -> R.string.ach_streak_7
    AchievementKind.STREAK_30 -> R.string.ach_streak_30
    AchievementKind.REVIEWS_500 -> R.string.ach_reviews_500
    AchievementKind.FIRST_EXAM -> R.string.ach_first_exam
    AchievementKind.PERFECT_EXAM -> R.string.ach_perfect
    AchievementKind.BOOKMARKS_10 -> R.string.ach_bookmarks
}

@StringRes
fun AchievementKind.descRes(): Int = when (this) {
    AchievementKind.FIRST_WORD -> R.string.ach_first_word_desc
    AchievementKind.WORDS_100 -> R.string.ach_words_100_desc
    AchievementKind.WORDS_500 -> R.string.ach_words_500_desc
    AchievementKind.STREAK_3 -> R.string.ach_streak_3_desc
    AchievementKind.STREAK_7 -> R.string.ach_streak_7_desc
    AchievementKind.STREAK_30 -> R.string.ach_streak_30_desc
    AchievementKind.REVIEWS_500 -> R.string.ach_reviews_500_desc
    AchievementKind.FIRST_EXAM -> R.string.ach_first_exam_desc
    AchievementKind.PERFECT_EXAM -> R.string.ach_perfect_desc
    AchievementKind.BOOKMARKS_10 -> R.string.ach_bookmarks_desc
}

/** Thành tích tính từ trạng thái màn Tiến độ (không lưu thêm gì). */
fun ProgressUiState.achievements(): List<Achievement> = Achievements.compute(
    AchievementInput(
        learnedWords = stats.learnedWords,
        streak = stats.streak,
        totalReviews = stats.totalReviews,
        examsTaken = exams.size,
        perfectExams = exams.count { it.total > 0 && it.correct == it.total },
        bookmarks = bookmarkCount
    )
)

/** Tỉ lệ từ đã học của mọi cấp từ HSK 1 tới cấp mục tiêu (gộp lại). */
fun ProgressStats.targetProgress(target: Int): Float {
    val upTo = levels.filter { it.level <= target }
    val total = upTo.sumOf { it.totalWords }
    return if (total == 0) 0f else upTo.sumOf { it.learnedWords } / total.toFloat()
}

/** Sự kiện của màn Hồ sơ, gom lại để màn hình không cần biết đến ViewModel. */
data class ProfileEvents(
    val onAvatar: (String) -> Unit = {},
    val onTargetLevel: (Int) -> Unit = {},
    val onDisplayName: (String) -> Unit = {},
    val onTheme: (ThemeMode) -> Unit = {},
    val onShowPinyin: (Boolean) -> Unit = {},
    val onSpeechRate: (Float) -> Unit = {},
    val onDailyGoal: (Int) -> Unit = {},
    val onToggleSkill: (Skill, Boolean) -> Unit = { _, _ -> },
    val onTestVoice: () -> Unit = {},
    val onOpenVoiceSettings: () -> Unit = {},
    val onReminder: (enabled: Boolean, hour: Int) -> Unit = { _, _ -> },
    val onOpenProgress: () -> Unit = {},
    val onReset: () -> Unit = {}
)

@Composable
fun ProfileRoute(
    onBack: () -> Unit,
    onOpenProgress: () -> Unit = {},
    viewModel: ProgressViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val player = LocalSpeechPlayer.current

    // Quyền gửi thông báo (Android 13+): xin lúc người dùng bật nhắc học, không xin ngay khi mở app.
    var notificationsAllowed by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    var pendingHour by rememberSaveable { mutableStateOf<Int?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsAllowed = granted
        pendingHour?.let { hour -> viewModel.setReminder(enabled = granted, hour = hour) }
        pendingHour = null
    }

    ProfileScreen(
        state = state,
        onBack = onBack,
        notificationsAllowed = notificationsAllowed,
        events = ProfileEvents(
            onAvatar = viewModel::setAvatar,
            onTargetLevel = viewModel::setTargetLevel,
            onDisplayName = viewModel::setDisplayName,
            onTheme = viewModel::setThemeMode,
            onShowPinyin = viewModel::setShowPinyin,
            onSpeechRate = viewModel::setSpeechRate,
            onDailyGoal = viewModel::setDailyGoal,
            onToggleSkill = viewModel::toggleSkill,
            onTestVoice = { player?.speak("你好，欢迎学习汉语！") },
            onOpenVoiceSettings = {
                try {
                    context.startActivity(Intent("com.android.settings.TTS_SETTINGS"))
                } catch (e: ActivityNotFoundException) {
                    runCatching { context.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)) }
                }
            },
            onReminder = { enabled, hour ->
                val needsPermission = enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                if (needsPermission) {
                    pendingHour = hour
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.setReminder(enabled, hour)
                }
            },
            onReset = viewModel::resetProgress,
            onOpenProgress = onOpenProgress
        )
    )
}

/**
 * Trang Hồ sơ (bản 1.6): ai đang học (ảnh đại diện, tên, mục tiêu), học được gì (số liệu, thành tích),
 * và mọi cài đặt (trước đây nằm cuối màn Tiến độ). Cài đặt chia thành nhóm có tiêu đề và hình riêng,
 * mỗi nhóm một thẻ, để không còn là một khối dài.
 * Control nhập liệu của Bài 5 nằm ở đây: TextField, RadioButton, Switch, Slider, Checkbox, chip chọn cấp.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    state: ProgressUiState,
    onBack: () -> Unit,
    events: ProfileEvents,
    notificationsAllowed: Boolean = true
) {
    val prefs = state.preferences
    val achievements = state.achievements()
    var picking by rememberSaveable { mutableStateOf(false) }
    var openBadge by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    val entrance = rememberEntranceState()

    Scaffold(
        topBar = { HanPathTopBar(stringResource(R.string.profile_title), onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { inner ->
        if (state.isLoading) {
            SkeletonPage(Modifier.padding(inner), blocks = listOf(220.dp, 72.dp, 160.dp))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.padding(inner).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val column = Modifier.widthIn(max = 640.dp).fillMaxWidth()
            item(key = "header") { ProfileHeader(state, onPickAvatar = { picking = true }, modifier = column) }
            // Số liệu chi tiết nằm ở trang Tiến độ; ở đây chỉ một lối sang đó, không lặp lại bốn ô số (review 1.7).
            item(key = "progress-link") {
                RowGroup(column) {
                    NavRow(
                        title = stringResource(R.string.profile_xem_tien_do),
                        subtitle = stringResource(R.string.profile_xem_tien_do_sub),
                        onClick = events.onOpenProgress,
                        leading = { StickerBadge(R.drawable.st_accuracy, size = 40.dp) }
                    )
                }
            }

            item(key = "ach-title") {
                SectionTitle(
                    stringResource(R.string.profile_thanh_tich),
                    sticker = R.drawable.st_trophy,
                    meta = stringResource(R.string.common_x_tren_y, achievements.count { it.earned }, achievements.size),
                    modifier = column
                )
            }
            Achievements.nextUp(achievements)?.let { next ->
                item(key = "ach-next") { NextUpCard(next, column) }
            }
            item(key = "ach-grid") {
                Column(column, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    achievements.chunked(3).forEachIndexed { r, row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEachIndexed { c, a ->
                                Entrance(entrance, "badge-${a.kind}", r * 3 + c, Modifier.weight(1f)) {
                                    BadgeTile(a, onClick = { openBadge = a.kind.name })
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }

            item(key = "goal") { TargetLevelSection(prefs.targetLevel, events.onTargetLevel, column) }
            item(key = "set-personal") { PersonalSection(prefs, events, column) }
            item(key = "set-study") { StudySection(prefs, events, column) }
            item(key = "set-voice") { VoiceSection(state, events, column) }
            item(key = "set-reminder") { ReminderSection(prefs, events, notificationsAllowed, column) }
            item(key = "set-theme") { ThemeSection(prefs, events, column) }
            item(key = "set-data") {
                Column(column) {
                    SectionTitle(stringResource(R.string.profile_du_lieu), sticker = R.drawable.st_gear)
                    Spacer(Modifier.height(8.dp))
                    NeoButton(stringResource(R.string.progress_xoa_toan_bo_tien_do), onClick = { confirmReset = true }, kind = NeoButtonKind.DANGER)
                }
            }
            item(key = "credits") { Box(column) { Credits() } }
        }
    }

    if (picking) {
        ModalBottomSheet(onDismissRequest = { picking = false }, containerColor = MaterialTheme.colorScheme.surface) {
            AvatarPicker(selected = prefs.avatar, onPick = { events.onAvatar(it); picking = false })
        }
    }
    openBadge?.let { name ->
        val a = achievements.firstOrNull { it.kind.name == name }
        if (a != null) {
            AlertDialog(
                onDismissRequest = { openBadge = null },
                icon = { Sticker(if (a.earned) a.kind.sticker() else R.drawable.st_bd_locked, size = 72.dp) },
                title = { Text(stringResource(a.kind.titleRes()), textAlign = TextAlign.Center) },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(a.kind.descRes()), textAlign = TextAlign.Center)
                        Spacer(Modifier.height(12.dp))
                        if (a.earned) {
                            Text(stringResource(R.string.profile_da_dat), style = MaterialTheme.typography.labelLarge, color = HanPathTheme.colors.okText)
                        } else {
                            NeoProgressBar(a.progress, label = stringResource(R.string.common_x_tren_y, a.current, a.target))
                            Spacer(Modifier.height(4.dp))
                            Text(stringResource(R.string.common_x_tren_y, a.current, a.target), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { openBadge = null }) { Text(stringResource(R.string.profile_dong)) } }
            )
        }
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.progress_xoa_toan_bo_tien_do_2)) },
            text = { Text(stringResource(R.string.progress_moi_the_on_tap_nhat)) },
            confirmButton = {
                TextButton(onClick = { events.onReset(); confirmReset = false }) { Text(stringResource(R.string.progress_xoa_tien_do)) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.progress_giu_lai)) } }
        )
    }
}

// ---------------------------------------------------------------- đầu trang

/**
 * Thẻ đầu trang trên nền tím nhạt, có mây cát tường ở hai góc: ảnh đại diện (bấm để đổi, có huy hiệu bút),
 * tên, mục tiêu và vòng tiến độ tới cấp mục tiêu.
 */
@Composable
private fun ProfileHeader(state: ProgressUiState, onPickAvatar: () -> Unit, modifier: Modifier) {
    val prefs = state.preferences
    val name = prefs.displayName.ifBlank { stringResource(R.string.profile_ten_mac_dinh) }
    val target = prefs.targetLevel
    val change = stringResource(R.string.profile_doi_anh)
    NeoCard(modifier, background = MaterialTheme.colorScheme.primaryContainer, contentPadding = PaddingValues(0.dp)) {
        Box(Modifier.fillMaxWidth()) {
            Sticker(R.drawable.st_cloud, size = 64.dp, modifier = Modifier.align(Alignment.TopEnd).offset(x = 10.dp, y = (-6).dp).alpha(0.7f))
            Sticker(R.drawable.st_cloud, size = 48.dp, modifier = Modifier.align(Alignment.BottomStart).offset(x = (-8).dp, y = 8.dp).alpha(0.55f))
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.clearAndSetSemantics {
                        contentDescription = change
                        role = Role.Button
                        onClick { onPickAvatar(); true }
                    }
                ) {
                    AnimatedContent(
                        targetState = prefs.avatar,
                        transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.8f)) togetherWith fadeOut() },
                        label = "avatar"
                    ) { key ->
                        AvatarImage(key, size = 104.dp, modifier = Modifier.clickable(onClick = onPickAvatar))
                    }
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(painterResource(R.drawable.ic_edit), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(name, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    stringResource(R.string.profile_tom_tat, levelName(target), state.stats.studyDays),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(HanPathShapes.card)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FloatingSticker(levelSticker(target), size = 44.dp)
                    Spacer(Modifier.width(10.dp))
                    val p = state.stats.targetProgress(target)
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.profile_duong_toi, levelName(target)), style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(R.string.profile_tien_do_muc_tieu, (p * 100).roundToInt()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ProgressRing(p, label = stringResource(R.string.profile_tien_do_muc_tieu, (p * 100).roundToInt()), size = 52.dp)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- thành tích

/** Gợi ý huy chương gần mở nhất: tạo đích ngắn hạn (hiệu ứng goal-gradient). */
@Composable
private fun NextUpCard(a: Achievement, modifier: Modifier) {
    NeoCard(modifier, background = HanPathTheme.colors.skySoft, contentPadding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Sticker(R.drawable.st_sparkle, size = 36.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.profile_sap_mo, stringResource(a.kind.titleRes())), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(a.kind.descRes()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                NeoProgressBar(a.progress, label = stringResource(R.string.common_x_tren_y, a.current, a.target))
            }
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.common_x_tren_y, a.current, a.target), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun BadgeTile(a: Achievement, onClick: () -> Unit) {
    val title = stringResource(a.kind.titleRes())
    val status = if (a.earned) stringResource(R.string.profile_da_dat) else stringResource(R.string.common_x_tren_y, a.current, a.target)
    NeoCard(
        onClick = onClick,
        onClickLabel = stringResource(R.string.profile_xem_huy_chuong, title),
        background = if (a.earned) HanPathTheme.colors.highlightSoft else MaterialTheme.colorScheme.surface,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "$title, $status" }
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(60.dp).alpha(if (a.earned) 1f else 0.85f), contentAlignment = Alignment.Center) {
                Sticker(if (a.earned) a.kind.sticker() else R.drawable.st_bd_locked, size = 60.dp)
            }
            Spacer(Modifier.height(4.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Text(
                status,
                style = MaterialTheme.typography.labelSmall,
                color = if (a.earned) HanPathTheme.colors.okText else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ---------------------------------------------------------------- mục tiêu và cài đặt

/** Chọn cấp mục tiêu: một hàng thẻ nhỏ có hình của cấp (chọn một trong 7). */
@Composable
private fun TargetLevelSection(target: Int, onPick: (Int) -> Unit, modifier: Modifier) {
    Column(modifier) {
        SectionTitle(stringResource(R.string.profile_muc_tieu), sticker = R.drawable.st_goal)
        Text(stringResource(R.string.profile_muc_tieu_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.selectableGroup()) {
            items(Curriculum.LEVELS) { lv ->
                val selected = lv == target
                Column(
                    Modifier
                        .width(76.dp)
                        .clip(HanPathShapes.control)
                        .background(if (selected) levelTint(lv) else MaterialTheme.colorScheme.surface)
                        .border(if (selected) 2.5.dp else 2.dp, if (selected) MaterialTheme.colorScheme.primary else HanPathTheme.colors.line, HanPathShapes.control)
                        .selectable(selected = selected, role = Role.RadioButton, onClick = { onPick(lv) })
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Sticker(levelSticker(lv), size = 36.dp)
                    Text(levelName(lv), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
}

/** Khung một nhóm cài đặt: tiêu đề có hình, nội dung trong một thẻ phẳng. */
@Composable
private fun SettingsGroup(title: String, @DrawableRes sticker: Int, modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier) {
        SectionTitle(title, sticker = sticker)
        Spacer(Modifier.height(8.dp))
        NeoCard { content() }
    }
}

@Composable
private fun PersonalSection(prefs: UserPreferences, events: ProfileEvents, modifier: Modifier) {
    SettingsGroup(stringResource(R.string.profile_ca_nhan), R.drawable.st_hello, modifier) {
        // Ô nhập tên (Bài 5: TextField + KeyboardOptions). Lưu khi bấm Xong trên bàn phím hoặc rời ô.
        var name by rememberSaveable(prefs.displayName) { mutableStateOf(prefs.displayName) }
        val focus = LocalFocusManager.current
        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= MAX_NAME) name = it },
            label = { Text(stringResource(R.string.settings_name_label)) },
            placeholder = { Text(stringResource(R.string.settings_name_hint)) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_edit), contentDescription = null) },
            singleLine = true,
            shape = HanPathShapes.input,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { events.onDisplayName(name); focus.clearFocus() }),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { if (!it.isFocused && name != prefs.displayName) events.onDisplayName(name) }
        )
    }
}

@Composable
private fun StudySection(prefs: UserPreferences, events: ProfileEvents, modifier: Modifier) {
    SettingsGroup(stringResource(R.string.profile_hoc_tap), R.drawable.st_book, modifier) {
        Text(stringResource(R.string.progress_muc_tieu_moi_ngay), style = MaterialTheme.typography.titleMedium)
        var goal by remember(prefs.dailyGoal) { mutableFloatStateOf(prefs.dailyGoal.toFloat()) }
        Text(stringResource(R.string.progress_tu_moi, goal.roundToInt()), style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = goal,
            onValueChange = { goal = it },
            onValueChangeFinished = { events.onDailyGoal(goal.roundToInt()) },
            valueRange = 5f..50f,
            steps = 8
        )
        SwitchRow(stringResource(R.string.progress_hien_pinyin_tren_the_tu), prefs.showPinyin, events.onShowPinyin)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.progress_ky_nang_trong_phien_on), style = MaterialTheme.typography.titleMedium)
        Skill.entries.forEach { skill ->
            val checked = skill in prefs.reviewSkills
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(value = checked, role = Role.Checkbox, onValueChange = { events.onToggleSkill(skill, it) }),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = checked, onCheckedChange = null)
                Text(stringResource(skill.labelRes()), style = MaterialTheme.typography.bodyLarge)
            }
        }
        Text(stringResource(R.string.progress_luon_giu_it_nhat_mot), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun VoiceSection(state: ProgressUiState, events: ProfileEvents, modifier: Modifier) {
    SettingsGroup(stringResource(R.string.progress_giong_doc), R.drawable.st_listen, modifier) {
        // Giữ giá trị đang kéo ở local state, chỉ lưu khi thả tay để không ghi DataStore liên tục.
        var rate by remember(state.preferences.speechRate) { mutableFloatStateOf(state.preferences.speechRate) }
        Text(stringResource(R.string.progress_toc_do, (rate * 100).roundToInt()), style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = rate,
            onValueChange = { rate = it },
            onValueChangeFinished = { events.onSpeechRate(rate) },
            valueRange = 0.5f..1.2f,
            steps = 6
        )
        Text(
            when (state.voiceStatus) {
                SpeechPlayer.Status.READY -> stringResource(R.string.progress_giong_doc_tieng_trung_san)
                SpeechPlayer.Status.INITIALIZING -> stringResource(R.string.progress_dang_khoi_dong_giong_doc)
                SpeechPlayer.Status.MISSING_VOICE -> stringResource(R.string.progress_may_chua_co_giong_doc)
                SpeechPlayer.Status.UNAVAILABLE -> stringResource(R.string.progress_may_khong_co_dich_vu)
            },
            style = MaterialTheme.typography.bodySmall
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = events.onTestVoice) { Text(stringResource(R.string.progress_nghe_thu)) }
            TextButton(onClick = events.onOpenVoiceSettings) { Text(stringResource(R.string.progress_cai_dat_giong_doc)) }
        }
    }
}

@Composable
private fun ReminderSection(prefs: UserPreferences, events: ProfileEvents, notificationsAllowed: Boolean, modifier: Modifier) {
    SettingsGroup(stringResource(R.string.reminder_section), R.drawable.st_bell, modifier) {
        SwitchRow(stringResource(R.string.reminder_switch), prefs.reminderEnabled) { events.onReminder(it, prefs.reminderHour) }
        AnimatedVisibility(prefs.reminderEnabled) {
            Column {
                var hour by remember(prefs.reminderHour) { mutableFloatStateOf(prefs.reminderHour.toFloat()) }
                Text(stringResource(R.string.reminder_time, hour.roundToInt()), style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = hour,
                    onValueChange = { hour = it },
                    onValueChangeFinished = { events.onReminder(true, hour.roundToInt()) },
                    valueRange = 6f..22f,
                    steps = 15
                )
                Text(
                    stringResource(if (notificationsAllowed) R.string.reminder_hint else R.string.reminder_no_permission),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (notificationsAllowed) MaterialTheme.colorScheme.onSurfaceVariant else HanPathTheme.colors.badText
                )
            }
        }
    }
}

@Composable
private fun ThemeSection(prefs: UserPreferences, events: ProfileEvents, modifier: Modifier) {
    SettingsGroup(stringResource(R.string.progress_giao_dien), R.drawable.st_moon, modifier) {
        Column(Modifier.selectableGroup()) {
            ThemeMode.entries.forEach { mode ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(selected = prefs.themeMode == mode, role = Role.RadioButton, onClick = { events.onTheme(mode) }),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = prefs.themeMode == mode, onClick = null)
                    Text(stringResource(mode.labelRes()), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** Lưới 8 ảnh đại diện trong bảng trượt từ dưới lên; ảnh đang dùng có viền tím đậm. */
@Composable
private fun AvatarPicker(selected: String, onPick: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
        Text(stringResource(R.string.profile_chon_anh), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar.entries.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { av ->
                        val isSel = av.key == selected
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(HanPathShapes.card)
                                .border(if (isSel) 3.dp else 0.dp, if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent, HanPathShapes.card)
                                .selectable(selected = isSel, role = Role.RadioButton, onClick = { onPick(av.key) })
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AvatarImage(av.key, size = 64.dp, modifier = Modifier.aspectRatio(1f))
                            Spacer(Modifier.height(4.dp))
                            Text(stringResource(av.label), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Credits() {
    // Thông tin đồ án và nguồn dữ liệu: cần có nhưng ít khi đọc, nên gập lại.
    ExpandableSection(title = stringResource(R.string.progress_ve_ung_dung), key = "credits") {
        Text(
            stringResource(R.string.progress_hanpath_android_do_an_mon) +
                stringResource(R.string.progress_chuyen_tu_ban_web_hanpath),
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            stringResource(R.string.progress_du_lieu_complete_hsk_vocabulary) +
                stringResource(R.string.progress_thu_tu_net_hanzi_writer) +
                stringResource(R.string.progress_hsk_trainer_gpl_3_0),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private val previewProfileState = ProgressUiState(
    stats = ProgressStats(
        learnedWords = 120, totalReviews = 460, accuracy = 87, streak = 4, studyDays = 12,
        levels = listOf(LevelCardState(1, 500, 120), LevelCardState(2, 772, 15), LevelCardState(3, 953, 0))
    ),
    exams = listOf(ExamResultEntity(level = 1, setKey = "tong-hop", setTitle = "Đề tổng hợp", correct = 18, total = 20, takenAt = 0L)),
    bookmarkCount = 6,
    preferences = UserPreferences(displayName = "Đức Anh", avatar = "fox", targetLevel = 3, reminderEnabled = true),
    voiceStatus = SpeechPlayer.Status.READY
)

@HanPathPreviews
@Composable
internal fun ProfilePreview() {
    PreviewSurface { ProfileScreen(state = previewProfileState, onBack = {}, events = ProfileEvents()) }
}

@HanPathPreviews
@Composable
internal fun AvatarPickerPreview() {
    PreviewSurface { AvatarPicker(selected = "fox", onPick = {}) }
}
