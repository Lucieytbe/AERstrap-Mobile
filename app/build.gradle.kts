plugins { id("com.android.application"); kotlin("android") }
android {
    namespace = "com.aerstrap.mobile"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.aerstrap.mobile"
        minSdk = 26
        targetSdk = 34
        versionCode = 22
        versionName = "1.2.0"
    }
    signingConfigs {
        create("stable") {
            storeFile = file("../aerstrap-stable.jks")
            storePassword = "aerstrap2027"
            keyAlias = "aerstrap"
            keyPassword = "aerstrap2027"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("stable")
        }
        debug {
            signingConfig = signingConfigs.getByName("stable")
        }
    }
    buildFeatures { aidl = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
