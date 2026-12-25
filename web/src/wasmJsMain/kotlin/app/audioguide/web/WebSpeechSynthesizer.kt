@file:OptIn(ExperimentalWasmJsInterop::class)

package app.audioguide.web

import app.audioguide.domain.SpeechSynthesizer
import app.audioguide.domain.VoiceOption
import app.audioguide.domain.VoiceQuality
import app.audioguide.domain.VoiceStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private external interface JsVoice : JsAny {
    val voiceURI: String
    val name: String
    val lang: String
    val localService: Boolean
}

private external interface JsUtterance : JsAny {
    var lang: String
    var rate: Float
    var voice: JsVoice?
    var onend: (() -> Unit)?
    var onerror: (() -> Unit)?
}

private fun hasSpeech(): Boolean = js("'speechSynthesis' in globalThis")
private fun jsVoices(): JsArray<JsVoice> = js("Array.from(speechSynthesis.getVoices())")
private fun onVoicesChanged(callback: () -> Unit): Unit = js("{ speechSynthesis.onvoiceschanged = () => callback(); }")
private fun newUtterance(text: String): JsUtterance = js("new SpeechSynthesisUtterance(text)")
private fun jsSpeak(utterance: JsUtterance): Unit = js("speechSynthesis.speak(utterance)")
private fun jsCancel(): Unit = js("speechSynthesis.cancel()")

/** Voix du système par la Web Speech API. iOS exige que la première lecture parte d'un geste de l'utilisateur. */
class WebSpeechSynthesizer : SpeechSynthesizer {
    override val isSpeaking = MutableStateFlow(false)
    private val ready = MutableStateFlow(false)
    override val engineReady: StateFlow<Boolean> = ready

    private var rate = 1f
    private val preferred = mutableMapOf<String, String>()

    /** Référence gardée exprès : sans elle, certains navigateurs libèrent l'énoncé et `onend` n'arrive jamais. */
    private var current: JsUtterance? = null
    private var token = 0

    init {
        if (hasSpeech()) {
            ready.value = jsVoices().length > 0
            onVoicesChanged { ready.value = jsVoices().length > 0 }
        }
    }

    private fun voicesFor(languageTag: String): List<JsVoice> {
        if (!hasSpeech()) return emptyList()
        val language = languageTag.substringBefore('-').lowercase()
        // Android écrit « fr_FR ». Les voix locales d'abord (le hors ligne en dépend), puis la bonne région, puis les
        // voix courantes avant les voix de synthèse « Eloquence » d'Apple, nettement moins naturelles.
        return jsVoices().toList()
            .filter { it.lang.replace('_', '-').substringBefore('-').lowercase() == language }
            .sortedWith(
                compareBy(
                    { !it.localService },
                    { !it.lang.replace('_', '-').equals(languageTag, ignoreCase = true) },
                    { voice -> ELOQUENCE.any { voice.name.startsWith(it) } },
                ),
            )
    }

    override fun voiceStatus(languageTag: String): VoiceStatus = when {
        !hasSpeech() -> VoiceStatus.Unsupported
        !ready.value -> VoiceStatus.Checking
        voicesFor(languageTag).any { it.localService } -> VoiceStatus.Ready
        voicesFor(languageTag).isNotEmpty() -> VoiceStatus.NeedsDownload
        else -> VoiceStatus.Unsupported
    }

    override fun setRate(rate: Float) {
        this.rate = rate
    }

    override fun voices(languageTag: String): List<VoiceOption> = voicesFor(languageTag).map {
        VoiceOption(it.voiceURI, it.name, it.lang, VoiceQuality.Standard, needsNetwork = !it.localService)
    }

    override fun setPreferredVoice(languageTag: String, voiceId: String?) {
        if (voiceId == null) preferred.remove(languageTag) else preferred[languageTag] = voiceId
    }

    override fun speak(text: String, languageTag: String, onDone: (() -> Unit)?) {
        stop()
        if (!hasSpeech()) return
        val mine = token
        val voices = voicesFor(languageTag)
        val utterance = newUtterance(text)
        utterance.lang = languageTag
        utterance.rate = rate
        (voices.firstOrNull { it.voiceURI == preferred[languageTag] } ?: voices.firstOrNull())?.let { utterance.voice = it }
        utterance.onend = {
            if (mine == token) {
                isSpeaking.value = false
                onDone?.invoke()
            }
        }
        utterance.onerror = { if (mine == token) isSpeaking.value = false }
        current = utterance
        isSpeaking.value = true
        jsSpeak(utterance)
    }

    override fun stop() {
        token++
        if (hasSpeech()) jsCancel()
        current = null
        isSpeaking.value = false
    }

    private companion object {
        val ELOQUENCE = listOf("Eddy", "Flo", "Grandma", "Grandpa", "Reed", "Rocko", "Sandy", "Shelley")
    }
}
