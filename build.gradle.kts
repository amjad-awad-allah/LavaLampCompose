// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.binary.compatibility.validator)
}

// Fails the build when the public API of the library changes unnoticed. After an intended change, run
// :lavalamp:apiDump and commit the updated file in lavalamp/api.
apiValidation {
    ignoredProjects += "app"
}
