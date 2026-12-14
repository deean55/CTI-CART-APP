import java.util.Properties

// ---------------------------------------------------------------------------------------------
// Secrets: read from local.properties (gitignored), falling back to environment variables of the
// same name. Nothing secret lives in the repo. See local.properties.example and README.md.
// ---------------------------------------------------------------------------------------------
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

fun secret(name: String): String? =
    (localProps.getProperty(name) ?: System.getenv(name))?.trim()?.takeIf { it.isNotEmpty() }

val releaseStoreFile = secret("CTI_RELEASE_STORE_FILE")
val releaseStorePassword = secret("CTI_RELEASE_STORE_PASSWORD")
val releaseKeyAlias = secret("CTI_RELEASE_KEY_ALIAS")
val releaseKeyPassword = secret("CTI_RELEASE_KEY_PASSWORD")
val mapsApiKey = secret("MAPS_API_KEY")

val hasReleaseSigning = releaseStoreFile != null && releaseStorePassword != null &&
    releaseKeyAlias != null && releaseKeyPassword != null && file(releaseStoreFile).exists()

if (!hasReleaseSigning) {
    logger.warn(
        "WARNING: release signing values are missing (or the keystore file doesn't exist). " +
            "Release builds will be signed with the DEBUG key. Set CTI_RELEASE_STORE_FILE, " +
            "CTI_RELEASE_STORE_PASSWORD, CTI_RELEASE_KEY_ALIAS and CTI_RELEASE_KEY_PASSWORD in local.properties."
    )
}
if (mapsApiKey == null) {
    logger.warn(
        "WARNING: MAPS_API_KEY is not set in local.properties or the environment. " +
            "The app builds, but Google Maps will not load tiles."
    )
}


plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("com.google.gms.google-services")
}


android {

    namespace = "com.example.cti_cart"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.cti_cart"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        // Injected into AndroidManifest.xml (<meta-data com.google.android.geo.API_KEY>)
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey ?: ""

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        // Only defined when every value is available (see "Secrets" at the top of this file);
        // otherwise release builds fall back to the debug keystore.
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName(if (hasReleaseSigning) "release" else "debug")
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
    buildFeatures {
        compose = true
    }
}

dependencies {

    // Android
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation("androidx.compose.material:material-icons-extended")

    // Navigation
    implementation(libs.navigation.compose)

    // Firebase
    implementation(platform("com.google.firebase:firebase-bom:33.5.1"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-storage")

    // Google
    implementation("com.google.android.gms:play-services-auth:21.1.0")
    implementation("com.google.android.gms:play-services-maps:18.2.0")
    implementation(libs.play.services.location)
    implementation(libs.play.services.basement)

    // Maps Compose
    implementation("com.google.maps.android:maps-compose:2.11.4")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // Coil
    implementation("io.coil-kt:coil-compose:2.6.0")

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}