plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
    `maven-publish`
    signing
}
 
// Library Artifact Metadata for Maven Central Publishing
val libraryGroupId = "io.github.amjad-awad-allah"
val libraryArtifactId = "LavaLampCompose"
val libraryVersion = "2.8.0"

android {
    namespace = "io.github.amjad_awad_allah.lavalamp"
    publishing {
        singleVariant("release") {
            withSourcesJar()
            withJavadocJar()
        }
    }
    compileSdk = 35


    defaultConfig {
        minSdk = 24
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    // Part of the public API (Modifier, Color, ImageBitmap, Rect)
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.ui)
    api(libs.androidx.ui.graphics)
    implementation(libs.androidx.foundation)
    implementation(libs.androidx.lifecycle.runtime.compose)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.test.manifest)
}

afterEvaluate {
    publishing {
        publications {
            create<MavenPublication>("release") {
                from(components["release"])
                groupId = libraryGroupId
                artifactId = libraryArtifactId
                version = libraryVersion

                pom {
                    name.set("LavaLampCompose")
                    description.set("A state-of-the-art viscous fluid physics simulation library for Jetpack Compose.")
                    url.set("https://github.com/amjad-awad-allah/LavaLampCompose")

                    licenses {
                        license {
                            name.set("MIT License")
                            url.set("https://opensource.org/licenses/MIT")
                        }
                    }

                    developers {
                        developer {
                            id.set("amjad-awad-allah")
                            name.set("Amjad Awadallah")
                            email.set("amjad.awadallah93@gmail.com")
                            url.set("https://github.com/amjad-awad-allah")
                        }
                    }

                    scm {
                        connection.set("scm:git:git://github.com/amjad-awad-allah/LavaLampCompose.git")
                        developerConnection.set("scm:git:ssh://github.com/amjad-awad-allah/LavaLampCompose.git")
                        url.set("https://github.com/amjad-awad-allah/LavaLampCompose")
                    }
                }
            }
        }
    }

    signing {
        val isGpgConfigured = project.hasProperty("signing.gnupg.keyName") ||
                project.hasProperty("signing.gnupg.executable")

        setRequired { isGpgConfigured }
        if (isGpgConfigured) {
            useGpgCmd()
            sign(publishing.publications["release"])
        }
    }
}


