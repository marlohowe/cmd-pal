plugins {
    id("com.android.application")
}

val appVersionName = providers.gradleProperty("appVersionName").orElse("1.0.0").get()
val appVersionCode = providers.gradleProperty("appVersionCode").orElse("1").get().toInt()
val releaseKeystoreFile = providers.environmentVariable("ANDROID_KEYSTORE_PATH")
    .orNull
    ?.let { file(it) }
val releaseKeystorePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").orNull

android {
    namespace = "com.marlohowe.cmdpal"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.marlohowe.cmdpal"
        minSdk = 26
        targetSdk = 34
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "android.test.InstrumentationTestRunner"
    }

    signingConfigs {
        create("release") {
            storeFile = releaseKeystoreFile
            storeType = "PKCS12"
            storePassword = releaseKeystorePassword
            keyAlias = "cmd-pal-release"
            keyPassword = releaseKeystorePassword
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
