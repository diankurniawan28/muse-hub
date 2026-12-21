package id.dian.musehub.ui.webview

import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import id.dian.musehub.data.WebDomains

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebViewScreen(
    mode: WebViewViewModel.Mode,
    accountId: Long?,
    onBack: () -> Unit,
    onLoginSuccess: (Long) -> Unit,
    viewModel: WebViewViewModel = viewModel()
) {
    val loginDetected by viewModel.loginDetected.collectAsState()
    var webView by remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(mode, accountId) {
        viewModel.start(mode, accountId)
    }

    LaunchedEffect(loginDetected) {
        loginDetected?.let { onLoginSuccess(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (mode == WebViewViewModel.Mode.ADD) "Login muse.ai" else "Muse.ai") },
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.onBackFromWebView()
                        onBack
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        AndroidView(
            modifier = Modifier.fillMaxSize().padding(padding),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            viewModel.onPageStarted(url)
                        }

                        override fun onPageFinished(view: WebView, url: String) {
                            super.onPageFinished(view, url)
                            viewModel.onPageFinished(url, view.title)
                        }
                    }
                    loadUrl(WebDomains.MUSE_URL)
                    webView = this
                }
            },
            update = { view -> webView = view },
            onRelease = { view ->
                viewModel.onBackFromWebView()
                view.stopLoading()
                view.destroy()
            }
        )
    }
}
