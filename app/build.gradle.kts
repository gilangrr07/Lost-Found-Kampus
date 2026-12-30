import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.codeid.lostfoundkampus"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.codeid.lostfoundkampus"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "SUPABASE_URL",
            "\"${localProps.getProperty("SUPABASE_URL", "")}\"")
        buildConfigField("String", "SUPABASE_KEY",
            "\"${localProps.getProperty("SUPABASE_PUBLISHABLE_KEY", "")}\"")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    dependencies {
        implementation(libs.activity.ktx)
        implementation(libs.appcompat)
        implementation(libs.constraintlayout)
        implementation(libs.material)
        implementation(libs.recyclerview)
        testImplementation(libs.junit)
        androidTestImplementation(libs.espresso.core)
        androidTestImplementation(libs.ext.junit)
    }
}