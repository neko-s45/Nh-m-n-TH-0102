package com.nhom.ngonnow.data.local

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

// File này chỉ chứa DAO của Người 1.
// NGƯỜI 2: tạo CatalogDaos.kt · NGƯỜI 3: tạo OrderDaos.kt

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profile WHERE uid = :uid")
    fun observe(uid: String): LiveData<ProfileEntity?>

    @Query("SELECT * FROM profile WHERE uid = :uid")
    suspend fun get(uid: String): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ProfileEntity)

    /** Chỉ tắt cờ nếu người dùng chưa sửa tiếp trong lúc đang gửi. */
    @Query("UPDATE profile SET pendingSync = 0 WHERE uid = :uid AND updatedAt = :updatedAt")
    suspend fun markSynced(uid: String, updatedAt: Long)
}

@Dao
interface AddressDao {
    @Query("SELECT * FROM addresses WHERE uid = :uid AND deleted = 0 ORDER BY updatedAt")
    fun observe(uid: String): LiveData<List<AddressEntity>>

    @Query("SELECT * FROM addresses WHERE id = :id")
    suspend fun get(id: String): AddressEntity?

    @Query("SELECT * FROM addresses WHERE uid = :uid AND pendingSync = 1")
    suspend fun pending(uid: String): List<AddressEntity>

    @Query("SELECT id FROM addresses WHERE uid = :uid AND pendingSync = 0")
    suspend fun syncedIds(uid: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(address: AddressEntity)

    @Query("DELETE FROM addresses WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE addresses SET pendingSync = 0 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markSynced(id: String, updatedAt: Long)
}
