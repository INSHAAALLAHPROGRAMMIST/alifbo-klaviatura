plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Imzo kaliti faqat CI'da (GitHub sirlaridan) beriladi; lokal yoki test uchun ixtiyoriy.
val keystorePath: String? = System.getenv("KEYSTORE_FILE")
val keystorePassword: String? = System.getenv("KEYSTORE_PASSWORD")
val hasKeystore = !keystorePath.isNullOrBlank() && !keystorePassword.isNullOrBlank()

android {
    namespace = "uz.alifbo.klaviatura"
    compileSdk = 35

    defaultConfig {
        applicationId = "uz.alifbo.klaviatura"
        minSdk = 26
        targetSdk = 34
        // CI'dagi har yig'ish raqami: yangi versiya eskisining ustiga o'rnatilishi uchun o'sib boradi
        val run = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionCode = run
        versionName = "0.4.$run"
        // ovozli kiritiş kutubxonasi (ONNX Runtime) uçun faqat telefon protsessorlari
        // SOZ_ABI berilsa (CI'dagi kiçik sinov APK'si) faqat öşa protsessor uçun
        val abi = System.getenv("SOZ_ABI")
        ndk { abiFilters += if (abi.isNullOrBlank()) listOf("arm64-v8a", "armeabi-v7a") else listOf(abi) }
    }

    // ovoz modeli zip'i (modelli APK'da) qayta siqilmaydi
    androidResources { noCompress += "zip" }

    // nativ kutubxona APK içida siqiladi: yuklab oliş kiçikroq
    packaging { jniLibs { useLegacyPackaging = true } }

    signingConfigs {
        if (hasKeystore) {
            create("alifbo") {
                storeFile = file(keystorePath!!)
                storePassword = keystorePassword
                keyAlias = "alifbo"
                keyPassword = keystorePassword
                storeType = "pkcs12"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (hasKeystore) signingConfig = signingConfigs.getByName("alifbo")
        }
        debug {
            if (hasKeystore) signingConfig = signingConfigs.getByName("alifbo")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        // Robolectric Android kutubxonasini test paytida yuklaydi; CI'dan Maven Central
        // ba'zan javob bermaydi, şuning uçun Google'dagi nusxasidan olinadi.
        unitTests.all {
            it.systemProperty("robolectric.dependency.repo.id", "google-maven-mirror")
            it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2")
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.emoji2:emoji2-emojipicker:1.4.0")
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.22.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
}
