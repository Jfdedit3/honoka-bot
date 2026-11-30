package bot.honoka.app

import android.app.Application
import bot.honoka.app.di.AppContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class HonokaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        val created = AppContainer(this)
        container = created
        // Open the database before the UI so an interrupted stream is settled first.
        runBlocking(Dispatchers.IO) {
            created.database.openHelper.writableDatabase
        }
    }
}
