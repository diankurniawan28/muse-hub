package id.dian.musehub.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val prompt: String,
    val targetAccountId: Long?,
    val status: String,
    val createdAt: Long,
    val sentAt: Long? = null,
    val resultNote: String = ""
)
