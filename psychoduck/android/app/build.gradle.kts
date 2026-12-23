plugins { id("com.android.application") }
android {
    namespace = "com.meu.psychoduck"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.meu.psychoduck.luta"
        minSdk = 26
        targetSdk = 35
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toInt() ?: 1
        versionName = "1.0"
    }
    // O jogo é a pasta web/: a mesma que abre no navegador.
    sourceSets["main"].assets.srcDirs("../../web")
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
