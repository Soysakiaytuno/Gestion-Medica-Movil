import java.util.Properties
import java.util.Base64

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
}

val configuracionLocal = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
fun configuracion(nombre: String): String = providers.gradleProperty(nombre).orNull
    ?: providers.environmentVariable(nombre).orNull
    ?: configuracionLocal.getProperty(nombre, "")
fun literalJava(valor: String) = "\"" + valor.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

val archivoFirma = configuracion("RELEASE_STORE_FILE").takeIf { it.isNotBlank() }?.let { rootProject.file(it) }
val claveAlmacen = configuracion("RELEASE_STORE_PASSWORD")
val aliasFirma = configuracion("RELEASE_KEY_ALIAS")
val claveFirma = configuracion("RELEASE_KEY_PASSWORD")
val firmaCompleta = archivoFirma != null && claveAlmacen.isNotBlank() &&
    aliasFirma.isNotBlank() && claveFirma.isNotBlank()
val urlServidor = configuracion("SUPABASE_URL").trim()
val clavePublica = configuracion("SUPABASE_PUBLIC_KEY").trim()
val produccionConfirmada = configuracion("BACKEND_PRODUCCION_CONFIRMADO") == "true"

android {
    namespace = "com.example.appmedica"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.appmedica"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "SUPABASE_URL", literalJava(configuracion("SUPABASE_URL")))
        buildConfigField("String", "SUPABASE_PUBLIC_KEY", literalJava(configuracion("SUPABASE_PUBLIC_KEY")))

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (firmaCompleta) {
            create("release") {
                storeFile = archivoFirma
                storePassword = claveAlmacen
                keyAlias = aliasFirma
                keyPassword = claveFirma
            }
        }
    }
    buildTypes {
        release {
            if (firmaCompleta) signingConfig = signingConfigs.getByName("release")
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

val verificarPublicacion = tasks.register("verificarPublicacion") {
    group = "verification"
    description = "Comprueba los requisitos locales antes de generar el AAB de publicación."
    val firmaDisponible = firmaCompleta && archivoFirma?.isFile == true
    val servidorConfigurado = urlServidor.startsWith("https://") && clavePublica.isNotBlank()
    val rolClave = runCatching {
        val payload = clavePublica.split('.')[1]
        String(Base64.getUrlDecoder().decode(payload), Charsets.UTF_8)
    }.getOrDefault("")
    val publica = !clavePublica.startsWith("sb_secret_") &&
        !Regex("\"role\"\\s*:\\s*\"service_role\"").containsMatchIn(rolClave)
    val servidorConfirmado = produccionConfirmada
    doLast {
        check(firmaDisponible) {
            "Falta la firma de subida. Configura RELEASE_STORE_FILE, RELEASE_STORE_PASSWORD, " +
                "RELEASE_KEY_ALIAS y RELEASE_KEY_PASSWORD en local.properties o variables de entorno. " +
                "No subas la clave ni las contraseñas al repositorio."
        }
        check(servidorConfigurado) {
            "Falta configurar el servidor: SUPABASE_URL (HTTPS) y SUPABASE_PUBLIC_KEY."
        }
        check(publica) {
            "La aplicación debe usar una clave pública; nunca una clave secreta o service_role."
        }
        check(servidorConfirmado) {
            "El responsable debe comprobar el servidor definitivo y establecer BACKEND_PRODUCCION_CONFIRMADO=true."
        }
    }
}

tasks.register("prepararPublicacion") {
    group = "build"
    description = "Valida la configuración y genera el AAB release firmado para entregar."
    dependsOn(verificarPublicacion, "bundleRelease")
}
tasks.matching { it.name == "preReleaseBuild" || it.name == "bundleRelease" }.configureEach {
    mustRunAfter(verificarPublicacion)
}

ksp {
    arg("room.schemaLocation", layout.projectDirectory.dir("schemas").asFile.path)
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.gson)
    implementation("androidx.navigation:navigation-compose:2.8.5")
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    implementation("androidx.compose.material:material-icons-core")

    implementation(platform(libs.firebase.bom))

    implementation(libs.firebase.auth)

    implementation(libs.firebase.firestore)

    implementation(libs.kotlinx.coroutines.play.services)

    implementation(libs.androidx.work.runtime)
}
