@file:OptIn(ExperimentalWasmJsInterop::class)

package app.audioguide.web

import kotlin.js.Promise
import kotlinx.coroutines.await
import okio.Path
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import org.khronos.webgl.Int8Array

/** Fonctions de `bridge.mjs` : SQLite, OCR et stockage du navigateur. */
external interface JsBridge : JsAny {
    fun openDatabase(bytes: Int8Array): JsDatabase
    fun recognize(image: Int8Array, left: Double, top: Double, right: Double, bottom: Double, scale: Double): Promise<JsOcrResult>
    fun savePack(id: String, bytes: Int8Array): Promise<JsAny?>
    fun loadPacks(): Promise<JsArray<JsSavedPack>>
    fun deletePack(id: String): Promise<JsAny?>
    fun download(url: String): Promise<Int8Array>
}

external interface JsDatabase : JsAny {
    fun prepare(sql: String): JsStatement
    fun close()
}

external interface JsStatement : JsAny {
    fun bindText(index: Int, value: String)
    fun bindNumber(index: Int, value: Double)
    fun bindNull(index: Int)
    fun getText(index: Int): String
    fun getNumber(index: Int): Double
    fun isNull(index: Int): Boolean
    fun step(): Boolean
    fun close()
}

external interface JsSavedPack : JsAny {
    val id: String
    val bytes: Int8Array
}

external interface JsOcrLine : JsAny {
    val text: String
    val left: Double
    val top: Double
    val right: Double
    val bottom: Double
    val confidence: Double
}

external interface JsOcrResult : JsAny {
    val lines: JsArray<JsOcrLine>
    val width: Int
    val height: Int
}

private external interface BridgeModule : JsAny {
    fun createBridge(): Promise<JsBridge>
}

// `webpackIgnore` : le module est chargé tel quel, avec SQLite et Tesseract à côté de lui.
private fun importBridge(): Promise<BridgeModule> =
    js("import(/* webpackIgnore: true */ new URL('./bridge.mjs', document.baseURI).href)")

object Bridge {
    lateinit var instance: JsBridge
        private set

    suspend fun load() {
        val module: BridgeModule = importBridge().await()
        instance = module.createBridge().await()
    }
}

/** Fichiers des packs, en mémoire : le stockage durable est celui du navigateur ([JsBridge.savePack]). */
object WebFiles {
    val fileSystem = FakeFileSystem()
    val packs: Path = "/packs".toPath()
}
