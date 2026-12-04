import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":shared"))

    implementation(compose.desktop.currentOs)
    implementation(libs.compose.components.resources)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}

compose.desktop {
    application {
        mainClass = "com.example.ars.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "com.example.ars"
            packageVersion = "1.0.0"

            macOS {
                iconFile.set(rootProject.file("shared/src/commonMain/composeResources/drawable/ars_icon_image.png"))
            }
            windows {
                iconFile.set(rootProject.file("shared/src/commonMain/composeResources/drawable/ars_icon_image.png"))
            }
            linux {
                iconFile.set(rootProject.file("shared/src/commonMain/composeResources/drawable/ars_icon_image.png"))
            }
        }
    }
}
