package bot.honoka.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import bot.honoka.app.R

@Database(
    entities = [ConversationEntity::class, MessageEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class HonokaDatabase : RoomDatabase() {
    abstract fun conversations(): ConversationDao
    abstract fun messages(): MessageDao

    companion object {
        fun create(context: Context): HonokaDatabase {
            val note = context.getString(R.string.error_interrupted).replace("'", "''")
            return Room.databaseBuilder(context, HonokaDatabase::class.java, "honoka.db")
                .addCallback(object : Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        // A process death mid-stream leaves a row stuck on "streaming".
                        db.execSQL(
                            """
                            UPDATE messages
                            SET status = '${MessageStatus.CANCELLED}',
                                content = CASE
                                    WHEN length(trim(content)) = 0 THEN '$note'
                                    ELSE content
                                END
                            WHERE status = '${MessageStatus.STREAMING}'
                            """.trimIndent(),
                        )
                    }
                })
                .build()
        }
    }
}
