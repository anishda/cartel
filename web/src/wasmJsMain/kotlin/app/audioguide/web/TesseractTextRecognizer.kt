@file:OptIn(ExperimentalWasmJsInterop::class)

package app.audioguide.web

import app.audioguide.domain.RecognizedText
import app.audioguide.domain.Region
import app.audioguide.domain.TextLine
import app.audioguide.domain.TextRecognizer
import kotlinx.coroutines.await
import org.khronos.webgl.toInt8Array

/** OCR dans le navigateur (Tesseract compilé en WebAssembly, français et anglais). */
class TesseractTextRecognizer : TextRecognizer {
    override suspend fun recognize(image: ByteArray, region: Region?, scale: Float): Result<RecognizedText> = runCatching {
        val r = region ?: Region(0f, 0f, 1f, 1f)
        val result: JsOcrResult = Bridge.instance.recognize(
            image.toInt8Array(),
            r.left.toDouble(), r.top.toDouble(), r.right.toDouble(), r.bottom.toDouble(), scale.toDouble(),
        ).await()
        RecognizedText(
            lines = result.lines.toList().map {
                TextLine(
                    it.text,
                    it.left.toFloat(), it.top.toFloat(), it.right.toFloat(), it.bottom.toFloat(),
                    it.confidence.toFloat(),
                )
            },
            imageWidth = result.width,
            imageHeight = result.height,
        )
    }
}
