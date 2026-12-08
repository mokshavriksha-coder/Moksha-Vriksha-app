package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    CachedEventEntity::class,
    CachedBlessingEntity::class,
    CachedGalleryMediaEntity::class,
    DownloadedMediaEntity::class,
    LocalDonationEntity::class,
    CachedHostelUpdateEntity::class,
  ],
  version = 5,
  exportSchema = false,
)
abstract class MokshaDatabase : RoomDatabase() {
  abstract fun mokshaDao(): MokshaDao

  companion object {
    @Volatile
    private var INSTANCE: MokshaDatabase? = null

    private val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS cached_hostel_updates (
            id TEXT NOT NULL PRIMARY KEY,
            titleKn TEXT NOT NULL,
            titleEn TEXT NOT NULL,
            descriptionKn TEXT NOT NULL,
            descriptionEn TEXT NOT NULL,
            dateText TEXT NOT NULL,
            imageBase64 TEXT,
            cachedAtMs INTEGER NOT NULL
          )
          """.trimIndent()
        )
      }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE cached_events ADD COLUMN videoUrl TEXT")
        db.execSQL("ALTER TABLE cached_events ADD COLUMN galleryMediaId TEXT")
        db.execSQL("ALTER TABLE cached_events ADD COLUMN cancelled INTEGER NOT NULL DEFAULT 0")
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS cached_gallery_media (
            id TEXT NOT NULL PRIMARY KEY,
            titleKn TEXT NOT NULL,
            titleEn TEXT NOT NULL,
            descriptionKn TEXT NOT NULL,
            descriptionEn TEXT NOT NULL,
            captionKn TEXT NOT NULL,
            captionEn TEXT NOT NULL,
            mediaType TEXT NOT NULL,
            category TEXT NOT NULL,
            dateText TEXT NOT NULL,
            imageBase64 TEXT,
            mediaUrl TEXT,
            durationSeconds INTEGER NOT NULL,
            eventId TEXT,
            cachedAtMs INTEGER NOT NULL
          )
          """.trimIndent()
        )
      }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE local_donations ADD COLUMN contributionDateKey TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE local_donations ADD COLUMN transactionRef TEXT")
        db.execSQL("ALTER TABLE local_donations ADD COLUMN upiTxnRef TEXT")
        db.execSQL("ALTER TABLE local_donations ADD COLUMN receiptNumber TEXT")
      }
    }

    private val MIGRATION_4_5 = object : Migration(4, 5) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE local_donations ADD COLUMN wantsReceipt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE local_donations ADD COLUMN hideDonorDetailsOnReceipt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE local_donations ADD COLUMN receiptDonorName TEXT")
      }
    }

    fun getInstance(context: Context): MokshaDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          MokshaDatabase::class.java,
          "moksha_vriksha_offline.db",
        )
          .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
