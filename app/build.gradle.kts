import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinCompose)
    alias(libs.plugins.ksp)
    jacoco
}

/** Lee un archivo .properties de la raíz del proyecto (vacío si no existe). */
fun propiedades(nombre: String) = Properties().apply {
    rootProject.file(nombre).takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

// Dirección del computador donde corren los microservicios.
// 10.0.2.2 es el "localhost" del computador visto desde el emulador de Android.
// Para un teléfono físico: agregar costostock.api.host=<IP del computador> en local.properties.
val hostApi: String = propiedades("local.properties").getProperty("costostock.api.host", "10.0.2.2")

// Datos de la llave de firma (keystore.properties + keystore/costostock-release.jks)
val firma = propiedades("keystore.properties")
val mapsApiKey: String = propiedades("local.properties")
    .getProperty("MAPS_API_KEY", "AIzaSyCR5On99M8Z8GTNFDeFUqwLDDa_00dGKCI")

android {
    namespace = "cl.costostock.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "cl.costostock.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey

        // URLs base de Retrofit: microservicios propios y API externa
        buildConfigField("String", "API_OFERTAS_URL", "\"http://$hostApi:8081/\"")
        buildConfigField("String", "API_VOUCHERS_URL", "\"http://$hostApi:8082/\"")
        buildConfigField("String", "API_USUARIOS_URL", "\"http://$hostApi:8083/\"")
        buildConfigField("String", "API_CLIMA_URL", "\"https://api.open-meteo.com/\"")
    }

    signingConfigs {
        if (firma.isNotEmpty()) {
            create("release") {
                storeFile = rootProject.file(firma.getProperty("storeFile"))
                storePassword = firma.getProperty("storePassword")
                keyAlias = firma.getProperty("keyAlias")
                keyPassword = firma.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Reporte de cobertura de las pruebas unitarias (JaCoCo)
            enableUnitTestCoverage = true
        }
        release {
            isMinifyEnabled = false
            // APK firmado con la llave .jks del proyecto
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            // Las clases de Android (Log, etc.) devuelven valores por defecto en las pruebas JVM
            isReturnDefaultValues = true
            all { it.jvmArgs("-Dnet.bytebuddy.experimental=true") }
        }
    }
}

ksp {
    // Exporta el esquema de Room para versionar la base de datos local
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)

    // Jetpack Compose + Material 3
    implementation(platform(libs.composeBom))
    implementation(libs.composeUi)
    implementation(libs.composeUiGraphics)
    implementation(libs.composeUiToolingPreview)
    implementation(libs.composeMaterial3)
    implementation(libs.composeMaterialIconsExtended)
    implementation(libs.activityCompose)
    debugImplementation(libs.composeUiTooling)

    // MVVM: ViewModel + StateFlow
    implementation(libs.lifecycleRuntimeCompose)
    implementation(libs.lifecycleViewModelCompose)

    // Navegación entre pantallas
    implementation(libs.navigationCompose)

    // Persistencia local (Room / SQLite)
    implementation(libs.roomRuntime)
    implementation(libs.roomKtx)
    ksp(libs.roomCompiler)

    // Carga de imágenes
    implementation(libs.coilCompose)

    // Google Maps API & Maps Compose (para mapas dinámicos y fluidos)
    implementation("com.google.android.gms:play-services-maps:18.2.0")
    implementation("com.google.maps.android:maps-compose:4.3.3")

    // Íconos animados con Lottie (archivos .json en src/main/assets)
    implementation(libs.lottieCompose)

    // Consumo de APIs REST: microservicios propios (Spring Boot) y API externa de clima
    implementation(libs.retrofit)
    implementation(libs.retrofitGson)
    implementation(libs.okhttpLogging)

    // Pruebas unitarias: JUnit + MockK (mocks) + corrutinas de prueba
    testImplementation(libs.junit)
    testImplementation(libs.coroutinesTest)
    testImplementation(libs.mockk)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}

/**
 * Reporte de cobertura de las pruebas unitarias sobre la lógica de la app:
 * ViewModel, Repository, errores y conversiones remotas, dominio, sesión, mappers y modelos.
 *
 * Queda fuera lo que no tiene reglas de negocio o necesita un dispositivo Android:
 * pantallas Compose y navegación, interfaces Retrofit y DTOs, configuración
 * (RetrofitClient, AppViewModelProvider, CostoStockApp), Room (AppDatabase, DAOs, entidades,
 * TransaccionRoom y DatosDePrueba) y recursos nativos (GPS, cámara, notificaciones).
 *
 * Ejecutar:  ./gradlew reporteCobertura
 * Resultado: app/build/reports/jacoco/reporteCobertura/html/index.html
 */
tasks.register<JacocoReport>("reporteCobertura") {
    group = "verification"
    description = "Cobertura de pruebas de la lógica de la app"
    dependsOn("testDebugUnitTest")
    classDirectories.setFrom(
        fileTree(layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes")) {
            include(
                "cl/costostock/app/viewmodel/**",
                "cl/costostock/app/data/repository/**",
                "cl/costostock/app/data/remote/**",
                "cl/costostock/app/domain/**",
                "cl/costostock/app/data/session/**",
                "cl/costostock/app/data/local/MappersKt*",
                "cl/costostock/app/model/**"
            )
            exclude("**/AppViewModelProvider*", "**/RetrofitClient*", "**/remote/api/**", "**/remote/dto/**")
        }
    )
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(layout.buildDirectory.file("outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec"))
    reports {
        html.required.set(true)
        csv.required.set(true)
        xml.required.set(false)
    }
}
