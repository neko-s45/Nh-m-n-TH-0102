package com.nhom.ngonnow.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {
    @Query("SELECT * FROM foods ORDER BY dish")
    fun observeAll(): Flow<List<FoodEntity>>

    @Query("SELECT * FROM foods WHERE id = :id")
    fun observeById(id: String): Flow<FoodEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(foods: List<FoodEntity>)

    @Query("DELETE FROM foods")
    suspend fun deleteAll(): Int
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories")
    suspend fun deleteAll(): Int
}

@Dao
interface ReviewDao {
    @Query("SELECT * FROM reviews WHERE foodId = :foodId ORDER BY createdAt DESC")
    fun observeForFood(foodId: String): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM reviews WHERE synced = 0 AND rejected = 0 ORDER BY createdAt")
    suspend fun getPending(): List<ReviewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(review: ReviewEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(reviews: List<ReviewEntity>)

    @Query("UPDATE reviews SET synced = 1 WHERE id = :id")
    suspend fun markSynced(id: String): Int

    @Query("UPDATE reviews SET rejected = 1 WHERE id = :id")
    suspend fun markRejected(id: String): Int
}
