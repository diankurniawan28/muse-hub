package id.dian.musehub.ui.tasks

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.dian.musehub.data.Account
import id.dian.musehub.data.AccountRepository
import id.dian.musehub.data.MuseHubDatabase
import id.dian.musehub.data.SessionCookieStore
import id.dian.musehub.data.AndroidKeystoreCipher
import id.dian.musehub.data.Task
import id.dian.musehub.data.TaskRepository
import id.dian.musehub.data.TaskStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class TaskDetailViewModel(
    application: Application,
    private val taskId: Long
) : AndroidViewModel(application) {

    private val cookieStore = SessionCookieStore(
        directory = File(application.filesDir, "sessions"),
        cipher = AndroidKeystoreCipher()
    )
    private val accountRepository = AccountRepository(
        dao = MuseHubDatabase.get(application).accountDao(),
        cookieStore = cookieStore
    )
    private val taskRepository = TaskRepository(dao = MuseHubDatabase.get(application).taskDao())

    private val _task = MutableStateFlow<Task?>(null)
    val task: StateFlow<Task?> = _task.asStateFlow()

    private val _accounts = MutableStateFlow<List<Account>>(emptyList())
    val accounts: StateFlow<List<Account>> = _accounts.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _task.value = taskRepository.get(taskId)
            _accounts.value = accountRepository.observeAccounts().first()
        }
    }

    fun markSent() {
        viewModelScope.launch {
            taskRepository.updateStatus(taskId, TaskStatus.SENT)
            refresh()
        }
    }

    fun markFailed(note: String) {
        viewModelScope.launch {
            taskRepository.updateStatus(taskId, TaskStatus.FAILED, note)
            refresh()
        }
    }

    fun reassign(newAccountId: Long) {
        viewModelScope.launch {
            taskRepository.reassign(taskId, newAccountId)
            refresh()
        }
    }

    fun hasSession(accountId: Long): Boolean = cookieStore.accountIds().contains(accountId)
}
