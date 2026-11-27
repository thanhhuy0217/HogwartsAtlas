plugins {
    id("com.android.application")
}
android {
    namespace = "vn.hogwarts.atlas"
    compileSdk = 37
    defaultConfig {
        applicationId = "vn.hogwarts.atlas"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "vn.hogwarts.atlas.AtlasChecks"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

