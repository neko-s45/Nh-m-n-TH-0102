# NgonNow – bản đầy đủ (Người 1 + Người 2 + Người 3 đã ghép)

Bao gồm: khung + Luồng 1 của repo, phần Người 2 (menu, đánh giá, tìm kiếm), phần Người 3 (giỏ hàng, COD, đơn hàng, quán đã ăn,
ký số release), đã nối nút "Thêm vào giỏ", AppDatabase version 3. Đã đặt sẵn `app/google-services.json` (project `ngonnow`)
và `local.properties` (api.key, base.url) để mở là chạy. Hai file này bị `.gitignore` chặn, KHÔNG commit.

## Chạy thử (5 bước)
1. Giải nén vào đường dẫn ngắn, không dấu, ngoài OneDrive, ví dụ `C:\Projects\NgonNow`.
2. Mở **Android Studio** (Koala 2024.1.1 trở lên) > Open > chọn thư mục có `settings.gradle.kts`. Đợi Gradle Sync xong
   (lần đầu tải Gradle 8.7 và thư viện, cần mạng). Android Studio tự thêm dòng `sdk.dir` vào `local.properties`, đừng xoá.
3. Mở terminal: `cd server` rồi `node server.js` (cần Node 18+). Mặc định cổng 3000, API key `dev-key`, chế độ dev.
   Emulator gọi máy tính qua `10.0.2.2` nên khớp sẵn với `base.url`. Điện thoại thật: đổi `base.url` thành `http://IP-máy-tính:3000/`.
4. Firebase Console (project `ngonnow`) > Authentication > Sign-in method: **bật Email/Password** nếu chưa bật.
5. Bấm Run, đăng ký một tài khoản mới trong app. **Email phải dạng `tenban@gmail.com`** (đăng ký, đăng nhập, quên mật khẩu đều kiểm tra;
   email khác như @yahoo.com sẽ bị báo lỗi; tài khoản thử cũ không phải Gmail sẽ không đăng nhập được, hãy đăng ký lại bằng Gmail).

## Nếu gặp lỗi
- Lỗi biên dịch: chép nguyên thông báo ở tab **Build** gửi lại để sửa (bản này chưa được build thử trên máy có Android SDK).
- `NoSuchFileException ... .gradle\caches`: đóng Android Studio, xoá `C:\Users\<tên>\.gradle\caches\transforms-4`, Sync lại.
- App crash lúc mở sau khi từng cài bản cũ: gỡ app khỏi máy ảo rồi chạy lại (schema Room đã đổi).
- Không tải được menu: kiểm tra `node server.js` đang chạy và `base.url` đúng.

## Kịch bản kiểm tra nhanh
1. Trang chủ tự tải 50 món. Tìm "pho" (không dấu), lọc "Combo & Deal", sắp xếp "Gần nhất".
2. Vào chi tiết món > đánh giá 5 sao > Thêm vào giỏ hàng.
3. Giỏ hàng > Đặt hàng (họ tên, số điện thoại, địa chỉ tự điền từ hồ sơ) > chọn COD.
4. Bật chế độ máy bay: tìm kiếm, giỏ hàng, đặt COD vẫn chạy; đơn hiện "Chờ đồng bộ"; tab **Quán đã ăn** hiện quán vừa đặt.
5. Tắt chế độ máy bay: đơn tự chuyển "Đã xác nhận" (xem `server/data.json`).

## Đóng gói APK/AAB có chữ ký (yêu cầu 7)
1. Tạo keystore: `keytool -genkeypair -v -keystore ngonnow-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias ngonnow`
2. Tạo `keystore.properties` cạnh `settings.gradle.kts`: `storeFile=ngonnow-release.jks`, `storePassword=...`, `keyAlias=ngonnow`, `keyPassword=...`
   (đã bị `.gitignore` chặn; KHÔNG commit `.jks`).
3. Android Studio: **Build > Generate Signed App Bundle / APK** (khung không có gradlew), hoặc chạy `gradle wrapper --gradle-version 8.7`
   một lần rồi `gradlew assembleRelease` / `gradlew bundleRelease`.
4. Chụp ảnh kết quả `keytool -printcert -jarfile app-release.apk` cho báo cáo.

## Việc còn lại của nhóm (không làm hộ được)
LeakCanary + Android Profiler: chạy và chụp ảnh các màn Home, Detail, Cart, Checkout, Orders, Profile.
Thanh toán online: chỉ có lựa chọn trên giao diện, báo "chưa cấu hình".
