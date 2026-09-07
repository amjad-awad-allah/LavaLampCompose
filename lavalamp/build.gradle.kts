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
val libraryVersion = "2.6.0"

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
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.foundation)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.material3)
    testImplementation(libs.junit)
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
        val hasKey = project.hasProperty("signing.secretKey") ||
                project.hasProperty("signingKey") ||
                System.getenv("SIGNING_SECRET_KEY") != null ||
                System.getenv("SIGNING_KEY") != null
        val hasPassword = project.hasProperty("signing.password") ||
                System.getenv("SIGNING_PASSWORD") != null
        val isSigningConfigured = hasKey && hasPassword

        setRequired { isSigningConfigured }
        if (isSigningConfigured) {
            sign(publishing.publications["release"])
        }
    }
}


