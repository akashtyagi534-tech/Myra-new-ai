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
import com.example.model.MessageSource
import com.example.model.ReminderItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val role: String,
    val text: String,
    val timestampMillis: Long,
    val source: String = MessageSource.CLOUD.name,
)

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fact: String,
    val createdAtMillis: Long,
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val triggerAtMillis: Long,
    val completed: Boolean = false,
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

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY completed ASC, triggerAtMillis ASC, id DESC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(entity: ReminderEntity): Long

    @Query("UPDATE reminders SET completed = 1 WHERE id = :id")
    suspend fun markCompleted(id: Long)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM reminders")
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

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `chat_messages` ADD COLUMN `source` TEXT NOT NULL DEFAULT 'CLOUD'")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `reminders` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `triggerAtMillis` INTEGER NOT NULL,
                `completed` INTEGER NOT NULL DEFAULT 0,
                `createdAtMillis` INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}

@Database(
    entities = [ChatMessageEntity::class, MemoryEntity::class, ReminderEntity::class],
    version = 3,
    exportSchema = false,
)
abstract class MayraDatabase : RoomDatabase() {
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun memoryDao(): MemoryDao
    abstract fun reminderDao(): ReminderDao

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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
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
                source = MessageSource.entries.find { it.name == entity.source } ?: MessageSource.CLOUD,
            )
        }
    }

    suspend fun addMessage(
        role: MessageRole,
        text: String,
        source: MessageSource = MessageSource.CLOUD,
    ): Long {
        return dao.insertMessage(
            ChatMessageEntity(
                role = role.name,
                text = text,
                timestampMillis = System.currentTimeMillis(),
                source = source.name,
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

    suspend fun searchMemories(query: String): List<MemoryItem> = emptyList()

    suspend fun deleteMemory(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}

class ReminderRepository(private val dao: ReminderDao) {
    val remindersFlow: Flow<List<ReminderItem>> = dao.observeReminders().map { list ->
        list.map { entity ->
            ReminderItem(
                id = entity.id,
                title = entity.title,
                triggerAtMillis = entity.triggerAtMillis,
                completed = entity.completed,
                createdAtMillis = entity.createdAtMillis,
            )
        }
    }

    suspend fun addReminder(title: String, triggerAtMillis: Long): Long {
        val cleaned = title.trim().take(200)
        if (cleaned.isEmpty()) return 0L
        return dao.insertReminder(
            ReminderEntity(
                title = cleaned,
                triggerAtMillis = triggerAtMillis,
                completed = false,
                createdAtMillis = System.currentTimeMillis(),
            )
        )
    }

    suspend fun markCompleted(id: Long) = dao.markCompleted(id)
    suspend fun deleteReminder(id: Long) = dao.deleteById(id)
    suspend fun clearAll() = dao.clearAll()
}
