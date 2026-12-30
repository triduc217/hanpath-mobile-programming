package com.hust.hanpath.ui.today

import com.hust.hanpath.ui.components.SkeletonPage
import com.hust.hanpath.ui.components.VocabImageSize
import com.hust.hanpath.ui.components.VocabImage
import com.hust.hanpath.ui.components.StickerBadge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hust.hanpath.R
import com.hust.hanpath.domain.curriculum.Curriculum
import com.hust.hanpath.domain.model.Word
import com.hust.hanpath.ui.AppViewModelProvider
import com.hust.hanpath.ui.components.Entrance
import com.hust.hanpath.ui.components.MascotBubble
import com.hust.hanpath.ui.components.MascotPose
import com.hust.hanpath.ui.components.Metric
import com.hust.hanpath.ui.components.NavRow
import com.hust.hanpath.ui.components.NeoButton
import com.hust.hanpath.ui.components.NeoCard
import com.hust.hanpath.ui.components.NeoProgressBar
import com.hust.hanpath.ui.components.RowDivider
import com.hust.hanpath.ui.components.RowGroup
import com.hust.hanpath.ui.components.SectionTitle
import com.hust.hanpath.ui.components.SpeakButton
import com.hust.hanpath.ui.components.Sticker
import com.hust.hanpath.ui.components.StickerSize
import com.hust.hanpath.ui.components.Tag
import com.hust.hanpath.ui.components.levelName
import com.hust.hanpath.ui.components.rememberEntranceState
import com.hust.hanpath.ui.components.unitSticker
import com.hust.hanpath.ui.preview.HanPathPreviews
import com.hust.hanpath.ui.preview.PreviewData
import com.hust.hanpath.ui.preview.PreviewSurface
import com.hust.hanpath.ui.theme.HanPathTheme
import com.hust.hanpath.ui.theme.HanziStyle

/** Lối tắt trên màn Hôm nay; [icon] là hình dán st_*. */
data class QuickLink(val title: String, val subtitle: String, val icon: Int, val onClick: () -> Unit)

/** Màn hình có trạng thái (stateful): lấy dữ liệu từ ViewModel rồi chuyển xuống bản không trạng thái. */
@Composable
fun TodayRoute(
    onOpenReview: () -> Unit,
    onOpenUnit: (Int) -> Unit,
    onOpenLesson: (Int, Int) -> Unit,
    onOpenPractice: () -> Unit,
    onOpenLookup: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenWord: (String) -> Unit,
    onOpenProfile: () -> Unit = {},
    viewModel: TodayViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    // Mỗi lần màn hình quay lại foreground (onResume) thì tính lại số thẻ đến hạn.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TodayScreen(
        state = state,
        onOpenReview = onOpenReview,
        onOpenNext = {
            when (val n = state.nextStep) {
                is NextStep.Course -> onOpenUnit(n.unit)
                is NextStep.Lesson -> onOpenLesson(n.level, n.index)
            }
        },
        onOpenLesson = { onOpenLesson(state.nextLesson.level, state.nextLesson.index) },
        onOpenWord = onOpenWord,
        quickLinks = listOf(
            QuickLink(stringResource(R.string.common_luyen_de), stringResource(R.string.today_nghe_doc_viet_theo_dang), R.drawable.st_exam, onOpenPractice),
            QuickLink(stringResource(R.string.today_tra_tu), stringResource(R.string.today_chu_han_pinyin_hoac_tieng), R.drawable.st_book, onOpenLookup),
            QuickLink(stringResource(R.string.today_so_tay), stringResource(R.string.today_tu_ban_da_danh_dau), R.drawable.st_words, onOpenBookmarks),
            QuickLink(stringResource(R.string.profile_shortcut), stringResource(R.string.profile_shortcut_sub), R.drawable.st_gear, onOpenProfile)
        )
    )
}

/** Lời chào của Bao theo buổi, có gọi tên nếu người học đã đặt. */
@Composable
private fun greeting(state: TodayUiState): String {
    val base = stringResource(
        when (state.partOfDay) {
            PartOfDay.MORNING -> R.string.greeting_morning
            PartOfDay.NOON -> R.string.greeting_noon
            PartOfDay.AFTERNOON -> R.string.greeting_afternoon
            PartOfDay.EVENING -> R.string.greeting_evening
            PartOfDay.NIGHT -> R.string.greeting_night
        }
    )
    return if (state.userName.isBlank()) base else stringResource(R.string.greeting_with_name, base, state.userName)
}

/**
 * Màn hình không trạng thái (stateless): chỉ nhận state và callback nên dễ @Preview và test (Bài 5).
 *
 * Thứ tự đọc từ trên xuống theo mức ưu tiên: lời chào → việc cần làm ngay (một nút cam duy nhất)
 * → tiến độ hôm nay → từ của hôm nay → lối tắt. Một cột, rộng tối đa 640dp để máy tính bảng vẫn dễ đọc.
 */
@Composable
fun TodayScreen(
    state: TodayUiState,
    onOpenReview: () -> Unit,
    onOpenNext: () -> Unit,
    onOpenLesson: () -> Unit,
    quickLinks: List<QuickLink>,
    modifier: Modifier = Modifier,
    onOpenWord: (String) -> Unit = {}
) {
    // Chưa đọc xong số liệu: khung chờ cùng bố cục, không để "0 ngày liên tiếp" chớp lên rồi nhảy (review 1.7).
    if (state.isLoading) {
        SkeletonPage(modifier, blocks = listOf(176.dp, 168.dp, 120.dp))
        return
    }
    val entrance = rememberEntranceState()
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val column = Modifier.widthIn(max = 640.dp).fillMaxWidth()
        item(key = "hello") {
            Entrance(entrance, "hello", 0) {
                MascotBubble(MascotPose.WAVE, greeting(state), modifier = column, idle = true, mascotSize = 96.dp) {
                    Text(
                        if (state.dueCount > 0) stringResource(R.string.today_co_x_the_can_on, state.dueCount)
                        else stringResource(R.string.today_hom_nay_hoc_gi),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item(key = "focus") {
            Entrance(entrance, "focus", 1) { FocusCard(state, onOpenReview, onOpenNext, column) }
        }
        item(key = "today") {
            Entrance(entrance, "today", 2) { TodayCard(state, onOpenLesson, column) }
        }
        state.wordOfDay?.let { word ->
            item(key = "word") {
                Entrance(entrance, "word", 3) { WordOfDayCard(word, onOpenWord, column) }
            }
        }
        item(key = "links") {
            Column(column) {
                SectionTitle(stringResource(R.string.today_loi_tat))
                Spacer(Modifier.height(8.dp))
                RowGroup {
                    quickLinks.forEachIndexed { i, link ->
                        if (i > 0) RowDivider()
                        NavRow(
                            title = link.title,
                            subtitle = link.subtitle,
                            onClick = link.onClick,
                            leading = { StickerBadge(link.icon, size = 40.dp) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Việc nên làm ngay: có thẻ đến hạn thì ôn, không thì học bài tiếp theo.
 * Tiêu đề là chính hành động (không có dòng nhãn nhỏ phía trên); nút cam duy nhất của màn hình.
 */
@Composable
private fun FocusCard(state: TodayUiState, onOpenReview: () -> Unit, onOpenNext: () -> Unit, modifier: Modifier) {
    val ink = MaterialTheme.colorScheme.onPrimaryContainer
    val review = state.dueCount > 0
    val sticker = when {
        review -> R.drawable.st_due
        else -> when (val n = state.nextStep) {
            is NextStep.Course -> unitSticker(n.unit)
            is NextStep.Lesson -> R.drawable.st_words
        }
    }
    val title = when {
        review -> stringResource(R.string.today_on_x_the, state.dueCount)
        else -> when (val n = state.nextStep) {
            is NextStep.Course -> stringResource(R.string.common_bai_x, n.unit, n.title)
            is NextStep.Lesson -> stringResource(R.string.today_tu_vung_hsk_bai, n.level, n.index + 1)
        }
    }
    NeoCard(modifier = modifier, background = MaterialTheme.colorScheme.primaryContainer) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Sticker(sticker, size = StickerSize.HERO)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = ink)
                Text(
                    stringResource(
                        when {
                            review -> R.string.today_on_dung_luc_giup_nho
                            !state.nextStarted && state.learnedWords == 0 -> R.string.today_bai_mo_dau
                            else -> R.string.today_khong_co_the_nao_den
                        }
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ink
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        // Cùng một việc thì cùng một tên với trang HSK: bài chưa mở là "Bắt đầu bài …" (review 1.7).
        val startNumber = when (val n = state.nextStep) {
            is NextStep.Course -> n.unit
            is NextStep.Lesson -> n.index + 1
        }
        NeoButton(
            when {
                review -> stringResource(R.string.today_bat_dau_on)
                state.nextStarted -> stringResource(R.string.today_hoc_tiep)
                else -> stringResource(R.string.today_bat_dau_bai, startNumber)
            },
            if (review) onOpenReview else onOpenNext,
            icon = R.drawable.ic_play,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Tiến độ hôm nay trong một khung: mục tiêu từ mới (thanh tiến độ) ở trên, hai số phụ ở dưới,
 * cuối cùng là dòng dẫn sang bài từ vựng tiếp theo. Không chia thành nhiều ô số bằng nhau.
 */
@Composable
private fun TodayCard(state: TodayUiState, onOpenLesson: () -> Unit, modifier: Modifier) {
    val done = state.todayNewWords >= state.dailyGoal
    RowGroup(modifier) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StickerBadge(if (done) R.drawable.st_trophy else R.drawable.st_goal, size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.today_muc_tieu_tu_moi_hom), style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (done) stringResource(R.string.today_goal_done) else stringResource(R.string.today_goal_left, state.dailyGoal - state.todayNewWords),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    stringResource(R.string.common_x_tren_y, state.todayNewWords, state.dailyGoal),
                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
                )
            }
            Spacer(Modifier.height(12.dp))
            NeoProgressBar(
                progress = state.todayNewWords / state.dailyGoal.toFloat(),
                label = stringResource(R.string.today_tren_tu, state.todayNewWords, state.dailyGoal)
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Metric(state.streak, stringResource(R.string.common_ngay_lien_tiep), Modifier.weight(1f), sticker = R.drawable.st_streak)
                Metric(state.todayReviews, stringResource(R.string.today_luot_on_hom_nay), Modifier.weight(1f), sticker = R.drawable.st_reviewed)
            }
        }
        // Thẻ trên đã dẫn tới chính bài từ vựng này thì không lặp lối vào thứ hai (review 1.7).
        // Còn khi thẻ trên là bài giáo trình, dòng này ghi rõ "Từ vựng HSK …" để không nhầm hai loại "bài".
        if (state.nextStep !is NextStep.Lesson || state.dueCount > 0) {
            RowDivider(Modifier.padding(end = 16.dp))
            NavRow(
                title = stringResource(R.string.today_tu_vung_hsk_bai, state.nextLesson.level, state.nextLesson.index + 1),
                onClick = onOpenLesson,
                onClickLabel = stringResource(R.string.today_hoc_bai_tu_vung_tiep)
            )
        }
    }
}

/** Từ của hôm nay: bấm để mở chi tiết, có nút nghe. */
@Composable
private fun WordOfDayCard(word: Word, onOpenWord: (String) -> Unit, modifier: Modifier) {
    NeoCard(
        modifier = modifier,
        onClick = { onOpenWord(word.id) },
        onClickLabel = stringResource(R.string.common_xem_chi_tiet, word.hanzi),
        background = HanPathTheme.colors.accentSoft
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Sticker(R.drawable.st_lantern, size = StickerSize.SECTION)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.today_word_of_day), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Tag(levelName(word.level), background = MaterialTheme.colorScheme.surface)
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(word.hanzi, style = HanziStyle.large, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(word.pinyin, style = MaterialTheme.typography.titleMedium)
                Text(word.shortMeaning, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
            }
            VocabImage(word.id, 56.dp, framed = false)
            SpeakButton(word.hanzi)
        }
    }
}

@HanPathPreviews
@Composable
internal fun TodayPreview() {
    PreviewSurface {
        TodayScreen(
            state = TodayUiState(
                isLoading = false, dueCount = 12, streak = 4, learnedWords = 120, todayReviews = 30,
                todayNewWords = 9, userName = "Đức Anh", partOfDay = PartOfDay.EVENING,
                week = (0 until 7).map { i -> DayBar(day = 4L + i, count = i * 7, isToday = i == 6) },
                nextStep = NextStep.Course(2, Curriculum.UNIT_INFO.getValue(2).chuDe),
                wordOfDay = PreviewData.student
            ),
            onOpenReview = {}, onOpenNext = {}, onOpenLesson = {},
            quickLinks = listOf(
                QuickLink(stringResource(R.string.common_luyen_de), stringResource(R.string.today_nghe_doc_viet_theo_dang), R.drawable.st_exam) {},
                QuickLink(stringResource(R.string.today_tra_tu), stringResource(R.string.today_chu_han_pinyin_hoac_tieng), R.drawable.st_book) {}
            )
        )
    }
}

/** Người mới mở app lần đầu: nút chính ghi "Bắt đầu bài 1", không có lối vào thứ hai trùng bài (review 1.7). */
@HanPathPreviews
@Composable
internal fun TodayNewUserPreview() {
    PreviewSurface {
        TodayScreen(
            state = TodayUiState(isLoading = false),
            onOpenReview = {}, onOpenNext = {}, onOpenLesson = {},
            quickLinks = emptyList()
        )
    }
}
