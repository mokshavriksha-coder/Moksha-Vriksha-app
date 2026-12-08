package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MokshaDao {
  @Query("SELECT * FROM cached_events ORDER BY cachedAtMs DESC")
  fun observeCachedEvents(): Flow<List<CachedEventEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertEvents(events: List<CachedEventEntity>)

  @Query("DELETE FROM cached_events")
  suspend fun clearEvents()

  @Transaction
  suspend fun replaceEvents(events: List<CachedEventEntity>) {
    clearEvents()
    upsertEvents(events)
  }

  @Query("SELECT * FROM cached_blessings ORDER BY cachedAtMs DESC")
  fun observeCachedBlessings(): Flow<List<CachedBlessingEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertBlessings(items: List<CachedBlessingEntity>)

  @Query("DELETE FROM cached_blessings")
  suspend fun clearBlessings()

  @Transaction
  suspend fun replaceBlessings(items: List<CachedBlessingEntity>) {
    clearBlessings()
    upsertBlessings(items)
  }

  @Query("SELECT * FROM cached_gallery_media ORDER BY cachedAtMs DESC")
  fun observeCachedGalleryMedia(): Flow<List<CachedGalleryMediaEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertGalleryMedia(items: List<CachedGalleryMediaEntity>)

  @Query("DELETE FROM cached_gallery_media")
  suspend fun clearGalleryMedia()

  @Transaction
  suspend fun replaceGalleryMedia(items: List<CachedGalleryMediaEntity>) {
    clearGalleryMedia()
    upsertGalleryMedia(items)
  }

  @Query("SELECT * FROM downloaded_media ORDER BY downloadedAtMs DESC")
  fun observeDownloadedMedia(): Flow<List<DownloadedMediaEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDownloadedMedia(item: DownloadedMediaEntity)

  @Query("DELETE FROM downloaded_media WHERE id = :id")
  suspend fun deleteDownloadedMedia(id: String)

  @Query("SELECT * FROM local_donations WHERE userId = :userId ORDER BY createdAtMs DESC")
  fun observeLocalDonations(userId: String): Flow<List<LocalDonationEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLocalDonations(items: List<LocalDonationEntity>)

  @Query("SELECT * FROM cached_hostel_updates ORDER BY cachedAtMs DESC")
  fun observeCachedHostelUpdates(): Flow<List<CachedHostelUpdateEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHostelUpdates(items: List<CachedHostelUpdateEntity>)

  @Query("DELETE FROM cached_hostel_updates")
  suspend fun clearHostelUpdates()

  @Transaction
  suspend fun replaceHostelUpdates(items: List<CachedHostelUpdateEntity>) {
    clearHostelUpdates()
    upsertHostelUpdates(items)
  }
}
