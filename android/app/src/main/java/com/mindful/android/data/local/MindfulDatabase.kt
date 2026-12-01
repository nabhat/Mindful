package com.mindful.android.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.mindful.android.data.local.dao.AppRestrictionDao
import com.mindful.android.data.local.dao.AppUsageDao
import com.mindful.android.data.local.dao.CrashLogDao
import com.mindful.android.data.local.dao.FocusDao
import com.mindful.android.data.local.dao.NotificationDao
import com.mindful.android.data.local.dao.RestrictionGroupDao
import com.mindful.android.data.local.dao.UniqueConfigDao
import com.mindful.android.data.local.entities.AppRestrictionEntity
import com.mindful.android.data.local.entities.AppUsageEntity
import com.mindful.android.data.local.entities.BedtimeScheduleEntity
import com.mindful.android.data.local.entities.CrashLogEntity
import com.mindful.android.data.local.entities.FocusModeEntity
import com.mindful.android.data.local.entities.FocusProfileEntity
import com.mindful.android.data.local.entities.FocusSessionEntity
import com.mindful.android.data.local.entities.MindfulSettingsEntity
import com.mindful.android.data.local.entities.NotificationEntity
import com.mindful.android.data.local.entities.NotificationSettingsEntity
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.data.local.entities.RestrictionGroupEntity
import com.mindful.android.data.local.entities.SharedUniqueDataEntity
import com.mindful.android.data.local.entities.WellbeingEntity

@Database(
    entities = [
        AppRestrictionEntity::class,
        AppUsageEntity::class,
        RestrictionGroupEntity::class,
        NotificationEntity::class,
        FocusProfileEntity::class,
        FocusSessionEntity::class,
        CrashLogEntity::class,
        MindfulSettingsEntity::class,
        ParentalControlsEntity::class,
        BedtimeScheduleEntity::class,
        FocusModeEntity::class,
        WellbeingEntity::class,
        SharedUniqueDataEntity::class,
        NotificationSettingsEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
@TypeConverters(MindfulTypeConverters::class)
abstract class MindfulDatabase : RoomDatabase() {
    abstract fun appRestrictionDao(): AppRestrictionDao
    abstract fun appUsageDao(): AppUsageDao
    abstract fun restrictionGroupDao(): RestrictionGroupDao
    abstract fun notificationDao(): NotificationDao
    abstract fun focusDao(): FocusDao
    abstract fun crashLogDao(): CrashLogDao
    abstract fun uniqueConfigDao(): UniqueConfigDao

    companion object {
        private const val DB_NAME = "Mindful.db"

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE app_restriction_table ADD COLUMN hardBlockUntilMs INTEGER NOT NULL DEFAULT 0",
                )
                db.execSQL(
                    "ALTER TABLE wellbeing_table ADD COLUMN siteHardBlockUntilMs TEXT NOT NULL DEFAULT '{}'",
                )
                db.execSQL(
                    "ALTER TABLE wellbeing_table ADD COLUMN nsfwHardBlockUntilMs INTEGER NOT NULL DEFAULT 0",
                )
                db.execSQL(
                    "ALTER TABLE parental_controls_table ADD COLUMN hardLockedSettings TEXT NOT NULL DEFAULT '{}'",
                )
                db.execSQL(
                    "ALTER TABLE parental_controls_table ADD COLUMN blockUninstallInSettings INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        @Volatile
        private var instance: MindfulDatabase? = null

        fun getInstance(context: Context): MindfulDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MindfulDatabase::class.java,
                    DB_NAME,
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
        }
    }
}
