package ai.antigem.data.vfx

import android.content.Context
import android.net.Uri
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * The online AI brain: one call shape for every provider.
 * - Pollinations Free / Auto without a key: the model answers over a simple GET — free, no account.
 * - With a key: the provider's OpenAI-compatible chat-completions endpoint (OpenRouter, Groq,
 *   Gemini, DeepSeek, Mistral, OpenAI or any custom endpoint).
 * - The "agents" brain has no API: the studio writes a brief for the coding agents instead.
 * Every caller falls back to the built-in on-device engines when this fails, so the studio never
 * hard-fails without internet.
 */
object VfxAiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    class NoBrain(message: String) : Exception(message)

    suspend fun ask(context: Context, system: String, user: String, maxTokens: Int = 900, mode: VfxMode? = null): String {
        val model = VfxPrefs.modelForMode(context, mode) ?: VfxPrefs.modelId(context)
        val provider = VfxPrefs.provider(context)
        if (provider.id == VfxCatalog.AGENTS) {
            throw NoBrain("Coding-agent brain: use Send to AI chat — the agent builds it as a real project.")
        }
        val freeRoute = provider.id == VfxCatalog.AUTO || provider.id == VfxCatalog.POLLINATIONS
        val apiKey = VfxPrefs.apiKey(context)
        val endpoint = VfxPrefs.effectiveEndpoint(context)
        return if (freeRoute && apiKey.isBlank()) {
            askPollinationsFree(system, user, model.ifBlank { "openai-fast" })
        } else {
            if (apiKey.isBlank()) throw NoBrain("No API key saved for " + provider.name + ". Paste your key in the AI brain card, or pick Auto (free, no key).")
            if (endpoint.isBlank()) throw NoBrain("No endpoint for " + provider.name + ".")
            askOpenAiCompatible(endpoint, apiKey, model.ifBlank { provider.defaultModel }, system, user, maxTokens)
        }
    }

    private fun askPollinationsFree(system: String, user: String, model: String): String {
        // The GET route carries the whole prompt in the URL: keep it focused so it stays fast.
        val prompt = (system + "\n\n" + user).take(1_400)
        val url = "https://text.pollinations.ai/" + Uri.encode(prompt) +
            "?model=" + Uri.encode(model.ifBlank { "openai-fast" })
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "VFXAI-Studio/2.1")
            .header("Referer", "https://github.com/Rdx690/antigem")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw NoBrain("Free AI returned HTTP " + response.code + ".")
            val body = response.body?.string()?.trim().orEmpty()
            if (body.isBlank()) throw NoBrain("Free AI returned an empty answer.")
            return body
        }
    }

    private fun askOpenAiCompatible(endpoint: String, apiKey: String, model: String, system: String, user: String, maxTokens: Int): String {
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", system))
            .put(JSONObject().put("role", "user").put("content", user))
        val payload = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("temperature", 0.8)
            .put("max_tokens", maxTokens)
        val request = Request.Builder()
            .url(endpoint.trimEnd('/') + "/chat/completions")
            .header("Authorization", "Bearer " + apiKey)
            .header("User-Agent", "VFXAI-Studio/2.1")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw NoBrain("AI provider returned HTTP " + response.code + ": " + raw.take(220))
            }
            val json = JSONObject(raw)
            val content = json.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                ?.trim()
                .orEmpty()
            if (content.isBlank()) throw NoBrain("AI provider returned an empty answer.")
            return content
        }
    }

    /** System prompts per mode, so any brain writes in the studio's format. */
    fun systemPromptFor(mode: VfxMode): String = when (mode) {
        VfxMode.CHAT -> "You are VFX AI, a friendly all-in-one assistant inside the AntiGem app. Answer helpfully in the user's language (Hindi/Hinglish/English mix is welcome when they use it). Code, games, video, music, images, stories, study — sab kuch. Keep answers practical and complete."
        VfxMode.VIDEO, VfxMode.SCRIPT -> "You are a professional video scriptwriter and VFX director. Write a complete production script: title, logline, scene-by-scene (time, visual, camera, dialogue, VFX effects, sound), and render notes. Rich, shootable detail."
        VfxMode.MUSIC -> "You are a Bollywood-plus-pop songwriter. Write full original song lyrics: Intro, Verse 1, Pre-Chorus, Chorus, Verse 2, Bridge, Outro — singable lines, a memorable hook using the title, plus genre, tempo (BPM) and chord progression at the top. Hinglish is welcome when the prompt uses it."
        VfxMode.GAME -> "You are a game designer. Design a complete, playable mini-game: title, genre, core loop, exact controls, levels/waves, scoring, win/lose. Then give the design as a clear spec a coder can build in one HTML file."
        VfxMode.ANIMATION -> "You are an animation director. Write a frame-by-frame animation script: timeline with timestamps, layers back-to-front, easing, colours, loop point — a spec a coder can turn into a canvas animation."
        VfxMode.CODE -> "You are an expert programmer. Write ONE complete, runnable program for the asked language that the user can save as a single file and run as-is (no placeholders, no TODOs, no missing imports). Reply with ONLY the code (no explanation, no markdown fences) so it can be saved directly as a file."
        VfxMode.IMAGE -> "You expand prompts into rich image-generation prompts: subject, style, lighting, composition, colours, mood. Reply with ONE enhanced prompt only."
    }
}
