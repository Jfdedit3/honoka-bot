package bot.honoka.app.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import bot.honoka.app.ui.chat.ChatScreen
import bot.honoka.app.ui.chat.ChatViewModel
import bot.honoka.app.ui.settings.SettingsScreen
import bot.honoka.app.ui.settings.SettingsViewModel

@Composable
fun HonokaRoot() {
    val activity = LocalContext.current as ComponentActivity
    val nav = rememberNavController()
    val chatViewModel: ChatViewModel = viewModel(
        viewModelStoreOwner = activity,
        factory = ChatViewModel.Factory,
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        viewModelStoreOwner = activity,
        factory = SettingsViewModel.Factory,
    )
    val chatState by chatViewModel.uiState.collectAsState()
    val settingsState by settingsViewModel.state.collectAsState()

    NavHost(navController = nav, startDestination = "chat") {
        composable("chat") {
            ChatScreen(
                state = chatState,
                onDraftChange = chatViewModel::onDraftChange,
                onSend = chatViewModel::send,
                onStop = chatViewModel::stop,
                onRetry = chatViewModel::retry,
                onNewChat = chatViewModel::newChat,
                onOpenConversation = chatViewModel::openConversation,
                onDeleteConversation = chatViewModel::deleteConversation,
                onOpenSettings = { nav.navigate("settings") },
                events = chatViewModel.events,
            )
        }
        composable("settings") {
            SettingsScreen(
                state = settingsState,
                events = settingsViewModel.events,
                onKeyChange = settingsViewModel::onKeyChange,
                onSelectModel = settingsViewModel::onSelectModel,
                onCustomModel = settingsViewModel::onCustomModel,
                onSave = settingsViewModel::save,
                onClearKey = settingsViewModel::clearKey,
                onBack = { nav.popBackStack() },
            )
        }
    }
}
