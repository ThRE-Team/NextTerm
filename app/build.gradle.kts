import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

abstract class GitCommitCountValueSource : ValueSource<Int, ValueSourceParameters.None> {
    override fun obtain(): Int {
        return runCatching {
            val process = ProcessBuilder("git", "rev-list", "--count", "HEAD")
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().readText().trim()
            val exitCode = process.waitFor()
            if (exitCode == 0) output.toIntOrNull()?.coerceAtLeast(1) ?: 1 else 1
        }.getOrDefault(1)
    }
}

abstract class GitTagCommitValueSource : ValueSource<String, ValueSourceParameters.None> {
    override fun obtain(): String {
        return runCatching {
            val process = ProcessBuilder("git", "describe", "--tags", "--long", "--always")
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().readText().trim()
            val exitCode = process.waitFor()
            if (exitCode == 0 && output.isNotBlank()) {
                val match = Regex("""^(v?\d+\.\d+)\.\d+-(\d+)-(g[0-9a-fA-F]+)$""").find(output)
                if (match != null) {
                    val (majorMinor, commitCount, hash) = match.destructured
                    "$majorMinor.$commitCount-$hash"
                } else {
                    output
                }
            } else {
                "v1.0.0-beta"
            }
        }.getOrDefault("v1.0.0-beta")
    }
}

val gitCommitCountProvider: Provider<Int> = providers.of(GitCommitCountValueSource::class) {}
val gitTagCommitProvider: Provider<String> = providers.of(GitTagCommitValueSource::class) {}

android {
    namespace = "id.thre"
    compileSdk = 35

    defaultConfig {
        applicationId = "id.thre"
        minSdk = 26
        targetSdk = 35

        val tagCommit = gitTagCommitProvider.get()
        versionCode = gitCommitCountProvider.get()
        versionName = tagCommit

        buildConfigField("String", "GIT_TAG_COMMIT", "\"$tagCommit\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    kotlinOptions {
        jvmTarget = "21"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.01.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
