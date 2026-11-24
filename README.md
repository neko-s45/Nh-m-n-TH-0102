# NgonNow – Ứng dụng đặt đồ ăn (Kotlin · XML · MVVM · Room · Retrofit · Firebase)

Single Activity + Fragments + Bottom Navigation. ViewBinding, ViewModel + LiveData, Room (offline), Retrofit + Gson + Coroutines, Firebase Authentication, EncryptedSharedPreferences.

## 1. Chạy lần đầu (mỗi thành viên làm 1 lần)

1. **Firebase** (nhóm tạo chung 1 project): Firebase Console → Add project → Authentication → bật **Email/Password** → thêm app Android với package `com.nhom.ngonnow` → tải `google-services.json` đặt vào thư mục `app/`.
   File này đã được `.gitignore`, **chia sẻ trong group chat, không commit**. Thiếu file thì app vẫn chạy nhưng đăng ký/đăng nhập báo "Chưa cấu hình Firebase".
2. **Khoá API + địa chỉ server**: sao chép `local.properties.example` thành `local.properties` (đã `.gitignore`), giữ nguyên dòng `sdk.dir` Android Studio tự thêm.
3. **Server** (Node 18+):
   ```bash
   cd server
   API_KEY=dev-key node server.js
   ```
   - Mặc định `AUTH_MODE=dev` (chỉ giải mã token, tiện để test).
   - Chạy kiểm tra chữ ký thật: `AUTH_MODE=firebase FIREBASE_PROJECT_ID=<id project> API_KEY=dev-key node server.js`
4. Mở thư mục bằng **Android Studio Koala 2024.1.1+ (JDK 17)** → Gradle sync → Run. Emulator tự nối server qua `10.0.2.2`; điện thoại thật sửa `base.url` trong `local.properties` thành IP máy tính.

## 2. Cấu trúc và ranh giới 3 luồng

```
app/src/main/java/com/nhom/ngonnow/
├─ NgonNowApp.kt, MainActivity.kt         khung chung (Single Activity, Bottom Nav, banner offline)
├─ core/                                   UiState (Loading/Success/Error), NetworkMonitor, SecureStore (mã hoá)
├─ data/local/                             AppDatabase (Singleton) + Entities.kt + Daos.kt   <- mỗi người thêm phần của mình
├─ data/remote/                            ApiClient (gắn X-API-Key + Firebase token), ApiService.kt, Dtos.kt
├─ data/repo/                              Repository của từng luồng
└─ ui/<luồng>/                             Fragment + ViewModel
```

| Người | Thư mục / file của mình |
|---|---|
| 1 – Tài khoản, hồ sơ | `ui/auth`, `ui/profile`, `AuthRepository`, `ProfileRepository` (ĐÃ LÀM XONG) |
| 2 – Menu, đánh giá | `ui/home`, `ui/detail`, `CatalogRepository` – thay `HomeFragment` placeholder trong `nav_graph.xml` |
| 3 – Giỏ hàng, đơn hàng | `ui/cart`, `ui/checkout`, `ui/orders`, `OrderRepository` – thay `CartFragment`, `OrdersFragment` placeholder |

**Cách thêm phần của mình (Người 2, 3):** đọc `docs/HUONG_DAN_NHOM.md`. Tóm tắt: mỗi người tạo **file riêng** cho Entity, DAO, DTO, API, Repository (ví dụ `CatalogEntities.kt`, `CatalogApi.kt`, `OrderRepository.kt`), chỉ sửa 3 file chung `AppDatabase.kt`, `NgonNowApp.kt`, `nav_graph.xml` (đã chừa sẵn dòng cho từng người).

Lấy user hiện tại: `(application as NgonNowApp).secureStore.uid`. Mẫu để bắt chước: `ui/profile` + `ProfileRepository` (Room → LiveData → UI, đẩy lên server khi có mạng).

## 3. Git

- `main` chỉ chứa code đã chạy được; không push thẳng.
- Nhánh: `feature/auth`, `feature/menu`, `feature/orders`; merge bằng Pull Request, người khác review.
- **Tuyệt đối không commit**: `local.properties`, `google-services.json`, `*.jks`, `keystore.properties` (đã nằm trong `.gitignore`).
- Mỗi người commit riêng cho từng lớp (UI, ViewModel, Room, API) để báo cáo chứng minh phần việc.

## 4. Luồng 1 đã làm (Người 1)

| Tính năng | Online | Offline |
|---|---|---|
| Đăng ký / đăng nhập / quên mật khẩu (Firebase Auth) | Có | Bị chặn, báo "cần kết nối mạng" |
| Mở lại app | Vào thẳng Trang chủ nhờ phiên mã hoá (EncryptedSharedPreferences) | Giống online |
| Xem / sửa hồ sơ, thêm / xoá địa chỉ | Lưu Room rồi đẩy lên server (`PUT /me`, `PUT /me/addresses/{id}`) | Lưu Room, hiện nhãn "CHỜ ĐỒNG BỘ", tự gửi khi có mạng |

Kịch bản demo: đăng ký → thêm địa chỉ → bật chế độ máy bay → thêm địa chỉ nữa (có nhãn chờ đồng bộ) → tắt chế độ máy bay → nhãn biến mất, kiểm tra `server/data.json`.

## 5. Việc còn lại theo yêu cầu môn

- [ ] Người 2, 3 hoàn thiện luồng của mình theo mục 2.
- [ ] Người 3: Keystore + ký APK Release / AAB (khai báo `signingConfigs` trong `app/build.gradle.kts`).
- [ ] Cả nhóm: chạy LeakCanary (đã bật sẵn cho bản debug) và Android Profiler trên màn của mình, chụp ảnh đưa vào báo cáo.
- [ ] Văn bản hiển thị đang viết thẳng trong layout; nếu giảng viên yêu cầu thì chuyển sang `strings.xml`.
