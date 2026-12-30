package com.hust.hanpath

import android.content.Context
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.hust.hanpath.work.ReminderScheduler
import com.hust.hanpath.work.WorkManagerReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Kiểm thử lịch nhắc học bằng WorkManager (work-testing).
 * Chạy được cả trên máy tính (Robolectric) lẫn trên điện thoại.
 */
@RunWith(AndroidJUnit4::class)
class ReminderSchedulingTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        val config = Configuration.Builder()
            .setMinimumLoggingLevel(Log.DEBUG)
            .setExecutor(SynchronousExecutor())
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
    }

    private fun reminderWork(): List<WorkInfo> =
        WorkManager.getInstance(context).getWorkInfosForUniqueWork(ReminderScheduler.WORK_NAME).get()

    @Test
    fun schedule_twice_keepsOnlyOneDailyWork() {
        val scheduler = WorkManagerReminderScheduler(context)
        scheduler.schedule(20)
        scheduler.schedule(7) // đổi giờ: thay lịch cũ, không tạo thêm

        val work = reminderWork()
        assertEquals(1, work.size)
        assertEquals(WorkInfo.State.ENQUEUED, work.single().state)
        assertEquals(24 * 60 * 60 * 1000L, work.single().periodicityInfo?.repeatIntervalMillis)
    }

    @Test
    fun cancel_stopsTheReminder() {
        val scheduler = WorkManagerReminderScheduler(context)
        scheduler.schedule(20)
        scheduler.cancel()

        assertEquals(WorkInfo.State.CANCELLED, reminderWork().single().state)
    }
}
