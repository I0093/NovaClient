import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("com.jaredsburrows.license")
}

val keystorePropertiesLocations = listOf(
    rootProject.projectDir.parentFile.resolve("keystore.properties"),
    rootProject.file("keystore.properties")
)
val keystorePropertiesFile = keystorePropertiesLocations.firstOrNull { it.isFile }
val keystoreProps = Properties().apply {
    if (keystorePropertiesFile != null) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

fun resolveKeystoreFile(rawPath: String, baseDir: File): File {
    val candidate = File(rawPath)
    return if (candidate.isAbsolute) candidate else baseDir.resolve(rawPath)
}

val rawStoreFileFromLine = keystorePropertiesFile
    ?.readLines()
    ?.firstOrNull { line ->
        val trimmed = line.trimStart()
        !trimmed.startsWith("#") && !trimmed.startsWith("!") && trimmed.startsWith("storeFile=")
    }
    ?.substringAfter("=")
    ?.trim()
    .orEmpty()
val propStoreFile = keystoreProps.getProperty("storeFile")?.trim().orEmpty()
val resolvedStoreFile: File? = if (keystorePropertiesFile != null) {
    val baseDir = keystorePropertiesFile.parentFile
    val fromProp = propStoreFile.takeIf { it.isNotEmpty() }?.let { resolveKeystoreFile(it, baseDir) }
    val fromRaw = rawStoreFileFromLine.takeIf { it.isNotEmpty() }?.let { resolveKeystoreFile(it, baseDir) }
    when {
        fromProp != null && fromProp.isFile -> fromProp
        fromRaw != null && fromRaw.isFile -> fromRaw
        fromProp != null -> fromProp
        else -> fromRaw
    }
} else {
    null
}
val releaseStorePassword = keystoreProps.getProperty("storePassword")?.trim().orEmpty()
val releaseKeyAlias = keystoreProps.getProperty("keyAlias")?.trim().orEmpty()
val releaseKeyPassword = keystoreProps.getProperty("keyPassword")?.trim().orEmpty()
val missingKeystoreFields = buildList {
    if (propStoreFile.isEmpty() && rawStoreFileFromLine.isEmpty()) add("storeFile")
    if (releaseStorePassword.isEmpty()) add("storePassword")
    if (releaseKeyAlias.isEmpty()) add("keyAlias")
    if (releaseKeyPassword.isEmpty()) add("keyPassword")
}

android {
    namespace = "com.v2ray.ang"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.novaclient.app"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = (project.findProperty("novaVersion") as? String)?.takeIf { it.isNotBlank() } ?: "1.0"

        val abiFilterList = (properties["ABI_FILTERS"] as? String)?.split(';')
        val isBundleTask = gradle.startParameter.taskNames.any { it.contains("bundle", ignoreCase = true) }
        splits {
            abi {
                // AGP resource shrinking for AABs fails when multiple ABI APK splits are enabled simultaneously.
                isEnable = !isBundleTask
                reset()
                if (!abiFilterList.isNullOrEmpty()) {
                    include(*abiFilterList.toTypedArray())
                } else {
                    include(
                        "arm64-v8a",
                        "armeabi-v7a",
                        "x86_64",
                        "x86"
                    )
                }
                isUniversalApk = abiFilterList.isNullOrEmpty()
            }
        }

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (keystorePropertiesFile != null &&
                missingKeystoreFields.isEmpty() &&
                resolvedStoreFile != null &&
                resolvedStoreFile.isFile
            ) {
                storeFile = resolvedStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    flavorDimensions.add("distribution")
    productFlavors {
        create("fdroid") {
            dimension = "distribution"
            applicationIdSuffix = ".fdroid"
            buildConfigField("String", "DISTRIBUTION", "\"F-Droid\"")
        }
        create("playstore") {
            dimension = "distribution"
            buildConfigField("String", "DISTRIBUTION", "\"Play Store\"")
        }
    }

    sourceSets {
        getByName("main") {
            jniLibs.srcDirs("libs")
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    applicationVariants.all {
        val variant = this
        val isFdroid = variant.productFlavors.any { it.name == "fdroid" }
        if (isFdroid) {
            val versionCodes =
                mapOf(
                    "armeabi-v7a" to 2, "arm64-v8a" to 1, "x86" to 4, "x86_64" to 3, "universal" to 0
                )

            variant.outputs
                .map { it as com.android.build.gradle.internal.api.ApkVariantOutputImpl }
                .forEach { output ->
                    val abi = output.getFilter("ABI") ?: "universal"
                    // PattNG: GitHub lists a release's files by name, and a version starts with a digit, which sorts
                    // before "fdroid": the F-Droid files come after the others. The app's update check finds its file
                    // by "fdroid" and the ABI anywhere in the name, see UpdateCheckerManager.getDownloadUrl.
                    output.outputFileName = "NovaClient_fdroid_${variant.versionName}_${abi}.apk"
                    if (versionCodes.containsKey(abi)) {
                        output.versionCodeOverride =
                            (100 * variant.versionCode + versionCodes[abi]!!).plus(5000000)
                    } else {
                        return@forEach
                    }
                }
        } else {
            val versionCodes =
                mapOf("armeabi-v7a" to 4, "arm64-v8a" to 4, "x86" to 4, "x86_64" to 4, "universal" to 4)

            variant.outputs
                .map { it as com.android.build.gradle.internal.api.ApkVariantOutputImpl }
                .forEach { output ->
                    val abi = if (output.getFilter("ABI") != null)
                        output.getFilter("ABI")
                    else
                        "universal"

                    output.outputFileName = "NovaClient_${variant.versionName}_${abi}.apk"
                    if (versionCodes.containsKey(abi)) {
                        output.versionCodeOverride =
                            (1000000 * versionCodes[abi]!!).plus(variant.versionCode)
                    } else {
                        return@forEach
                    }
                }
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    androidResources {
        generateLocaleConfig = true
        localeFilters += listOf(
            "en",
            "zh-rCN",
            "zh-rTW",
            "vi",
            "ru",
            "fa",
            "ar",
            "az",
            "bn",
            "bqi-rIR",
            "pt-rBR"
        )
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }

    testOptions {
        unitTests.all {
            it.useJUnitPlatform()
            // Treat Jupiter discovery warnings as failures: JUnit 4 failed on an invalid @Test
            // method, such as one that returns a value, while Jupiter only warns and skips it.
            // The key is @API(status = EXPERIMENTAL) in JUnit 6; after a JUnit upgrade, check
            // that a temporary `@Test fun probe() = 1` still fails the unit test task.
            it.systemProperty("junit.platform.discovery.issue.severity.critical", "WARNING")
        }
    }

}

dependencies {
    // Core Libraries
    implementation(fileTree(mapOf("dir" to "libs", "include" to listOf("*.aar", "*.jar"))))

    // AndroidX Core Libraries
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)

    // Compose Libraries
    implementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(platform(libs.androidx.compose.bom))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.tv.material)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.coil.compose)

    debugImplementation(libs.androidx.compose.ui.tooling)

    // Data and Storage Libraries
    implementation(libs.mmkv.static)
    implementation(libs.gson)
    implementation(libs.okhttp)

    // Reactive and Utility Libraries
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)

    // QR Code: CameraX + ZXing
    implementation(libs.camerax.core)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.compose)
    implementation(libs.core) // zxing core

    // AndroidX Lifecycle and Architecture Components
    implementation(libs.lifecycle.viewmodel.ktx)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.viewmodel.compose)

    // Background Task Libraries
    implementation(libs.work.runtime.ktx)
    implementation(libs.work.multiprocess)

    // Reorderable list
    implementation(libs.reorderable)

    // Testing Libraries
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    testImplementation(libs.mockito.core)
    testImplementation(libs.mockito.kotlin)
    testImplementation(libs.kotlinx.coroutines.test)
    coreLibraryDesugaring(libs.desugar.jdk.libs)
}

gradle.taskGraph.whenReady {
    val needsReleaseSigning = allTasks.any { task ->
        task.project == project &&
            task.name.contains("Release") &&
            (task.name.startsWith("assemble") ||
                task.name.startsWith("bundle") ||
                task.name.startsWith("package") ||
                task.name.startsWith("sign") ||
                task.name.startsWith("validateSigning"))
    }
    if (needsReleaseSigning) {
        if (keystorePropertiesFile == null) {
            throw GradleException(
                "Release signing requires keystore.properties at " +
                    "${keystorePropertiesLocations[0].absolutePath} (or ${keystorePropertiesLocations[1].absolutePath}). " +
                    "Copy keystore.properties.example to keystore.properties and fill in " +
                    "storeFile, storePassword, keyAlias, and keyPassword."
            )
        }
        if (missingKeystoreFields.isNotEmpty()) {
            throw GradleException(
                "Missing required release signing properties in ${keystorePropertiesFile.absolutePath}: " +
                    missingKeystoreFields.joinToString(", ")
            )
        }
        if (resolvedStoreFile == null || !resolvedStoreFile.isFile) {
            throw GradleException(
                "Release keystore file not found: ${resolvedStoreFile?.absolutePath ?: "(unset)"} " +
                    "(configured in ${keystorePropertiesFile.absolutePath})."
            )
        }
    }
}
