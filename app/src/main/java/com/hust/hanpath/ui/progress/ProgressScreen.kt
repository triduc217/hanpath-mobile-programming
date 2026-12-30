package com.hust.hanpath.ui.progress

import com.hust.hanpath.ui.components.SkeletonPage
import com.hust.hanpath.ui.components.StickerBadge
import com.hust.hanpath.ui.components.Tag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import com.hust.hanpath.ui.profile.AvatarImage
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.hust.hanpath.ui.components.LevelBadge
import com.hust.hanpath.ui.components.Metric
import com.hust.hanpath.ui.components.NavRow
import com.hust.hanpath.ui.components.RowDivider
import com.hust.hanpath.ui.components.RowGroup
import com.hust.hanpath.ui.components.ScreenTitle
import com.hust.hanpath.ui.components.Sticker
import com.hust.hanpath.ui.components.StickerSize
import com.hust.hanpath.ui.components.WeekChart
import com.hust.hanpath.ui.components.rememberCountUp
import com.hust.hanpath.ui.components.skillSticker
import com.hust.hanpath.data.prefs.UserPreferences
import com.hust.hanpath.data.local.SkillCount
import com.hust.hanpath.ui.learn.LevelCardState
import com.hust.hanpath.ui.today.DayBar
import com.hust.hanpath.ui.preview.PreviewSurface
import com.hust.hanpath.ui.preview.HanPathPreviews
import com.hust.hanpath.ui.components.labelRes
import com.hust.hanpath.ui.components.levelName
import com.hust.hanpath.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hust.hanpath.domain.srs.Skill
import com.hust.hanpath.platform.SpeechPlayer
import com.hust.hanpath.ui.AppViewModelProvider
import com.hust.hanpath.ui.components.NeoCard
import com.hust.hanpath.ui.components.NeoProgressBar
import com.hust.hanpath.ui.components.SectionTitle
import com.hust.hanpath.ui.theme.HanPathTheme

@Composable
fun ProgressRoute(
    onOpenBookmarks: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenLearn: () -> Unit = {},
    viewModel: ProgressViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProgressScreen(state = state, events = ProgressEvents(onOpenBookmarks = onOpenBookmarks, onOpenProfile = onOpenProfile, onOpenLearn = onOpenLearn))
}

/** Sự kiện của màn Tiến độ. Cài đặt đã chuyển sang trang Hồ sơ (bản 1.6). */
data class ProgressEvents(
    val onOpenBookmarks: () -> Unit = {},
    val onOpenProfile: () -> Unit = {},
    val onOpenLearn: () -> Unit = {}
)

@Composable
fun ProgressScreen(state: ProgressUiState, events: ProgressEvents) {
    if (state.isLoading) {
        SkeletonPage(blocks = listOf(190.dp, 200.dp, 160.dp))
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val column = Modifier.widthIn(max = 640.dp).fillMaxWidth()
        val s = state.stats
        item {
            ScreenTitle(stringResource(R.string.progress_tien_do), modifier = column) {
                // Ảnh đại diện góc phải: mở trang Hồ sơ (thành tích + cài đặt), như các app quen thuộc.
                val label = stringResource(R.string.profile_mo_ho_so)
                AvatarImage(
                    state.preferences.avatar,
                    size = 44.dp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClickLabel = label, role = Role.Button, onClick = events.onOpenProfile)
                        .semantics { contentDescription = label }
                )
            }
        }
        // Một khung tổng quan: con số chính (số từ đã học) dẫn đầu, ba số phụ nằm chung một hàng.
        item {
            NeoCard(column) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Sticker(R.drawable.st_words, size = StickerSize.HERO)
                    Spacer(Modifier.width(12.dp))
                    val learned = rememberCountUp(s.learnedWords)
                    val learnedLabel = stringResource(R.string.common_tu_da_hoc)
                    Column(Modifier.clearAndSetSemantics { contentDescription = "$learnedLabel: ${s.learnedWords}" }) {
                        Text("$learned", style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"))
                        Text(stringResource(R.string.common_tu_da_hoc), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Metric(s.streak, stringResource(R.string.common_ngay_lien_tiep), Modifier.weight(1f), sticker = R.drawable.st_streak, stacked = true)
                    Metric(s.totalReviews, stringResource(R.string.progress_luot_tra_loi), Modifier.weight(1f), sticker = R.drawable.st_answers, stacked = true)
                    Metric(s.accuracy, stringResource(R.string.progress_tra_loi_dung), Modifier.weight(1f), sticker = R.drawable.st_accuracy, suffix = "%", stacked = true)
                }
            }
        }

        item { WeekChart(s.week, modifier = column, onEmptyAction = events.onOpenLearn) }

        if (s.levels.isNotEmpty()) item {
            Column(column) {
                SectionTitle(stringResource(R.string.progress_theo_cap))
                Spacer(Modifier.height(8.dp))
                RowGroup {
                    s.levels.forEachIndexed { i, lv ->
                        if (i > 0) RowDivider()
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            LevelBadge(lv.level)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                // Dòng 1: tên cấp (+ nhãn mục tiêu); dòng 2: thanh tiến độ + số từ. Không dồn ba thứ vào một hàng,
                                // để chữ 130% không đẩy số từ xuống hai dòng (audit 1.6).
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(levelName(lv.level), style = MaterialTheme.typography.titleMedium)
                                    if (lv.level == state.preferences.targetLevel) {
                                        Spacer(Modifier.width(8.dp))
                                        Tag(stringResource(R.string.progress_muc_tieu_ngan), background = HanPathTheme.colors.highlight)
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    NeoProgressBar(lv.progress, modifier = Modifier.weight(1f))
                                    Spacer(Modifier.width(10.dp))
                                    Text(stringResource(R.string.progress_x_tu, lv.learnedWords, lv.totalWords), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(column) {
                SectionTitle(stringResource(R.string.progress_theo_ky_nang))
                Spacer(Modifier.height(8.dp))
                RowGroup {
                    if (s.skills.isEmpty()) {
                        Text(stringResource(R.string.progress_chua_co_the_on_nao), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(16.dp))
                    }
                    s.skills.forEachIndexed { i, sk ->
                        val skill = Skill.fromKey(sk.skill)
                        if (i > 0) RowDivider()
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            StickerBadge(skillSticker(skill), size = 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(skill.labelRes()), style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                NeoProgressBar(
                                    if (sk.total == 0) 0f else sk.mature / sk.total.toFloat(),
                                    label = stringResource(R.string.progress_tren_the_thuoc, sk.mature, sk.total)
                                )
                                Text(stringResource(R.string.progress_x_the_thuoc_lau, sk.mature, sk.total), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        if (state.exams.isNotEmpty()) {
            item {
                Column(column) {
                    SectionTitle(stringResource(R.string.progress_luyen_de_gan_day))
                    Spacer(Modifier.height(8.dp))
                    RowGroup {
                        state.exams.forEachIndexed { i, e ->
                            if (i > 0) RowDivider()
                            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${levelName(e.level)} · ${e.setTitle}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text(stringResource(R.string.common_x_tren_y, e.correct, e.total), style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"))
                            }
                        }
                    }
                }
            }
        }

        item {
            RowGroup(column) {
                NavRow(
                    title = stringResource(R.string.common_so_tay_tu),
                    subtitle = stringResource(R.string.progress_tu_da_luu, state.bookmarkCount),
                    onClick = events.onOpenBookmarks,
                    leading = { StickerBadge(R.drawable.st_book, size = 40.dp) }
                )
            }
        }

        item {
            RowGroup(column) {
                NavRow(
                    title = stringResource(R.string.profile_shortcut),
                    subtitle = stringResource(R.string.profile_shortcut_sub),
                    onClick = events.onOpenProfile,
                    leading = { StickerBadge(R.drawable.st_gear, size = 40.dp) }
                )
            }
        }
    }
}

@HanPathPreviews
@Composable
internal fun ProgressPreview() {
    PreviewSurface {
        ProgressScreen(
            state = ProgressUiState(
                stats = ProgressStats(
                    learnedWords = 120, totalReviews = 860, accuracy = 87, streak = 4, studyDays = 12,
                    week = (0 until 7).map { i -> DayBar(day = 4L + i, count = 5 + i * 3, isToday = i == 6) },
                    levels = listOf(LevelCardState(1, 500, 120), LevelCardState(2, 772, 15)),
                    skills = listOf(SkillCount("read", 120, 40), SkillCount("listen", 120, 22))
                ),
                bookmarkCount = 6,
                preferences = UserPreferences(avatar = "owl", targetLevel = 2),
                voiceStatus = SpeechPlayer.Status.READY
            ),
            events = ProgressEvents()
        )
    }
}

/** Người mới: biểu đồ tuần thay bằng một câu và nút "Vào học" (review 1.7). */
@HanPathPreviews
@Composable
internal fun ProgressEmptyPreview() {
    PreviewSurface {
        ProgressScreen(
            state = ProgressUiState(
                stats = ProgressStats(
                    week = (0 until 7).map { i -> DayBar(day = 4L + i, count = 0, isToday = i == 6) },
                    levels = listOf(LevelCardState(1, 506, 0), LevelCardState(2, 772, 0))
                ),
                voiceStatus = SpeechPlayer.Status.READY
            ),
            events = ProgressEvents()
        )
    }
}
