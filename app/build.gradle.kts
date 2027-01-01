plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
 namespace = "com.gusndem.binkconverter"
 compileSdk = 35
 ndkVersion = "27.2.12479018"
 defaultConfig {
  applicationId = "com.gusndem.binkconverter"
  minSdk = 26
  targetSdk = 35
  versionCode = providers.gradleProperty("appVersionCode").orElse("4").get().toInt()
  versionName = providers.gradleProperty("appVersionName").orElse("0.4-conversion-preview").get()
  ndk { abiFilters += "arm64-v8a" }
 }
 signingConfigs {
  create("release") {
   val storePath = System.getenv("BINK_KEYSTORE_PATH")
   if (!storePath.isNullOrBlank()) {
    storeFile = file(storePath)
    storePassword = System.getenv("BINK_KEYSTORE_PASSWORD")
    keyAlias = System.getenv("BINK_KEY_ALIAS")
    keyPassword = System.getenv("BINK_KEY_PASSWORD")
   }
  }
 }
 buildTypes {
  getByName("release") {
   signingConfig = signingConfigs.getByName("release")
   isMinifyEnabled = false
   isShrinkResources = false
  }
 }
 externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.22.1" } }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
