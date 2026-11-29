import java.util.Properties

plugins {
    id("com.android.application")
}

// Release signing: read from keystore.properties in the project root (gitignored, never committed).
// Without that file the release build is produced unsigned (which is what F-Droid expects).
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.tt990.launcher"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.naturalparktree.twos"
        minSdk = 34
        targetSdk = 34
        // Raise versionCode by 1 for every release.
        versionCode = 3
        versionName = "1.2.0"
    }

    signingConfigs {
        if (keystoreProps.containsKey("storeFile")) {
            create("release") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
        debug {
            // Installs next to the release build instead of clashing with it.
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    // No Google-encrypted dependency metadata blob in the APK (F-Droid / IzzyOnDroid flag it).
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    androidResources { noCompress += "ttf" }
}
