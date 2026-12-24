package ai.antigem.data.vfx

import android.net.Uri
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Image maker: the free Pollinations Flux model turns the prompt (auto-enhanced with cinematic
 * style words) into a real downloadable picture — no account, no key, works on any network that
 * can reach the internet. Same prompt → same seed → same picture, every time.
 */
object VfxImageEngine {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .build()

    fun generate(prompt: String, outFile: File, onStatus: (String) -> Unit = {}): File {
        val seed = kotlin.math.abs(VfxPrompt.seed(prompt))
        val enhanced = prompt.trim() + ", cinematic digital art, ultra detailed, dramatic lighting, rich colors, masterpiece"
        val url = VfxCatalog.IMAGE_ENDPOINT + Uri.encode(enhanced) +
            "?width=1024&height=1024&model=" + VfxCatalog.IMAGE_MODEL + "&seed=" + seed + "&nologo=true"
        onStatus("Asking the free Flux image AI…")
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "VFXAI-Studio/2.1")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Image AI returned HTTP " + response.code + ". Internet se connect karke dobara try karo.")
            }
            val bytes = response.body?.bytes() ?: throw IllegalStateException("Image AI returned an empty picture.")
            if (bytes.size < 8_000) throw IllegalStateException("Image AI returned a broken picture (" + bytes.size + " bytes). Dobara try karo.")
            outFile.parentFile?.mkdirs()
            outFile.writeBytes(bytes)
        }
        onStatus("Image ready.")
        return outFile
    }
}
