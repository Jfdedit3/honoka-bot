package bot.honoka.app.di

import android.content.Context
import bot.honoka.app.data.api.XaiClient
import bot.honoka.app.data.local.HonokaDatabase
import bot.honoka.app.data.settings.SettingsRepository
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

class AppContainer(context: Context) {
    val database: HonokaDatabase = HonokaDatabase.create(context)
    val settings: SettingsRepository = SettingsRepository(context)
    val client: XaiClient = XaiClient(
        http = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.MINUTES)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(0, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(true)
            .build(),
    )
}
