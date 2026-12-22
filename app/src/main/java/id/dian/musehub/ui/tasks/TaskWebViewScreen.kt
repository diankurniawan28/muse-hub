package id.dian.musehub.ui.tasks

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import id.dian.musehub.data.WebDomains

/**
 * WebView untuk satu tugas: sesi akun dipulihkan, prompt sudah di clipboard,
 * dan tombol "Tempel" menyuntik teks ke input yang difokuskan user via JavaScript.
 * Tidak ada pengiriman otomatis: user menekan tombol kirim di muse.ai sendiri.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskWebViewScreen(
    taskId: Long,
    accountId: Long?,
    prompt: String?,
    onBack: () -> Unit,
    onMarkSent: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    var pasted by remember { mutableStateOf(false) }

    LaunchedEffect(accountId) {
        if (accountId == null) return@LaunchedEffect
        // Sesi dipulihkan langsung lewat SessionCookieStore + CookieManager (sama seperti M1).
        val cookieManager = CookieManager.getInstance()
        val store = id.dian.musehub.data.SessionCookieStore(
            directory = java.io.File(context.filesDir, "sessions"),
            cipher = id.dian.musehub.data.AndroidKeystoreCipher()
        )
        cookieManager.removeAllCookies(null)
        cookieManager.flush()
        val saved = store.load(accountId)
        for ((domain, cookies) in saved) {
            for ((name, value) in cookies) {
                cookieManager.setCookie("https://$domain", "$name=$value; Path=/; Secure")
            }
        }
        cookieManager.flush()
    }

    LaunchedEffect(prompt) {
        if (prompt == null) return@LaunchedEffect
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("prompt", prompt))
    }

    fun pasteIntoFocusedInput() {
        val text = prompt ?: return
        val js = """
            (function() {
                var el = document.activeElement;
                if (!el) return 'no-focus';
                if (el.isContentEditable) {
                    el.focus();
                    document.execCommand('insertText', false, ${jsString(text)});
                    return 'ok';
                }
                if (el.tagName === 'TEXTAREA' || el.tagName === 'INPUT') {
                    var setter = Object.getOwnPropertyDescriptor(
                        el.tagName === 'TEXTAREA'
                            ? window.HTMLTextAreaElement.prototype
                            : window.HTMLInputElement.prototype,
                        'value'
                    ).set;
                    setter.call(el, ${jsString(text)});
                    el.dispatchEvent(new Event('input', { bubbles: true }));
                    return 'ok';
                }
                return 'not-input';
            })();
        """.trimIndent()
        webView?.evaluateJavascript(js, null)
        pasted = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tugas #$taskId") },
                navigationIcon = {
                    IconButton(onClick = {
                        onMarkSent()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Button(onClick = { pasteIntoFocusedInput() }) {
                    Text(if (pasted) "Tempel lagi" else "Tempel")
                }
                Button(onClick = {
                    onMarkSent()
                    onBack
                }) { Text("Sudah dikirim") }
            }
        }
    ) { padding ->
        if (accountId == null || prompt == null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
            ) {
                Text("Akun tugas belum ditentukan")
            }
        } else {
            AndroidView(
                modifier = Modifier.fillMaxSize().padding(padding),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                            }

                            override fun onPageFinished(view: WebView, url: String) {
                                super.onPageFinished(view, url)
                            }
                        }
                        loadUrl(WebDomains.MUSE_URL)
                        webView = this
                    }
                },
                update = { view -> webView = view },
                onRelease = { view ->
                    view.stopLoading()
                    view.destroy()
                }
            )
        }
    }
}

private fun jsString(value: String): String =
    "\"" + value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\t", "\\t") + "\""
