package id.dian.musehub.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val accountId: Long,
    val title: String,
    val url: String,
    val lastMessageAt: Long
)
