plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvmToolchain(21)
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    android {
        namespace = "com.drdisagree.teledrive.ui"
        compileSdk {
            version = release(37) { minorApiLevel = 2 }
        }
        minSdk = 26
        experimentalProperties["android.experimental.kmp.enableAndroidResources"] = true
    }

    jvm("desktop")

    sourceSets {
        val jvmCommonMain = create("jvmCommonMain") {
            dependsOn(commonMain.get())
            dependencies {
                implementation(libs.archivekodec.io)
                implementation(libs.datatable)
                implementation(libs.markdown.renderer.m3)
                implementation(libs.kitepdf.compose.viewer)
                implementation(libs.kitepdf.epub)
            }
        }

        named("androidMain") {
            dependsOn(jvmCommonMain)
            dependencies {
                implementation(libs.androidx.core.ktx)
                implementation(libs.google.android.material)
            }
        }

        named("desktopMain") {
            dependsOn(jvmCommonMain)
        }

        named("desktopTest") {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.cmp.ui.test.junit4)
                implementation(libs.jb.navigationevent.compose)
                implementation(libs.junit)
                implementation(libs.kotlinx.coroutines.test)
            }
        }

        commonMain {
            dependencies {
                api(project(":shared"))
                api(libs.cmp.runtime)
                api(libs.cmp.foundation)
                api(libs.cmp.ui)
                api(libs.cmp.ui.backhandler)
                api(libs.cmp.components.resources)
                api(libs.cmp.material3)
                api(libs.cmp.material.icons.extended)
                api(libs.jb.navigation.compose)
                api(libs.jb.material3.adaptive)
                api(libs.jb.lifecycle.viewmodel.compose)
                api(libs.jb.lifecycle.runtime.compose)
                implementation(project.dependencies.platform(libs.koin.bom))
                api(libs.koin.compose)
                api(libs.koin.compose.viewmodel)
                api(libs.androidx.paging.compose)
                api(libs.coil.compose)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.zxing.core)
                implementation(libs.material.kolor)
            }
        }
    }
}

val composeResourcesWithLegacyCodes = tasks.register<Sync>("composeResourcesWithLegacyCodes") {
    from("src/commonMain/composeResources")
    from("src/commonMain/composeResources/values-id") { into("values-in") }
    into(layout.buildDirectory.dir("generated/composeResourcesWithLegacyCodes"))
}

compose.resources {
    packageOfResClass = "com.drdisagree.teledrive.resources"
    publicResClass = true
    customDirectory(
        sourceSetName = "commonMain",
        directoryProvider = layout.dir(composeResourcesWithLegacyCodes.map { it.destinationDir })
    )
}
