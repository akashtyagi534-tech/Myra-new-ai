package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.ChatMessage
import com.example.model.MessageRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val role: String,
    val text: String,
    val timestampMillis: Long,
)

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestampMillis ASC, id ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(entity: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}

@Database(entities = [ChatMessageEntity::class], version = 1, exportSchema = false)
abstract class MayraDatabase : RoomDatabase() {
    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        @Volatile
        private var INSTANCE: MayraDatabase? = null

        fun getInstance(context: Context): MayraDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MayraDatabase::class.java,
                    "mayra_local.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

class ChatHistoryRepository(private val dao: ChatMessageDao) {
    val messagesFlow: Flow<List<ChatMessage>> = dao.observeMessages().map { list ->
        list.map { entity ->
            ChatMessage(
                id = entity.id,
                role = if (entity.role == MessageRole.USER.name) MessageRole.USER else MessageRole.MAYRA,
                text = entity.text,
                timestampMillis = entity.timestampMillis,
            )
        }
    }

    suspend fun addMessage(role: MessageRole, text: String): Long {
        return dao.insertMessage(
            ChatMessageEntity(
                role = role.name,
                text = text,
                timestampMillis = System.currentTimeMillis(),
            )
        )
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
