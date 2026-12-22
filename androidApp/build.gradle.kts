plugins {
    alias(libs.plugins.android.application)
    // FCM push (Android only). Needs androidApp/google-services.json whose package_name = APP_ID.
    alias(libs.plugins.google.services)
    // Crash reports (Firebase Crashlytics); Analytics collects sessions / screens automatically.
    alias(libs.plugins.firebase.crashlytics)
}

// applicationId is the ONE thing to change before first publish. Use scripts/set-app-id.sh
val appId = providers.gradleProperty("APP_ID").getOrElse("com.billsplitter.app")
val verCode = providers.gradleProperty("VERSION_CODE").map(String::toInt).getOrElse(1)
val verName = providers.gradleProperty("VERSION_NAME").getOrElse("1.0.0")

// Supabase project (public values). Set in ~/.gradle/gradle.properties or as env vars (CI secrets). See supabase/README.md.
fun backendValue(name: String) = providers.gradleProperty(name).orElse(providers.environmentVariable(name)).getOrElse("")
val supabaseUrl = backendValue("SUPABASE_URL")
val supabaseAnonKey = backendValue("SUPABASE_ANON_KEY")
// Google OAuth *Web* client id (public) for native Google sign-in; empty → button hidden.
val googleWebClientId = backendValue("GOOGLE_WEB_CLIENT_ID")
// Google Cloud project *number* (public) for Play Integrity; blank → integrity proof off.
val playCloudProject = backendValue("PLAY_CLOUD_PROJECT").toLongOrNull() ?: 0L

android {
    namespace = "com.billsplitter.app.android"
    compileSdk = 37

    defaultConfig {
        applicationId = appId
        minSdk = 24
        targetSdk = 37
        versionCode = verCode
        versionName = verName
        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"$supabaseAnonKey\"")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
        buildConfigField("long", "PLAY_CLOUD_PROJECT", "${playCloudProject}L")
    }

    buildFeatures { buildConfig = true }

    signingConfigs {
        create("release") {
            val ks = System.getenv("ANDROID_KEYSTORE_PATH")
            if (ks != null) {
                storeFile = file(ks)
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_KEY_ALIAS")
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (System.getenv("ANDROID_KEYSTORE_PATH") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.coroutines.core)
    debugImplementation(libs.compose.ui.tooling)
}
