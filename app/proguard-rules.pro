# Chỉ có tác dụng khi bật isMinifyEnabled = true trong app/build.gradle.kts (mặc định đang TẮT).
# Hướng dẫn bật và kiểm thử: docs/YEU_CAU_7_DONG_GOI_VA_KIEM_TRA.md, mục 5.

-keepattributes Signature, *Annotation*, InnerClasses, EnclosingMethod

# Gson đọc/ghi các lớp này bằng reflection nên không được đổi tên trường
-keep class com.nhom.ngonnow.data.remote.** { *; }
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# Room: giữ Entity (tên cột lấy từ tên trường)
-keep class com.nhom.ngonnow.data.local.** { *; }
