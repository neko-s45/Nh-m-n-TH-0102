package com.nhom.ngonnow.data.repo

import androidx.lifecycle.LiveData
import com.nhom.ngonnow.core.NetworkMonitor
import com.nhom.ngonnow.data.local.AddressEntity
import com.nhom.ngonnow.data.local.AppDatabase
import com.nhom.ngonnow.data.local.ProfileEntity
import com.nhom.ngonnow.data.remote.AddressDto
import com.nhom.ngonnow.data.remote.ApiService
import com.nhom.ngonnow.data.remote.ProfileDto
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException
import java.util.UUID

/**
 * NGƯỜI 1: hồ sơ và sổ địa chỉ. Offline-first:
 *  - Luôn ghi vào Room trước (đánh dấu pendingSync) nên offline vẫn xem/sửa được.
 *  - Có mạng thì đẩy lên server (Retrofit) và kéo dữ liệu mới về.
 */
class ProfileRepository(
    db: AppDatabase,
    private val api: ApiService,
    private val network: NetworkMonitor,
) {
    private val profileDao = db.profileDao()
    private val addressDao = db.addressDao()

    fun profile(uid: String): LiveData<ProfileEntity?> = profileDao.observe(uid)
    fun addresses(uid: String): LiveData<List<AddressEntity>> = addressDao.observe(uid)

    suspend fun ensureLocal(uid: String, name: String, email: String) {
        if (profileDao.get(uid) == null) {
            profileDao.upsert(ProfileEntity(uid, name, "", email, pendingSync = true, updatedAt = now()))
        }
    }

    /** Trả về true nếu đã gửi được lên server, false nếu mới lưu trên máy. */
    suspend fun saveProfile(uid: String, name: String, phone: String): Boolean {
        val cur = profileDao.get(uid) ?: return false
        profileDao.upsert(cur.copy(name = name.trim(), phone = phone.trim(), pendingSync = true, updatedAt = now()))
        return refresh(uid).isSuccess
    }

    suspend fun addAddress(uid: String, label: String, line: String): Boolean {
        addressDao.upsert(
            AddressEntity(
                id = UUID.randomUUID().toString(), uid = uid,
                label = label.trim().ifBlank { "Nhà" }, line = line.trim(),
                pendingSync = true, deleted = false, updatedAt = now(),
            )
        )
        return refresh(uid).isSuccess
    }

    suspend fun deleteAddress(uid: String, id: String): Boolean {
        val cur = addressDao.get(id) ?: return true
        addressDao.upsert(cur.copy(deleted = true, pendingSync = true, updatedAt = now()))
        return refresh(uid).isSuccess
    }

    /** Đẩy thay đổi đang chờ rồi kéo dữ liệu mới nhất từ server về. */
    suspend fun refresh(uid: String): Result<Unit> = online {
        pushPending(uid)
        pull(uid)
    }

    private suspend fun pushPending(uid: String) {
        profileDao.get(uid)?.takeIf { it.pendingSync }?.let { p ->
            api.putProfile(ProfileDto(p.uid, p.name, p.phone, p.email, p.updatedAt))
            profileDao.markSynced(uid, p.updatedAt)
        }
        for (a in addressDao.pending(uid)) {
            if (a.deleted) {
                api.deleteAddress(a.id)
                addressDao.deleteById(a.id)
            } else {
                api.putAddress(a.id, AddressDto(a.id, a.label, a.line, a.updatedAt))
                addressDao.markSynced(a.id, a.updatedAt)
            }
        }
    }

    private suspend fun pull(uid: String) {
        // Hồ sơ: chỉ ghi đè khi máy không có thay đổi chờ gửi
        try {
            val remote = api.getProfile()
            val local = profileDao.get(uid)
            if (local == null || !local.pendingSync) {
                profileDao.upsert(ProfileEntity(uid, remote.name, remote.phone, remote.email, false, remote.updatedAt))
            }
        } catch (e: HttpException) {
            if (e.code() != 404) throw e // 404 = server chưa có hồ sơ, bỏ qua
        }

        // Địa chỉ: bản trên server thắng, trừ mục đang chờ gửi
        val remoteList = api.getAddresses()
        for (r in remoteList) {
            if (addressDao.get(r.id)?.pendingSync == true) continue
            addressDao.upsert(AddressEntity(r.id, uid, r.label, r.line, false, false, r.updatedAt))
        }
        val remoteIds = remoteList.map { it.id }.toSet()
        addressDao.syncedIds(uid).filter { it !in remoteIds }.forEach { addressDao.deleteById(it) }
    }

    private suspend fun online(block: suspend () -> Unit): Result<Unit> {
        if (!network.isOnlineNow()) return Result.failure(Exception("Đang offline"))
        return try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            Result.failure(Exception(if (e.code() == 401) "Phiên đăng nhập hết hạn hoặc sai API key" else "Server lỗi (${e.code()})"))
        } catch (e: IOException) {
            Result.failure(Exception("Không kết nối được server"))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Đã xảy ra lỗi"))
        }
    }

    private fun now() = System.currentTimeMillis()
}
