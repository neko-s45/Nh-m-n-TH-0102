import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
}

// Chỉ áp dụng Firebase khi đã có app/google-services.json (tải từ Firebase Console)
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

// Đọc API key và địa chỉ server từ local.properties (không commit lên Git)
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.nhom.ngonnow"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.nhom.ngonnow"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "API_KEY", "\"${localProps.getProperty("api.key", "dev-key")}\"")
        buildConfigField("String", "BASE_URL", "\"${localProps.getProperty("base.url", "http://10.0.2.2:3000/")}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // NGƯỜI 3: cấu hình signingConfig (Keystore) ở đây khi đóng gói APK/AAB
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    // AndroidX + Material (XML, ConstraintLayout, RecyclerView, CardView)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.cardview:cardview:1.0.0")
    implementation("androidx.fragment:fragment-ktx:1.8.1")
    implementation("androidx.activity:activity-ktx:1.9.0")

    // MVVM: ViewModel + LiveData
    val lifecycle = "2.8.3"
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:$lifecycle")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:$lifecycle")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:$lifecycle")

    // Navigation (Single Activity + Fragments + Bottom Navigation)
    implementation("androidx.navigation:navigation-fragment-ktx:2.7.7")
    implementation("androidx.navigation:navigation-ui-ktx:2.7.7")

    // Room (offline)
    val room = "2.6.1"
    implementation("androidx.room:room-runtime:$room")
    implementation("androidx.room:room-ktx:$room")
    ksp("androidx.room:room-compiler:$room")

    // Retrofit + Gson + Coroutines (online)
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")

    // Người 3: gửi lại đơn hàng chờ đồng bộ khi có mạng
    implementation("androidx.work:work-runtime-ktx:2.9.0")

    // Firebase Authentication
    implementation(platform("com.google.firebase:firebase-bom:33.1.2"))
    implementation("com.google.firebase:firebase-auth")

    // Bảo mật: EncryptedSharedPreferences
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // Tải ảnh bất đồng bộ (Người 2, 3 dùng)
    implementation("io.coil-kt:coil:2.6.0")

    // Phát hiện rò rỉ bộ nhớ (chỉ bản debug)
    debugImplementation("com.squareup.leakcanary:leakcanary-android:2.14")
}
