package com.nhom.ngonnow.data.repo

import androidx.room.withTransaction
import com.nhom.ngonnow.core.NetworkMonitor
import com.nhom.ngonnow.data.local.AppDatabase
import com.nhom.ngonnow.data.local.CategoryEntity
import com.nhom.ngonnow.data.local.FoodEntity
import com.nhom.ngonnow.data.local.ReviewEntity
import com.nhom.ngonnow.data.remote.CatalogApi
import com.nhom.ngonnow.data.remote.CatalogDto
import com.nhom.ngonnow.data.remote.FoodDetailDto
import com.nhom.ngonnow.data.remote.ReviewDto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.io.IOException
import java.text.Normalizer
import java.util.Locale
import java.util.UUID

enum class ReviewResult { SENT, QUEUED, REJECTED }

/**
 * NGƯỜI 2: menu + đánh giá (offline-first). Luôn đọc từ Room; có mạng thì làm mới từ server.
 * Xem menu, tìm kiếm, lọc, sắp xếp: chạy offline. Làm mới menu, tải đánh giá của người khác: cần mạng.
 */
class CatalogRepository(
    private val db: AppDatabase,
    private val api: CatalogApi,
    private val network: NetworkMonitor,
) {
    val foods: Flow<List<FoodEntity>> = db.foodDao().observeAll()
    val categories: Flow<List<CategoryEntity>> = db.categoryDao().observeAll()

    fun food(id: String): Flow<FoodEntity?> = db.foodDao().observeById(id)
    fun reviews(foodId: String): Flow<List<ReviewEntity>> = db.reviewDao().observeForFood(foodId)

    suspend fun refresh(): Result<Unit> {
        if (!network.isOnlineNow()) {
            return Result.failure(Exception("Đang offline, đang hiển thị menu đã lưu trên máy."))
        }
        return try {
            val catalog = api.getCatalog()
            val foodRows = toFoodEntities(catalog)
            // Server trả rỗng thì giữ dữ liệu cũ, không xoá menu đang có
            if (foodRows.isEmpty()) throw IOException("Server trả về menu rỗng, giữ lại dữ liệu đã lưu.")
            val categoryRows = catalog.categories.orEmpty().mapIndexedNotNull { index, c ->
                c.name?.let { CategoryEntity(it, c.icon.orEmpty(), index) }
            }
            db.withTransaction {
                db.categoryDao().deleteAll()
                db.foodDao().deleteAll()
                db.categoryDao().insertAll(categoryRows)
                db.foodDao().insertAll(foodRows)
            }
            syncPendingReviews()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Không tải được menu."))
        }
    }

    /** Lấy đánh giá của mọi người về một món (cần mạng). Offline thì giữ nguyên dữ liệu trong Room. */
    suspend fun refreshReviews(foodId: String): Result<Unit> {
        if (!network.isOnlineNow()) return Result.failure(Exception("Đang offline."))
        return try {
            val rows = api.getReviews(foodId).mapNotNull { dto ->
                val id = dto.id ?: return@mapNotNull null
                ReviewEntity(
                    id = id, foodId = foodId, userId = dto.userId.orEmpty(),
                    userName = dto.userName ?: "Người dùng", rating = (dto.rating ?: 5).coerceIn(1, 5),
                    text = dto.text.orEmpty(), createdAt = dto.createdAt ?: 0L, synced = true,
                )
            }
            db.reviewDao().upsertAll(rows)
            syncPendingReviews()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Không tải được đánh giá."))
        }
    }

    /** Luôn lưu Room trước; có mạng thì gửi, lỗi tạm thời thì để hàng chờ gửi lại sau. */
    suspend fun submitReview(foodId: String, userId: String, userName: String, rating: Int, text: String): ReviewResult {
        val review = ReviewEntity(
            id = UUID.randomUUID().toString(), foodId = foodId, userId = userId, userName = userName,
            rating = rating, text = text, createdAt = System.currentTimeMillis(), synced = false,
        )
        db.reviewDao().upsert(review)
        if (!network.isOnlineNow()) return ReviewResult.QUEUED
        return try {
            val response = api.postReview(review.toDto())
            when {
                response.isSuccessful -> { db.reviewDao().markSynced(review.id); ReviewResult.SENT }
                isPermanentRejection(response.code()) -> { db.reviewDao().markRejected(review.id); ReviewResult.REJECTED }
                else -> ReviewResult.QUEUED
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ReviewResult.QUEUED
        }
    }

    suspend fun syncPendingReviews() {
        if (!network.isOnlineNow()) return
        for (review in db.reviewDao().getPending()) {
            try {
                val response = api.postReview(review.toDto())
                when {
                    response.isSuccessful -> db.reviewDao().markSynced(review.id)
                    response.code() == 401 -> return // chưa đăng nhập hoặc token hết hạn: dừng, thử lại sau
                    isPermanentRejection(response.code()) -> db.reviewDao().markRejected(review.id)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return
            }
        }
    }

    private fun isPermanentRejection(code: Int) = code in 400..499 && code != 401 && code != 408 && code != 429

    private fun ReviewEntity.toDto() = ReviewDto(
        id = id, foodId = foodId, rating = rating, text = text, userName = userName, createdAt = createdAt,
    )

    private fun toFoodEntities(catalog: CatalogDto): List<FoodEntity> =
        catalog.foods.orEmpty().mapNotNull { f ->
            val id = f.id ?: return@mapNotNull null
            val dish = f.dish ?: return@mapNotNull null
            val restaurant = f.restaurant.orEmpty()
            val category = f.category.orEmpty()
            val detail: FoodDetailDto? = catalog.details?.get(category) ?: catalog.fallbackDetail
            FoodEntity(
                id = id, restaurant = restaurant, dish = dish, category = category,
                rating = f.rating ?: 0.0, timeText = f.time.orEmpty(), distanceText = f.distance.orEmpty(),
                distanceKm = parseKm(f.distance), price = f.price ?: 0.0,
                originalPrice = f.originalPrice ?: f.price ?: 0.0, discount = f.discount.orEmpty(),
                imageUrl = f.imageUrl, isCombo = f.isCombo ?: false,
                searchText = normalizeText("$dish $restaurant $category"),
                origin = detail?.origin.orEmpty(), story = detail?.story.orEmpty(),
                ingredients = detail?.ingredients.orEmpty().joinToString("\n"),
                process = detail?.process.orEmpty().joinToString("\n"),
            )
        }

    private fun parseKm(text: String?): Double =
        text?.let { Regex("""\d+(?:[.,]\d+)?""").find(it)?.value?.replace(',', '.')?.toDoubleOrNull() } ?: 999.0
}

/** Bỏ dấu tiếng Việt và đưa về chữ thường để tìm kiếm không phân biệt dấu. */
fun normalizeText(value: String): String =
    Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .replace('đ', 'd').replace('Đ', 'D')
        .lowercase(Locale.ROOT).trim()
