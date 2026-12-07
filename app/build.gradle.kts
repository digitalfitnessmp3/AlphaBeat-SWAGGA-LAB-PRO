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
        versionCode = 13
        versionName = "2.3.0-qa"
        manifestPlaceholders["swaggaAppLabel"] = "AlphaBeat DAW SWAGGA LAB"
        manifestPlaceholders["swaggaOAuthEnabled"] = "true"
        buildConfigField("String", "SWAGGA_OAUTH_CLIENT_ID", "\"$swaggaOAuthClientId\"")
    }


    // Side-by-side local UI testing: never uses the production OAuth client.
    buildTypes {
        create("isolatedQa") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".qa"
            versionNameSuffix = "-isolated"
            buildConfigField("String", "SWAGGA_OAUTH_CLIENT_ID", "\"\"")
            manifestPlaceholders["swaggaAppLabel"] = "SWAGGA LAB QA"
            manifestPlaceholders["swaggaOAuthEnabled"] = "false"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
