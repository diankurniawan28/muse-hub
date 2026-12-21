package id.dian.musehub.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

object TaskStatus {
    const val QUEUED = "QUEUED"
    const val READY = "READY"
    const val SENT = "SENT"
    const val FAILED = "FAILED"
    const val CANCELLED = "CANCELLED"
    val ALL = listOf(QUEUED, READY, SENT, FAILED, CANCELLED)
}

data class Task(
    val id: Long,
    val prompt: String,
    val targetAccountId: Long?,
    val status: String,
    val createdAt: Long,
    val sentAt: Long?,
    val resultNote: String
)

fun TaskEntity.toModel() = Task(id, prompt, targetAccountId, status, createdAt, sentAt, resultNote)

class TaskRepository(private val dao: TaskDao) {

    fun observeAll(): Flow<List<Task>> = dao.observeAll().map { list -> list.map { it.toModel() } }

    suspend fun get(id: Long): Task? = dao.getById(id)?.toModel()

    suspend fun create(prompt: String, targetAccountId: Long?): Long {
        require(prompt.isNotBlank()) { "prompt tidak boleh kosong" }
        return dao.insert(
            TaskEntity(
                prompt = prompt.trim(),
                targetAccountId = targetAccountId,
                status = TaskStatus.QUEUED,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateStatus(id: Long, status: String, resultNote: String = "") {
        val task = dao.getById(id) ?: return
        val sentAt = if (status == TaskStatus.SENT) System.currentTimeMillis() else task.sentAt
        dao.update(task.copy(status = status, sentAt = sentAt, resultNote = resultNote))
    }

    suspend fun reassign(id: Long, newAccountId: Long) {
        val task = dao.getById(id) ?: return
        if (task.status == TaskStatus.SENT || task.status == TaskStatus.CANCELLED) return
        dao.update(task.copy(targetAccountId = newAccountId, status = TaskStatus.QUEUED))
    }

    suspend fun delete(id: Long) = dao.deleteById(id)
}

/**
 * Pemilihan akun untuk tugas otomatis: akun dengan lastActiveAt paling lama
 * (least-recently-used) di antara akun yang sesinya masih tersimpan.
 * Akun dengan catatan kuota habis (mis. "habis", "0", "0/10") dikecualikan.
 */
object AccountPicker {

    private val exhaustedPattern = Regex("""^\s*(habis|0+(/\d+)?|limit)\s*$""", RegexOption.IGNORE_CASE)

    fun isExhausted(quotaNote: String): Boolean = quotaNote.isNotBlank() && exhaustedPattern.matches(quotaNote.trim())

    fun pickLru(accounts: List<Account>, sessionAccountIds: Set<Long>): Account? =
        accounts.filter { sessionAccountIds.contains(it.id) }
            .filter { !isExhausted(it.quotaNote) }
            .minByOrNull { it.lastActiveAt }
}
