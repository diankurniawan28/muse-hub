package id.dian.musehub.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import id.dian.musehub.ui.accounts.AccountListScreen
import id.dian.musehub.ui.history.ConversationHistoryScreen
import id.dian.musehub.ui.theme.MuseHubTheme
import id.dian.musehub.ui.webview.WebViewScreen
import id.dian.musehub.ui.webview.WebViewViewModel

object Routes {
    const val ACCOUNTS = "accounts"
    const val WEBVIEW_ADD = "webview/add"
    const val WEBVIEW_ACCOUNT = "webview/account/{accountId}"
    const val HISTORY = "history/{accountId}"
    fun webviewAccount(accountId: Long) = "webview/account/$accountId"
    fun history(accountId: Long) = "history/$accountId"
}

@Composable
fun MuseHubApp() {
    val navController = rememberNavController()
    MuseHubTheme {
        NavHost(navController = navController, startDestination = Routes.ACCOUNTS) {
            composable(Routes.ACCOUNTS) {
                AccountListScreen(
                    onAddAccount = { navController.navigate(Routes.WEBVIEW_ADD) },
                    onOpenAccount = { id -> navController.navigate(Routes.webviewAccount(id)) },
                    onOpenHistory = { id -> navController.navigate(Routes.history(id)) }
                )
            }
            composable(Routes.WEBVIEW_ADD) {
                WebViewScreen(
                    mode = WebViewViewModel.Mode.ADD,
                    accountId = null,
                    onBack = { navController.popBackStack() },
                    onLoginSuccess = {
                        navController.popBackStack(Routes.ACCOUNTS, false)
                    }
                )
            }
            composable(
                route = Routes.WEBVIEW_ACCOUNT,
                arguments = listOf(navArgument("accountId") { type = NavType.LongType })
            ) { entry ->
                val accountId = entry.arguments?.getLong("accountId") ?: WebViewViewModel.NO_ACCOUNT
                WebViewScreen(
                    mode = WebViewViewModel.Mode.SWITCH,
                    accountId = accountId,
                    onBack = { navController.popBackStack() },
                    onLoginSuccess = { }
                )
            }
            composable(
                route = Routes.HISTORY,
                arguments = listOf(navArgument("accountId") { type = NavType.LongType })
            ) { entry ->
                val accountId = entry.arguments?.getLong("accountId") ?: 0L
                ConversationHistoryScreen(
                    accountId = accountId,
                    onBack = { navController.popBackStack() },
                    onOpenConversation = { conversationId ->
                        navController.navigate(Routes.webviewAccount(accountId))
                    }
                )
            }
        }
    }
}
