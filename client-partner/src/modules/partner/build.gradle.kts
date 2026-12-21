





import java.net.URI
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "soc.athara.app.modules.partner"
    compileSdk = 37

    defaultConfig {
        minSdk = 30
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}


androidComponents {
    val imagesDir = rootProject.file("assets/images/partner").absolutePath
    onVariants { variant ->
        variant.sources.res?.addStaticSourceDirectory(imagesDir)
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}


dependencies {
    implementation(project(":identity-api"))
    implementation(project(":design-system"))
    implementation(project(":authentication")) 
    implementation(project(":payments"))
    implementation(project(":network"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.foundation)
    implementation(libs.haze)
    implementation(libs.maplibre.android.sdk)
    implementation(libs.androidx.webkit)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)
}

// ---------------------------------------------------------------- offline map libraries
// The glTF map page runs entirely from assets/map/lib (no CDN at runtime). Fetch them once:
//   ./gradlew :partner:fetchOfflineAssets      (Android Studio: Gradle panel > partner > Tasks > offline)
val offlineLibDir = layout.projectDirectory.dir("src/main/assets/map/lib")
val offlineLibs = mapOf(
    "maplibre-gl@4.7.1/dist/maplibre-gl.js" to "maplibre-gl.js",
    "maplibre-gl@4.7.1/dist/maplibre-gl.css" to "maplibre-gl.css",
    "pmtiles@3.2.0/dist/pmtiles.js" to "pmtiles.js",
    "three@0.160.0/build/three.module.js" to "three/build/three.module.js",
    "three@0.160.0/examples/jsm/loaders/GLTFLoader.js" to "three/examples/jsm/loaders/GLTFLoader.js",
    "three@0.160.0/examples/jsm/loaders/DRACOLoader.js" to "three/examples/jsm/loaders/DRACOLoader.js",
    "three@0.160.0/examples/jsm/utils/BufferGeometryUtils.js" to "three/examples/jsm/utils/BufferGeometryUtils.js",
    "three@0.160.0/examples/jsm/utils/SkeletonUtils.js" to "three/examples/jsm/utils/SkeletonUtils.js",
    "three@0.160.0/examples/jsm/environments/RoomEnvironment.js" to "three/examples/jsm/environments/RoomEnvironment.js",
    "three@0.160.0/examples/jsm/libs/meshopt_decoder.module.js" to "three/examples/jsm/libs/meshopt_decoder.module.js",
    "three@0.160.0/examples/jsm/libs/draco/gltf/draco_decoder.js" to "three/examples/jsm/libs/draco/gltf/draco_decoder.js",
    "three@0.160.0/examples/jsm/libs/draco/gltf/draco_decoder.wasm" to "three/examples/jsm/libs/draco/gltf/draco_decoder.wasm",
    "three@0.160.0/examples/jsm/libs/draco/gltf/draco_wasm_wrapper.js" to "three/examples/jsm/libs/draco/gltf/draco_wasm_wrapper.js",
)

tasks.register("fetchOfflineAssets") {
    group = "offline"
    description = "Downloads maplibre-gl, three.js and the glTF decoders into the partner module's assets/map/lib (needs internet once)."
    val libs = offlineLibs
    val dir = offlineLibDir.asFile
    doLast {
        libs.forEach { (src, dest) ->
            val out = File(dir, dest)
            out.parentFile.mkdirs()
            URI("https://cdn.jsdelivr.net/npm/$src").toURL().openStream().use { input ->
                out.outputStream().use { input.copyTo(it) }
            }
            println("fetched $dest")
        }
    }
}

val checkOfflineAssets by tasks.registering {
    val marker = offlineLibDir.file("three/build/three.module.js").asFile
    doLast {
        if (!marker.exists()) {
            throw GradleException("Offline map libraries are missing. Run: ./gradlew :partner:fetchOfflineAssets (once, with internet).")
        }
    }
}
tasks.configureEach { if (name == "preBuild") dependsOn(checkOfflineAssets) }
