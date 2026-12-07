plugins {
    id("com.android.application")
}

val swaggaOAuthClientId = providers.gradleProperty("SWAGGA_OAUTH_CLIENT_ID").orElse("fdc2399b-30f8-40a2-a34d-76b2fd22a098").get()
require(swaggaOAuthClientId.isEmpty() || swaggaOAuthClientId.matches(Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"))) { "Invalid SWAGGA OAuth public client ID" }

android {
    buildFeatures { buildConfig = true }
    namespace = "com.alphabeat.daw"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.alphabeat.daw.swaggalab"
        minSdk = 26
        targetSdk = 36
        versionCode = 12
        versionName = "2.3.0-qa"
        buildConfigField("String", "SWAGGA_OAUTH_CLIENT_ID", "\"$swaggaOAuthClientId\"")
    }


    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
