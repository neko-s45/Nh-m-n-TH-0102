# Yêu cầu 7: tối ưu, bảo mật và đóng gói

File này nói rõ phần nào đã có trong code, phần nào cả nhóm phải tự làm trên máy (tạo keystore, build APK/AAB, chụp ảnh LeakCanary và Profiler) để có bằng chứng đưa vào báo cáo.

## 1. Đã có sẵn trong code

| Mục yêu cầu | Nằm ở đâu |
|---|---|
| EncryptedSharedPreferences | `core/SecureStore.kt`: lưu uid, email, tên của phiên đăng nhập (khoá AES256 trong Android Keystore) |
| Ẩn API key | khoá `api.key` và `base.url` nằm trong `local.properties` (đã `.gitignore`), đọc vào `BuildConfig` qua `app/build.gradle.kts`, `ApiClient` gắn vào header `X-API-Key` |
| Không để lộ file bí mật lên Git | `.gitignore` chặn `local.properties`, `keystore.properties`, `*.jks`, `app/google-services.json` |
| LeakCanary | thư viện `leakcanary-android` chỉ nằm trong bản **debug**, tự chạy khi mở app |
| Chống rò rỉ từ phía code | mọi Fragment gán `_binding = null` trong `onDestroyView()`, adapter gỡ khỏi RecyclerView, observer gắn `viewLifecycleOwner` |
| Cấu hình ký số | `signingConfigs.release` đọc `keystore.properties` |

**Lưu ý trung thực khi viết báo cáo:** API key trong `BuildConfig` được ẩn khỏi mã nguồn và Git, nhưng vẫn nằm trong file APK nên người có công cụ giải nén có thể đọc được. Muốn bí mật thật sự thì khoá phải nằm ở server. Hãy viết đúng như vậy thay vì nói "không thể lộ".

## 2. Tạo keystore (làm 1 lần, 1 người giữ)

Dùng `keytool` đi kèm Android Studio. Trên Windows nó thường nằm ở `C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe` (nếu cài chỗ khác thì tìm thư mục `jbr\bin`). Mở PowerShell tại thư mục project (thư mục có `settings.gradle.kts`):

```powershell
& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -v -keystore ngonnow-release.jks -alias ngonnow -keyalg RSA -keysize 2048 -validity 10000
```
keytool sẽ hỏi mật khẩu keystore, họ tên, tổ chức… và mật khẩu key (bấm Enter để dùng cùng mật khẩu). Sao chép `keystore.properties.example` thành `keystore.properties` rồi điền đúng mật khẩu vừa đặt.

- **Sao lưu `ngonnow-release.jks` và mật khẩu** ở nơi an toàn (mất là không ký lại được).
- **Không commit** `ngonnow-release.jks` và `keystore.properties`. Trước khi push luôn chạy `git status` để kiểm tra.

## 3. Build APK Release và AAB có chữ ký

Trong Android Studio: **Build → Generate Signed App Bundle / APK**.
1. Chọn **APK** hoặc **Android App Bundle**, bấm Next.
2. **Key store path** chọn `ngonnow-release.jks`, nhập mật khẩu, alias `ngonnow`, bấm Next.
3. Chọn bản **release**, bấm **Create** (làm 2 lần để có cả APK lẫn AAB).
4. Khi xong, Android Studio báo đường dẫn file. Thường là `app/release/app-release.apk` và `app/release/app-release.aab`.

(Khung project không kèm `gradlew`, nên dùng menu Android Studio như trên là cách đơn giản nhất.)

**Kiểm tra chữ ký để chụp ảnh đưa vào báo cáo:**
```powershell
# APK: dùng apksigner trong Android SDK (đổi <phiên bản> cho đúng thư mục có trên máy)
& "$env:LOCALAPPDATA\Android\Sdk\build-tools\<phiên bản>\apksigner.bat" verify --verbose --print-certs app\release\app-release.apk

# APK hoặc AAB: keytool hiện chứng chỉ ký
& "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -printcert -jarfile app\release\app-release.aab
```
Nếu thấy thông tin chứng chỉ (Owner, Valid from…) khớp với keystore của bạn nghĩa là đã ký thành công. Cài thử APK release lên điện thoại hoặc emulator và chạy các luồng chính, vì bản release đôi khi lỗi mà bản debug không lỗi.

## 4. LeakCanary và Android Profiler (mỗi người làm với màn của mình)

**LeakCanary** (chạy bản debug trên emulator hoặc máy thật):
1. Vào từng màn của mình rồi thoát ra, lặp lại 5 đến 10 lần. Xoay ngang rồi xoay dọc màn hình vài lần.
2. Nếu có rò rỉ, thông báo của LeakCanary hiện lên và có mục chi tiết đường dẫn rò rỉ. Chụp ảnh lại, đọc dòng đường dẫn để tìm nguyên nhân rồi sửa.
3. Sau khi sửa, lặp lại kịch bản đến khi không còn thông báo. Chụp ảnh **màn hình LeakCanary không có rò rỉ** (mục Leaks trống) làm bằng chứng.

Kịch bản gợi ý: Đăng nhập → Trang chủ → Chi tiết món → Giỏ hàng → Thanh toán → Đơn hàng → Cá nhân → Đăng xuất → Đăng nhập tài khoản khác.

**Android Profiler** (View → Tool Windows → Profiler, chạy app từ Android Studio):
- **Memory:** đi qua các màn rồi bấm nút Dump Java heap, chụp biểu đồ bộ nhớ ổn định (không tăng mãi sau mỗi lần vào/ra màn hình).
- **Network:** mở màn gọi server (Trang chủ, Đơn hàng, Cá nhân), chụp danh sách request và thời gian phản hồi.
- **CPU:** ghi lại lúc cuộn danh sách món để chứng minh RecyclerView mượt.

## 5. Tuỳ chọn: bật R8 (thu nhỏ và làm rối mã)

Hiện `isMinifyEnabled = false` vì R8 có thể đổi tên các lớp mà Gson và Room dùng reflection, gây lỗi chỉ xuất hiện ở bản release. File `app/proguard-rules.pro` đã có sẵn quy tắc giữ lại. Nếu muốn bật để lấy điểm "tối ưu":
1. Đổi `isMinifyEnabled = true` trong `app/build.gradle.kts` (khối `release`).
2. Build bản release và **test kỹ**: đăng nhập, xem menu, thêm giỏ, đặt đơn, đồng bộ. Gặp lỗi lạ thì thêm quy tắc `-keep` cho lớp bị lỗi hoặc đặt lại `false`.

Chỉ bật khi đã test, không thì để `false` và ghi chú rõ trong báo cáo.

## 6. Bằng chứng cần có trong báo cáo (tick khi xong)

- [ ] Ảnh `keytool -printcert` hoặc `apksigner verify` của file APK release
- [ ] File AAB đã ký (và ảnh kiểm tra)
- [ ] Ảnh LeakCanary không còn rò rỉ ở các màn (mỗi người ít nhất 1 ảnh)
- [ ] Ảnh Profiler: Memory, Network (mỗi người ít nhất 1 ảnh)
- [ ] Ảnh `local.properties` đã bị Git bỏ qua (`git check-ignore -v local.properties`)
- [ ] Đoạn mô tả EncryptedSharedPreferences và cách ẩn API key (kèm lưu ý ở mục 1)
