import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// firma del apk: saca los datos de la llave de keystore/keystore.properties
val keystoreProps = Properties().apply {
    val archivo = rootProject.file("keystore/keystore.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

android {
    // tests en la jvm: lo de android que no existe devuelve valores por defecto
    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.all { it.jvmArgs("-Dnet.bytebuddy.experimental=true") }
    }
    namespace = "com.example.appalertagalpones"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.appalertagalpones"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }
    signingConfigs {
        create("release") {
            if (!keystoreProps.isEmpty()) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            // si existe keystore.properties, assembleRelease sale firmado con el .jks
            if (!keystoreProps.isEmpty()) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    // guías 9-13: mvvm, navegación, datastore, imágenes
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.coil.compose)
    implementation(libs.kotlinx.coroutines.android)

    // guía 14: room (sqlite) con ksp
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // retrofit para hablar con ms-usuarios y ms-monitoreo
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging)

    debugImplementation(libs.androidx.compose.ui.tooling)

    // tests de viewmodels y repos (junit + mockk + coroutines-test)
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
