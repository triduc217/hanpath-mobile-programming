package com.hust.hanpath.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Lớp cơ sở dữ liệu Room, dùng mẫu Singleton như trong Bài 9:
 * @Volatile để mọi luồng thấy giá trị mới nhất, synchronized để chỉ tạo một lần.
 */
@Database(
    entities = [
        WordEntity::class,
        SrsCardEntity::class,
        StudyDayEntity::class,
        LessonProgressEntity::class,
        UnitProgressEntity::class,
        ExamResultEntity::class,
        BookmarkEntity::class,
        StrokeCacheEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HanPathDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao
    abstract fun srsDao(): SrsDao
    abstract fun studyDayDao(): StudyDayDao
    abstract fun progressDao(): ProgressDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun strokeDao(): StrokeDao

    companion object {
        @Volatile
        private var Instance: HanPathDatabase? = null

        fun getDatabase(context: Context): HanPathDatabase =
            Instance ?: synchronized(this) {
                Instance ?: Room.databaseBuilder(context, HanPathDatabase::class.java, "hanpath.db")
                    .build()
                    .also { Instance = it }
            }
    }
}
