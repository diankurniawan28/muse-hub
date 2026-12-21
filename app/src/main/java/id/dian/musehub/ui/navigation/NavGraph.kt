package id.dian.musehub.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import id.dian.musehub.ui.accounts.AccountListScreen
import id.dian.musehub.ui.theme.MuseHubTheme
import id.dian.musehub.ui.webview.WebViewScreen

object Routes {
    const val ACCOUNTS = "accounts"
    const val WEBVIEW = "webview"
}

@Composable
fun MuseHubApp() {
    val navController = rememberNavController()
    MuseHubTheme {
        NavHost(navController = navController, startDestination = Routes.ACCOUNTS) {
            composable(Routes.ACCOUNTS) {
                AccountListScreen(
                    onAddAccount = { navController.navigate(Routes.WEBVIEW) }
                )
            }
            composable(Routes.WEBVIEW) {
                WebViewScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
