package ai.antigem.data.vfx

import android.content.Context
import java.io.File

/**
 * Domains manager backend: every generated code project (VFXStudio/code/<slug>/) is a deployment.
 * Each entry knows its local link (http://127.0.0.1:<port>/<slug>/ — the same link that works over
 * hotspot/Wi-Fi with mobile data off) and its public domain (written by the user after a tunnel
 * gives one — ngrok/Cloudflare/localhost.run/serveo — into domain.txt in the project folder).
 * Editing the domain name renames the project folder cleanly (e.g. "meriblog"), which is exactly
 * the name that appears in the local link.
 */
object VfxDomains {

    data class Entry(
        val folder: File,
        val slug: String,
        val mainFile: File?,
        val port: Int,
        val publicDomain: String
    ) {
        val localLink: String get() = "http://127.0.0.1:" + port + "/" + slug + "/"
        val bestLink: String get() = publicDomain.ifBlank { localLink }
    }

    fun list(context: Context): List<Entry> {
        val root = VfxFiles.dir(context, "code")
        val dirs = root.listFiles()?.filter { it.isDirectory } ?: return emptyList()
        return dirs.map { folder ->
            val files = folder.listFiles()?.toList().orEmpty()
            val main = files.firstOrNull { it.name == "index.html" }
                ?: files.firstOrNull { it.extension.lowercase() in setOf("html", "htm") }
                ?: files.firstOrNull { it.name == "server.js" }
            val port = runCatching { File(folder, "live.port").readText().trim().toInt() }.getOrDefault(8080)
            val pub = runCatching { File(folder, "domain.txt").readText().trim() }.getOrDefault("")
            Entry(folder, folder.name, main, port, pub)
        }.sortedByDescending { it.folder.lastModified() }
    }

    /** Saves (or clears, when blank) the public domain URL for a project. */
    fun savePublicDomain(folder: File, domain: String) {
        runCatching {
            val f = File(folder, "domain.txt")
            if (domain.isBlank()) f.delete() else f.writeText(domain.trim())
        }
    }

    /** Renames the project folder to a clean domain name. Returns the (possibly new) folder. */
    fun rename(folder: File, newSlugRaw: String): File {
        val clean = newSlugRaw.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
        if (clean.isBlank() || clean == folder.name) return folder
        val parent = folder.parentFile ?: return folder
        var target = File(parent, clean)
        if (target.exists()) {
            target = File(parent, clean + "-" + (System.currentTimeMillis() % 100000))
        }
        return if (folder.renameTo(target)) target else folder
    }
}
