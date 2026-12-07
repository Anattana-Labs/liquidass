plugins {
    id("com.android.library")
    alias(libs.plugins.kotlin.compose)
    `maven-publish`
}

android {
    namespace = "com.shashwat.liquidass"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.foundation)
    implementation(libs.shapes)
    implementation(libs.capsule)
    testImplementation(libs.junit)
}

publishing {
    publications {
        register<MavenPublication>("release") {
            groupId = "com.github.Shashwat-CODING"
            artifactId = "liquidass"
            version = "1.0.0"

            afterEvaluate {
                from(components["release"])
            }
        }
    }
}
