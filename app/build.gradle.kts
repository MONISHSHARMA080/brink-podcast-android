plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.metro)
    alias(libs.plugins.room)
    alias(libs.plugins.protobuf)
    alias(libs.plugins.detekt)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.brink.podcast"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.brink.podcast"
        minSdk = 30
        targetSdk = 36

        val posthogApiKey = providers.gradleProperty("POSTHOG_API_KEY").orNull
            ?: providers.environmentVariable("POSTHOG_API_KEY").orNull
            ?: ""
        val posthogHost = providers.gradleProperty("POSTHOG_HOST").orNull
            ?: providers.environmentVariable("POSTHOG_HOST").orNull
            ?: "https://us.i.posthog.com"
        val escapedKey = posthogApiKey.replace("\\", "\\\\").replace("\"", "\\\"")
        val escapedHost = posthogHost.replace("\\", "\\\\").replace("\"", "\\\"")
        buildConfigField("String", "POSTHOG_API_KEY", "\"$escapedKey\"")
        buildConfigField("String", "POSTHOG_HOST", "\"$escapedHost\"")
    }

    androidResources {
        localeFilters += listOf("en")
    }

    signingConfigs {
        create("release") {
            val keystorePath = providers.gradleProperty("RELEASE_STORE_FILE").orNull
                ?: providers.environmentVariable("RELEASE_STORE_FILE").orNull
            if (!keystorePath.isNullOrBlank()) {
                storeFile = file(keystorePath)
                storePassword = providers.gradleProperty("RELEASE_STORE_PASSWORD").orNull
                    ?: providers.environmentVariable("RELEASE_STORE_PASSWORD").orNull
                keyAlias = providers.gradleProperty("RELEASE_KEY_ALIAS").orNull
                    ?: providers.environmentVariable("RELEASE_KEY_ALIAS").orNull
                keyPassword = providers.gradleProperty("RELEASE_KEY_PASSWORD").orNull
                    ?: providers.environmentVariable("RELEASE_KEY_PASSWORD").orNull
            }
            enableV1Signing = false
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            ndk {
                abiFilters += listOf("arm64-v8a", "armeabi-v7a")
            }
            val hasReleaseKeystore = !providers.gradleProperty("RELEASE_STORE_FILE").orNull.isNullOrBlank() ||
                !providers.environmentVariable("RELEASE_STORE_FILE").orNull.isNullOrBlank()
            if (hasReleaseKeystore) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    packaging {
        dex {
            useLegacyPackaging = true
        }
        resources {
            excludes += setOf(
                "META-INF/LICENSE*",
                "META-INF/**/LICENSE.txt",
                "META-INF/*.version",
                "META-INF/AL2.0",
                "META-INF/LGPL2.1",
                "DebugProbesKt.bin",
                "kotlin-tooling-metadata.json",
                "kotlin/*.kotlin_builtins",
                "kotlin/**/*.kotlin_builtins",
                "**/*.kotlin_metadata",
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
            all {
                val localRobolectricDeps = file("/home/spark/robolectric-deps")
                val offlineProp = providers.systemProperty("robolectric.offline").orNull
                    ?: if (localRobolectricDeps.isDirectory) "true" else null
                val depDirProp = providers.systemProperty("robolectric.dependency.dir").orNull
                    ?: if (localRobolectricDeps.isDirectory) localRobolectricDeps.absolutePath else null

                offlineProp?.let { v -> it.systemProperty("robolectric.offline", v) }
                depDirProp?.let { v -> it.systemProperty("robolectric.dependency.dir", v) }
                providers.systemProperty("roborazzi.tmpdir").orNull?.let { v ->
                    it.systemProperty("java.io.tmpdir", v)
                    it.systemProperty("org.conscrypt.tmpdir", v)
                }
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    lint {
        warningsAsErrors = true
        abortOnError = true
        checkReleaseBuilds = true
        disable += setOf(
            "AndroidGradlePluginVersion",
            "ChromeOsAbiSupport",
            "GradleDependency",
            "NewerVersionAvailable",
            "OldTargetApi",
        )
    }
}

androidComponents {
    val gitTag = providers.exec {
        workingDir = rootProject.projectDir
        isIgnoreExitValue = true
        commandLine("git", "describe", "--tags", "--abbrev=0", "--match", "v*.*.*")
    }.standardOutput.asText.map { it.trim() }

    val resolvedVersionName = providers.gradleProperty("VERSION_NAME")
        .orElse(providers.environmentVariable("VERSION_NAME"))
        .orElse(gitTag)
        .map { it.trim().removePrefix("v").ifEmpty { "0.0.0-dev" } }

    val resolvedVersionCode = providers.gradleProperty("VERSION_CODE")
        .orElse(providers.environmentVariable("VERSION_CODE"))
        .orElse(providers.environmentVariable("GITHUB_RUN_NUMBER"))
        .orElse(gitTag.map { it.substringAfter("-build.", "").takeWhile(Char::isDigit) })
        .map { it.toIntOrNull()?.coerceAtLeast(1) ?: 1 }

    onVariants { variant ->
        variant.outputs.forEach { output ->
            output.versionCode.set(resolvedVersionCode)
            output.versionName.set(resolvedVersionName)
        }
    }
}

kotlin {
    compilerOptions {
        allWarningsAsErrors.set(true)
        progressiveMode.set(true)
    }
}

composeCompiler {
    stabilityConfigurationFiles.add(
        rootProject.layout.projectDirectory.file("config/compose/stability.conf"),
    )
    if (providers.gradleProperty("composeCompilerReports").orNull == "true") {
        val reportsDir = layout.buildDirectory.dir("compose_compiler")
        reportsDestination.set(reportsDir)
        metricsDestination.set(reportsDir)
    }
}

roborazzi {
    outputDir.set(layout.buildDirectory.dir("outputs/roborazzi/snapshots"))
}

room {
    schemaDirectory("$projectDir/schemas")
}

protobuf {
    protoc {
        artifact = libs.protobuf.protoc.get().toString()
    }
    generateProtoTasks {
        all().configureEach {
            builtins {
                create("java") {
                    option("lite")
                }
            }
        }
    }
}

detekt {
    buildUponDefaultConfig = true
    allRules = false
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    parallel = true
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore)
    implementation(libs.protobuf.javalite)

    implementation(libs.bundles.navigation3)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.media3.common)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)

    implementation(libs.bundles.ktor)

    implementation(libs.metro.viewmodel.compose)

    implementation(libs.kyant.backdrop)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.ktor3)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.posthog.android)

    testImplementation(libs.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)

    detektPlugins(libs.compose.rules.detekt)
}
