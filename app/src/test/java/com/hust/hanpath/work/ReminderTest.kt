package com.hust.hanpath.work

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.hust.hanpath.HanPathApplication
import com.hust.hanpath.R
import com.hust.hanpath.data.remote.StrokeImages
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.util.Calendar
import java.util.TimeZone

/** Kiểm thử nhắc học (WorkManager + thông báo) và địa chỉ ảnh Coil, chạy bằng Robolectric. */
@RunWith(AndroidJUnit4::class)
class ReminderTest {
    private val hour = 60 * 60 * 1000L
    private val utc = { Calendar.getInstance(TimeZone.getTimeZone("UTC")) }
    /** 18/12/2026 10:00 giờ UTC. */
    private val tenAm = 1_797_588_000_000L

    @Test
    fun initialDelay_untilNextChosenHour() {
        assertEquals(10 * hour, ReminderScheduler.initialDelayMillis(tenAm, 20, utc()))
        // Giờ đã qua trong ngày thì hẹn sang ngày mai.
        assertEquals(23 * hour, ReminderScheduler.initialDelayMillis(tenAm, 9, utc()))
        assertEquals(24 * hour, ReminderScheduler.initialDelayMillis(tenAm, 10, utc()))
    }

    @Test
    fun strokeGifUrl_encodesChineseCharacter() {
        assertEquals(
            "https://commons.wikimedia.org/wiki/Special:FilePath/%E5%AD%A6-order.gif",
            StrokeImages.orderGifUrl("学")
        )
    }

    @Test
    fun worker_notifiesWhenReminderOnAndNotStudiedToday() = runTest {
        val app = ApplicationProvider.getApplicationContext<HanPathApplication>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        app.container.preferencesRepository.setReminder(enabled = true, hour = 20)

        val result = TestListenableWorkerBuilder<ReminderWorker>(app).build().doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        val posted = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications
        assertEquals(1, posted.size)
        assertEquals(app.getString(R.string.reminder_title), posted.single().extras.getString(Notification.EXTRA_TITLE))
        // Chưa có thẻ nào đến hạn nên lời nhắc rủ học bài mới.
        assertEquals(app.getString(R.string.reminder_text_new), posted.single().extras.getString(Notification.EXTRA_TEXT))
    }

    @Test
    fun worker_staysSilentWhenReminderOff() = runTest {
        val app = ApplicationProvider.getApplicationContext<HanPathApplication>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        app.container.preferencesRepository.setReminder(enabled = false, hour = 20)

        val result = TestListenableWorkerBuilder<ReminderWorker>(app).build().doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        assertTrue(shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.isEmpty())
    }
}
