import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.gradle.api.GradleException

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }
    
    android {
       namespace = "com.jesstoselli.ohuhuconverter.shared"
       compileSdk = libs.versions.android.compileSdk.get().toInt()
       minSdk = libs.versions.android.minSdk.get().toInt()
    
       compilerOptions {
           jvmTarget = JvmTarget.JVM_11
       }
       androidResources {
           enable = true
       }
       withHostTest {
           isIncludeAndroidResources = true
       }
       withDeviceTestBuilder {
           sourceSetTreeName = "test"
       }.configure {
           instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
       }
    }
    
    sourceSets {
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.ui.backhandler)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}

val catalogSource = rootProject.layout.projectDirectory.file("catalog/generated/catalog.json")
val catalogResources = layout.projectDirectory.dir("src/commonMain/composeResources/files")

if (!catalogSource.asFile.isFile) {
    throw GradleException(
        "Offline catalog not found at ${catalogSource.asFile}. " +
            "Run python3 -m tools.catalog.generate before building the app."
    )
}

val syncCatalog by tasks.registering(Copy::class) {
    from(catalogSource)
    into(catalogResources)
}

tasks.matching { task ->
    task.name.contains("prepareComposeResources", ignoreCase = true) ||
        task.name.contains("generateResourceAccessors", ignoreCase = true) ||
        task.name.contains("copyNonXmlValueResources", ignoreCase = true)
}.configureEach {
    dependsOn(syncCatalog)
}
