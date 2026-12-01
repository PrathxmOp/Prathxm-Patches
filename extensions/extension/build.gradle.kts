extension {
    name = "extensions/extension.mpe"
}

android {
    namespace = "app.prathxm.chess.extension"
    buildFeatures {
        buildConfig = true
    }
    defaultConfig {
        buildConfigField("String", "PATCH_VERSION", "\"${project.version}\"")
    }
}

dependencies {
    // Provided by the target app at runtime, never bundled into the patched APK.
    compileOnly(libs.kotlin.stdlib)
    compileOnly(libs.annotation)
    testImplementation("junit:junit:4.13.2")
}
