package id.dian.musehub.ui.tasks

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.dian.musehub.data.Account
import id.dian.musehub.data.AccountPicker
import id.dian.musehub.data.AccountRepository
import id.dian.musehub.data.MuseHubDatabase
import id.dian.musehub.data.SessionCookieStore
import id.dian.musehub.data.AndroidKeystoreCipher
import id.dian.musehub.data.Task
import id.dian.musehub.data.TaskRepository
import id.dian.musehub.data.TaskStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class TaskListViewModel(application: Application) : AndroidViewModel(application) {

    private val cookieStore = SessionCookieStore(
        directory = File(application.filesDir, "sessions"),
        cipher = AndroidKeystoreCipher()
    )
    private val accountRepository = AccountRepository(
        dao = MuseHubDatabase.get(application).accountDao(),
        cookieStore = cookieStore
    )
    private val taskRepository = TaskRepository(dao = MuseHubDatabase.get(application).taskDao())

    val tasks: StateFlow<List<Task>> = taskRepository.observeAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val accounts: StateFlow<List<Account>> = accountRepository.observeAccounts().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _autoPickMessage = MutableStateFlow<String?>(null)
    val autoPickMessage: StateFlow<String?> = _autoPickMessage.asStateFlow()

    fun createTask(prompt: String, targetAccountId: Long?) {
        viewModelScope.launch {
            val resolvedTarget = targetAccountId ?: autoPickAccount()
            taskRepository.create(prompt, resolvedTarget)
        }
    }

    fun setStatus(id: Long, status: String, note: String = "") {
        viewModelScope.launch { taskRepository.updateStatus(id, status, note) }
    }

    fun reassign(id: Long, newAccountId: Long) {
        viewModelScope.launch { taskRepository.reassign(id, newAccountId) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { taskRepository.delete(id) }
    }

    private suspend fun autoPickAccount(): Long? {
        val sessions = cookieStore.accountIds().toSet()
        val accounts = accountRepository.observeAccounts().first()
        val picked = AccountPicker.pickLru(accounts, sessions)
        if (picked == null) {
            _autoPickMessage.value = "Tidak ada akun dengan sesi aktif; tugas masuk antrian tanpa akun."
        }
        return picked?.id
    }
}
