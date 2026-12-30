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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.ChatMessage
import com.example.model.MemoryItem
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

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fact: String,
    val createdAtMillis: Long,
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

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories ORDER BY createdAtMillis DESC, id DESC")
    fun observeMemories(): Flow<List<MemoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(entity: MemoryEntity): Long

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM memories")
    suspend fun clearAll()
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `memories` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `fact` TEXT NOT NULL,
                `createdAtMillis` INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}

@Database(entities = [ChatMessageEntity::class, MemoryEntity::class], version = 2, exportSchema = false)
abstract class MayraDatabase : RoomDatabase() {
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun memoryDao(): MemoryDao

    companion object {
        @Volatile
        private var INSTANCE: MayraDatabase? = null

        fun getInstance(context: Context): MayraDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MayraDatabase::class.java,
                    "mayra_local.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = false)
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

class MemoryRepository(private val dao: MemoryDao) {
    val memoriesFlow: Flow<List<MemoryItem>> = dao.observeMemories().map { list ->
        list.map { entity ->
            MemoryItem(
                id = entity.id,
                fact = entity.fact,
                createdAtMillis = entity.createdAtMillis,
            )
        }
    }

    suspend fun addMemory(fact: String): Long {
        val cleaned = fact.trim().take(280)
        if (cleaned.isEmpty()) return 0L
        return dao.insertMemory(
            MemoryEntity(
                fact = cleaned,
                createdAtMillis = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deleteMemory(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
