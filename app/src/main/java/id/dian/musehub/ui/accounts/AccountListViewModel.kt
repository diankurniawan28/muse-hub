package id.dian.musehub.ui.accounts

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.dian.musehub.data.Account
import id.dian.musehub.data.AccountRepository
import id.dian.musehub.data.MuseHubDatabase
import id.dian.musehub.data.SessionCookieStore
import id.dian.musehub.data.AndroidKeystoreCipher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class AccountListViewModel(application: Application) : AndroidViewModel(application) {

    private val cookieStore = SessionCookieStore(
        directory = File(application.filesDir, "sessions"),
        cipher = AndroidKeystoreCipher()
    )
    private val repository = AccountRepository(
        dao = MuseHubDatabase.get(application).accountDao(),
        cookieStore = cookieStore,
        conversationDao = MuseHubDatabase.get(application).conversationDao()
    )

    val accounts: StateFlow<List<Account>> = repository.observeAccounts().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun hasSession(id: Long): Boolean = cookieStore.accountIds().contains(id)

    fun setQuotaNote(id: Long, note: String) {
        viewModelScope.launch { repository.setQuotaNote(id, note) }
    }

    fun clearAllData() {
        viewModelScope.launch {
            cookieStore.clearAllSessions()
            MuseHubDatabase.get(getApplication()).clearAllTables()
        }
    }

    fun rename(id: Long, label: String) {
        viewModelScope.launch { repository.rename(id, label) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }
}
