package com.itznikk.memo.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.itznikk.memo.data.local.dao.ChatDao
import com.itznikk.memo.data.local.dao.CollectionDao
import com.itznikk.memo.data.local.dao.MemoryDao
import com.itznikk.memo.data.local.dao.ModelDao
import com.itznikk.memo.data.local.entity.ChatMessageEntity
import com.itznikk.memo.data.local.entity.CollectionEntity
import com.itznikk.memo.data.local.entity.DownloadedModelEntity
import com.itznikk.memo.data.local.entity.MemoryEntity
import com.itznikk.memo.data.local.entity.MemoryFtsEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        MemoryEntity::class,
        MemoryFtsEntity::class,
        CollectionEntity::class,
        ChatMessageEntity::class,
        DownloadedModelEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class MemoDatabase : RoomDatabase() {
    abstract fun memoryDao(): MemoryDao
    abstract fun collectionDao(): CollectionDao
    abstract fun chatDao(): ChatDao
    abstract fun modelDao(): ModelDao

    companion object {
        private const val DATABASE_NAME = "memo_mindspace.db"

        fun create(context: Context, scope: CoroutineScope): MemoDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                MemoDatabase::class.java,
                DATABASE_NAME
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        scope.launch(Dispatchers.IO) {
                            seedDefaultCollections(db)
                        }
                    }
                })
                .build()
        }

        private fun seedDefaultCollections(db: SupportSQLiteDatabase) {
            val now = System.currentTimeMillis()
            val defaults = listOf(
                Triple("Study Materials", "Notes, flashcards, problems, and academic references", 0xFF63B3FFL),
                Triple("Research", "Papers, deep dives, technical articles, and benchmarks", 0xFFB88BFFL),
                Triple("Shopping", "Products, prices, wishlists, and comparisons", 0xFFFF9A62L),
                Triple("Travel", "Tickets, bookings, itineraries, addresses, and places", 0xFF5CE1E6L),
                Triple("Recipes", "Ingredients, cooking steps, and saved food inspiration", 0xFF7CF7D4L),
                Triple("Ideas", "Creative sparks, designs, quotes, and brainwaves", 0xFFFF7AA2L),
                Triple("Work", "Meetings, action items, schedules, and documents", 0xFF818CF8L),
                Triple("Important Info", "Confirmations, codes, contacts, and key records", 0xFFFACC15L)
            )
            val iconKeys = listOf("book", "science", "bag", "flight", "restaurant", "lightbulb", "work", "star")
            defaults.forEachIndexed { idx, (name, desc, color) ->
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO collections
                    (name, description, accent_color_hex, icon_key, is_system, sort_order, created_at)
                    VALUES (?, ?, ?, ?, 1, ?, ?)
                    """.trimIndent(),
                    arrayOf<Any>(name, desc, color, iconKeys[idx], idx, now)
                )
            }
        }
    }
}
