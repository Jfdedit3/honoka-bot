package bot.honoka.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import bot.honoka.app.ui.HonokaRoot
import bot.honoka.app.ui.theme.HonokaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            HonokaTheme {
                HonokaRoot()
            }
        }
    }
}
