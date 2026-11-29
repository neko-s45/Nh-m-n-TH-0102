package com.nhom.ngonnow.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Room Database (Singleton). Cả nhóm dùng chung một database.
 * Khi thêm Entity: khai báo vào `entities`, thêm `abstract fun xxxDao()`, TĂNG `version` lên 1.
 * (Đang dùng fallbackToDestructiveMigration nên không cần viết migration trong lúc phát triển.)
 */
@Database(
    entities = [
        // --- Người 1 ---
        ProfileEntity::class,
        AddressEntity::class,

        // --- Người 2 ---
        FoodEntity::class,
        CategoryEntity::class,
        ReviewEntity::class,

        // --- Người 3 ---
        CartItemEntity::class,
        OrderEntity::class,
        OrderItemEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun addressDao(): AddressDao

    // --- Người 2 ---
    abstract fun foodDao(): FoodDao
    abstract fun categoryDao(): CategoryDao
    abstract fun reviewDao(): ReviewDao

    // --- Người 3 ---
    abstract fun cartDao(): CartDao
    abstract fun orderDao(): OrderDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext, AppDatabase::class.java, "ngonnow.db",
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
    }
}
