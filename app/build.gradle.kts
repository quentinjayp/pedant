plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    // Screenshots of the app's screens drawn on the JVM (the quiz-tests job in android.yml).
    id("io.github.takahirom.roborazzi")
}

android {
    namespace = "com.pedant.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.pedant.app"
        minSdk = 31
        targetSdk = 35
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "0.1.${System.getenv("GITHUB_RUN_NUMBER") ?: "0"}"

        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    signingConfigs {
        getByName("debug") {
            // Committed so every CI build is signed with the same key and installs as an update.
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        // The screenshot tests start the app's view model, which reads its assets.
        unitTests.isIncludeAndroidResources = true
    }

    // espeak-ng, for the expected sounds shown (src/main/cpp, Phonemizer.kt).
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    packaging {
        jniLibs {
            pickFirsts += "**/libc++_shared.so"
            // ONNX Runtime comes with both sherpa-onnx and Microsoft's package (used directly for ZIPA's
            // and Omnilingual's scores); one copy is kept. Both are 1.28, so both read the same C API.
            pickFirsts += "**/libonnxruntime.so"
        }
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(files("libs/sherpa-onnx-1.13.8.aar"))
    // ONNX Runtime's Kotlin/Java API, to run ZIPA and Omnilingual directly and read their scores for
    // every frame, which sherpa-onnx doesn't return.
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.28.0")
    implementation("com.google.ai.edge.litertlm:litertlm-android:0.19.1")

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    // The dictionary report (DictionaryReportTest), which runs the app's lookup on the JVM.
    testImplementation("junit:junit:4.13.2")
    // ONNX Runtime for the JVM in place of the Android one, so the tests can run the models on a computer.
    testImplementation("com.microsoft.onnxruntime:onnxruntime:1.28.0")
    testImplementation("org.robolectric:robolectric:4.14.1")

    // The quiz's tests and screenshots (QuizTest, QuizScreenshotTest).
    testImplementation(platform("androidx.compose:compose-bom:2024.12.01"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.77.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.77.0")
}

// Robolectric's copies of Android, fetched by Gradle and kept in its cache, not downloaded by
// Robolectric as the tests start: that download often failed in CI, and kept failing for the whole
// runner. Robolectric reads them offline from build/robolectric. Android 14, which the tests run on
// (@Config(sdk = [34])), and Android 15, the app's target SDK, which Robolectric asks for as well.
// One configuration per version: in one, Gradle would keep only the newest.
val robolectricAndroid = listOf("14-robolectric-10818077-i7", "15-robolectric-12650502-i7").map { version ->
    configurations.create("robolectricAndroid-$version") { isTransitive = false }.also {
        dependencies.add(it.name, "org.robolectric:android-all-instrumented:$version")
    }
}

val robolectricJars = tasks.register<Sync>("robolectricJars") {
    from(robolectricAndroid)
    into(layout.buildDirectory.dir("robolectric"))
}

tasks.withType<Test>().configureEach {
    dependsOn(robolectricJars)
    systemProperty("robolectric.offline", "true")
    systemProperty("robolectric.dependency.dir", layout.buildDirectory.dir("robolectric").get().asFile.absolutePath)
}

// The unit tests run on a computer: they use ONNX Runtime's JVM package, not the Android one.
configurations.matching { it.name.endsWith("UnitTestRuntimeClasspath") }.configureEach {
    exclude(group = "com.microsoft.onnxruntime", module = "onnxruntime-android")
}
