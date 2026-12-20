plugins { id("com.android.application") }

fun javaString(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\""

android {
    namespace = "au.users.starter.tv"
    compileSdk = 35

    defaultConfig {
        applicationId = "au.users.starter.tv"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "USERSAU_ISSUER", javaString(providers.gradleProperty("usersauIssuer").orElse("").get()))
        buildConfigField("String", "USERSAU_CLIENT_ID", javaString(providers.gradleProperty("usersauClientId").orElse("").get()))
    }

    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
}

dependencies {
    implementation("com.google.zxing:core:3.5.4")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
}
