import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Identifiants de la base lus dans le fichier .env à la racine du projet (jamais commité, voir README § 7.1).
// Sans .env (clone tout neuf), le projet compile quand même avec les valeurs par défaut ci-dessous,
// mais la connexion à la base échouera tant que le .env n'est pas créé.
val env = Properties().apply {
    val fichier = rootProject.file(".env").takeIf { it.exists() } ?: rootProject.file(".env.example")
    if (fichier.exists()) fichier.inputStream().use { load(it) }
}
fun envOu(cle: String, defaut: String) = env.getProperty(cle, defaut).trim().removeSurrounding("\"")

android {
    namespace = "com.example.groupe3sporteo"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.groupe3sporteo"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "DB_HOTE", "\"${envOu("DB_HOTE", "127.0.0.1")}\"")
        buildConfigField("int", "DB_PORT", envOu("DB_PORT", "3306"))
        buildConfigField("String", "DB_BASE", "\"${envOu("DB_BASE", "sporteo")}\"")
        buildConfigField("String", "DB_UTILISATEUR", "\"${envOu("DB_UTILISATEUR", "sporteo_app")}\"")
        buildConfigField("String", "DB_MOT_DE_PASSE", "\"${envOu("DB_MOT_DE_PASSE", "")}\"")
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
    }
    testOptions {
        unitTests {
            // Les tests tournent sur le PC (pas dans l'émulateur) : la base Docker/WAMP y est sur 127.0.0.1.
            all { test -> test.systemProperty("sporteo.db.hote", envOu("DB_HOTE_TESTS", "127.0.0.1")) }
            // Les quelques appels Android (Log…) renvoient une valeur neutre au lieu de planter.
            isReturnDefaultValues = true
        }
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.constraintlayout)
    // Connexion directe à MySQL (la 5.1 est la dernière version du driver compatible Android)
    implementation(libs.mysql.connector)
    // Vérification des mots de passe hachés en bcrypt ($2y$) dans UTILISATEUR
    implementation(libs.bcrypt)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
