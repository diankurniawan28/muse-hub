package id.dian.musehub.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.dian.musehub.data.Conversation
import id.dian.musehub.data.ConversationRepository
import id.dian.musehub.data.MuseHubDatabase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class ConversationHistoryViewModel(
    application: Application,
    private val accountId: Long
) : AndroidViewModel(application) {

    private val repository = ConversationRepository(
        dao = MuseHubDatabase.get(application).conversationDao()
    )

    val conversations: StateFlow<List<Conversation>> = repository.observeForAccount(accountId).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )
}
