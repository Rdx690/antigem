package ai.antigem.data.vfx

import android.content.Context
import android.net.Uri
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Real AI video generation — Google Flow / Veo style text-to-video — in the order that works:
 * 1. Gemini Veo (the engine behind Google Flow) with the user's own Gemini key from the brain card.
 *    Set the Media model to a veo-* name to choose the Veo version, blank = veo-2.0-generate-001.
 * 2. Pollinations video (gen.pollinations.ai, Veo-family models) when a Pollinations key is saved.
 * 3. Legacy free Pollinations video beta with no key — best effort.
 * Anything failing throws; the Studio then falls back to the built-in on-device MP4 renderer,
 * so a video result always arrives. Generation is slow (30s–several minutes) — that is normal.
 */
object VfxAiVideo {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(600, TimeUnit.SECONDS)
        .build()

    fun generate(context: Context, prompt: String, seconds: Int, outFile: File, onStatus: (String) -> Unit = {}): File {
        val provider = VfxPrefs.provider(context)
        val key = VfxPrefs.apiKey(context).trim()
        val media = VfxPrefs.mediaModelId(context).trim()
        val text = prompt.trim() + ", cinematic photorealistic video, smooth natural motion, detailed, high quality"
        return when {
            provider.id == "gemini" && key.isNotBlank() -> veo(text, seconds, key, media, outFile, onStatus)
            (provider.id == VfxCatalog.AUTO || provider.id == VfxCatalog.POLLINATIONS) && key.isNotBlank() ->
                pollinationsGen(text, seconds, key, media, outFile, onStatus)
            else -> pollinationsLegacy(text, outFile, onStatus)
        }
    }

    // ------------------------------------------------------------------ Gemini Veo (Google Flow engine)

    private fun veo(prompt: String, seconds: Int, key: String, mediaModel: String, outFile: File, onStatus: (String) -> Unit): File {
        val model = mediaModel.takeIf { it.startsWith("veo") } ?: "veo-2.0-generate-001"
        onStatus("Google Flow wala Veo video bana raha hoon… ye 1-3 minute le sakta hai")
        val payload = JSONObject()
            .put("instances", org.json.JSONArray().put(JSONObject().put("prompt", prompt)))
            .put("parameters", JSONObject().put("durationSeconds", seconds.coerceIn(4, 8)).put("aspectRatio", "16:9"))
        val startRequest = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":predictLongRunning")
            .header("x-goog-api-key", key)
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()
        var operation = ""
        client.newCall(startRequest).execute().use { response ->
            val text = response.body?.string() ?: ""
            if (!response.isSuccessful) throw IllegalStateException("Veo start HTTP " + response.code + ": " + text.take(160))
            operation = JSONObject(text).optString("name").takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Veo ne operation nahi diya: " + text.take(160))
        }
        // Long-running operation: poll until done (Veo clips usually take 30s–3min).
        var videoUri: String? = null
        for (attempt in 1..60) {
            Thread.sleep(10_000)
            onStatus("Veo video ban raha hai… (" + (attempt * 10) + "s)")
            val poll = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/" + operation)
                .header("x-goog-api-key", key)
                .build()
            client.newCall(poll).execute().use { response ->
                val text = response.body?.string() ?: ""
                if (!response.isSuccessful) throw IllegalStateException("Veo status HTTP " + response.code)
                val json = JSONObject(text)
                if (json.has("error")) throw IllegalStateException("Veo error: " + json.optJSONObject("error")?.optString("message"))
                if (json.optBoolean("done", false)) {
                    val samples = json.optJSONObject("response")?.optJSONObject("generateVideoResponse")?.optJSONArray("generatedSamples")
                    videoUri = samples?.optJSONObject(0)?.optJSONObject("video")?.optString("uri")?.takeIf { it.isNotBlank() }
                    break
                }
            }
        }
        val uri = videoUri ?: throw IllegalStateException("Veo video time pe taiyar nahi hua. Dobara try karo.")
        onStatus("Video taiyar hai — download kar raha hoon…")
        val download = Request.Builder().url(uri).header("x-goog-api-key", key).build()
        client.newCall(download).execute().use { response ->
            if (!response.isSuccessful) throw IllegalStateException("Veo download HTTP " + response.code)
            val bytes = response.body?.bytes() ?: throw IllegalStateException("Veo video khaali aaya")
            return saveMp4(bytes, outFile, "Veo")
        }
    }

    // ------------------------------------------------------------------ Pollinations video (gen API, key)

    private fun pollinationsGen(prompt: String, seconds: Int, key: String, mediaModel: String, outFile: File, onStatus: (String) -> Unit): File {
        val model = mediaModel.takeIf { it.contains("/") } ?: "google/veo-3.1-fast"
        onStatus("AI video bana raha hoon (Pollinations Veo)… ye kuch minute le sakta hai")
        val url = "https://gen.pollinations.ai/video/" + Uri.encode(prompt) +
            "?model=" + Uri.encode(model) + "&duration=" + seconds.coerceIn(4, 15)
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer " + key)
            .header("User-Agent", "VFXAI-Studio/2.1")
            .build()
        client.newCall(request).execute().use { response ->
            val bytes = response.body?.bytes() ?: throw IllegalStateException("Video khaali aaya (HTTP " + response.code + ")")
            if (bytes.isNotEmpty() && bytes[0] == '{'.code.toByte()) {
                val json = JSONObject(bytes.toString(Charsets.UTF_8))
                val direct = json.optString("url").takeIf { it.isNotBlank() }
                    ?: json.optJSONArray("data")?.optJSONObject(0)?.optString("url")?.takeIf { it.isNotBlank() }
                if (direct == null) throw IllegalStateException("Video API: " + bytes.toString(Charsets.UTF_8).take(160))
                val follow = Request.Builder().url(direct).build()
                client.newCall(follow).execute().use { r2 ->
                    val b2 = r2.body?.bytes() ?: throw IllegalStateException("Video download khaali aaya")
                    return saveMp4(b2, outFile, "Pollinations video")
                }
            }
            return saveMp4(bytes, outFile, "Pollinations video")
        }
    }

    // ------------------------------------------------------------------ Legacy free beta (no key, best effort)

    private fun pollinationsLegacy(prompt: String, outFile: File, onStatus: (String) -> Unit): File {
        onStatus("Free AI video try kar raha hoon (bina key)… chal jaye to best, warna built-in video banega")
        val request = Request.Builder()
            .url("https://video.pollinations.ai/" + Uri.encode(prompt))
            .header("User-Agent", "VFXAI-Studio/2.1")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IllegalStateException("Free video HTTP " + response.code)
            val bytes = response.body?.bytes() ?: throw IllegalStateException("Free video khaali aaya")
            return saveMp4(bytes, outFile, "Free AI video")
        }
    }

    private fun saveMp4(bytes: ByteArray, outFile: File, what: String): File {
        if (bytes.size < 50_000) {
            throw IllegalStateException(what + " ne poori video nahi di (" + bytes.size + " bytes). Thodi der baad dobara try karo.")
        }
        val ftyp = bytes.copyOfRange(4, 8).toString(Charsets.US_ASCII)
        if (ftyp != "ftyp") throw IllegalStateException(what + " response video nahi hai.")
        outFile.parentFile?.mkdirs()
        outFile.writeBytes(bytes)
        return outFile
    }
}
