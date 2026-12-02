import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.lkpos.wkyvbc"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    // Every configurable value in the app resolves from here. Nothing is
    // hardcoded in Kotlin: this block reads .env (loaded by the Secrets plugin
    // into project properties) and bakes the values into BuildConfig, which
    // AppConfig reads exactly once.
    //
    // A blank value never fails the build. The app compiles and the matching
    // feature reports "not configured in this build" instead of pretending.
    fun env(name: String, fallback: String = ""): String =
        (project.findProperty(name) as String?)
            ?: System.getenv(name)
            ?: (if (fallback.isEmpty()) "" else fallback)

    buildConfigField("String", "APP_NAME", "\"" + env("APP_NAME", "Arro-POS") + "\"")
    buildConfigField("String", "APP_ID", "\"" + env("APP_ID", "com.aistudio.lkpos.wkyvbc") + "\"")

    // Google sign-in: the WEB client id (the Android one is matched by
    // package + SHA-1 in the console and is not pasted anywhere).
    buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"" + env("GOOGLE_WEB_CLIENT_ID") + "\"")

    // RevenueCat. The public SDK key ships in the APK by design.
    buildConfigField("String", "REVENUECAT_PUBLIC_KEY", "\"" + env("REVENUECAT_PUBLIC_KEY") + "\"")
    buildConfigField("String", "REVENUECAT_ENTITLEMENT_ID", "\"" + env("REVENUECAT_ENTITLEMENT_ID", "pro") + "\"")
    buildConfigField("String", "REVENUECAT_PRODUCT_ID", "\"" + env("REVENUECAT_PRODUCT_ID", "arro_pos_lifetime") + "\"")
    buildConfigField("String", "REVENUECAT_OFFERING_ID", "\"" + env("REVENUECAT_OFFERING_ID") + "\"")

    // Licensing
    buildConfigField("String", "BANK_LICENSE_SECRET", "\"" + env("BANK_LICENSE_SECRET") + "\"")
    buildConfigField("String", "TRIAL_DAYS", "\"" + env("TRIAL_DAYS", "14") + "\"")
    buildConfigField("String", "BANK_ACCOUNT_NAME", "\"" + env("BANK_ACCOUNT_NAME") + "\"")
    buildConfigField("String", "BANK_ACCOUNT_NUMBER", "\"" + env("BANK_ACCOUNT_NUMBER") + "\"")
    buildConfigField("String", "BANK_NAME", "\"" + env("BANK_NAME") + "\"")
    buildConfigField("String", "BANK_BRANCH", "\"" + env("BANK_BRANCH") + "\"")

    // Cloud
    buildConfigField("String", "DRIVE_SCOPE", "\"" + env("DRIVE_SCOPE", "https://www.googleapis.com/auth/drive.file") + "\"")
    buildConfigField("String", "DRIVE_FOLDER_PREFIX", "\"" + env("DRIVE_FOLDER_PREFIX", "arro-pos-") + "\"")
    buildConfigField("String", "GOOGLE_ACCOUNT_TYPE", "\"" + env("GOOGLE_ACCOUNT_TYPE", "com.google") + "\"")
  }


  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      // R8 matters for scroll performance: the debug build ships unminified and
      // the 60/90fps target is measured on release. Shrinking also strips the
      // unused parts of Play Services and RevenueCat.
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
    debug { signingConfig = signingConfigs.getByName("debugConfig") }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

val configProperties = Properties()
listOf(".env.example", ".env").forEach { fileName ->
  rootProject.file(fileName).takeIf { it.isFile }?.inputStream()?.use { input ->
    configProperties.load(input)
  }
}
val emptyConfigProperties = configProperties.stringPropertyNames().filter { property ->
  configProperties.getProperty(property).isEmpty()
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  emptyConfigProperties.forEach { property -> ignoreList.add(Regex.escape(property)) }
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
// Room writes the schema of every version into app/schemas. Committing those
// files is what lets Room verify at build time that each migration actually
// produces the schema it claims to, rather than failing on a customer's phone.
ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}


dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)
  implementation(libs.mlkit.barcode.scanning)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  implementation(libs.converter.moshi)
  implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Google Sign-In through Credential Manager. These four go together — the
  // Credential Manager core, its Play Services backend, the Google ID helper, and
  // the Play Services Authorization API the Drive consent screen needs.
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.play.services.auth)

  // RevenueCat — Play Store purchases and entitlement verification.
  implementation(libs.revenuecat)
  implementation(libs.firebase.appcheck.recaptcha)
  implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.logging.interceptor)
  implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  "ksp"(libs.moshi.kotlin.codegen)
}
