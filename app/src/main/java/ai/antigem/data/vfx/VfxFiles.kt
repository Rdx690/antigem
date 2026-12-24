package ai.antigem.data.vfx

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Where every creation lives: VFXStudio/<kind>/ under the app's own external files (shareable, survives updates). */
object VfxFiles {

    fun root(context: Context): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return File(base, "VFXStudio").apply { mkdirs() }
    }

    fun dir(context: Context, kind: String): File =
        File(root(context), kind).apply { mkdirs() }

    /** A safe file base name from the prompt plus a timestamp, e.g. "fire-rain-video_20261224-153012". */
    fun slug(prompt: String): String {
        val words = VfxPrompt.keywords(prompt).take(4)
            .joinToString("-") { it.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-') }
            .trim('-')
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val base = words.ifBlank { "vfx" }
        return "$base-$stamp"
    }

    fun newFile(context: Context, kind: String, prompt: String, ext: String): File =
        File(dir(context, kind), "${slug(prompt)}.$ext")

    data class Creation(val file: File, val kind: String, val label: String)

    fun kindOf(file: File): String = when (file.extension.lowercase()) {
        "mp4", "webm", "mov" -> "video"
        "wav", "mp3", "ogg", "m4a" -> "music"
        "png", "jpg", "jpeg", "webp" -> "image"
        "html", "htm" -> "html"
        "py", "js", "java", "kt", "kts", "sh", "md", "txt" -> "code"
        else -> "text"
    }

    private fun kindLabel(kind: String): String = when (kind) {
        "video" -> "Video / VFX"
        "music" -> "Music / Song"
        "image" -> "Image"
        "html" -> "Game / Animation"
        "code" -> "Code / App"
        else -> "Script / Text"
    }

    /** Latest creations first, across every kind. */
    fun list(context: Context): List<Creation> {
        val all = mutableListOf<Creation>()
        for (kind in listOf("video", "music", "image", "games", "animations", "scripts", "code")) {
            val d = File(root(context), kind)
            val files = d.listFiles() ?: continue
            for (f in files) {
                if (f.isFile) {
                    all += Creation(f, kindOf(f), kindLabel(kindOf(f)))
                } else if (f.isDirectory) {
                    // code projects live in slug subfolders: main.py + README.md inside
                    f.listFiles()?.forEach { inner ->
                        if (inner.isFile) all += Creation(inner, kindOf(inner), kindLabel(kindOf(inner)))
                    }
                }
            }
        }
        return all.sortedByDescending { it.file.lastModified() }.take(60)
    }

    fun uri(context: Context, file: File): android.net.Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun mimeOf(file: File): String = when (file.extension.lowercase()) {
        "mp4" -> "video/mp4"
        "wav" -> "audio/wav"
        "mp3" -> "audio/mpeg"
        "ogg" -> "audio/ogg"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "html", "htm" -> "text/html"
        else -> "text/plain"
    }

    /** Share sheet for a creation (video, song, image or game file to anyone). */
    fun share(context: Context, file: File) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeOf(file)
            putExtra(Intent.EXTRA_STREAM, uri(context, file))
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, file.name).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    /** Open a creation with the phone's own player/browser app for its kind. */
    fun open(context: Context, file: File) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri(context, file), mimeOf(file))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, file.name).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }
}
