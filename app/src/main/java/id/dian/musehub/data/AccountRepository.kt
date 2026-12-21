package id.dian.musehub.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Account(
    val id: Long,
    val label: String,
    val createdAt: Long,
    val lastActiveAt: Long,
    val quotaNote: String = ""
)

/**
 * M0: stub in-memory. M1: diganti Room.
 */
class AccountRepository {
    private val _accounts = MutableStateFlow<List<Account>>(emptyList())
    val accounts: StateFlow<List<Account>> = _accounts.asStateFlow()

    fun add(label: String): Account {
        val account = Account(
            id = (_accounts.value.maxOfOrNull { it.id } ?: 0) + 1,
            label = label,
            createdAt = System.currentTimeMillis(),
            lastActiveAt = System.currentTimeMillis()
        )
        _accounts.value = _accounts.value + account
        return account
    }

    fun touch(accountId: Long) {
        _accounts.value = _accounts.value.map {
            if (it.id == accountId) it.copy(lastActiveAt = System.currentTimeMillis()) else it
        }
    }
}
