import org.gradle.api.tasks.PathSensitivity

plugins {
    alias(wip.plugins.kotlinMultiplatform)
    alias(wip.plugins.composeMultiplatform)
    alias(wip.plugins.composeCompiler)
    alias(wip.plugins.ksp)
    alias(libs.plugins.viddik)
    alias(wip.plugins.androidKotlinMultiplatformLibrary)
    id("io.github.youndie.sborka.kmp")
    id("io.github.youndie.sborka.lint")
}

kotlin {
    jvm("desktop")

    // The sample app on iOS (B-41): `binaries.executable` makes a Mach-O with an entry point, and a
    // `.app` for the simulator is a directory holding it and an `Info.plist`, which
    // `scripts/ios-sample-app.sh` assembles, so no Xcode project exists. The simulator only.
    iosSimulatorArm64 {
        binaries.executable {
            entryPoint = "io.github.youndie.oldge.sample.ios.main"
        }
    }

    // A library on Android and an application on the desktop, which is forced: since AGP 9 the
    // application plugin refuses a Kotlin Multiplatform module, so `:sample-android` is the thin
    // activity that hosts this (kvadrant-ui's research §1.13).
    android {
        namespace = "io.github.youndie.oldge.sample"
        compileSdk {
            version =
                release(
                    libs.versions.android.compileSdk
                        .get()
                        .toInt(),
                ) {
                    minorApiLevel =
                        libs.versions.android.compileSdkMinor
                            .get()
                            .toInt()
                }
        }
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()
    }

    // The sample in a browser, the GitHub Pages site: `:sample:wasmJsBrowserDistribution`.
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser { commonWebpackConfig { outputFileName = "sample.js" } }
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":oldge-core"))
            implementation(wip.compose.runtime)
            implementation(wip.compose.foundation)
            implementation(wip.compose.ui)
        }
        getByName("desktopMain").dependencies {
            implementation(compose.desktop.currentOs)
        }
        // The library as a consumer sees it: these tests compile against oldge-core's public API only
        // (B-51).
        getByName("desktopTest").dependencies {
            implementation(kotlin("test"))
            implementation(wip.compose.ui.test)
            implementation(wip.kotlinx.serialization.json)
        }
    }
}

compose.desktop {
    application {
        mainClass = "io.github.youndie.oldge.sample.MainKt"
    }
}

// The screens' parity (B-37): the same tolerances as oldge-core, read against the same floor
// (research §1.10). The references are the renderer's output for the page previews, written here
// with `--out` (`node scripts/design-references.mjs --only 'AuthScreen_*' --out
// sample/src/desktopTest/snapshots/design`).
viddik {
    verifyOnCheck.set(true)
    designTolerancePercent.set(5.0)
    designChannelTolerance.set(16)
    designStrict.set(false)
}

// A test that reads the golden directory must declare it, or Gradle leaves the test UP-TO-DATE over a
// changed set (oldge-core's block of the same name).
tasks.named<Test>("desktopTest") {
    inputs
        .dir(layout.projectDirectory.dir("src/desktopTest/snapshots"))
        .withPropertyName("viddikSnapshots")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
