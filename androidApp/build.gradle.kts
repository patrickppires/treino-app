import org.gradle.api.GradleException
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Base64

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.ktlint)
}

val releaseSecretNames =
    listOf(
        "ANDROID_KEYSTORE_BASE64",
        "ANDROID_KEYSTORE_PASSWORD",
        "ANDROID_KEY_ALIAS",
        "ANDROID_KEY_PASSWORD",
    )

fun missingReleaseSecrets(): List<String> = releaseSecretNames.filter { System.getenv(it).isNullOrBlank() }

fun gitDescribe(): String {
    val execResult =
        providers.exec {
            commandLine("git", "describe", "--tags", "--always", "--dirty")
            isIgnoreExitValue = true
        }
    val described = execResult.standardOutput.asText.get().trim().removePrefix("v")
    return if (execResult.result.get().exitValue != 0 || described.isEmpty()) {
        "0.1.0-ci"
    } else {
        described
    }
}

val ciBuild = System.getenv("GITHUB_ACTIONS") == "true"
val computedVersionCode =
    if (ciBuild) {
        val runNumber =
            System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()
                ?: throw GradleException(
                    "GITHUB_ACTIONS está definido, mas GITHUB_RUN_NUMBER não é um inteiro.",
                )
        runNumber + libs.versions.app.version.code.offset.get().toInt()
    } else {
        libs.versions.app.version.code.local.get().toInt()
    }
val computedVersionName =
    if (ciBuild) {
        val refType = System.getenv("GITHUB_REF_TYPE")
        val refName = System.getenv("GITHUB_REF_NAME")
        if (refType == "tag" && !refName.isNullOrBlank()) {
            refName.removePrefix("v")
        } else {
            gitDescribe()
        }
    } else {
        libs.versions.app.version.name.local.get()
    }

android {
    namespace = "br.com.malhou"
    compileSdk = 36

    defaultConfig {
        applicationId = libs.versions.app.application.id.get()
        minSdk = libs.versions.app.min.sdk.get().toInt()
        targetSdk = 36
        versionCode = computedVersionCode
        versionName = computedVersionName
    }

    signingConfigs {
        create("release") {
            if (missingReleaseSecrets().isEmpty()) {
                val decoded = layout.buildDirectory.file("keystore/release.jks").get().asFile
                decoded.parentFile.mkdirs()
                val encoded = System.getenv("ANDROID_KEYSTORE_BASE64").orEmpty().trim()
                val keystoreBytes =
                    try {
                        Base64.getDecoder().decode(encoded)
                    } catch (ex: IllegalArgumentException) {
                        throw GradleException(
                            "ANDROID_KEYSTORE_BASE64 não é Base64 válido. Veja docs/RELEASE.md.",
                            ex,
                        )
                    }
                decoded.writeBytes(keystoreBytes)
                storeFile = decoded
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_KEY_ALIAS")
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            ndk {
                debugSymbolLevel = "SYMBOL_TABLE"
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (missingReleaseSecrets().isEmpty()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    sourceSets.getByName("main") {
        assets.srcDir(rootProject.file("shared/src/commonMain/resources"))
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    lint {
        abortOnError = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

base {
    archivesName.set("app")
}

val validateReleaseSigning =
    tasks.register("validateReleaseSigning") {
        doLast {
            val missing = missingReleaseSecrets()
            if (missing.isNotEmpty()) {
                throw GradleException(
                    """
                    Build de release interrompido: segredos de assinatura ausentes.
                    Defina: ${missing.joinToString(", ")}.
                    O build debug não usa esses segredos. Veja docs/RELEASE.md.
                    """.trimIndent(),
                )
            }
        }
    }

tasks.configureEach {
    val signedRelease =
        name in
            setOf(
                "assembleRelease",
                "bundleRelease",
                "packageRelease",
                "packageReleaseBundle",
                "signReleaseBundle",
                "minifyReleaseWithR8",
                "shrinkReleaseRes",
            )
    if (signedRelease) {
        dependsOn(validateReleaseSigning)
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material.icons)
    implementation(libs.navigation.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.viewmodel.ktx)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    ksp(libs.room.compiler)
    debugImplementation(libs.compose.ui.tooling)
    testImplementation(kotlin("test"))
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}

ktlint {
    android.set(true)
    ignoreFailures.set(false)
    filter {
        exclude("**/generated/**")
    }
}

// Local screenshots: ./gradlew :androidApp:testDebugUnitTest -Pshots --tests '*GalleryShotsTest*'
tasks.withType<Test>().configureEach {
    val shots = project.hasProperty("shots")
    systemProperty("malhou.shots", shots.toString())
    systemProperty("roborazzi.test.record", shots.toString())
    if (shots) outputs.upToDateWhen { false }
    systemProperty("robolectric.pixelCopyRenderMode", "hardware")
    // Same mirror as settings.gradle.kts, for the android-all jars Robolectric fetches itself.
    systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2/")
}
