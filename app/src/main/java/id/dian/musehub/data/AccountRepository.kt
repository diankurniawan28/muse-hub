package id.dian.musehub.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class Account(
    val id: Long,
    val label: String,
    val createdAt: Long,
    val lastActiveAt: Long,
    val quotaNote: String = ""
)

fun AccountEntity.toModel() = Account(id, label, createdAt, lastActiveAt, quotaNote)

class AccountRepository(private val dao: AccountDao, private val cookieStore: SessionCookieStore) {

    fun observeAccounts(): Flow<List<Account>> = dao.observeAll().map { list -> list.map { it.toModel() } }

    suspend fun get(id: Long): Account? = dao.getById(id)?.toModel()

    suspend fun add(label: String): Account {
        val now = System.currentTimeMillis()
        val entity = AccountEntity(label = label, createdAt = now, lastActiveAt = now)
        val id = dao.insert(entity)
        return entity.copy(id = id).toModel()
    }

    suspend fun rename(id: Long, label: String) {
        dao.getById(id)?.let { dao.update(it.copy(label = label)) }
    }

    suspend fun touch(id: Long) = dao.touch(id, System.currentTimeMillis())

    suspend fun delete(id: Long) {
        cookieStore.delete(id)
        dao.deleteById(id)
    }
}
