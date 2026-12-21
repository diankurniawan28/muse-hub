package id.dian.musehub.ui.webview

import android.app.Application
import android.graphics.Bitmap
import android.webkit.CookieManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.dian.musehub.data.Account
import id.dian.musehub.data.AccountRepository
import id.dian.musehub.data.ConversationRepository
import id.dian.musehub.data.MuseHubDatabase
import id.dian.musehub.data.SessionCookieStore
import id.dian.musehub.data.WebDomains
import id.dian.musehub.data.AndroidKeystoreCipher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.net.URI

class WebViewViewModel(application: Application) : AndroidViewModel(application) {

    private val cookieManager = CookieManager.getInstance()
    private val cookieStore = SessionCookieStore(
        directory = File(application.filesDir, "sessions"),
        cipher = AndroidKeystoreCipher()
    )
    private val repository = AccountRepository(
        dao = MuseHubDatabase.get(application).accountDao(),
        cookieStore = cookieStore,
        conversationDao = MuseHubDatabase.get(application).conversationDao()
    )
    private val conversationRepository = ConversationRepository(
        dao = MuseHubDatabase.get(application).conversationDao()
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
            Mode.RELOGIN -> {
                // Login ulang untuk akun yang sudah ada: cookie browser dibuang,
                // file sesi lama akan ditimpa saat login baru terdeteksi.
                activeAccountId = accountId
                clearBrowserCookies(keepAccount = true)
                cookieManager.setAcceptCookie(true)
                cookieManager.setAcceptThirdPartyCookies(null, true)
            }
            Mode.SWITCH -> accountId?.let { restoreSession(it) }
        }
    }

    fun onPageStarted(url: String) = Unit

    fun onPageFinished(url: String, title: String?) {
        if (url.contains(WebDomains.MUSE)) {
            val cookies = cookieManager.getCookie(url)
            val hasSession = cookies?.split(";")?.any {
                it.trim().startsWith("${WebDomains.SESSION_COOKIE}=")
            } == true
            if (hasSession) {
                if (activeAccountId != null) {
                    persistActiveSession()
                } else if (_loginDetected.value == null) {
                    viewModelScope.launch {
                        val account = repository.add(label = defaultLabel())
                        persistCookies(account.id)
                        repository.touch(account.id)
                        _loginDetected.value = account.id
                    }
                }
            }
        }
        saveConversationMetadata(url, title)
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

    private fun clearBrowserCookies(keepAccount: Boolean = false) {
        val manager = cookieManager
        for (domain in WebDomains.COOKIE_DOMAINS + WebDomains.META_LOGIN_DOMAINS) {
            manager.setCookie("https://$domain", "")
            manager.setCookie("https://.$domain", "")
        }
        manager.removeSessionCookies(null)
        manager.removeAllCookies(null)
        manager.flush()
        if (!keepAccount) activeAccountId = null
    }

    private fun saveConversationMetadata(url: String, title: String?) {
        val conversationId = conversationIdFromUrl(url) ?: return
        val account = activeAccountId ?: return
        val cleanedTitle = title?.trim().orEmpty().ifEmpty { "Percakapan" }
        viewModelScope.launch {
            conversationRepository.upsert(
                id.dian.musehub.data.Conversation(
                    id = conversationId,
                    accountId = account,
                    title = cleanedTitle.take(200),
                    url = url,
                    lastMessageAt = System.currentTimeMillis()
                )
            )
        }
    }

    private fun conversationIdFromUrl(url: String): String? {
        return try {
            val path = URI(url).path ?: return null
            val segments = path.split("/").filter { it.isNotBlank() }
            val index = segments.indexOfFirst { it.equals("chat", ignoreCase = true) || it.equals("c", ignoreCase = true) }
            val id = if (index >= 0 && index + 1 < segments.size) segments[index + 1] else null
            if (id.isNullOrBlank()) null else id
        } catch (e: Exception) {
            null
        }
    }

    private fun defaultLabel(): String {
        val count = _loginDetected.value ?: 0
        return "Akun ${count + 1}"
    }

    enum class Mode { ADD, SWITCH, RELOGIN }

    companion object {
        const val NO_ACCOUNT = -1L
    }
}
