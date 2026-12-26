plugins {
    // Core Android + Kotlin
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)

    // Firebase
    alias(libs.plugins.google.gms.google.services)
    alias(libs.plugins.google.firebase.crashlytics)
    alias(libs.plugins.google.firebase.firebase.perf)
    alias(libs.plugins.google.firebase.appdistribution)

    // DI
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.devmastercrack.finia"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.devmastercrack.finia"
        minSdk = 24
        targetSdk = 36
        // En CI, FINIA_VERSION_CODE es el número de ejecución de GitHub Actions, para que
        // cada build que llega a App Distribution se instale encima de la anterior.
        versionCode = providers.environmentVariable("FINIA_VERSION_CODE").orNull?.toInt() ?: 1
        versionName = "0.0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // -PfirebaseEmulator=true apunta Auth y Firestore a los emuladores locales (ver README).
        val firebaseEmulator = providers.gradleProperty("firebaseEmulator").orNull == "true"
        buildConfigField("boolean", "FIREBASE_EMULATOR", "$firebaseEmulator")
    }

    // Ambientes. Cada uno tiene su propio applicationId, así los tres se instalan lado a lado
    // en el mismo celular. dev y qa se compilan como debug; prod como release.
    flavorDimensions += "ambiente"
    productFlavors {
        create("dev") {
            dimension = "ambiente"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            resValue("string", "app_name", "Finia DEV")
        }
        create("qa") {
            dimension = "ambiente"
            applicationIdSuffix = ".qa"
            versionNameSuffix = "-qa"
            resValue("string", "app_name", "Finia QA")
        }
        create("prod") {
            dimension = "ambiente"
            resValue("string", "app_name", "Finia")
        }
    }

    // Llave de firma de CI. Los secretos de cada ambiente de GitHub definen cuál es:
    // la de pruebas para dev/qa y la de release para producción. Sin ellos (en local)
    // debug usa la llave debug de siempre y release queda sin firmar.
    val ciKeystore = providers.environmentVariable("FINIA_KEYSTORE_PATH").orNull
    val ciSigning = ciKeystore?.let { path ->
        signingConfigs.create("ci") {
            storeFile = file(path)
            storePassword = providers.environmentVariable("FINIA_KEYSTORE_PASSWORD").get()
            keyAlias = providers.environmentVariable("FINIA_KEY_ALIAS").get()
            keyPassword = providers.environmentVariable("FINIA_KEY_PASSWORD").get()
        }
    }

    buildTypes {
        debug {
            if (ciSigning != null) signingConfig = ciSigning
            isMinifyEnabled = false
            isDebuggable = true
        }
        release {
            if (ciSigning != null) signingConfig = ciSigning
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        buildConfig = true // FIREBASE_EMULATOR
        resValues = true // app_name por ambiente
    }
}

dependencies {

    // Core Android
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    // Jetpack Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.database)
    implementation(libs.firebase.auth)
    // Acceso con Google (Credential Manager)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.perf)
    implementation(libs.firebase.ai)
    implementation(libs.firebase.storage)

    // Dependency Injection (Hilt)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    // CameraX
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.camera.extensions)

    // ML Kit
    implementation(libs.mlkit.text.recognition)
    implementation(libs.mlkit.image.labeling)

    // Image Loading (Coil)
    implementation(libs.coil.compose)

    // DataStore
    implementation(libs.androidx.datastore.preferences)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}