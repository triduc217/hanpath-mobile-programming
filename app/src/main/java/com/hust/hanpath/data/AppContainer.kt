package com.hust.hanpath.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.hust.hanpath.data.content.AssetContentSource
import com.hust.hanpath.data.local.HanPathDatabase
import com.hust.hanpath.data.prefs.UserPreferencesRepository
import com.hust.hanpath.data.remote.StrokeApiService
import com.hust.hanpath.data.repository.AssetContentRepository
import com.hust.hanpath.data.repository.CachedStrokeRepository
import com.hust.hanpath.data.repository.ContentRepository
import com.hust.hanpath.data.repository.OfflineProgressRepository
import com.hust.hanpath.data.repository.OfflineStudyRepository
import com.hust.hanpath.data.repository.OfflineVocabularyRepository
import com.hust.hanpath.data.repository.ProgressRepository
import com.hust.hanpath.data.repository.StrokeRepository
import com.hust.hanpath.data.repository.StudyRepository
import com.hust.hanpath.data.repository.VocabularyRepository
import com.hust.hanpath.platform.SpeechPlayer
import com.hust.hanpath.data.remote.StrokeImages
import com.hust.hanpath.work.ReminderScheduler
import com.hust.hanpath.work.WorkManagerReminderScheduler
import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

/**
 * Dependency Injection thủ công (Bài 8): mọi phụ thuộc của app được tạo ở một chỗ.
 * ViewModel nhận repository qua constructor nên khi test chỉ cần truyền bản giả.
 */
interface AppContainer {
    val vocabularyRepository: VocabularyRepository
    val studyRepository: StudyRepository
    val progressRepository: ProgressRepository
    val contentRepository: ContentRepository
    val strokeRepository: StrokeRepository
    val preferencesRepository: UserPreferencesRepository
    val speechPlayer: SpeechPlayer
    /** Một OkHttpClient dùng chung cho Retrofit (dữ liệu nét) và Coil (ảnh). */
    val okHttpClient: OkHttpClient
    /** Lịch nhắc học hằng ngày (WorkManager). */
    val reminderScheduler: ReminderScheduler
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val appContext = context.applicationContext

    private val database: HanPathDatabase by lazy { HanPathDatabase.getDatabase(appContext) }

    private val moshi: Moshi = Moshi.Builder().build()

    override val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            // Gắn User-Agent riêng cho mọi request (Wikimedia từ chối User-Agent chung chung).
            .addInterceptor { chain ->
                chain.proceed(chain.request().newBuilder().header("User-Agent", StrokeImages.USER_AGENT).build())
            }
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(StrokeApiService.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    private val strokeApi: StrokeApiService by lazy { retrofit.create(StrokeApiService::class.java) }

    private val assetSource: AssetContentSource by lazy { AssetContentSource(appContext.assets, moshi) }

    override val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext.dataStore)
    }

    override val vocabularyRepository: VocabularyRepository by lazy {
        OfflineVocabularyRepository(database.wordDao(), assetSource, preferencesRepository)
    }

    override val studyRepository: StudyRepository by lazy {
        OfflineStudyRepository(database.srsDao(), database.studyDayDao())
    }

    override val progressRepository: ProgressRepository by lazy {
        OfflineProgressRepository(database.progressDao(), database.bookmarkDao())
    }

    override val contentRepository: ContentRepository by lazy { AssetContentRepository(assetSource) }

    override val strokeRepository: StrokeRepository by lazy {
        CachedStrokeRepository(strokeApi, database.strokeDao(), moshi)
    }

    override val reminderScheduler: ReminderScheduler by lazy { WorkManagerReminderScheduler(appContext) }

    override val speechPlayer: SpeechPlayer by lazy {
        SpeechPlayer(appContext) { file -> assetSource.hasAudio(file) }
    }
}
