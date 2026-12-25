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

// Robolectric would download Android itself while the tests run, without retrying or using the Gradle cache. All tests
// fail then if Maven Central turns down one request. Gradle downloads it like any other dependency instead.
val robolectricAndroid = listOf(
    libs.robolectric.android.get30(),
    libs.robolectric.android.get34(),
    libs.robolectric.android.get35()
).map { android ->
    // One configuration each, because Gradle keeps only the newest version of a library in the same one
    configurations.detachedConfiguration(dependencies.create(android.get())).apply { isTransitive = false }
}
val prepareRobolectric by tasks.registering(Sync::class) {
    from(robolectricAndroid)
    into(layout.buildDirectory.dir("robolectric"))
}
subprojects {
    tasks.withType<Test>().configureEach {
        dependsOn(prepareRobolectric)
        systemProperty("robolectric.offline", "true")
        systemProperty("robolectric.dependency.dir", prepareRobolectric.get().destinationDir.path)
    }
}
