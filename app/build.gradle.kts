plugins { id("com.android.application") version "8.7.3"; id("org.jetbrains.kotlin.android") version "2.0.21" }
android { namespace = "com.amen.telegramui"; compileSdk = 35
 defaultConfig { applicationId = "com.amen.telegramui"; minSdk = 26; targetSdk = 35; versionCode = 7; versionName = "0.1.6" }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}