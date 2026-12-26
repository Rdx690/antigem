package ai.antigem.data.vfx

import android.content.Context

/** The seven things the VFX AI Studio can create. */
enum class VfxMode { CHAT, CODE, VIDEO, MUSIC, GAME, IMAGE, ANIMATION, SCRIPT }

/**
 * One AI brain the studio can use. The built-in engines (music synth, on-device video renderer,
 * game/animation generators, script writer) need none of these and work fully offline; a brain
 * here only makes the text smarter (chat answers, richer scripts and lyrics).
 */
data class VfxProvider(
    val id: String,
    val name: String,
    val endpoint: String,
    val defaultModel: String,
    /** True when the user must paste their own API key (kept only in this app's private prefs). */
    val needsKey: Boolean,
    val free: Boolean,
    val bestFor: String,
    val models: List<String> = emptyList()
)

object VfxCatalog {
    const val AUTO = "auto"
    const val POLLINATIONS = "pollinations"
    const val AGENTS = "agents"

    val providers: List<VfxProvider> = listOf(
        VfxProvider(
            AUTO, "Auto — best available", "", "", needsKey = false, free = true,
            bestFor = "Sab kuch: free online AI when reachable, otherwise the built-in on-device engines",
            models = listOf("openai-fast", "openai-large", "openai")
        ),
        VfxProvider(
            POLLINATIONS, "Pollinations Free", "https://text.pollinations.ai", "openai-fast",
            needsKey = false, free = true,
            bestFor = "Chat, scripts, lyrics and images (Flux) — no account, no key",
            models = listOf("openai-fast", "openai-large", "openai", "openai/gpt-5.4-nano", "flux")
        ),
        VfxProvider(
            AGENTS, "Coding agents (Claude / Codex / Antigravity / OpenCode / DSH)", "", "",
            needsKey = false, free = false,
            bestFor = "Real code, apps and game projects: the studio writes the perfect brief, the agent builds it in chat/IDE"
        ),
        VfxProvider(
            "openrouter", "OpenRouter", "https://openrouter.ai/api/v1", "openai/gpt-4o-mini",
            needsKey = true, free = false,
            bestFor = "200+ models in one key: GPT, Claude, Gemini, Llama and more",
            models = listOf("openai/gpt-4o-mini", "openai/gpt-4o", "anthropic/claude-sonnet-4", "google/gemini-2.0-flash-001", "deepseek/deepseek-chat-v3-0324", "meta-llama/llama-3.3-70b-instruct")
        ),
        VfxProvider(
            "groq", "Groq", "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile",
            needsKey = true, free = false,
            bestFor = "Very fast chat and code models, generous free tier",
            models = listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant", "deepseek-r1-distill-llama-70b", "qwen-qwq-32b")
        ),
        VfxProvider(
            "gemini", "Google Gemini", "https://generativelanguage.googleapis.com/v1beta/openai/", "gemini-2.0-flash",
            needsKey = true, free = false,
            bestFor = "Gemini chat, code and long scripts with a Google AI Studio key",
            models = listOf("gemini-2.0-flash", "gemini-2.0-flash-lite", "gemini-1.5-pro")
        ),
        VfxProvider(
            "deepseek", "DeepSeek", "https://api.deepseek.com/v1", "deepseek-chat",
            needsKey = true, free = false,
            bestFor = "DeepSeek chat and reasoner for code, scripts and stories",
            models = listOf("deepseek-chat", "deepseek-reasoner")
        ),
        VfxProvider(
            "mistral", "Mistral", "https://api.mistral.ai/v1", "mistral-large-latest",
            needsKey = true, free = false,
            bestFor = "Mistral and Codestral for code-heavy work",
            models = listOf("mistral-large-latest", "mistral-medium-latest", "codestral-latest", "ministral-8b-latest")
        ),
        VfxProvider(
            "openai", "OpenAI", "https://api.openai.com/v1", "gpt-4o-mini",
            needsKey = true, free = false,
            bestFor = "GPT-4o family for chat, code, lyrics and scripts",
            models = listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini")
        ),
        VfxProvider(
            "custom", "Custom endpoint", "", "",
            needsKey = true, free = false,
            bestFor = "Any OpenAI-compatible API: paste its endpoint, model and key"
        )
    )

    fun byId(id: String): VfxProvider = providers.firstOrNull { it.id == id } ?: providers[0]

    /** The image model the free Pollinations route uses (Flux). */
    const val IMAGE_MODEL = "flux"
    const val IMAGE_ENDPOINT = "https://image.pollinations.ai/prompt/"
}

/** The user's chosen brain, kept in the app's private preferences (the key never leaves the phone except to that provider's API). */
object VfxPrefs {
    private const val PREFS = "vfx_ai_prefs"
    private const val KEY_PROVIDER = "provider_id"
    private const val KEY_MODEL = "model_id"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_ENDPOINT = "endpoint"
    private const val KEY_MEDIA_MODEL = "media_model_id"
    private const val KEY_CODE_MODEL = "code_model_id"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun providerId(context: Context): String = prefs(context).getString(KEY_PROVIDER, VfxCatalog.AUTO) ?: VfxCatalog.AUTO

    fun provider(context: Context): VfxProvider = VfxCatalog.byId(providerId(context))

    fun modelId(context: Context): String {
        val saved = prefs(context).getString(KEY_MODEL, null)?.takeIf { it.isNotBlank() }
        if (saved != null) return saved
        return provider(context).defaultModel
    }

    fun apiKey(context: Context): String = prefs(context).getString(KEY_API_KEY, "") ?: ""

    fun customEndpoint(context: Context): String = prefs(context).getString(KEY_ENDPOINT, "") ?: ""

    fun effectiveEndpoint(context: Context): String {
        val provider = provider(context)
        return if (provider.id == "custom") customEndpoint(context).trim() else provider.endpoint
    }

    /** True when an online brain is actually usable: the free route, or a key for a real endpoint. */
    fun onlineBrainReady(context: Context): Boolean {
        val provider = provider(context)
        return when {
            provider.id == VfxCatalog.AUTO || provider.id == VfxCatalog.POLLINATIONS -> true
            provider.id == VfxCatalog.AGENTS -> false
            else -> apiKey(context).isNotBlank() && effectiveEndpoint(context).isNotBlank()
        }
    }

    fun mediaModelId(context: Context): String = prefs(context).getString(KEY_MEDIA_MODEL, "") ?: ""

    fun codeModelId(context: Context): String = prefs(context).getString(KEY_CODE_MODEL, "") ?: ""

    /**
     * Per-purpose NEW models on the same provider/key: video + image use the Media model,
     * chat + coding use the Code model, everything else uses the main model. Blank = default.
     */
    fun modelForMode(context: Context, mode: VfxMode?): String? {
        val saved = when (mode) {
            VfxMode.VIDEO, VfxMode.IMAGE -> mediaModelId(context)
            VfxMode.CODE, VfxMode.CHAT -> codeModelId(context)
            else -> ""
        }
        return saved.trim().takeIf { it.isNotBlank() }
    }

    fun savePurposeModels(context: Context, mediaModel: String, codeModel: String) {
        prefs(context).edit()
            .putString(KEY_MEDIA_MODEL, mediaModel.trim())
            .putString(KEY_CODE_MODEL, codeModel.trim())
            .apply()
    }

    fun save(context: Context, providerId: String, model: String, apiKey: String, endpoint: String) {
        prefs(context).edit()
            .putString(KEY_PROVIDER, providerId)
            .putString(KEY_MODEL, model.trim())
            .putString(KEY_API_KEY, apiKey.trim())
            .putString(KEY_ENDPOINT, endpoint.trim())
            .apply()
    }
}
