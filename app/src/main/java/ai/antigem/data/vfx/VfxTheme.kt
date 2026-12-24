package ai.antigem.data.vfx

/** Visual worked themes every VFX engine understands, from one Hindi/English prompt. */
enum class VfxTheme(val label: String) {
    AURORA("Aurora sky"), RAIN("Rain"), FIRE("Fire"), GALAXY("Galaxy"), OCEAN("Ocean"),
    NEON("Neon cyber"), NATURE("Nature"), GOLD("Golden sparkle"), DARK("Dark mystic"), LOVE("Romantic")
}

/** Understands a free-form prompt (Hindi, Hinglish or English) well enough to aim every engine. */
object VfxPrompt {

    fun theme(prompt: String): VfxTheme {
        val p = prompt.lowercase()
        fun has(vararg words: String) = words.any { it in p }
        return when {
            has("rain", "baarish", "barsaat", "barish", "monsoon", "baarish wala") -> VfxTheme.RAIN
            has("fire", "aag", "flame", "volcano", "jwala", "burning", "lava") -> VfxTheme.FIRE
            has("galaxy", "space", "star", "taara", "taare", "sitare", "aakash", "universe", "cosmos", "planet", "moonlight", "chaand") -> VfxTheme.GALAXY
            has("ocean", "sea", "samundar", "pani", "water wave", "beach", "nadi", "lake") -> VfxTheme.OCEAN
            has("neon", "cyber", "future", "sci-fi", "scifi", "robot", "digital rain", "synthwave", "gaming") -> VfxTheme.NEON
            has("gold", "sona", "golden", "chamak", "sparkle", "diamond", "celebration", "party lights", "diwali") -> VfxTheme.GOLD
            has("bhoot", "horror", "dark", "andhera", "mystery", "ghost", "scary", "raat wala dar") -> VfxTheme.DARK
            has("pyaar", "love", "romantic", "romance", "dil", "ishq", "mohabbat", "crush", "shaadi") -> VfxTheme.LOVE
            has("nature", "jungle", "ped", "phal", "flower", "phool", "patta", "garden", "green", "pahad", "mountain", "forest", "spring") -> VfxTheme.NATURE
            else -> VfxTheme.AURORA
        }
    }

    /** A deterministic seed from the prompt, so the same idea always renders the same song/video/game. */
    fun seed(prompt: String): Int = prompt.trim().lowercase().hashCode()

    /**
     * A short display title from the prompt: a quoted part wins, else the meaningful words with
     * command verbs ("create a fire rain video") stripped. Falls back to the theme label.
     */
    fun title(prompt: String): String {
        val quoted = Regex("[\"'‘“]([^\"'’”]{2,60})[\"'’”]").find(prompt)?.groupValues?.get(1)?.trim()
        if (!quoted.isNullOrBlank()) return quoted.replaceFirstChar { it.titlecase() }
        val stop = setOf(
            "create", "make", "generate", "banao", "bana", "kar", "karke", "do", "ek", "a", "an", "the", "please", "plz",
            "video", "song", "music", "game", "image", "photo", "animation", "script", "movie", "film", "track", "gaana",
            "with", "wala", "ka", "ki", "ke", "for", "me", "mera", "mere", "mujhe", "hai", "hain", "chahiye", "of", "on", "in", "about", "full", "new"
        )
        val words = prompt.split(Regex("[^\\p{L}\\p{N}]+")).map { it.trim() }
            .filter { it.isNotBlank() && it.lowercase() !in stop }
        val picked = words.take(5)
        if (picked.isEmpty()) return theme(prompt).label
        return picked.joinToString(" ") { it.replaceFirstChar { c -> c.titlecase() } }
    }

    /** The words worth weaving into lyrics, narration and scene text (the prompt's own flavour). */
    fun keywords(prompt: String): List<String> {
        val stop = setOf(
            "create", "make", "generate", "banao", "bana", "kar", "karke", "do", "ek", "a", "an", "the", "please", "plz",
            "video", "song", "music", "game", "image", "photo", "animation", "script", "movie", "film", "track", "gaana",
            "with", "wala", "ka", "ki", "ke", "for", "me", "mera", "mere", "mujhe", "hai", "hain", "chahiye", "of", "on", "in", "about", "full", "new", "lyrics", "lines"
        )
        return prompt.split(Regex("[^\\p{L}\\p{N}]+")).map { it.trim() }
            .filter { it.length > 2 && it.lowercase() !in stop }
            .distinct().take(8)
    }

    /** One flavour word for narration/lyrics, or the theme label when the prompt has none. */
    fun flavourWord(prompt: String): String =
        keywords(prompt).firstOrNull { it.lowercase() !in themeWords() } ?: theme(prompt).label

    private fun themeWords(): Set<String> = setOf(
        "rain", "fire", "galaxy", "space", "ocean", "sea", "neon", "gold", "dark", "love", "nature", "aurora",
        "baarish", "aag", "samundar", "pyaar", "taare", "sitare", "andhera", "sona", "chamak"
    )
}
