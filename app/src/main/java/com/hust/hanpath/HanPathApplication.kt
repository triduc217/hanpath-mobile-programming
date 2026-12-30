package com.hust.hanpath

import android.app.Application
import android.os.Build
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.hust.hanpath.data.AppContainer
import com.hust.hanpath.data.DefaultAppContainer
import com.hust.hanpath.work.ReminderScheduler

/**
 * Lớp Application giữ AppContainer cho toàn app (khai báo trong AndroidManifest.xml).
 * Đồng thời cấu hình Coil (Bài 8): một ImageLoader dùng chung, đọc được ảnh GIF động.
 */
class HanPathApplication : Application(), SingletonImageLoader.Factory {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
        ReminderScheduler.createChannel(this)
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { container.okHttpClient }))
                // Android 9+ có bộ giải mã ảnh động sẵn; máy cũ hơn dùng bộ giải mã GIF của Coil.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) add(AnimatedImageDecoder.Factory())
                else add(GifDecoder.Factory())
            }
            .crossfade(true)
            .build()
}
