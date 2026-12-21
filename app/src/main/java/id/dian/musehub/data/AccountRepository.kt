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

data class Conversation(
    val id: String,
    val accountId: Long,
    val title: String,
    val url: String,
    val lastMessageAt: Long
)

fun AccountEntity.toModel() = Account(id, label, createdAt, lastActiveAt, quotaNote)
fun ConversationEntity.toModel() = Conversation(id, accountId, title, url, lastMessageAt)

class AccountRepository(
    private val dao: AccountDao,
    private val cookieStore: SessionCookieStore,
    private val conversationDao: ConversationDao? = null
) {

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

    suspend fun setQuotaNote(id: Long, note: String) {
        dao.getById(id)?.let { dao.update(it.copy(quotaNote = note.trim())) }
    }

    suspend fun touch(id: Long) = dao.touch(id, System.currentTimeMillis())

    suspend fun delete(id: Long) {
        cookieStore.delete(id)
        conversationDao?.deleteForAccount(id)
        dao.deleteById(id)
    }
}

class ConversationRepository(private val dao: ConversationDao) {

    fun observeForAccount(accountId: Long): Flow<List<Conversation>> =
        dao.observeForAccount(accountId).map { list -> list.map { it.toModel() } }

    suspend fun upsert(conversation: Conversation) = dao.upsert(
        ConversationEntity(
            id = conversation.id,
            accountId = conversation.accountId,
            title = conversation.title,
            url = conversation.url,
            lastMessageAt = conversation.lastMessageAt
        )
    )

    suspend fun deleteForAccount(accountId: Long) = dao.deleteForAccount(accountId)
}
