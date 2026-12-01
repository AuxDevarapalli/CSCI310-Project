import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
    jacoco
    alias(libs.plugins.android.application)
}

// Firebase needs app/google-services.json (see README -> "Firebase setup"). Without it the app
// still builds and the unit tests still run; the app then shows setup instructions on launch.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
} else {
    logger.warn("app/google-services.json not found: Firebase is not configured. See README.md.")
}

android {
    namespace = "com.team04.splitsmart"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.team04.splitsmart"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Normally empty, so the app uses the real Firebase project. For local testing, build with
        // -Psplitsmart.emulatorHost=10.0.2.2 to use the Auth and Firestore emulators instead.
        val emulatorHost = (project.findProperty("splitsmart.emulatorHost") as String?) ?: ""
        buildConfigField("String", "FIREBASE_EMULATOR_HOST", "\"$emulatorHost\"")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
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

    testOptions {
        unitTests.isReturnDefaultValues = true
        // Robolectric screen tests need the merged resources and manifest.
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.livedata)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.androidx.viewpager2)
    implementation(libs.androidx.coordinatorlayout)

    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)

    testImplementation(libs.junit)
    // Runs LiveData synchronously so ViewModels can be unit-tested with fake repositories.
    // Only InstantTaskExecutorRule is used, which does not need Mockito.
    testImplementation(libs.androidx.arch.core.testing) {
        exclude(group = "org.mockito")
    }
    // Runs the real screens on the JVM (no emulator) against in-memory repositories.
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}

// Screen tests (Robolectric) download an Android runtime the first time they run, so they are
// opt-in:  ./gradlew testDebugUnitTest -Psplitsmart.screenTests
// They click through the real screens with in-memory data and save screenshots to
// app/build/outputs/screens/. Plain ./gradlew test runs everything else.
tasks.withType<Test>().configureEach {
    if (!project.hasProperty("splitsmart.screenTests")) {
        exclude("**/*ScreensTest*")
    }
}

// Local JVM coverage of business logic and models; Android/Firebase code is excluded.
jacoco {
    toolVersion = "0.8.13"
}

tasks.register<JacocoReport>("jacocoDebugUnitTestReport") {
    dependsOn("testDebugUnitTest")
    executionData.setFrom(fileTree(layout.buildDirectory) {
        include("outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec")
    })
    sourceDirectories.setFrom(files("src/main/java"))
    classDirectories.setFrom(fileTree(
        layout.buildDirectory.dir("intermediates/javac/debug/compileDebugJavaWithJavac/classes")
    ) {
        include("com/team04/splitsmart/logic/**/*.class")
        include("com/team04/splitsmart/model/**/*.class")
    })
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
}
