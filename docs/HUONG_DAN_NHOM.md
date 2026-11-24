# Hướng dẫn cho Người 2 và Người 3

Khung chung và Luồng 1 (Người 1) đã chạy được. File này chỉ cách cắm phần của bạn vào mà ít đụng code của nhau.

## A. Cài đặt máy (làm 1 lần)

1. Cài **Android Studio Koala 2024.1.1 trở lên**, **Node 18+**, **Git**.
2. Clone repo vào đường dẫn **ngắn, không dấu, ngoài OneDrive**, ví dụ `C:\Projects\NgonNow` (đường dẫn có chữ có dấu sẽ làm Gradle báo lỗi).
3. Xin Người 1 file **`google-services.json`**, đặt vào thư mục **`app/`** (cùng cấp `app/build.gradle.kts`). File này không có trong Git.
4. Sao chép `local.properties.example` thành `local.properties` (nếu Android Studio đã tạo sẵn thì chỉ thêm 2 dòng `api.key=dev-key` và `base.url=http://10.0.2.2:3000/` vào cuối, giữ nguyên dòng `sdk.dir`).
5. Mở thư mục repo (thư mục có `settings.gradle.kts`) bằng Android Studio, đợi Gradle sync, bấm Run.
6. Chạy server khi cần test online: `cd server` rồi `node server.js`.
7. Muốn đăng nhập thử thì đăng ký 1 tài khoản mới trong app.

Gặp lỗi `NoSuchFileException ... .gradle\caches`: đóng Android Studio, xoá thư mục `C:\Users\<tên>\.gradle\caches\transforms-4` rồi sync lại.

## B. Quy trình Git

```bash
git checkout main && git pull
git checkout -b feature/menu          # Người 2   (Người 3: feature/orders)
# ... làm việc, commit nhỏ theo từng lớp ...
git add .
git commit -m "menu: thêm Room cho foods"
git push -u origin feature/menu
```
Rồi tạo **Pull Request** trên GitHub, nhờ 1 bạn khác xem trước khi merge vào `main`. Trước khi bắt đầu mỗi buổi làm: `git pull origin main` để lấy phần mới của người khác.

- Commit riêng cho từng lớp (UI, ViewModel, Room, API). Báo cáo cần chứng minh phần việc của từng người dựa trên commit.
- Trước khi commit, chạy `git status` và chắc chắn **không có** `local.properties`, `google-services.json`, `*.jks`, `keystore.properties`.

## C. File riêng của mỗi người và 3 chỗ dùng chung

Mỗi người tạo **file mới** cho phần của mình, đừng sửa file của người khác:

| Loại | Người 2 | Người 3 |
|---|---|---|
| Entity | `data/local/CatalogEntities.kt` | `data/local/OrderEntities.kt` |
| DAO | `data/local/CatalogDaos.kt` | `data/local/OrderDaos.kt` |
| DTO | `data/remote/CatalogDtos.kt` | `data/remote/OrderDtos.kt` |
| API (Retrofit) | `data/remote/CatalogApi.kt` | `data/remote/OrderApi.kt` |
| Repository | `data/repo/CatalogRepository.kt` | `data/repo/OrderRepository.kt` |
| Giao diện | `ui/home`, `ui/detail` | `ui/cart`, `ui/checkout`, `ui/orders` |

Chỉ có **3 file chung** phải sửa, và mỗi file đã chừa sẵn dòng riêng cho từng người: `AppDatabase.kt`, `NgonNowApp.kt`, `res/navigation/nav_graph.xml`. Khi merge gặp xung đột ở đây thì giữ cả hai phần.

## D. Các bước thêm một tính năng (làm theo mẫu của `ui/profile`)

Thay `Xyz` bằng tên của bạn (ví dụ `Food`, `Order`).

**1. Entity + DAO (Room)**
```kotlin
// data/local/XyzEntities.kt
@Entity(tableName = "xyz")
data class XyzEntity(@PrimaryKey val id: String, val name: String /* ... */)

// data/local/XyzDaos.kt
@Dao
interface XyzDao {
    @Query("SELECT * FROM xyz") fun observeAll(): LiveData<List<XyzEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertAll(items: List<XyzEntity>)
}
```
Khai báo vào `AppDatabase.kt`: thêm `XyzEntity::class` vào `entities`, thêm `abstract fun xyzDao(): XyzDao`, và **tăng `version` lên 1** mỗi lần đổi cấu trúc bảng (DB đang dùng `fallbackToDestructiveMigration` nên dữ liệu cũ bị xoá, không cần viết migration).

**2. DTO + API (Retrofit + Gson)**
```kotlin
// data/remote/XyzApi.kt
interface XyzApi {
    @GET("catalog") suspend fun catalog(): CatalogDto
}
```
Tạo bằng `ApiClient.service(XyzApi::class.java)`. Request tự có `X-API-Key` và Firebase token, không cần thêm. Server đã có sẵn: `GET /catalog`, `POST /reviews`, `GET /reviews/{foodId}`, `POST /orders`, `GET /orders`.

**3. Repository (offline-first)**: ghi Room trước, có mạng thì gọi API, đọc luôn từ Room.
```kotlin
class XyzRepository(db: AppDatabase, private val api: XyzApi, private val network: NetworkMonitor) {
    private val dao = db.xyzDao()
    val items: LiveData<List<XyzEntity>> = dao.observeAll()

    suspend fun refresh(): Result<Unit> {
        if (!network.isOnlineNow()) return Result.failure(Exception("Đang offline"))
        return try { dao.upsertAll(api.fetch().map { it.toEntity() }); Result.success(Unit) }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { Result.failure(Exception(e.message ?: "Lỗi")) }
    }
}
```
Khai báo trong `NgonNowApp.kt`: `val xyzRepository by lazy { XyzRepository(database, ApiClient.service(XyzApi::class.java), networkMonitor) }`.

**4. ViewModel (LiveData + 3 trạng thái)**
```kotlin
class XyzViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as NgonNowApp).xyzRepository
    val items = repo.items
    private val _state = MutableLiveData<UiState<Unit>>()
    val state: LiveData<UiState<Unit>> = _state

    fun refresh() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            _state.value = repo.refresh().fold({ UiState.Success(Unit) }, { UiState.Error(it.message ?: "Lỗi") })
        }
    }
}
```

**5. Fragment + layout XML**: layout dùng `ConstraintLayout`, danh sách dùng `RecyclerView` + `MaterialCardView` (xem `item_address.xml` và `AddressAdapter.kt`). Fragment dùng ViewBinding đúng khuôn của `ProfileFragment.kt`: `_binding` rồi gán `null` trong `onDestroyView()` (tránh rò rỉ bộ nhớ). Quan sát `viewModel.state` để hiện Loading / Success / Error và quan sát `viewModel.items` để cập nhật danh sách. Ảnh tải bằng Coil: `imageView.load(url)`.

**6. Điều hướng**: trong `nav_graph.xml`, đổi `android:name` của màn tạm thành Fragment thật rồi xoá class tạm tương ứng trong `ui/placeholder/PlaceholderFragments.kt`. Người 2: `homeFragment` (thêm `detailFragment` nếu cần). Người 3: `cartFragment`, `ordersFragment` (thêm `checkoutFragment`).

## E. Những thứ có sẵn để dùng

| Cần | Dùng |
|---|---|
| Người dùng hiện tại | `(application as NgonNowApp).secureStore.uid` |
| Có mạng không | `networkMonitor.isOnlineNow()` hoặc `networkMonitor.isOnline` (LiveData) |
| 3 trạng thái UI | `core/UiState.kt` (Loading, Success, Error) |
| Thông báo một lần (Toast) | `Event` trong `core/UiState.kt` (xem `ProfileViewModel`) |
| Banner "Đang offline" | tự hiện trong `MainActivity`, không cần làm lại |
| Gửi lại khi có mạng | `ProfileRepository` làm mẫu: cờ `pendingSync` trong Room, đẩy lên khi online |

**Giữa các luồng:** Người 3 viết hàm thêm vào giỏ (ví dụ `addToCart(foodId)`) để màn Chi tiết của Người 2 gọi. Trong lúc chờ nhau, dùng dữ liệu giả để làm màn riêng của mình.

## F. Yêu cầu môn mà mỗi người phải tự làm và có bằng chứng

- Kotlin 100%, ViewBinding (không dùng `findViewById`), ViewModel + LiveData.
- UI: ConstraintLayout, RecyclerView + CardView, điều hướng Bottom Navigation (đã có khung).
- Room (Entity, DAO, Singleton), Retrofit + Gson + Coroutines, đủ 3 trạng thái Loading / Success / Error.
- Offline: chức năng nào chạy khi offline, chức năng nào cần mạng (có thông báo rõ ràng).
- Mỗi người chạy **LeakCanary** (đã bật sẵn ở bản debug, có rò rỉ thì sẽ hiện thông báo) và **Android Profiler** trên màn của mình, chụp ảnh đưa vào báo cáo.
- **Người 3**: Keystore + ký APK Release / AAB. Tạo keystore, **không commit**, cấu hình `signingConfigs` đọc từ `keystore.properties`.
