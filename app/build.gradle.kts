import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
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
        val script = """
            IFS='.-' read -r part1 _ _ part4 _ <<< "$(git describe --tags --long 2>/dev/null)"

            part1=${'$'}{part1:-v1}

            if [[ ! "${'$'}part4" =~ ^[0-9]+$ ]]; then
              part4=$(git rev-list --count HEAD 2>/dev/null)
              [[ "${'$'}part4" =~ ^[0-9]+$ ]] || part4=0
            fi

            echo "${'$'}{part1}.$((part4 / 10)).$((part4 % 10))"
        """.trimIndent()

        return runCatching {
            val process = ProcessBuilder("bash", "-c", script)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().readText().trim()
            val exitCode = process.waitFor()
            if (exitCode == 0 && output.isNotBlank()) output else "v1.0.0-beta"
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
        aidl = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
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
    val shizukuVersion = "13.1.5"
    implementation("dev.rikka.shizuku:api:$shizukuVersion")
    implementation("dev.rikka.shizuku:provider:$shizukuVersion")
}
