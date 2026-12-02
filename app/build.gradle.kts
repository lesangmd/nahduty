plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
 namespace = "vn.nah.duty"
 compileSdk = 35
 defaultConfig { applicationId = "vn.nah.duty"; minSdk = 26; targetSdk = 34; versionCode = 6; versionName = "1.0.1" }
 signingConfigs { create("release") {
   val path = System.getenv("NAH_KEYSTORE")
   if (!path.isNullOrBlank()) { storeFile = file(path); storePassword = System.getenv("NAH_STORE_PASSWORD"); keyAlias = "nah-duty-release"; keyPassword = System.getenv("NAH_STORE_PASSWORD"); storeType = "PKCS12" }
 } }
 buildTypes { release { signingConfig = signingConfigs.getByName("release"); isMinifyEnabled = false } }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies { implementation("androidx.core:core:1.15.0") }
