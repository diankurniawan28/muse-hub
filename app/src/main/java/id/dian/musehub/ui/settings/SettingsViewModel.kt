package id.dian.musehub.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.dian.musehub.data.MuseHubDatabase
import id.dian.musehub.data.SessionCookieStore
import id.dian.musehub.data.AndroidKeystoreCipher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val cookieStore = SessionCookieStore(
        directory = File(application.filesDir, "sessions"),
        cipher = AndroidKeystoreCipher()
    )

    fun clearAllData() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                cookieStore.clearAllSessions()
                MuseHubDatabase.get(getApplication()).clearAllTables()
            }
        }
    }
}
