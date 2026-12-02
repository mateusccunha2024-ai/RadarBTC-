import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

// Cérebro na nuvem do assistente: endereço e chave PÚBLICA (anon) vêm dos segredos do GitHub no build, nunca do código.
val jarvisCloudRes = layout.buildDirectory.dir("generated/jarvis-cloud").get().asFile
File(jarvisCloudRes, "jarvis-cloud.properties").apply {
    parentFile.mkdirs()
    writeText("url=" + (System.getenv("JARVIS_CLOUD_URL") ?: "") + "\nkey=" + (System.getenv("JARVIS_CLOUD_KEY") ?: "") + "\n")
}

// Reaproveita do app Android: dados das corretoras, modelo de liquidez, tema e componentes visuais
val shared = "../app/src/main/java/com/cunhac/btcradar"
kotlin {
    sourceSets.named("main") {
        kotlin.srcDir("$shared/data")
        kotlin.srcDir("$shared/domain")
        kotlin.srcDir("$shared/ui/theme")
        kotlin.srcDir("$shared/ui/components")
        kotlin.srcDir("$shared/engine")
        kotlin.srcDir("../terminal/src/main/kotlin")
        resources.srcDir("../terminal/src/main/resources")   // traduções (i18n/*.tsv)
        resources.srcDir(jarvisCloudRes)
    }
}

// Assistente (Jarvis): voz e microfone locais com sherpa-onnx. Os jars oficiais saem das releases do GitHub
// (não estão no Maven Central); baixados uma vez para .deps/.
val sherpaVersion = "2.0.3"
fun fetchDep(name: String, url: String): File {
    val f = rootProject.file(".deps/$name")
    if (!f.exists() || f.length() == 0L) {
        f.parentFile.mkdirs()
        val tmp = File(f.parentFile, "$name.part")
        if (f.exists()) f.delete()
        var lastFailure: Exception? = null
        for (attempt in 1..5) {
            try {
                val connection = uri(url).toURL().openConnection()
                connection.connectTimeout = 30_000
                connection.readTimeout = 120_000
                connection.setRequestProperty("User-Agent", "StomperBTC-Gradle-dependency-fetcher")
                connection.getInputStream().use { input ->
                    tmp.outputStream().use { output -> input.copyTo(output) }
                }
                if (tmp.length() == 0L) error("download vazio para $name")
                if (!tmp.renameTo(f)) error("não foi possível salvar $name")
                return f
            } catch (e: Exception) {
                lastFailure = e
                tmp.delete()
                if (attempt < 5) {
                    logger.warn("Falha ao baixar $name (tentativa $attempt/5; ${e.javaClass.simpleName}). Tentando novamente.")
                    Thread.sleep(2_000L * attempt)
                }
            }
        }
        throw RuntimeException("Falha ao baixar $name após 5 tentativas de $url", lastFailure)
    }
    return f
}
val osName = System.getProperty("os.name").lowercase()
val sherpaNative = when {
    osName.contains("win") -> "win-x64"
    osName.contains("mac") -> if (System.getProperty("os.arch").contains("aarch64")) "osx-aarch64" else "osx-x64"
    else -> if (System.getProperty("os.arch").contains("aarch64")) "linux-aarch64" else "linux-x64"
}
val sherpaBase = "https://github.com/k2-fsa/sherpa-onnx/releases/download/v$sherpaVersion"
val sherpaJars = files(
    fetchDep("sherpa-onnx-jvm-$sherpaVersion.jar", "$sherpaBase/sherpa-onnx-jvm-$sherpaVersion.jar"),
    fetchDep("sherpa-onnx-native-lib-$sherpaNative-$sherpaVersion.jar", "$sherpaBase/sherpa-onnx-native-lib-$sherpaNative-$sherpaVersion.jar"),
)

dependencies {
    implementation(compose.desktop.currentOs)
    // Assistente: IA local (llama.cpp), voz/microfone (sherpa-onnx) e extração dos modelos (.tar.bz2)
    implementation("de.kherud:llama:4.2.0")
    implementation(sherpaJars)
    implementation("org.apache.commons:commons-compress:1.27.1")
    implementation(compose.material3)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jsoup:jsoup:1.18.3")
    implementation("org.xerial:sqlite-jdbc:3.46.1.3")
    // Alertas por e-mail (SMTP)
    implementation("jakarta.mail:jakarta.mail-api:2.1.3")
    implementation("org.eclipse.angus:angus-mail:2.0.3")
    implementation("org.eclipse.angus:angus-activation:2.0.2")

    testImplementation("junit:junit:4.13.2")
}

tasks.withType<Test> {
    testLogging { events("passed", "skipped", "failed"); showStandardStreams = true }
}

val runNumber = System.getenv("GITHUB_RUN_NUMBER") ?: "0"

compose.desktop {
    application {
        mainClass = "com.cunhac.btcradar.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Msi)
            packageName = "StomperBTC"
            packageVersion = "1.0.$runNumber"
            description = "StomperBTC — terminal de inteligência e orderflow do Bitcoin"
            vendor = "Cunhac"
            includeAllModules = true
            // Extras do app instalado: IA compatível para PC sem AVX2 (windows/jarvis-compat), baixada no CI.
            appResourcesRootDir.set(project.layout.projectDirectory.dir("appResources"))
            windows {
                iconFile.set(project.file("src/main/resources/StomperBTC.ico"))
                menu = true
                shortcut = true
                perUserInstall = true
                menuGroup = "StomperBTC"
                upgradeUuid = "6f1c2a7e-3b9d-4e52-9a71-2c8d5b4e1f03"
            }
        }
    }
}