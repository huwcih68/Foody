import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val mapProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val mapsKey = (System.getenv("MAPS_API_KEY") ?: mapProperties.getProperty("MAPS_API_KEY", "")).trim()

android {
    namespace = "vn.edu.course.foody"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "vn.edu.course.foody"
        minSdk = 24
        targetSdk = 37
        manifestPlaceholders["MAPS_API_KEY"] = mapsKey
        buildConfigField("boolean", "HAS_MAPS_KEY", mapsKey.isNotEmpty().toString())
        versionCode = 2
        versionName = "1.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        javaCompileOptions {
            annotationProcessorOptions {
                arguments["room.schemaLocation"] = "$projectDir/schemas"
            }
        }
    }

    val releaseStore = providers.environmentVariable("FOODY_KEYSTORE")
    signingConfigs {
        if (releaseStore.isPresent) create("upload") {
            storeFile = file(releaseStore.get())
            storePassword = providers.environmentVariable("FOODY_STORE_PASSWORD").get()
            keyAlias = providers.environmentVariable("FOODY_KEY_ALIAS").get()
            keyPassword = providers.environmentVariable("FOODY_KEY_PASSWORD").get()
        }
    }
    buildTypes {
        release {
            if (releaseStore.isPresent) signingConfig = signingConfigs.getByName("upload")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation("com.google.android.gms:play-services-maps:20.1.0")
    implementation("com.google.android.gms:play-services-location:21.4.0")
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.navigation.fragment)
    implementation(libs.lifecycle.livedata)
    implementation(libs.lifecycle.viewmodel.savedstate)
    implementation(libs.recyclerview)
    implementation(libs.room.runtime)
    implementation(libs.work.runtime)
    implementation(libs.dynamicanimation)
    annotationProcessor(libs.room.compiler)
    testImplementation(libs.junit)
    testImplementation("androidx.arch.core:core-testing:2.2.0")
    testImplementation("org.mockito:mockito-core:5.21.0")
    androidTestImplementation("androidx.test.espresso:espresso-contrib:3.7.0")
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.work.testing)
}
