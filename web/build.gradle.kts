@file:OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)

import java.security.MessageDigest

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinxSerialization)
}

// Prototype web : compile les sources de :core sans les modifier. `androidx.sqlite` est remplacé par une petite
// couche de même API au-dessus de sqlite-wasm (voir src/commonMain/kotlin/androidx/sqlite).
kotlin {
    wasmJs {
        browser {
            commonWebpackConfig { outputFileName = "cartel.js" }
            testTask { enabled = false }
        }
        nodejs()
        binaries.executable()
    }

    sourceSets {
        commonMain {
            kotlin.srcDir("../core/src/commonMain/kotlin")
            dependencies {
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.okio)
                implementation("com.squareup.okio:okio-fakefilesystem:${libs.versions.okio.get()}")
            }
        }
        commonTest {
            kotlin.srcDir("../core/src/commonTest/kotlin")
            dependencies {
                implementation(kotlin("test"))
                implementation(libs.kotlinx.coroutines.test)
            }
        }
        wasmJsMain.dependencies {
            implementation("org.jetbrains.kotlinx:kotlinx-browser:0.6.1")
            implementation(npm("@sqlite.org/sqlite-wasm", "3.55.0-build1"))
            implementation(npm("tesseract.js", "7.0.0"))
            implementation(npm("@tesseract.js-data/fra", "1.0.0"))
            implementation(npm("@tesseract.js-data/eng", "1.0.0"))
        }
    }
}

/** Le site complet, prêt à être copié sur un serveur web : `build/site`. */
tasks.register<Sync>("site") {
    group = "build"
    val modules = layout.buildDirectory.dir("wasm/node_modules")
    into(layout.buildDirectory.dir("site"))
    from(tasks.named("wasmJsBrowserDistribution")) { exclude("*.map") }
    // SQLite et Tesseract sont servis par le site lui-même : pas de CDN, et tout marche hors ligne.
    from(modules.map { it.dir("@sqlite.org/sqlite-wasm/dist") }) {
        include("*.mjs", "*.js", "sqlite3.wasm")
        exclude("node.mjs")
        into("vendor/sqlite")
        // Beaucoup de serveurs (nginx sur Debian) ne connaissent pas `.mjs` et le navigateur refuserait ces modules.
        filesMatching(listOf("**/*.mjs", "**/*.js")) {
            name = name.replace(".mjs", ".js")
            filteringCharset = "UTF-8"
            filter { line -> line.replace(".mjs", ".js") }
        }
    }
    from(modules.map { it.dir("tesseract.js/dist") }) {
        include("tesseract.esm.min.js", "worker.min.js")
        into("vendor/tesseract")
    }
    from(modules.map { it.dir("tesseract.js-core") }) {
        include("tesseract-core*-lstm.wasm.js")
        into("vendor/tesseract/core")
    }
    for (lang in listOf("fra", "eng")) {
        from(modules.map { it.dir("@tesseract.js-data/$lang/4.0.0_best_int") }) {
            include("*.traineddata.gz")
            into("vendor/tesseract/lang")
        }
    }

    // Le service worker reçoit la liste des fichiers à garder hors ligne, et une version qui change avec leur contenu.
    doLast {
        val root = destinationDir
        val files = root.walkTopDown()
            .filter { it.isFile && it.name != "sw.js" && !it.name.endsWith(".LICENSE.txt") }
            // Tesseract ne charge qu'une variante de son moteur : elle est mise en cache au premier scan.
            .filterNot { it.parentFile.name == "core" }
            .sortedBy { it.path }.toList()
        val digest = MessageDigest.getInstance("SHA-256")
        files.forEach { digest.update(it.readBytes()) }
        val version = digest.digest().take(6).joinToString("") { "%02x".format(it) }
        val sw = root.resolve("sw.js")
        sw.writeText(
            sw.readText()
                .replace("__VERSION__", version)
                .replace("[/*__FILES__*/]", files.joinToString(",", "[", "]") { "\"./${it.relativeTo(root).invariantSeparatorsPath}\"" }),
        )
    }
}
