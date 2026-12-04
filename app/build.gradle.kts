import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// A local build directory also works for checkouts under OneDrive on Windows.
val localSettings = Properties()
rootProject.file("local.properties").takeIf { it.isFile }?.inputStream()?.use(localSettings::load)
localSettings.getProperty("chifaa.buildDir")?.let { layout.buildDirectory.set(file(it)) }

android {
    testOptions.animationsDisabled = true
    namespace = "com.example.chifaaapp"
    buildFeatures { buildConfig = true; viewBinding = true }
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.chifaaapp"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        val endpoint = providers.gradleProperty("chifaaApi").getOrElse("https://localhost:8443/api/")
        require(endpoint.matches(Regex("https://[A-Za-z0-9.:-]+/(?:[A-Za-z0-9_-]+/)*api/"))) {
            "chifaaApi must be an HTTPS URL ending in /api/"
        }
        buildConfigField("String", "PATIENT_API", "\"$endpoint\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // These four cases are run by backend/tools/integration-ui/run.py with
        // an isolated HTTPS backend and private per-run device fixtures.
        testInstrumentationRunnerArguments["notAnnotation"] =
            "com.example.chifaaapp.RequiresLiveBackend"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    implementation("androidx.room:room-runtime:2.7.2")
    annotationProcessor("androidx.room:room-compiler:2.7.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.9.4")
    implementation("androidx.lifecycle:lifecycle-livedata:2.9.4")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("androidx.recyclerview:recyclerview:1.4.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation("com.squareup.retrofit2:retrofit-mock:2.11.0")
    androidTestImplementation(libs.ext.junit)
}
