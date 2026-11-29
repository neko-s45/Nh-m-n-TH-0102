package com.nhom.ngonnow.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Kết quả gộp theo quán cho màn "Quán đã ăn" (đọc hoàn toàn từ Room, dùng được khi offline). */
data class EatenRestaurant(
    val restaurant: String,
    val orderCount: Int,
    val dishCount: Int,
    val lastAt: Long,
    val imageUrl: String?,
)

@Dao
interface CartDao {
    @Query("SELECT * FROM cart_items WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeCart(userId: String): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE userId = :userId ORDER BY updatedAt DESC")
    suspend fun getCart(userId: String): List<CartItemEntity>

    @Query("SELECT * FROM cart_items WHERE userId = :userId AND foodId = :foodId LIMIT 1")
    suspend fun find(userId: String, foodId: String): CartItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CartItemEntity)

    @Query("UPDATE cart_items SET quantity = :quantity, updatedAt = :updatedAt WHERE userId = :userId AND foodId = :foodId")
    suspend fun updateQuantity(userId: String, foodId: String, quantity: Int, updatedAt: Long)

    @Query("DELETE FROM cart_items WHERE userId = :userId AND foodId = :foodId")
    suspend fun remove(userId: String, foodId: String)

    @Query("DELETE FROM cart_items WHERE userId = :userId")
    suspend fun clear(userId: String)
}

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeOrders(userId: String): Flow<List<OrderEntity>>

    @Query(
        """
        SELECT oi.restaurant AS restaurant,
               COUNT(DISTINCT o.orderId) AS orderCount,
               SUM(oi.quantity) AS dishCount,
               MAX(o.createdAt) AS lastAt,
               MAX(oi.imageUrl) AS imageUrl
        FROM order_items oi
        INNER JOIN orders o ON o.orderId = oi.orderId
        WHERE o.userId = :userId AND o.syncStatus != 'REJECTED' AND oi.restaurant != ''
        GROUP BY oi.restaurant
        ORDER BY lastAt DESC
        """,
    )
    fun observeEatenRestaurants(userId: String): Flow<List<EatenRestaurant>>

    @Query("SELECT * FROM orders WHERE orderId = :orderId LIMIT 1")
    suspend fun findOrder(orderId: String): OrderEntity?

    @Query("SELECT * FROM orders WHERE userId = :userId AND syncStatus = 'PENDING_SYNC' ORDER BY createdAt ASC")
    suspend fun pendingOrders(userId: String): List<OrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<OrderItemEntity>)

    @Query("SELECT * FROM order_items WHERE orderId = :orderId ORDER BY localId ASC")
    suspend fun itemsForOrder(orderId: String): List<OrderItemEntity>

    @Query("UPDATE orders SET syncStatus = :syncStatus, status = :status WHERE orderId = :orderId")
    suspend fun updateSyncState(orderId: String, syncStatus: String, status: String)
}
