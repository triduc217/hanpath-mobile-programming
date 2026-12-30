package com.hust.hanpath.work

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.hust.hanpath.HanPathApplication
import com.hust.hanpath.MainActivity
import com.hust.hanpath.R
import kotlinx.coroutines.flow.first

/**
 * Việc chạy nền mỗi ngày một lần: nếu hôm nay chưa học thì gửi thông báo nhắc,
 * kèm số thẻ đang đến hạn ôn. Đã học rồi thì im lặng.
 */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as HanPathApplication).container
        val prefs = container.preferencesRepository.current()
        if (!prefs.reminderEnabled) return Result.success()

        val study = container.studyRepository
        val today = com.hust.hanpath.data.repository.Clock.System.today()
        val studiedToday = study.studyDays().first().any { it.day == today && (it.reviews > 0 || it.newWords > 0) }
        if (studiedToday) return Result.success()

        val due = study.dueCount(System.currentTimeMillis(), prefs.reviewSkills).first()
        showNotification(applicationContext, due)
        return Result.success()
    }

    companion object {
        const val NOTIFICATION_ID = 2026

        /** Nội dung thông báo: có thẻ đến hạn thì nói số thẻ, không thì rủ học bài mới. */
        fun message(context: Context, dueCount: Int): String =
            if (dueCount > 0) context.getString(R.string.reminder_text_due, dueCount)
            else context.getString(R.string.reminder_text_new)

        fun showNotification(context: Context, dueCount: Int) {
            // Từ Android 13 phải được người dùng cho phép mới gửi được thông báo.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return

            // Bấm vào thông báo thì mở app (Intent tường minh tới MainActivity).
            val open = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_book)
                .setContentTitle(context.getString(R.string.reminder_title))
                .setContentText(message(context, dueCount))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }
}
