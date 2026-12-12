import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    testImplementation(libs.junit)
}

// Android modules name their unit-test task testDebugUnitTest; this alias makes
// `./gradlew testDebugUnitTest` at the root run the domain tests too.
tasks.register("testDebugUnitTest") {
    dependsOn(tasks.named("test"))
}
