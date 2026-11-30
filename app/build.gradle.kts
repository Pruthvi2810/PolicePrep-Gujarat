import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.policeacademy.gpamzq"
    minSdk = 24
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"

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
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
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
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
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
  implementation(libs.firebase.messaging)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.firebase.appcheck.recaptcha)
  implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  implementation(libs.billing.ktx)
  implementation(libs.razorpay.checkout)
  // implementation(libs.play.services.location)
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

val verifyReleaseEnv =
    tasks.register("verifyReleaseEnv") {
      group = "verification"
      description =
          "Verifies required environment variables and keystore file for signed release builds."

      val storePasswordProvider = providers.environmentVariable("STORE_PASSWORD")
      val keyPasswordProvider = providers.environmentVariable("KEY_PASSWORD")
      val keystorePathProvider = providers.environmentVariable("KEYSTORE_PATH")
      val defaultKeystoreFile =
          rootProject.layout.projectDirectory.file("my-upload-key.jks").asFile
      val envFile = rootProject.layout.projectDirectory.file(".env").asFile
      val envExampleFile = rootProject.layout.projectDirectory.file(".env.example").asFile
      val googleServicesFile = layout.projectDirectory.file("google-services.json").asFile

      doLast {
        val storePassword = storePasswordProvider.orNull
        val keyPassword = keyPasswordProvider.orNull
        val explicitKeystorePath = keystorePathProvider.orNull?.takeIf { it.isNotBlank() }
        val resolvedKeystore =
            if (explicitKeystorePath != null) File(explicitKeystorePath) else defaultKeystoreFile

        val missing = mutableListOf<String>()

        println("=== Release Build Environment Check ===")
        if (storePassword.isNullOrBlank()) {
          println("[MISSING] STORE_PASSWORD : not set or blank")
          missing += "STORE_PASSWORD (keystore password)"
        } else {
          println("[OK]      STORE_PASSWORD : set (length=${storePassword.length})")
        }

        if (keyPassword.isNullOrBlank()) {
          println("[MISSING] KEY_PASSWORD   : not set or blank")
          missing += "KEY_PASSWORD (key password for alias 'upload')"
        } else {
          println("[OK]      KEY_PASSWORD   : set (length=${keyPassword.length})")
        }

        val keystoreSource =
            if (explicitKeystorePath != null) "KEYSTORE_PATH env var"
            else "default (${defaultKeystoreFile.absolutePath})"
        if (!resolvedKeystore.isFile) {
          println(
              "[MISSING] Keystore file  : ${resolvedKeystore.absolutePath} (from $keystoreSource)"
          )
          missing +=
              "Keystore file at '${resolvedKeystore.absolutePath}' (set KEYSTORE_PATH or place my-upload-key.jks in project root)"
        } else {
          println(
              "[OK]      Keystore file  : ${resolvedKeystore.absolutePath} (from $keystoreSource)"
          )
        }

        println(
            if (googleServicesFile.isFile) "[OK]      google-services.json : found"
            else "[WARN]    google-services.json : missing in app/"
        )
        println(
            when {
              envFile.isFile -> "[OK]      Secrets config : using .env"
              envExampleFile.isFile ->
                  "[INFO]    Secrets config : .env not found, falling back to .env.example defaults"
              else -> "[WARN]    Secrets config : neither .env nor .env.example found"
            }
        )

        if (missing.isNotEmpty()) {
          val help = buildString {
            appendLine()
            appendLine("Release signing configuration is incomplete. Missing:")
            missing.forEach { appendLine("  - $it") }
            appendLine()
            appendLine("Note: app/build.gradle.kts requires keyAlias = \"upload\" inside the keystore.")
            appendLine()
            appendLine("Set the environment variables and retry:")
            appendLine("  macOS / Linux / Git Bash:")
            appendLine("    export KEYSTORE_PATH=\"\$PWD/my-upload-key.jks\"")
            appendLine("    export STORE_PASSWORD=\"<your-store-password>\"")
            appendLine("    export KEY_PASSWORD=\"<your-key-password>\"")
            appendLine("    gradle :app:assembleRelease")
            appendLine()
            appendLine("  Windows PowerShell:")
            appendLine("    \$env:KEYSTORE_PATH = \"\$PWD\\my-upload-key.jks\"")
            appendLine("    \$env:STORE_PASSWORD = \"<your-store-password>\"")
            appendLine("    \$env:KEY_PASSWORD = \"<your-key-password>\"")
            appendLine("    gradle :app:assembleRelease")
          }
          throw GradleException(help)
        }

        println("All required release signing environment variables are configured.")
      }
    }

tasks.matching { it.name == "validateSigningRelease" }.configureEach {
  dependsOn(verifyReleaseEnv)
}

