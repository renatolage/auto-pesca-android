plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android { namespace = "br.autopesca"; compileSdk = 35
 defaultConfig { applicationId = "br.autopesca"; minSdk = 26; targetSdk = 35; versionCode = 5; versionName = "0.5" }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}

dependencies { testImplementation("junit:junit:4.13.2") }
