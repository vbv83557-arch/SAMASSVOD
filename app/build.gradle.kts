plugins {
    id("com.android.application")
}

android {
    namespace = "com.samavod.vod"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.samavod.vod"
        minSdk = 26
        targetSdk = 36
        versionCode = 8
        versionName = "3.3"
    }
    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
