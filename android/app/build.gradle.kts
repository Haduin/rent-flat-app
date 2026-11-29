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

android {
    namespace = "pl.chodan.mieszkania"
    compileSdk = 37

    defaultConfig {
        applicationId = "pl.chodan.mieszkania"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            buildConfigField("String", "API_BASE_URL", "\"http://localhost:8080\"")
            buildConfigField("String", "OIDC_ISSUER", "\"http://localhost:8081/realms/mieszkanie_realm\"")
            buildConfigField("String", "OIDC_CLIENT_ID", "\"mieszkanie_android\"")
            buildConfigField("boolean", "PUSH_ENABLED", "$pushEnabled")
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
    beforeVariants(selector().withBuildType("release")) { it.enable = false }
    onVariants { variant ->
        variant.sources.kotlin?.addGeneratedSourceDirectory(syncGeneratedKotlin, SyncGeneratedKotlin::outputDir)
    }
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
