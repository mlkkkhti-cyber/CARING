import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

val isLiteEdition = providers.gradleProperty("caringLite").orNull?.toBoolean() == true
val baseVersionName = "1.17"
val releaseVersionCode = 18

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.caring.vxkmqp"
    minSdk = 24
    targetSdk = 36
    versionCode = releaseVersionCode
    versionName = if (isLiteEdition) "$baseVersionName-lite" else baseVersionName
    manifestPlaceholders["appLabel"] = if (isLiteEdition) "CARING Lite" else "@string/app_name"
    buildConfigField("boolean", "IS_LITE_EDITION", "$isLiteEdition")

    fun readEnvSecret(key: String): String {
      val envFile = rootProject.file(".env")
      val fromFile = if (envFile.exists()) {
        envFile.readLines()
          .firstOrNull { it.trim().startsWith("$key=") }
          ?.substringAfter("=")
          ?.trim()
          ?.trim('"', '\'')
          .orEmpty()
      } else ""
      return fromFile.ifBlank {
        (System.getenv(key) ?: "").trim().trim('"', '\'')
      }.replace("\\", "\\\\").replace("\"", "\\\"")
    }
    buildConfigField("String", "GITHUB_REPO", "\"${readEnvSecret("GITHUB_REPO")}\"")
    buildConfigField("String", "CAR_VISION_API_URL", "\"${readEnvSecret("CAR_VISION_API_URL")}\"")
    buildConfigField("String", "CAR_VISION_API_KEY", "\"${readEnvSecret("CAR_VISION_API_KEY")}\"")
    buildConfigField("String", "ROBOFLOW_API_KEY", "\"${readEnvSecret("ROBOFLOW_API_KEY")}\"")

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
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
      isMinifyEnabled = false
      isShrinkResources = false
      ndk {
        abiFilters += listOf("arm64-v8a", "armeabi-v7a")
      }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      ndk {
        abiFilters += listOf("x86_64", "arm64-v8a")
      }
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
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
  packaging {
    jniLibs {
      useLegacyPackaging = true
      if (isLiteEdition) {
        excludes += listOf("**/libmlkitcommonpipeline.so", "**/libimage_processing_util_jni.so")
      }
    }
  }
  if (isLiteEdition) {
    androidResources {
      ignoreAssetsPattern = "mlkit_odt_*"
    }
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
  ignoreList.add("GITHUB_REPO")
  ignoreList.add("CAR_VISION_API_URL")
  ignoreList.add("CAR_VISION_API_KEY")
  ignoreList.add("ROBOFLOW_API_KEY")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  implementation(libs.firebase.ai)
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.auth)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.firebase.appcheck.playintegrity)
  implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  implementation(libs.mlkit.obj.detection)
  implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}

tasks.register<Copy>("archiveApkVersion") {
  group = "build"
  description = "Copies built debug/release APKs into root builds/ named by version."
  mustRunAfter("packageDebug", "packageRelease", "assembleDebug", "assembleRelease")
  val localEditionTag = if (isLiteEdition) "-Lite" else ""
  val localBaseVer = baseVersionName
  val localCode = releaseVersionCode
  from(layout.buildDirectory.dir("outputs/apk")) {
    include("debug/*.apk", "release/*.apk")
    eachFile {
      val variant = relativePath.segments.firstOrNull() ?: "apk"
      path = "CARING${localEditionTag}-v${localBaseVer}-code${localCode}-${variant}.apk"
    }
    includeEmptyDirs = false
  }
  duplicatesStrategy = DuplicatesStrategy.INCLUDE
  into(rootProject.layout.projectDirectory.dir("builds"))
}

tasks.register<Copy>("publishOfficialRelease") {
  group = "build"
  description = "Publishes built official non-debug release APKs into root release/ named by version."
  mustRunAfter("packageRelease", "assembleRelease")
  val localEditionTag = if (isLiteEdition) "-Lite" else ""
  val localBaseVer = baseVersionName
  val localCode = releaseVersionCode
  from(layout.buildDirectory.dir("outputs/apk/release")) {
    include("*.apk")
    eachFile {
      path = "CARING${localEditionTag}-v${localBaseVer}-code${localCode}-release.apk"
    }
    includeEmptyDirs = false
  }
  duplicatesStrategy = DuplicatesStrategy.INCLUDE
  into(rootProject.layout.projectDirectory.dir("release"))
}
