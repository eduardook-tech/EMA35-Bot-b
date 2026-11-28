plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.emabot.ema35"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.emabot.ema35"
        minSdk = 26
        targetSdk = 33
        versionCode = 3
        versionName = "0.3-alpha"
    }
}
