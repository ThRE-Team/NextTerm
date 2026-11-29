plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "id.thre.apps"
    compileSdk = 35

    defaultConfig {
        applicationId = "id.thre.apps"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    flavorDimensions += "variant"
    productFlavors {
        // 1. Gabungan semua aplikasi (ThRE Apps)
        create("threApps") {
            dimension = "variant"
            applicationId = "id.thre.apps"
            resValue("string", "app_name", "ThRE Apps")
            buildConfigField("String", "APP_MODE", "\"ALL\"")
        }
        // 2. Khusus NextTerm saja
        create("nextTerm") {
            dimension = "variant"
            applicationId = "id.thre.term"
            resValue("string", "app_name", "NextTerm")
            buildConfigField("String", "APP_MODE", "\"TERM_ONLY\"")
        }
        // 3. Khusus NextBackup saja
        create("nextBackup") {
            dimension = "variant"
            applicationId = "id.thre.backup"
            resValue("string", "app_name", "NextBackup")
            buildConfigField("String", "APP_MODE", "\"BACKUP_ONLY\"")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
}
