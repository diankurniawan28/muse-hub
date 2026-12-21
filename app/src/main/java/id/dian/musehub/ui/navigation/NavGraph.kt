package id.dian.musehub.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.lifecycle.viewmodel.compose.viewModel
import id.dian.musehub.ui.accounts.AccountListScreen
import id.dian.musehub.ui.history.ConversationHistoryScreen
import id.dian.musehub.ui.tasks.TaskDetailScreen
import id.dian.musehub.ui.tasks.taskDetailFactory
import id.dian.musehub.ui.tasks.TaskListScreen
import id.dian.musehub.ui.tasks.TaskDetailViewModel
import id.dian.musehub.ui.tasks.TaskWebViewScreen
import id.dian.musehub.ui.settings.SettingsScreen
import id.dian.musehub.ui.theme.MuseHubTheme
import id.dian.musehub.ui.webview.WebViewScreen
import id.dian.musehub.ui.webview.WebViewViewModel

object Routes {
    const val ACCOUNTS = "accounts"
    const val WEBVIEW_ADD = "webview/add"
    const val WEBVIEW_ACCOUNT = "webview/account/{accountId}"
    const val HISTORY = "history/{accountId}"
    const val TASKS = "tasks"
    const val TASK_DETAIL = "task/{taskId}"
    const val TASK_WEBVIEW = "task/{taskId}/webview"
    const val RELOGIN = "relogin/{accountId}"
    const val SETTINGS = "settings"
    fun webviewAccount(accountId: Long) = "webview/account/$accountId"
    fun history(accountId: Long) = "history/$accountId"
    fun taskDetail(taskId: Long) = "task/$taskId"
    fun taskWebview(taskId: Long) = "task/$taskId/webview"
    fun relogin(accountId: Long) = "relogin/$accountId"
}
@Composable
fun MuseHubApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    MuseHubTheme {
        Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentRoute == Routes.ACCOUNTS,
                    onClick = {
                        navController.navigate(Routes.ACCOUNTS) { launchSingleTop = true; popUpTo(Routes.ACCOUNTS) { saveState = true } ; restoreState = true }
                    },
                    icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    label = { Text("Akun") }
                )
                NavigationBarItem(
                    selected = currentRoute == Routes.TASKS,
                    onClick = {
                        navController.navigate(Routes.TASKS) { launchSingleTop = true; popUpTo(Routes.ACCOUNTS) { saveState = true }; restoreState = true }
                    },
                    icon = { Icon(Icons.Filled.List, contentDescription = null) },
                    label = { Text("Tugas") }
                )
            }
        }
    ) { innerPadding ->
    NavHost(navController = navController, startDestination = Routes.ACCOUNTS, modifier = Modifier.padding(innerPadding)) {
            composable(Routes.ACCOUNTS) {
                AccountListScreen(
                    onAddAccount = { navController.navigate(Routes.WEBVIEW_ADD) },
                    onOpenAccount = { id -> navController.navigate(Routes.webviewAccount(id)) },
                    onOpenHistory = { id -> navController.navigate(Routes.history(id)) },
                    onReloginAccount = { id -> navController.navigate(Routes.relogin(id)) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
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
                route = Routes.RELOGIN,
                arguments = listOf(navArgument("accountId") { type = NavType.LongType })
            ) { entry ->
                val accountId = entry.arguments?.getLong("accountId") ?: WebViewViewModel.NO_ACCOUNT
                WebViewScreen(
                    mode = WebViewViewModel.Mode.RELOGIN,
                    accountId = accountId,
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
            composable(Routes.TASKS) {
                TaskListScreen(
                    onOpenTask = { id -> navController.navigate(Routes.taskDetail(id)) }
                )
            }
            composable(
                route = Routes.TASK_DETAIL,
                arguments = listOf(navArgument("taskId") { type = NavType.LongType })
            ) { entry ->
                val taskId = entry.arguments?.getLong("taskId") ?: 0L
                TaskDetailScreen(
                    taskId = taskId,
                    onBack = { navController.popBackStack() },
                    onOpenInWebView = { _, id -> navController.navigate(Routes.taskWebview(id)) }
                )
            }
            composable(
                route = Routes.TASK_WEBVIEW,
                arguments = listOf(navArgument("taskId") { type = NavType.LongType })
            ) { entry ->
                val taskId = entry.arguments?.getLong("taskId") ?: 0L
                val vm: TaskDetailViewModel = viewModel(
                    key = "task_$taskId",
                    factory = taskDetailFactory(taskId)
                )
                val task by vm.task.collectAsState()
                val currentTask = task
                if (currentTask != null && currentTask.targetAccountId != null) {
                    TaskWebViewScreen(
                        taskId = taskId,
                        accountId = currentTask.targetAccountId,
                        prompt = currentTask.prompt,
                        onBack = { navController.popBackStack() },
                        onMarkSent = { vm.markSent() }
                    )
                }
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
}
