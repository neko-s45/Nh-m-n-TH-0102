package com.nhom.ngonnow.data.repo

import androidx.room.withTransaction
import com.nhom.ngonnow.core.NetworkMonitor
import com.nhom.ngonnow.data.local.AppDatabase
import com.nhom.ngonnow.data.local.CartItemEntity
import com.nhom.ngonnow.data.local.EatenRestaurant
import com.nhom.ngonnow.data.local.OrderEntity
import com.nhom.ngonnow.data.local.OrderItemEntity
import com.nhom.ngonnow.data.remote.OrderApi
import com.nhom.ngonnow.data.remote.OrderDto
import com.nhom.ngonnow.data.remote.OrderItemDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import java.util.UUID

/**
 * NGƯỜI 3: giỏ hàng + đơn hàng (offline-first).
 * - Giỏ hàng chỉ nằm trong Room.
 * - Đơn COD luôn ghi Room trước (PENDING_SYNC); có mạng thì gửi server, WorkManager gửi lại khi mới có mạng.
 * - "Quán đã ăn" được gộp từ các đơn đã lưu trong Room nên xem được khi offline.
 * [userIdFlow] là uid đang đăng nhập (secureStore.uidFlow), null nếu chưa đăng nhập.
 * Giỏ hàng và đơn hàng đều theo từng tài khoản; đổi tài khoản thì danh sách tự chuyển theo.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OrderRepository(
    private val db: AppDatabase,
    private val api: OrderApi,
    private val network: NetworkMonitor,
    private val userIdFlow: StateFlow<String?>,
) {
    private val cartDao = db.cartDao()
    private val orderDao = db.orderDao()

    val cart: Flow<List<CartItemEntity>> = userIdFlow.flatMapLatest { cartDao.observeCart(it ?: GUEST) }

    fun userId(): String = userIdFlow.value ?: GUEST

    fun orders(): Flow<List<OrderEntity>> = userIdFlow.flatMapLatest { orderDao.observeOrders(it ?: GUEST) }

    fun eatenRestaurants(): Flow<List<EatenRestaurant>> =
        userIdFlow.flatMapLatest { orderDao.observeEatenRestaurants(it ?: GUEST) }

    /** Màn Chi tiết (Người 2) gọi hàm này, truyền thẳng thông tin món nên không phụ thuộc DAO của Người 2. */
    suspend fun addFood(foodId: String, dish: String, restaurant: String, price: Double, imageUrl: String?) {
        val uid = userId()
        val old = cartDao.find(uid, foodId)
        cartDao.upsert(
            CartItemEntity(
                userId = uid, foodId = foodId, dish = dish, restaurant = restaurant, unitPrice = price,
                imageUrl = imageUrl, quantity = (old?.quantity ?: 0) + 1,
            ),
        )
    }

    suspend fun changeQuantity(foodId: String, quantity: Int) {
        val uid = userId()
        if (quantity <= 0) cartDao.remove(uid, foodId)
        else cartDao.updateQuantity(uid, foodId, quantity, System.currentTimeMillis())
    }

    suspend fun removeFood(foodId: String) = cartDao.remove(userId(), foodId)

    suspend fun placeCodOrder(customerName: String, phone: String, address: String, note: String): String {
        val uid = userId()
        val cartRows = cartDao.getCart(uid)
        if (cartRows.isEmpty()) throw IllegalStateException("Giỏ hàng đang trống.")
        if (customerName.isBlank() || phone.isBlank() || address.isBlank()) {
            throw IllegalArgumentException("Vui lòng nhập họ tên, số điện thoại và địa chỉ.")
        }
        val orderId = UUID.randomUUID().toString()
        val items = cartRows.map {
            OrderItemEntity(
                orderId = orderId, foodId = it.foodId, dish = it.dish, restaurant = it.restaurant,
                unitPrice = it.unitPrice, quantity = it.quantity, imageUrl = it.imageUrl,
            )
        }
        val order = OrderEntity(
            orderId = orderId, userId = uid,
            customerName = customerName.trim(), phone = phone.trim(), address = address.trim(), note = note.trim(),
            paymentMethod = "COD", status = "PENDING", syncStatus = "PENDING_SYNC",
            summary = summarize(items), totalAmount = cartRows.sumOf { it.unitPrice * it.quantity },
        )
        db.withTransaction {
            orderDao.insertOrder(order)
            orderDao.insertItems(items)
            cartDao.clear(uid)
        }
        if (network.isOnlineNow()) syncPendingOrders()
        return orderId
    }

    /** @return true nếu xong (không cần thử lại), false nếu WorkManager cần thử lại sau. */
    suspend fun syncPendingOrders(): Boolean {
        if (!network.isOnlineNow()) return false
        val uid = userIdFlow.value ?: return true // chưa đăng nhập thì chưa gửi được, không cần retry
        for (order in orderDao.pendingOrders(uid)) {
            val items = orderDao.itemsForOrder(order.orderId)
            try {
                val response = api.createOrder(
                    OrderDto(
                        id = order.orderId, // server dùng id làm khoá chống trùng khi retry
                        customerName = order.customerName, phone = order.phone, address = order.address,
                        note = order.note, paymentMethod = order.paymentMethod,
                        totalAmount = order.totalAmount, createdAt = order.createdAt,
                        items = items.map {
                            OrderItemDto(it.foodId, it.dish, it.restaurant, it.unitPrice, it.quantity, it.imageUrl)
                        },
                    ),
                )
                if (response.isSuccessful) {
                    orderDao.updateSyncState(order.orderId, "SYNCED", response.body()?.status ?: "CONFIRMED")
                } else if (response.code() in 400..499 && response.code() !in listOf(401, 408, 429)) {
                    orderDao.updateSyncState(order.orderId, "REJECTED", "REJECTED")
                } else {
                    return false
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return false
            }
        }
        return true
    }

    suspend fun refreshOrders(): Result<Unit> {
        if (!network.isOnlineNow()) return Result.failure(Exception("Đang offline, đang hiển thị đơn đã lưu trên máy."))
        val uid = userIdFlow.value ?: return Result.failure(Exception("Vui lòng đăng nhập để đồng bộ đơn hàng."))
        return try {
            val remote = api.getOrders()
            db.withTransaction {
                remote.forEach { dto ->
                    val id = dto.id ?: return@forEach
                    val existing = orderDao.findOrder(id)
                    val items = dto.items.orEmpty().mapNotNull { item ->
                        val foodId = item.foodId ?: return@mapNotNull null
                        OrderItemEntity(
                            orderId = id, foodId = foodId, dish = item.dish ?: "Món ăn",
                            restaurant = item.restaurant.orEmpty(), unitPrice = item.unitPrice ?: 0.0,
                            quantity = item.quantity ?: 1, imageUrl = item.imageUrl,
                        )
                    }
                    orderDao.insertOrder(
                        OrderEntity(
                            orderId = id, userId = uid,
                            customerName = dto.customerName ?: existing?.customerName.orEmpty(),
                            phone = dto.phone ?: existing?.phone.orEmpty(),
                            address = dto.address ?: existing?.address.orEmpty(),
                            note = dto.note ?: existing?.note.orEmpty(),
                            paymentMethod = dto.paymentMethod ?: "COD",
                            status = dto.status ?: "CONFIRMED", syncStatus = "SYNCED",
                            summary = existing?.summary ?: summarize(items),
                            totalAmount = dto.totalAmount ?: existing?.totalAmount ?: 0.0,
                            createdAt = dto.createdAt ?: existing?.createdAt ?: System.currentTimeMillis(),
                        ),
                    )
                    if (existing == null) orderDao.insertItems(items)
                }
            }
            syncPendingOrders()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Không tải được đơn hàng."))
        }
    }

    suspend fun reorder(orderId: String) {
        val rows = orderDao.itemsForOrder(orderId)
        if (rows.isEmpty()) throw IllegalStateException("Đơn hàng không có món để đặt lại.")
        val uid = userId()
        db.withTransaction {
            rows.forEach { old ->
                val current = cartDao.find(uid, old.foodId)
                cartDao.upsert(
                    CartItemEntity(
                        userId = uid, foodId = old.foodId, dish = old.dish, restaurant = old.restaurant, unitPrice = old.unitPrice,
                        imageUrl = old.imageUrl, quantity = (current?.quantity ?: 0) + old.quantity,
                    ),
                )
            }
        }
    }

    private fun summarize(items: List<OrderItemEntity>): String {
        val head = items.take(3).joinToString(", ") { "${it.dish} ×${it.quantity}" }
        return if (items.size > 3) "$head, ..." else head
    }

    companion object { const val GUEST = "guest" }
}
