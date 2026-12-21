package id.dian.musehub.ui.webview

import android.app.Application
import android.graphics.Bitmap
import android.webkit.CookieManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.dian.musehub.data.Account
import id.dian.musehub.data.AccountRepository
import id.dian.musehub.data.MuseHubDatabase
import id.dian.musehub.data.SessionCookieStore
import id.dian.musehub.data.WebDomains
import id.dian.musehub.data.AndroidKeystoreCipher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class WebViewViewModel(application: Application) : AndroidViewModel(application) {

    private val cookieManager = CookieManager.getInstance()
    private val cookieStore = SessionCookieStore(
        directory = File(application.filesDir, "sessions"),
        cipher = AndroidKeystoreCipher()
    )
    private val repository = AccountRepository(
        dao = MuseHubDatabase.get(application).accountDao(),
        cookieStore = cookieStore
    )

    private val _loginDetected = MutableStateFlow<Long?>(null)
    val loginDetected: StateFlow<Long?> = _loginDetected.asStateFlow()

    private var activeAccountId: Long? = null

    fun start(mode: Mode, accountId: Long?) {
        when (mode) {
            Mode.ADD -> {
                clearBrowserCookies()
                cookieManager.setAcceptCookie(true)
                cookieManager.setAcceptThirdPartyCookies(null, true)
            }
            Mode.SWITCH -> accountId?.let { restoreSession(it) }
        }
    }

    fun onPageStarted(url: String) = Unit

    fun onPageFinished(url: String) {
        if (!url.contains(WebDomains.MUSE)) return
        val cookies = cookieManager.getCookie(url) ?: return
        val hasSession = cookies.split(";").any {
            it.trim().startsWith("${WebDomains.SESSION_COOKIE}=")
        }
        if (!hasSession) return

        if (activeAccountId != null) {
            persistActiveSession()
            return
        }
        if (_loginDetected.value == null) {
            viewModelScope.launch {
                val account = repository.add(label = defaultLabel())
                persistCookies(account.id)
                repository.touch(account.id)
                _loginDetected.value = account.id
            }
        }
    }

    fun onBackFromWebView() {
        persistActiveSession()
    }

    fun rename(accountId: Long, label: String) {
        viewModelScope.launch { repository.rename(accountId, label) }
    }

    private fun persistActiveSession() {
        val id = activeAccountId ?: return
        viewModelScope.launch {
            persistCookies(id)
            repository.touch(id)
        }
    }

    private suspend fun persistCookies(accountId: Long) {
        val byDomain = mutableMapOf<String, Map<String, String>>()
        for (domain in WebDomains.COOKIE_DOMAINS) {
            val raw = cookieManager.getCookie("https://$domain") ?: continue
            val map = raw.split(";")
                .mapNotNull {
                    val idx = it.indexOf('=')
                    if (idx <= 0) null else it.substring(0, idx).trim() to it.substring(idx + 1)
                }
                .toMap()
            if (map.isNotEmpty()) byDomain[domain] = map
        }
        cookieStore.save(accountId, byDomain)
    }

    private fun restoreSession(accountId: Long) {
        clearBrowserCookies()
        activeAccountId = accountId
        val saved = cookieStore.load(accountId)
        for ((domain, cookies) in saved) {
            for ((name, value) in cookies) {
                cookieManager.setCookie("https://$domain", "$name=$value; Path=/; Secure")
            }
        }
        cookieManager.flush()
    }

    private fun clearBrowserCookies() {
        val manager = cookieManager
        for (domain in WebDomains.COOKIE_DOMAINS + WebDomains.META_LOGIN_DOMAINS) {
            manager.setCookie("https://$domain", "")
            manager.setCookie("https://.$domain", "")
        }
        manager.removeSessionCookies(null)
        manager.removeAllCookies(null)
        manager.flush()
        activeAccountId = null
    }

    private fun defaultLabel(): String {
        val count = _loginDetected.value ?: 0
        return "Akun ${count + 1}"
    }

    enum class Mode { ADD, SWITCH }

    companion object {
        const val NO_ACCOUNT = -1L
    }
}
