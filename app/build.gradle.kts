plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.androidx.room)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.hilt)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.ksp)
}

android {
  // Pacote do código (classe R). O id publicado é o applicationId abaixo (CLAUDE.md §13, decisão 49).
  namespace = "com.example.ironflow"
  compileSdk = 37
  defaultConfig {
    // Não muda depois do primeiro release: outro id é outro app, sem os dados do usuário.
    applicationId = "io.github.mateiki.ironflow"
    minSdk = 24
    targetSdk = 37
    versionCode = 1
    versionName = "1.0"
  }

  // A chave de release fica fora do repositório: propriedades ironflow.signing.* no
  // ~/.gradle/gradle.properties (CLAUDE.md §10). Sem elas, o release sai sem assinatura (CI, checagens).
  val releaseStoreFile = providers.gradleProperty("ironflow.signing.storeFile").orNull
  signingConfigs {
    if (releaseStoreFile != null) {
      create("release") {
        fun required(name: String) = providers.gradleProperty("ironflow.signing.$name").orNull
          ?: error("Falta ironflow.signing.$name no ~/.gradle/gradle.properties (CLAUDE.md §10).")
        storeFile = file(releaseStoreFile)
        storePassword = required("storePassword")
        keyAlias = required("keyAlias")
        keyPassword = required("keyPassword")
      }
    }
  }

  buildTypes {
    debug {
      // Debug e release convivem no mesmo aparelho; o nome "IronFlow Debug" vem de src/debug/res.
      applicationIdSuffix = ".debug"
    }
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.findByName("release")
    }
  }
  bundle {
    language {
      // O seletor de idioma por app precisa de todos os idiomas no aparelho, não só os do sistema.
      enableSplit = false
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
    // java.time (datas do calendário) no Android 7.x, que só o tem nativo a partir do 8.0.
    isCoreLibraryDesugaringEnabled = true
  }
  buildFeatures {
    compose = true
    aidl = false
    // BuildConfig.VERSION_NAME aparece no rodapé dos Ajustes.
    buildConfig = true
    shaders = false
  }
  // Gera o locale_config.xml a partir das pastas values-* (seletor de idioma por app no Android 13+).
  androidResources {
    generateLocaleConfig = true
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

room {
  // Schemas exportados ficam versionados no git (CLAUDE.md §5).
  schemaDirectory("$projectDir/schemas")
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  coreLibraryDesugaring(libs.desugar.jdk.libs)
  // Explícita: o Navigation 3 traz a 1.7.3, e o room-testing (schemas JSON nos testes de migração)
  // precisa da 1.8.1. O APK de teste usa as versões do app.
  implementation(libs.kotlinx.serialization.core)
  // Payload do código de compartilhamento (CLAUDE.md §7).
  implementation(libs.kotlinx.serialization.protobuf)

  // Core Android
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  debugImplementation(libs.androidx.compose.ui.tooling)

  // Navigation 3
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)

  // Coroutines (versão explícita: alinha app e testes instrumentados com o coroutines-test)
  implementation(libs.kotlinx.coroutines.android)

  // Injeção de dependência
  implementation(libs.hilt.android)
  ksp(libs.hilt.compiler)
  implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

  // Persistência
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.room.ktx)
  ksp(libs.androidx.room.compiler)
  implementation(libs.androidx.datastore.preferences)

  // Arrastar para reordenar dias e exercícios (Compose puro, sem rede)
  implementation(libs.reorderable)

  // Testes locais (JVM)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)

  // Testes instrumentados
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)
  androidTestImplementation(libs.androidx.room.testing)
  androidTestImplementation(libs.kotlinx.coroutines.test)
}
