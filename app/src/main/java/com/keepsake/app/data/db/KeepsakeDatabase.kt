package com.keepsake.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.keepsake.app.data.db.dao.EntryDao
import com.keepsake.app.data.db.dao.EventDao
import com.keepsake.app.data.db.dao.HabitDao
import com.keepsake.app.data.db.dao.PersonDao
import com.keepsake.app.data.db.dao.PomodoroDao
import com.keepsake.app.data.db.dao.SearchDao
import com.keepsake.app.data.db.dao.SettingDao
import com.keepsake.app.data.db.dao.TagDao
import com.keepsake.app.data.db.entities.AttachmentEntity
import com.keepsake.app.data.db.entities.EntryEntity
import com.keepsake.app.data.db.entities.EntryPersonCrossRef
import com.keepsake.app.data.db.entities.EntryTagCrossRef
import com.keepsake.app.data.db.entities.EventEntity
import com.keepsake.app.data.db.entities.EventReminderEntity
import com.keepsake.app.data.db.entities.HabitEntity
import com.keepsake.app.data.db.entities.HabitLogEntity
import com.keepsake.app.data.db.entities.PeopleEntity
import com.keepsake.app.data.db.entities.PomodoroSessionEntity
import com.keepsake.app.data.db.entities.ScheduledNotificationEntity
import com.keepsake.app.data.db.entities.SettingEntity
import com.keepsake.app.data.db.entities.TagEntity

@Database(
    entities = [
        PeopleEntity::class,
        TagEntity::class,
        EventEntity::class,
        EventReminderEntity::class,
        EntryEntity::class,
        EntryTagCrossRef::class,
        EntryPersonCrossRef::class,
        AttachmentEntity::class,
        SettingEntity::class,
        ScheduledNotificationEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        PomodoroSessionEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class KeepsakeDatabase : RoomDatabase() {
    abstract fun entryDao(): EntryDao
    abstract fun eventDao(): EventDao
    abstract fun tagDao(): TagDao
    abstract fun personDao(): PersonDao
    abstract fun settingDao(): SettingDao
    abstract fun searchDao(): SearchDao
    abstract fun habitDao(): HabitDao
    abstract fun pomodoroDao(): PomodoroDao

    companion object {
        const val DATABASE_NAME = "keepsake.db"

        const val CREATE_FTS_TABLE_SQL = """
            CREATE VIRTUAL TABLE IF NOT EXISTS search_index USING fts4(
                ref_id, ref_type,
                title, body, tags, people, location,
                notindexed=ref_id, notindexed=ref_type,
                tokenize=unicode61
            )
        """

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS habits (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        sort_order INTEGER NOT NULL DEFAULT 0,
                        created_at_utc INTEGER NOT NULL,
                        archived_at_utc INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_habits_sort_order ON habits(sort_order)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_habits_archived_at_utc ON habits(archived_at_utc)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS habit_logs (
                        habit_id TEXT NOT NULL,
                        local_date TEXT NOT NULL,
                        completed_at_utc INTEGER NOT NULL,
                        PRIMARY KEY(habit_id, local_date),
                        FOREIGN KEY(habit_id) REFERENCES habits(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_habit_logs_local_date ON habit_logs(local_date)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pomodoro_sessions (
                        id TEXT NOT NULL PRIMARY KEY,
                        label TEXT NOT NULL,
                        focus_minutes INTEGER NOT NULL,
                        break_minutes INTEGER NOT NULL,
                        started_at_utc INTEGER NOT NULL,
                        completed_at_utc INTEGER,
                        was_completed INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_pomodoro_sessions_started_at_utc ON pomodoro_sessions(started_at_utc)")
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN frequency_type TEXT NOT NULL DEFAULT 'daily'")
                db.execSQL("ALTER TABLE habits ADD COLUMN target_count INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE habits ADD COLUMN schedule_day INTEGER")
                db.execSQL("ALTER TABLE habit_logs ADD COLUMN completed_count INTEGER NOT NULL DEFAULT 1")
            }
        }

        fun callback(): Callback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                db.execSQL(CREATE_FTS_TABLE_SQL)
            }

            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                db.execSQL("PRAGMA foreign_keys = ON")
                db.query("PRAGMA journal_mode = WAL").close()
                db.execSQL("PRAGMA synchronous = NORMAL")
            }
        }
    }
}
