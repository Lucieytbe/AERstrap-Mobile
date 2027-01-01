plugins{id("com.android.application");id("org.jetbrains.kotlin.android")}
android{namespace="com.aerstrap.mobile";compileSdk=34
defaultConfig{applicationId="com.aerstrap.mobile";minSdk=26;targetSdk=34;versionCode=10;versionName="0.7.0"}
buildTypes{release{isMinifyEnabled=false}}
buildFeatures{aidl=true};compileOptions{sourceCompatibility=JavaVersion.VERSION_17;targetCompatibility=JavaVersion.VERSION_17}
kotlinOptions{jvmTarget="17"}}
dependencies{implementation("androidx.core:core-ktx:1.13.1");implementation("androidx.activity:activity-ktx:1.9.2");implementation("dev.rikka.shizuku:api:13.1.5");implementation("dev.rikka.shizuku:provider:13.1.5");testImplementation("junit:junit:4.13.2");testImplementation("org.json:json:20240303")}
