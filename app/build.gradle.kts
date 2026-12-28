plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "app.aresbot.sms"
    compileSdk {
        // Compose 1.13 requires the 37.1+ APIs.
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "app.aresbot.sms"
        minSdk = 30
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "API_BASE", "\"https://connect.aresbot.app\"")
    }

    buildTypes {
        debug {
            // Only a debug build may talk to another server: -PapiBase=http://localhost:8787
            providers.gradleProperty("apiBase").orNull?.let {
                buildConfigField("String", "API_BASE", "\"$it\"")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.work.runtime)
    testImplementation(libs.junit)
    // Android ships org.json; unit tests run on a JVM that does not.
    testImplementation(libs.json)
}
