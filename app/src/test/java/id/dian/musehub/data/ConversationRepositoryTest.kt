package id.dian.musehub.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationRepositoryTest {

    private class FakeConversationDao : ConversationDao {
        val items = MutableStateFlow<List<ConversationEntity>>(emptyList())

        override fun observeForAccount(accountId: Long): Flow<List<ConversationEntity>> =
            MutableStateFlow(items.value.filter { it.accountId == accountId }.sortedByDescending { it.lastMessageAt })

        override suspend fun getById(id: String): ConversationEntity? = items.value.find { it.id == id }

        override suspend fun upsert(conversation: ConversationEntity) {
            val current = items.value.toMutableList()
            current.removeAll { it.id == conversation.id }
            current.add(conversation)
            items.value = current
        }

        override suspend fun deleteForAccount(accountId: Long) {
            items.value = items.value.filter { it.accountId != accountId }
        }
    }

    @Test
    fun `upsert then observe returns conversation for account`() = runTest {
        val dao = FakeConversationDao()
        val repo = ConversationRepository(dao)
        repo.upsert(Conversation("conv-1", accountId = 7, title = "Halaman", url = "https://muse.ai/chat/conv-1", lastMessageAt = 100L))

        val list = repo.observeForAccount(7).first()
        assertEquals(1, list.size)
        assertEquals("conv-1", list[0].id)
        assertEquals("Halaman", list[0].title)
    }

    @Test
    fun `observe filters by account`() = runTest {
        val dao = FakeConversationDao()
        val repo = ConversationRepository(dao)
        repo.upsert(Conversation("a", accountId = 1, title = "A", url = "u", lastMessageAt = 1L))
        repo.upsert(Conversation("b", accountId = 2, title = "B", url = "u", lastMessageAt = 2L))

        val list = repo.observeForAccount(1).first()
        assertEquals(1, list.size)
        assertEquals("a", list[0].id)
    }

    @Test
    fun `upsert same id overwrites`() = runTest {
        val dao = FakeConversationDao()
        val repo = ConversationRepository(dao)
        repo.upsert(Conversation("x", accountId = 1, title = "Old", url = "u", lastMessageAt = 1L))
        repo.upsert(Conversation("x", accountId = 1, title = "New", url = "u", lastMessageAt = 2L))

        val list = repo.observeForAccount(1).first()
        assertEquals(1, list.size)
        assertEquals("New", list[0].title)
    }

    @Test
    fun `deleteForAccount removes only that account rows`() = runTest {
        val dao = FakeConversationDao()
        val repo = ConversationRepository(dao)
        repo.upsert(Conversation("a", accountId = 1, title = "A", url = "u", lastMessageAt = 1L))
        repo.upsert(Conversation("b", accountId = 2, title = "B", url = "u", lastMessageAt = 2L))

        repo.deleteForAccount(1)
        val left = dao.items.value
        assertEquals(1, left.size)
        assertTrue(left.all { it.accountId == 2L })
    }

    @Test
    fun `observe sorted by lastMessageAt descending`() = runTest {
        val dao = FakeConversationDao()
        val repo = ConversationRepository(dao)
        repo.upsert(Conversation("old", accountId = 1, title = "Old", url = "u", lastMessageAt = 10L))
        repo.upsert(Conversation("new", accountId = 1, title = "New", url = "u", lastMessageAt = 20L))

        val list = repo.observeForAccount(1).first()
        assertEquals(listOf("new", "old"), list.map { it.id })
    }
}
