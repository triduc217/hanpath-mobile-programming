package com.hust.hanpath.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.hust.hanpath.R
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Đặt / huỷ lịch nhắc học. Là interface để ViewModel không phụ thuộc trực tiếp WorkManager,
 * nhờ vậy unit test truyền được bản giả (giống cách làm repository ở Bài 8).
 */
interface ReminderScheduler {
    fun schedule(hour: Int)
    fun cancel()

    companion object {
        const val CHANNEL_ID = "study_reminder"
        const val WORK_NAME = "daily_study_reminder"

        /** Kênh thông báo (bắt buộc từ Android 8). Tạo nhiều lần cũng không sao. */
        fun createChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = context.getString(R.string.reminder_channel_description) }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        /**
         * Số mili giây từ [now] đến lần [hour]:00 kế tiếp theo giờ máy.
         * Hàm thuần (không cần Android) nên unit test được.
         */
        fun initialDelayMillis(now: Long, hour: Int, calendar: Calendar = Calendar.getInstance()): Long {
            calendar.timeInMillis = now
            calendar.set(Calendar.HOUR_OF_DAY, hour)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            if (calendar.timeInMillis <= now) calendar.add(Calendar.DAY_OF_YEAR, 1)
            return calendar.timeInMillis - now
        }
    }
}

/**
 * Lịch nhắc bằng WorkManager: việc định kỳ 24 giờ, chạy lần đầu vào đúng giờ đã chọn.
 * WorkManager lưu lịch trong cơ sở dữ liệu riêng nên vẫn chạy sau khi tắt app hay khởi động lại máy.
 */
class WorkManagerReminderScheduler(
    context: Context,
    private val now: () -> Long = { System.currentTimeMillis() }
) : ReminderScheduler {
    private val workManager = WorkManager.getInstance(context.applicationContext)

    override fun schedule(hour: Int) {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(ReminderScheduler.initialDelayMillis(now(), hour), TimeUnit.MILLISECONDS)
            .addTag(ReminderScheduler.WORK_NAME)
            .build()
        // UPDATE: đổi giờ thì thay lịch cũ, không tạo thêm việc trùng.
        workManager.enqueueUniquePeriodicWork(ReminderScheduler.WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    override fun cancel() {
        workManager.cancelUniqueWork(ReminderScheduler.WORK_NAME)
    }
}
