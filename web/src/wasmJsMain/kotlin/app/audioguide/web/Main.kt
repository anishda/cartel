@file:OptIn(ExperimentalWasmJsInterop::class)

package app.audioguide.web

import app.audioguide.catalog.Artwork
import app.audioguide.catalog.ArtworkNarration
import app.audioguide.catalog.Catalog
import app.audioguide.domain.CartelCleaner
import app.audioguide.domain.LabelExtractor
import app.audioguide.domain.LabelLanguages
import app.audioguide.domain.LabelReader
import app.audioguide.domain.LanguageGuesser
import app.audioguide.domain.PlayerStatus
import app.audioguide.domain.ReadingPlan
import app.audioguide.domain.ReadingPlayer
import app.audioguide.domain.SpeechText
import app.audioguide.domain.VoiceStatus
import app.audioguide.packs.PackManifest
import app.audioguide.packs.PackManifestEntry
import app.audioguide.packs.PackStore
import kotlin.js.Promise
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.await
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.khronos.webgl.Int8Array
import org.khronos.webgl.toByteArray
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.HTMLVideoElement

private fun nowMillis(): Double = js("Date.now()")
private fun isOffline(): Boolean = js("navigator.onLine === false")
private fun fileBytes(input: HTMLInputElement): Promise<Int8Array> =
    js("input.files[0].arrayBuffer().then(b => new Int8Array(b))")
private fun startCamera(video: HTMLVideoElement): Promise<JsAny?> = js(
    """navigator.mediaDevices.getUserMedia({ audio: false, video: { facingMode: 'environment', width: { ideal: 1920 }, height: { ideal: 1080 } } })
        .then(stream => { video.srcObject = stream; return video.play(); })""",
)
private fun stopCamera(video: HTMLVideoElement): Unit =
    js("{ if (video.srcObject) { video.srcObject.getTracks().forEach(t => t.stop()); video.srcObject = null; } }")
private fun grabFrame(video: HTMLVideoElement): Promise<Int8Array> = js(
    """new Promise((resolve, reject) => {
        const canvas = document.createElement('canvas');
        canvas.width = video.videoWidth; canvas.height = video.videoHeight;
        canvas.getContext('2d').drawImage(video, 0, 0);
        canvas.toBlob(blob => blob ? blob.arrayBuffer().then(b => resolve(new Int8Array(b)), reject) : reject(new Error('capture vide')), 'image/jpeg', 0.92);
    })""",
)

private fun <T : HTMLElement> byId(id: String): T {
    @Suppress("UNCHECKED_CAST")
    return document.getElementById(id) as T
}

private fun element(tag: String, text: String = "", className: String = ""): HTMLElement =
    (document.createElement(tag) as HTMLElement).also {
        it.textContent = text
        it.className = className
    }

private fun button(text: String, onClick: () -> Unit): HTMLButtonElement =
    (element("button", text) as HTMLButtonElement).also { it.onclick = { onClick() } }

fun main() {
    val scope = MainScope()
    scope.launch {
        try {
            Bridge.load()
            WebApp(scope).start()
        } catch (e: Throwable) {
            byId<HTMLElement>("status").textContent = "Démarrage impossible : ${e.message}"
        }
    }
}

/** Écran unique du prototype. Toute la logique vient de :core ; ici, seulement l'affichage et les accès navigateur. */
private class WebApp(private val scope: CoroutineScope) {
    private val store = PackStore(WebFiles.fileSystem, WebFiles.packs)
    private val catalog = Catalog(store)
    private val synthesizer = WebSpeechSynthesizer()
    private val player = ReadingPlayer(synthesizer, scope) { nowMillis().toLong() }
    private val reader = LabelReader(TesseractTextRecognizer())

    private val status = byId<HTMLElement>("status")
    private val packs = byId<HTMLElement>("packs")
    private val results = byId<HTMLElement>("results")
    private val sheet = byId<HTMLElement>("sheet")
    private val video = byId<HTMLVideoElement>("video")
    private val capture = byId<HTMLButtonElement>("capture")
    private val playButton = byId<HTMLButtonElement>("play")
    private val playerBar = byId<HTMLElement>("player")
    private var searchJob: Job? = null

    suspend fun start() {
        restorePacks()
        wire()
        renderPacks(emptyList())
        status.textContent = ""
        document.body?.setAttribute("data-ready", "true")
        try {
            val url = "packs/manifest.json"
            val bytes: Int8Array = Bridge.instance.download(url).await()
            renderPacks(PackManifest.fromJson(bytes.toByteArray().decodeToString()).packs)
        } catch (e: Throwable) {
            if (store.installed.value.isEmpty()) status.textContent = "Liste des musées indisponible (${e.message})"
        }
    }

    private suspend fun restorePacks() {
        val saved: JsArray<JsSavedPack> = Bridge.instance.loadPacks().await()
        WebFiles.fileSystem.createDirectories(WebFiles.packs)
        for (pack in saved.toList()) {
            WebFiles.fileSystem.write(WebFiles.packs / (pack.id + PackStore.SUFFIX)) { write(pack.bytes.toByteArray()) }
        }
        store.refresh()
    }

    private fun wire() {
        byId<HTMLInputElement>("query").oninput = {
            val query = byId<HTMLInputElement>("query").value
            searchJob?.cancel()
            searchJob = scope.launch {
                delay(150)
                renderResults(catalog.search(query, limit = 20))
            }
        }
        byId<HTMLInputElement>("photo").onchange = {
            val input = byId<HTMLInputElement>("photo")
            if ((input.files?.length ?: 0) > 0) scope.launch { scan(fileBytes(input).await<Int8Array>().toByteArray()) }
        }
        byId<HTMLButtonElement>("camera").onclick = {
            scope.launch {
                try {
                    startCamera(video).await<JsAny?>()
                    video.hidden = false
                    capture.hidden = false
                } catch (e: Throwable) {
                    status.textContent = "Caméra indisponible : ${e.message}"
                }
            }
        }
        capture.onclick = {
            scope.launch {
                val frame = grabFrame(video).await<Int8Array>().toByteArray()
                stopCamera(video)
                video.hidden = true
                capture.hidden = true
                scan(frame)
            }
        }
        playButton.onclick = {
            when (player.state.value.status) {
                PlayerStatus.Playing -> player.pause()
                PlayerStatus.Paused -> player.resume()
                PlayerStatus.Idle -> player.play()
            }
        }
        scope.launch {
            player.state.collect { playButton.textContent = if (it.status == PlayerStatus.Playing) "Pause" else "Écouter" }
        }
    }

    private fun renderPacks(available: List<PackManifestEntry>) {
        packs.textContent = ""
        val installed = store.installed.value.associateBy { it.museumId }
        for (info in installed.values) {
            val row = element("li", "${info.museumName} · ${info.recordCount} œuvres")
            val entry = available.firstOrNull { it.id == info.museumId }
            if (entry != null && entry.version != info.version) row.appendChild(button("Mettre à jour") { install(entry, available) })
            row.appendChild(
                button("Supprimer") {
                    scope.launch {
                        store.remove(info.museumId)
                        Bridge.instance.deletePack(info.museumId).await<JsAny?>()
                        renderPacks(available)
                    }
                },
            )
            packs.appendChild(row)
        }
        for (entry in available.filter { it.id !in installed }) {
            val row = element("li", "${entry.name} · ${entry.recordCount} œuvres")
            row.appendChild(button("Télécharger") { install(entry, available) })
            packs.appendChild(row)
        }
    }

    private fun install(entry: PackManifestEntry, available: List<PackManifestEntry>) {
        scope.launch {
            status.textContent = "Téléchargement : ${entry.name}…"
            try {
                val bytes: Int8Array = Bridge.instance.download("packs/${entry.file}").await()
                val target = store.downloadPath(entry.id)
                WebFiles.fileSystem.write(target) { write(bytes.toByteArray()) }
                store.install(entry.id, target, entry.sha256)
                Bridge.instance.savePack(entry.id, bytes).await<JsAny?>()
                status.textContent = ""
            } catch (e: Throwable) {
                store.discardDownload(entry.id)
                status.textContent = "Échec du téléchargement : ${e.message}"
            }
            renderPacks(available)
        }
    }

    private fun renderResults(artworks: List<Artwork>) {
        results.textContent = ""
        for (artwork in artworks) {
            val row = element("li")
            row.appendChild(button(listOfNotNull(artwork.title, artwork.artist).joinToString(" · ")) { open(artwork) })
            results.appendChild(row)
        }
    }

    private fun open(artwork: Artwork) {
        val museum = catalog.museumName(artwork.museumId).orEmpty()
        sheet.textContent = ""
        sheet.appendChild(element("h2", artwork.title))
        sheet.appendChild(
            element("p", listOfNotNull(artwork.artist, artwork.dateText, artwork.technique, artwork.inventoryNo, museum).joinToString(" · "), "muted"),
        )
        artwork.image?.let { image ->
            // Image libre de Commons, en ligne seulement, toujours avec son auteur et sa licence.
            if (!isOffline()) {
                val img = element("img")
                img.setAttribute("src", image.thumbnailUrl())
                img.setAttribute("alt", artwork.title)
                img.onerror = { _, _, _, _, _ -> img.remove(); null }
                sheet.appendChild(img)
                sheet.appendChild(link(listOfNotNull(image.author, image.license, "Wikimedia Commons").joinToString(" · "), image.pageUrl))
            }
        }
        artwork.story?.let { story ->
            story.text.lines().filter { it.isNotBlank() }.forEach { sheet.appendChild(element("p", it)) }
            sheet.appendChild(link("Wikipédia, « ${story.articleTitle} » (CC BY-SA 4.0)", story.articleUrl))
        }
        prepareReading(ArtworkNarration.build(artwork, museum), ArtworkNarration.LANGUAGE_TAG)
        sheet.scrollIntoView()
    }

    private fun link(text: String, url: String): HTMLElement = element("a", text, "muted").also {
        if (url.startsWith("https://")) it.setAttribute("href", url)
        it.setAttribute("target", "_blank")
        it.setAttribute("rel", "noopener")
    }

    private suspend fun scan(image: ByteArray) {
        status.textContent = "Lecture du cartel…"
        val recognized = reader.read(image).getOrElse {
            status.textContent = "Lecture impossible : ${it.message}"
            return
        }
        // Même enchaînement que ScanSession dans :shared.
        val extracted = LabelExtractor.extract(recognized)
        val body = if (extracted.isEmpty) recognized.plainText else extracted.text
        if (body.isBlank()) {
            status.textContent = "Aucun texte lu."
            return
        }
        val versions = LabelLanguages.splitColumns(extracted.header, extracted.columns)
            .ifEmpty { LabelLanguages.split(extracted.lineText.ifBlank { body }) }
        val system = window.navigator.language.substringBefore('-')
        val chosen = versions.firstOrNull { it.languageTag.substringBefore('-') == system } ?: versions.firstOrNull()
        val text = CartelCleaner.clean(chosen?.text ?: body)
        val language = chosen?.languageTag ?: LanguageGuesser.guess(text) ?: "fr-FR"

        status.textContent = ""
        sheet.textContent = ""
        sheet.appendChild(element("h2", "Cartel lu"))
        text.lines().filter { it.isNotBlank() }.forEach { sheet.appendChild(element("p", it)) }
        prepareReading(text, language)
        renderResults(catalog.match(recognized.plainText).map { it.artwork })
    }

    private fun prepareReading(text: String, languageTag: String) {
        player.load(ReadingPlan.build(SpeechText.prepare(text), 1f), languageTag)
        playerBar.hidden = false
        byId<HTMLElement>("voice").textContent = when (synthesizer.voiceStatus(languageTag)) {
            VoiceStatus.Ready -> synthesizer.voices(languageTag).first().name
            VoiceStatus.NeedsDownload -> "Voix en ligne seulement"
            VoiceStatus.Checking -> "Voix en cours de chargement"
            VoiceStatus.Unsupported -> "Aucune voix $languageTag"
        }
    }
}
