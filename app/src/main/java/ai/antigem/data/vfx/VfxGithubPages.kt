package ai.antigem.data.vfx

import android.content.Context
import android.net.Uri
import android.util.Base64
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * GitHub Pages deploy: a generated HTML project becomes a permanent public site at
 * https://<username>.github.io/<project>/ — free, and online 24x7 even when the phone is off
 * (GitHub serves it, not the phone). Uses the GitHub Contents API with the user's own token
 * (stored only on this phone, like the AI brain keys). Static files only, as Pages is static.
 * The resulting URL is saved as the project's public domain (domain.txt) for My Domains.
 */
object VfxGithubPages {

    private const val PREFS = "vfx_github_prefs"
    private const val K_USER = "username"
    private const val K_TOKEN = "token"
    private const val API = "https://api.github.com"

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    private val webExts = setOf(
        "html", "htm", "css", "js", "mjs", "json", "png", "jpg", "jpeg", "gif", "svg", "ico",
        "webp", "mp4", "webm", "woff", "woff2", "ttf", "txt", "md"
    )

    fun username(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(K_USER, "") ?: ""

    fun token(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(K_TOKEN, "") ?: ""

    fun save(context: Context, user: String, tok: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(K_USER, user.trim())
            .putString(K_TOKEN, tok.trim())
            .apply()
    }

    private fun call(url: String, token: String, method: String, body: JSONObject? = null): Pair<Int, String> {
        val builder = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer " + token)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "VFXAI-Studio")
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post((body ?: JSONObject()).toString().toRequestBody("application/json".toMediaType()))
            else -> builder.put((body ?: JSONObject()).toString().toRequestBody("application/json".toMediaType()))
        }
        client.newCall(builder.build()).execute().use { response ->
            return response.code to (response.body?.string() ?: "")
        }
    }

    private fun resolveUser(token: String, saved: String): String {
        if (saved.isNotBlank()) return saved.trim()
        val (code, text) = call(API + "/user", token, "GET")
        if (code !in 200..299) throw IllegalStateException("GitHub token galat lag raha hai (HTTP " + code + ")")
        return JSONObject(text).optString("login").takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("GitHub username nahi mila — token check karo")
    }

    private fun repoSlug(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9._-]+"), "-").trim('-', '.').ifBlank { "site" }.take(100)

    private fun ensureRepo(owner: String, repo: String, token: String) {
        val (code, _) = call(API + "/repos/" + owner + "/" + repo, token, "GET")
        if (code in 200..299) return
        val (postCode, text) = call(
            API + "/user/repos", token, "POST",
            JSONObject().put("name", repo).put("private", false).put("auto_init", true)
        )
        if (postCode !in 200..299 && postCode != 422) {
            throw IllegalStateException("Repo nahi bana (HTTP " + postCode + "): " + text.take(160))
        }
    }

    private fun enablePages(owner: String, repo: String, token: String) {
        // Already-enabled or just-created repos: any failure here is fine, Pages may already be on.
        runCatching {
            call(
                API + "/repos/" + owner + "/" + repo + "/pages", token, "POST",
                JSONObject().put("source", JSONObject().put("branch", "main").put("path", "/"))
            )
        }
    }

    private fun encodePath(rel: String): String =
        rel.split("/").joinToString("/") { Uri.encode(it) }

    private fun putFile(owner: String, repo: String, rel: String, file: File, token: String) {
        val url = API + "/repos/" + owner + "/" + repo + "/contents/" + encodePath(rel)
        val (getCode, getText) = call(url, token, "GET")
        val sha = if (getCode in 200..299) JSONObject(getText).optString("sha").takeIf { it.isNotBlank() } else null
        val body = JSONObject()
            .put("message", "Deploy " + rel + " via VFX AI Studio")
            .put("content", Base64.encodeToString(file.readBytes(), Base64.NO_WRAP))
        if (sha != null) body.put("sha", sha)
        val (putCode, putText) = call(url, token, "PUT", body)
        if (putCode !in 200..299) {
            throw IllegalStateException("Upload fail " + rel + " (HTTP " + putCode + "): " + putText.take(140))
        }
    }

    /**
     * Deploys the project's web files to a public GitHub repo and enables Pages.
     * Returns the public URL, already saved as the project's domain (domain.txt).
     */
    fun deploy(context: Context, folder: File, repoName: String, onStatus: (String) -> Unit = {}): String {
        val token = token(context)
        if (token.isBlank()) throw IllegalStateException("Pehle GitHub token setup karo (My Domains → GitHub Pages)")
        val owner = resolveUser(token, username(context))
        val repo = repoSlug(repoName)
        onStatus("GitHub repo taiyar kar raha hoon: " + owner + "/" + repo)
        ensureRepo(owner, repo, token)
        enablePages(owner, repo, token)
        val files = folder.walkTopDown()
            .filter { it.isFile && it.extension.lowercase() in webExts && it.length() <= 900_000 }
            .toList()
        if (files.none { it.extension.lowercase() in setOf("html", "htm") }) {
            throw IllegalStateException("Is project me koi HTML file nahi mili — GitHub Pages sirf website (HTML) ke liye hai")
        }
        var done = 0
        for (f in files.sortedBy { it.absolutePath.contains("index.html").not() }) {
            val rel = f.relativeTo(folder).path.replace('\\', '/')
            onStatus("Upload ho raha hai: " + rel + " (" + (++done) + "/" + files.size + ")")
            putFile(owner, repo, rel, f, token)
        }
        val url = "https://" + owner.lowercase() + ".github.io/" + repo + "/"
        VfxDomains.savePublicDomain(folder, url)
        return url
    }
}
