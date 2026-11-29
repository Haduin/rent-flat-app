import java.util.Properties
import javax.inject.Inject

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.openapi.generator)
}

// google-services.json is gitignored; without it the app builds with push notifications disabled.
val pushEnabled = file("google-services.json").exists()
if (pushEnabled) {
    apply(plugin = "com.google.gms.google-services")
}

// release.properties is gitignored; it holds the production addresses and the signing key (see README).
val releaseProperties = Properties().apply {
    val source = rootProject.file("release.properties")
    if (source.exists()) source.reader().use { load(it) }
}
fun releaseValue(name: String) = releaseProperties.getProperty(name)?.trim().orEmpty()

val releaseKeystore = releaseValue("KEYSTORE_FILE").takeIf { it.isNotEmpty() }?.let { rootProject.file(it) }

android {
    namespace = "pl.chodan.mieszkania"
    compileSdk = 37

    defaultConfig {
        applicationId = "pl.chodan.mieszkania"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        buildConfigField("boolean", "PUSH_ENABLED", "$pushEnabled")
    }

    signingConfigs {
        create("release") {
            storeFile = releaseKeystore
            storePassword = releaseValue("KEYSTORE_PASSWORD")
            keyAlias = releaseValue("KEY_ALIAS")
            keyPassword = releaseValue("KEY_PASSWORD")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            buildConfigField("String", "API_BASE_URL", "\"http://localhost:8080\"")
            buildConfigField("String", "OIDC_ISSUER", "\"http://localhost:8081/realms/mieszkanie_realm\"")
            buildConfigField("String", "OIDC_CLIENT_ID", "\"mieszkanie_android\"")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
            listOf("API_BASE_URL", "OIDC_ISSUER", "OIDC_CLIENT_ID").forEach { name ->
                buildConfigField("String", name, "\"${releaseValue(name)}\"")
            }
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    jvmToolchain(21)
}

openApiGenerate {
    generatorName.set("kotlin")
    library.set("multiplatform")
    inputSpec.set(layout.projectDirectory.file("../openapi/openapi.json").asFile.path)
    outputDir.set(layout.buildDirectory.dir("generated/openapi").get().asFile.path)
    packageName.set("pl.chodan.mieszkania.api")
    apiPackage.set("pl.chodan.mieszkania.api.apis")
    modelPackage.set("pl.chodan.mieszkania.api.models")
    configOptions.put("dateLibrary", "string")
    generateApiTests.set(false)
    generateModelTests.set(false)
    generateApiDocumentation.set(false)
    generateModelDocumentation.set(false)
}

abstract class SyncGeneratedKotlin : DefaultTask() {
    @get:InputDirectory
    abstract val generatedKotlin: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:Inject
    abstract val fileSystem: FileSystemOperations

    @TaskAction
    fun sync() {
        fileSystem.sync {
            from(generatedKotlin)
            into(outputDir)
        }
    }
}

val syncGeneratedKotlin = tasks.register<SyncGeneratedKotlin>("syncGeneratedKotlin") {
    dependsOn(tasks.openApiGenerate)
    generatedKotlin.set(layout.buildDirectory.dir("generated/openapi/src/commonMain/kotlin"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.kotlin?.addGeneratedSourceDirectory(syncGeneratedKotlin, SyncGeneratedKotlin::outputDir)
    }
}

// Stops a release build early instead of producing an APK that cannot reach the server.
val releaseProblems = buildList {
    listOf("API_BASE_URL", "OIDC_ISSUER", "OIDC_CLIENT_ID", "KEYSTORE_FILE", "KEYSTORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD")
        .filter { releaseValue(it).isEmpty() }
        .forEach { add("$it is empty") }
    listOf("API_BASE_URL", "OIDC_ISSUER")
        .filter { releaseValue(it).isNotEmpty() }
        .forEach {
            if (!releaseValue(it).startsWith("https://")) add("$it must start with https://")
            if (releaseValue(it).endsWith("/")) add("$it must not end with /")
        }
    if (releaseKeystore != null && !releaseKeystore.isFile) add("KEYSTORE_FILE does not exist: $releaseKeystore")
}

val validateReleaseConfig = tasks.register("validateReleaseConfig") {
    val problems = releaseProblems
    doLast {
        if (problems.isNotEmpty()) {
            throw GradleException("android/release.properties:\n" + problems.joinToString("\n") { "  - $it" })
        }
    }
}

tasks.configureEach {
    if (name == "preReleaseBuild") dependsOn(validateReleaseConfig)
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.client.auth)
    implementation(libs.ktor.client.logging)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.kotlinx.serialization.json)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.kotlinx.coroutines.play.services)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.mock)
}
