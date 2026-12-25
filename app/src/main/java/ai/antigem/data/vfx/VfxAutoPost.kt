package ai.antigem.data.vfx

import android.content.Context
import android.content.Intent
import java.io.File
import java.util.Calendar

/**
 * Auto-Post automation: one tap turns a generated video/image into a ready-to-post package.
 *
 * Auto-analyze runs on-device (no key, no internet): from the prompt it builds scored YouTube
 * title options, a description, tags, hashtags, an Instagram caption, thumbnail text and a
 * best-time suggestion, and saves AUTO_POST_PACK.txt beside the media file.
 *
 * Upload itself uses Android's share intents into the official YouTube/Instagram apps with the
 * title + description/caption prefilled — the only no-key route on Android (the platform APIs
 * need each user's own OAuth login + app review). One tap in that app confirms the post.
 */
object VfxAutoPost {

    data class SeoPack(
        val titles: List<Pair<String, Int>>,
        val description: String,
        val tags: List<String>,
        val hashtags: List<String>,
        val igCaption: String,
        val thumbText: String,
        val bestTime: String,
        val hinglish: Boolean
    ) {
        val bestTitle: String get() = titles.maxByOrNull { it.second }?.first ?: titles.firstOrNull()?.first ?: ""
        val bestScore: Int get() = titles.maxByOrNull { it.second }?.second ?: 0
    }

    private val hinglishWords = setOf(
        "hai", "karo", "banao", "mera", "meri", "ka", "ki", "ke", "me", "mein", "wala", "wali",
        "dekho", "chahiye", "kaise", "kyu", "kyun", "aur", "yeh", "woh", "kab", "bhi", "bahut"
    )

    fun analyze(prompt: String, kind: String, file: File?): SeoPack {
        val keywords = VfxPrompt.keywords(prompt).filter { it.length > 2 }.distinct().take(6)
        val words = prompt.lowercase().split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }
        val hinglish = words.any { it in hinglishWords }
        val topic = keywords.joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
            .ifBlank { words.take(4).joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } } }
            .ifBlank { "My Video" }
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val isVideo = kind == "video" || (file?.extension?.lowercase() in setOf("mp4", "webm", "mov"))

        val rawTitles = if (isVideo) {
            if (hinglish) listOf(
                "$topic | Must Watch $year 🔥",
                "Ye Dekho! $topic 😱",
                "$topic — End Tak Dekho 👀"
            ) else listOf(
                "$topic | Must Watch $year",
                "Watch This! $topic You Won't Believe",
                "$topic — Full Video in HD"
            )
        } else {
            if (hinglish) listOf(
                "$topic | 4K Wallpaper 🔥",
                "Ye Dekho! $topic ka Style 😍",
                "$topic — Full Screen DP"
            ) else listOf(
                "$topic | 4K Wallpaper $year",
                "Amazing $topic in 4K",
                "$topic — Full Screen Image"
            )
        }
        val titles = rawTitles.map { it to scoreTitle(it, keywords) }

        val extras = if (isVideo) listOf("shorts", "viral", "trending", "must watch", "full video")
        else listOf("wallpaper", "4k", "aesthetic", "viral", "trending")
        val tags = (keywords + extras).distinct().take(14)

        val hashCore = keywords.map { "#" + it.split(Regex("[^a-z0-9]+")).joinToString("") { w -> w.replaceFirstChar { c -> c.uppercase() } } }
        val hashExtras = if (isVideo) listOf("#shorts", "#viral", "#trending", "#mustwatch")
        else listOf("#wallpaper", "#reels", "#viral", "#trending")
        val hashtags = (hashCore + hashExtras).distinct().take(15)

        val desc = if (isVideo) {
            if (hinglish) "$topic — full video dekho aur enjoy karo! 🎬\n\n" +
                "Agar video pasand aaya to LIKE 👍 karo, doston ko SHARE karo aur SUBSCRIBE 🔔 karna mat bhoolna!\n\n" +
                "Keywords: " + keywords.joinToString(", ") + "\n\n" + hashtags.joinToString(" ")
            else "$topic — watch the full video and enjoy! 🎬\n\n" +
                "If you liked it, LIKE 👍, SHARE with friends and SUBSCRIBE 🔔 for more!\n\n" +
                "Keywords: " + keywords.joinToString(", ") + "\n\n" + hashtags.joinToString(" ")
        } else {
            if (hinglish) "$topic — full screen 4K image! 🖼️\n\n" +
                "Pasand aaye to SAVE 📌 karo, SHARE 🚀 karo aur FOLLOW ❤️ karo!\n\n" +
                "Keywords: " + keywords.joinToString(", ") + "\n\n" + hashtags.joinToString(" ")
            else "$topic — full screen 4K image! 🖼️\n\n" +
                "Save 📌 this if you liked it, SHARE 🚀 and FOLLOW ❤️ for more!\n\n" +
                "Keywords: " + keywords.joinToString(", ") + "\n\n" + hashtags.joinToString(" ")
        }

        val igCaption = if (hinglish) {
            (if (isVideo) "Ye dekho! 🔥 $topic\n" else "Kaisa laga ye? 😍 $topic\n") +
                "\nSave karo 📌 • Share karo 🚀 • Follow karo ❤️\n\n" + hashtags.joinToString(" ")
        } else {
            (if (isVideo) "Watch till the end! 🔥 $topic\n" else "How's this? 😍 $topic\n") +
                "\nSave 📌 • Share 🚀 • Follow ❤️\n\n" + hashtags.joinToString(" ")
        }

        val thumb = keywords.take(2).joinToString(" ").uppercase().take(20)
        val thumbText = thumb.ifBlank { if (isVideo) "WATCH NOW" else "4K LOOK" }
        val bestTime = if (isVideo) {
            if (hinglish) "Shaam 6–8 baje IST (Shorts ke liye dopahar 12–2 baje bhi try karo)"
            else "6–8 PM IST (for Shorts also try 12–2 PM)"
        } else {
            if (hinglish) "Subah 8–10 baje IST" else "8–10 AM IST"
        }
        return SeoPack(titles, desc, tags, hashtags, igCaption, thumbText, bestTime, hinglish)
    }

    private fun scoreTitle(title: String, keywords: List<String>): Int {
        var score = 60
        if (title.length in 35..65) score += 15 else if (title.length < 25) score -= 15
        val low = title.lowercase()
        for (k in keywords) if (k in low) score += 5
        if (listOf("dekho", "full", "watch", "must", "amazing", "wow", "wallpaper").any { it in low }) score += 10
        return score.coerceIn(1, 100)
    }

    fun packText(pack: SeoPack): String = buildString {
        appendLine("AUTO-POST PACK — auto-analyzed by VFX AI Studio")
        appendLine()
        appendLine("## YouTube titles (score ke saath, best upar)")
        for ((title, score) in pack.titles.sortedByDescending { it.second }) {
            appendLine("[" + score + "/100] " + title)
        }
        appendLine()
        appendLine("## YouTube description")
        appendLine(pack.description)
        appendLine()
        appendLine("## Tags")
        appendLine(pack.tags.joinToString(", "))
        appendLine()
        appendLine("## Hashtags")
        appendLine(pack.hashtags.joinToString(" "))
        appendLine()
        appendLine("## Instagram caption")
        appendLine(pack.igCaption)
        appendLine()
        appendLine("## Thumbnail text")
        appendLine(pack.thumbText)
        appendLine()
        appendLine("## Best time to post")
        appendLine(pack.bestTime)
    }

    /** Saves AUTO_POST_PACK.txt beside the media file; returns the pack file if it worked. */
    fun savePack(mediaFile: File?, pack: SeoPack): File? {
        val dir = mediaFile?.parentFile ?: return null
        return runCatching {
            File(dir, "AUTO_POST_PACK.txt").apply { writeText(packText(pack)) }
        }.getOrNull()
    }

    private fun shareIntent(context: Context, file: File, title: String, text: String, pkg: String?): Intent {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = VfxFiles.mimeOf(file)
            putExtra(Intent.EXTRA_STREAM, VfxFiles.uri(context, file))
            putExtra(Intent.EXTRA_TITLE, title)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (pkg != null) intent.setPackage(pkg)
        return intent
    }

    private fun launch(context: Context, intent: Intent, chooserTitle: String) {
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            val chooser = Intent.createChooser(intent, chooserTitle)
            chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(chooser)
        }
    }

    /** One-tap upload into the official YouTube app with title + description prefilled. */
    fun shareToYouTube(context: Context, file: File, title: String, description: String) {
        launch(context, shareIntent(context, file, title, description, "com.youtube.android"), "YouTube upload")
    }

    /** One-tap post into the official Instagram app with the caption prefilled. */
    fun shareToInstagram(context: Context, file: File, caption: String) {
        launch(context, shareIntent(context, file, "", caption, "com.instagram.android"), "Instagram post")
    }
}
