plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
 namespace = "com.gusndem.binkconverter"
 compileSdk = 35
 ndkVersion = "27.2.12479018"
 defaultConfig { applicationId = "com.gusndem.binkconverter"; minSdk = 26; targetSdk = 35; versionCode = 4; versionName = "0.4-conversion-preview"; ndk { abiFilters += "arm64-v8a" } }
 externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.22.1" } }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
