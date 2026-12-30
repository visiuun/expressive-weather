import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing is read from keystore.properties (git-ignored) or environment variables.
// Without either, release builds are signed with the debug key so anyone can build and run them.
val signing = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
fun signingValue(key: String, env: String): String? = signing.getProperty(key) ?: System.getenv(env)
val releaseStore = signingValue("storeFile", "SIGNING_STORE_FILE")

/** The translations, from the values-xx folders, for the language page in Settings: "pt-rBR" is the tag "pt-BR". */
val languages = file("src/main/res").listFiles().orEmpty()
    .filter { it.name.startsWith("values") && File(it, "strings.xml").exists() }
    .map { it.name.removePrefix("values").removePrefix("-").removePrefix("b+").replace("+", "-").replace("-r", "-").ifEmpty { "en" } }
    .sorted()

android {
    namespace = "dev.vis.weather"
    compileSdk = 37

    defaultConfig {
        applicationId = "dev.vis.weather"
        minSdk = 24
        targetSdk = 36
        versionCode = providers.gradleProperty("appVersionCode").get().toInt()
        versionName = providers.gradleProperty("appVersionName").get()
        buildConfigField("String", "LANGUAGES", "\"${languages.joinToString(",")}\"")
    }

    signingConfigs {
        if (releaseStore != null) {
            create("release") {
                storeFile = rootProject.file(releaseStore)
                storePassword = signingValue("storePassword", "SIGNING_STORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "SIGNING_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "SIGNING_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // java.time on Android 7
        isCoreLibraryDesugaringEnabled = true
    }

    // Lists the translated languages for Android 13+'s per-app language setting.
    androidResources {
        generateLocaleConfig = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Leave out the encrypted dependency blob Google Play adds; keeps builds inspectable and F-Droid friendly.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

/** Puts the root CHANGELOG.md in the app, and stops a build whose version has no entry in it. */
abstract class BundleChangelog : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val changelog: RegularFileProperty
    @get:Input abstract val version: Property<String>
    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    @TaskAction
    fun run() {
        val text = changelog.get().asFile.readText()
        if (text.lines().none { it.startsWith("## ${version.get()} (") }) {
            throw GradleException("CHANGELOG.md has no \"## ${version.get()} (YYYY-MM-DD)\" entry. Describe what's new in this version first.")
        }
        outputDir.file("CHANGELOG.md").get().asFile.writeText(text)
    }
}

androidComponents {
    onVariants { variant ->
        val task = tasks.register<BundleChangelog>("bundle${variant.name.replaceFirstChar(Char::uppercase)}Changelog") {
            changelog.set(rootProject.layout.projectDirectory.file("CHANGELOG.md"))
            version.set(providers.gradleProperty("appVersionName"))
        }
        variant.sources.assets?.addGeneratedSourceDirectory(task, BundleChangelog::outputDir)
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    implementation(project(":core"))

    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.material3:material3:1.5.0-beta02")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material:material-icons-extended")
    testImplementation("junit:junit:4.13.2")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.graphics:graphics-shapes:1.1.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("androidx.glance:glance-appwidget:1.2.0")
    implementation("androidx.glance:glance-material3:1.2.0")
    implementation("androidx.work:work-runtime:2.11.0")
    // HCT tonal palettes / dynamic schemes for weather & custom colours (pure Kotlin, no Compose deps)
    implementation("com.materialkolor:material-color-utilities:5.0.1")
}
