package ai.antigem.ui.vfx

import android.media.MediaPlayer
import android.net.Uri
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import android.webkit.WebView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import ai.antigem.R
import ai.antigem.data.vfx.VfxAiClient
import ai.antigem.data.vfx.VfxCodeEngine
import ai.antigem.data.vfx.VfxAiVideo
import ai.antigem.data.vfx.VfxAutoPost
import ai.antigem.data.vfx.VfxDomains
import ai.antigem.data.vfx.VfxGithubPages
import ai.antigem.data.vfx.VfxVps
import ai.antigem.data.vfx.VfxLiveDeploy
import ai.antigem.data.vfx.VfxAnimationEngine
import ai.antigem.data.vfx.VfxCatalog
import ai.antigem.data.vfx.VfxFiles
import ai.antigem.data.vfx.VfxGameEngine
import ai.antigem.data.vfx.VfxImageEngine
import ai.antigem.data.vfx.VfxMode
import ai.antigem.data.vfx.VfxMusicEngine
import ai.antigem.data.vfx.VfxPrefs
import ai.antigem.data.vfx.VfxPrompt
import ai.antigem.data.vfx.VfxScriptEngine
import ai.antigem.data.vfx.VfxVideoEngine
import ai.antigem.i18n.L
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class UiResult(
    val kind: String, // text | video | music | image | html
    val title: String,
    val body: String = "",
    val html: String = "",
    val file: File? = null,
    val openFile: File? = null
)

private fun modeLabel(mode: VfxMode): String = when (mode) {
    VfxMode.CHAT -> L.vfx.studio.chat
    VfxMode.CODE -> L.vfx.studio.code
    VfxMode.VIDEO -> L.vfx.studio.video
    VfxMode.MUSIC -> L.vfx.studio.music
    VfxMode.GAME -> L.vfx.studio.game
    VfxMode.IMAGE -> L.vfx.studio.image
    VfxMode.ANIMATION -> L.vfx.studio.animation
    VfxMode.SCRIPT -> L.vfx.studio.script
}

private fun modeIcon(mode: VfxMode): ImageVector = when (mode) {
    VfxMode.CHAT -> Icons.Outlined.ChatBubbleOutline
    VfxMode.CODE -> Icons.Outlined.Code
    VfxMode.VIDEO -> Icons.Outlined.Movie
    VfxMode.MUSIC -> Icons.Outlined.MusicNote
    VfxMode.GAME -> Icons.Outlined.PlayCircle
    VfxMode.IMAGE -> Icons.Outlined.Star
    VfxMode.ANIMATION -> Icons.Outlined.AutoAwesome
    VfxMode.SCRIPT -> Icons.Outlined.Description
}

private fun examplesFor(mode: VfxMode): List<String> = when (mode) {
    VfxMode.CHAT -> listOf(
        "Ek budget tracker app banao jo mere kharche track kare",
        "Mujhe Kotlin seekhna hai — zero se roadmap do",
        "Meri dukaan ke liye ek poster ka text likho"
    )
    VfxMode.CODE -> listOf(
        "Python me number guess game banao",
        "Node.js me chhota web server banao",
        "HTML me calculator page banao"
    )
    VfxMode.VIDEO -> listOf(
        "Baarish wali raat, neon street, cinematic slow motion",
        "Aag aur sitare — ek galaxy anthem video",
        "Samundar ke neeche jadooi duniya, glowing turtle"
    )
    VfxMode.MUSIC -> listOf(
        "Sad song bewafa pyaar par, slow guitar feel",
        "Party dance song shaadi ke liye, full masti",
        "Lofi chill gaana baarish wali raat ke liye"
    )
    VfxMode.GAME -> listOf(
        "Space me star collect karne wala runner game",
        "Classic saaanp wala game naye rangon me",
        "Dushmano ko udane wala space shooter"
    )
    VfxMode.IMAGE -> listOf(
        "Ek chhota sa gaon barf me, shaam ki roshni",
        "Future ka sheher neon lights ke saath",
        "Ek billi astronaut chaand par khada hai"
    )
    VfxMode.ANIMATION -> listCoreExamples()
    VfxMode.SCRIPT -> listOf(
        "Ek chhoti film ki script: akela ladka aur uska sapna",
        "YouTube video script: baarish me chhupaa jadoo",
        "Diwali celebration video ka pura scene plan"
    )
}

private fun listCoreExamples(): List<String> = listOf(
    "Aag ke angaare aur golden sparkles wala loop",
    "Aurora ki lehrein taaron wale aasmaan me",
    "Neon cyber city me baarish ka animation"
)

/**
 * VFX AI Studio: one prompt → video/VFX MP4, music/song (lyrics + real audio), playable game file,
 * image, live animation, production script, or a coding-agent brief for a full app/project.
 * Built-in engines run on the phone (no key); the AI brain picker adds online models when wanted.
 */
@Composable
fun VfxStudioScreen(
    isVisible: Boolean,
    onClose: () -> Unit,
    onSendToChat: (String) -> Unit,
    onOpenInIde: (File) -> Unit = {}
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var mode by remember { mutableStateOf(VfxMode.VIDEO) }
    var prompt by remember { mutableStateOf("") }
    var useOnline by remember { mutableStateOf(true) }
    var videoSeconds by remember { mutableIntStateOf(5) }
    var codeLang by remember { mutableStateOf("AUTO") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<UiResult?>(null) }
    var lastPrompt by remember { mutableStateOf("") }
    var historyTick by remember { mutableIntStateOf(0) }
    var autoPack by remember { mutableStateOf<VfxAutoPost.SeoPack?>(null) }
    var autoPackFile by remember { mutableStateOf<File?>(null) }
    var showDomains by remember { mutableStateOf(false) }
    var domainsTick by remember { mutableIntStateOf(0) }
    var editingDomain by remember { mutableStateOf<VfxDomains.Entry?>(null) }
    var editSlugText by remember { mutableStateOf("") }
    var editPublicText by remember { mutableStateOf("") }
    var showGhSetup by remember { mutableStateOf(false) }
    var ghUserText by remember { mutableStateOf("") }
    var ghTokenText by remember { mutableStateOf("") }
    var ghTargetFolder by remember { mutableStateOf<File?>(null) }
    var ghTargetSlug by remember { mutableStateOf("") }
    var showVps by remember { mutableStateOf(false) }
    var vpsTick by remember { mutableIntStateOf(0) }
    var vpsWebTitle by remember { mutableStateOf("") }
    var vpsCmdName by remember { mutableStateOf("") }
    var vpsCmdText by remember { mutableStateOf("") }
    var vpsChat by remember { mutableStateOf("") }
    var vpsLog by remember { mutableStateOf("") }

    var providerId by remember { mutableStateOf(VfxPrefs.providerId(appContext)) }
    var modelText by remember { mutableStateOf(VfxPrefs.modelId(appContext)) }
    var keyText by remember { mutableStateOf(VfxPrefs.apiKey(appContext)) }
    var endpointText by remember { mutableStateOf(VfxPrefs.customEndpoint(appContext)) }
    var mediaModelText by remember { mutableStateOf(VfxPrefs.mediaModelId(appContext)) }
    var codeModelText by remember { mutableStateOf(VfxPrefs.codeModelId(appContext)) }
    var brainExpanded by remember { mutableStateOf(false) }
    val provider = VfxCatalog.byId(providerId)

    val player = remember { MediaPlayer() }
    var playing by remember { mutableStateOf(false) }
    var playingPath by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) {
        player.setOnCompletionListener { playing = false }
        onDispose { runCatching { player.release() } }
    }

    LaunchedEffect(mode) { useOnline = mode == VfxMode.CHAT || mode == VfxMode.VIDEO }

    fun setStatus(text: String) { scope.launch { status = text } }

    fun deployToGithub(folder: File, slug: String) {
        scope.launch {
            Toast.makeText(context, L.vfx.studio.ghDeploying, Toast.LENGTH_LONG).show()
            val url = runCatching {
                withContext(Dispatchers.IO) { VfxGithubPages.deploy(appContext, folder, slug) }
            }.getOrElse { e ->
                Toast.makeText(context, (e.message ?: "GitHub deploy fail").take(180), Toast.LENGTH_LONG).show()
                null
            }
            if (url != null) {
                domainsTick++
                Toast.makeText(context, L.vfx.studio.ghLive + " " + url, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun vpsAppend(text: String) { vpsLog = (vpsLog + "\n" + text).trim() }

    fun vpsChatSend(rawInput: String) {
        val raw = rawInput.trim()
        if (raw.isBlank()) return
        vpsAppend("You: " + raw)
        val low = raw.lowercase()
        val services = VfxVps.services(appContext)
        val target = services.firstOrNull { low.contains(it.name.lowercase()) }
        val web = services.firstOrNull { it.kind == "web" }
        when {
            low.contains("status") || low.contains("list") -> vpsAppend(VfxVps.statusReport(appContext))
            low.contains("stop all") || low.contains("sab band") || low.contains("sab stop") -> {
                services.forEach { VfxVps.stop(it) }
                vpsTick++
                vpsAppend("Sab services ko stop signal bhej diya.")
            }
            low.contains("start all") || low.contains("sab start") || low.contains("sab chalu") -> {
                services.forEach { VfxVps.start(appContext, it) }
                vpsTick++
                vpsAppend("Sab services start kar di. Upar list me status aur Terminal button se output dikhega.")
            }
            (low.contains("stop") || low.contains("band")) && target != null -> {
                VfxVps.stop(target)
                vpsTick++
                vpsAppend(target.name + " band kar diya.")
            }
            (low.contains("start") || low.contains("chalu") || low.contains("shuru")) && target != null -> {
                VfxVps.start(appContext, target)
                vpsTick++
                vpsAppend(target.name + " start ho gaya.")
            }
            (low.contains("stop") || low.contains("band")) && target == null && web != null && VfxVps.isRunning(web) -> {
                VfxVps.stop(web)
                vpsTick++
                vpsAppend(web.name + " band kar diya.")
            }
            (low.contains("start") || low.contains("chalu")) && target == null && web != null -> {
                VfxVps.start(appContext, web)
                vpsTick++
                vpsAppend(web.name + " start ho gaya. Terminal button se output dekho.")
            }
            low.contains("deploy") && low.contains("github") -> {
                if (web == null) {
                    vpsAppend("Pehle ek Web Server service banao, phir GitHub deploy hoga.")
                } else if (VfxGithubPages.token(appContext).isBlank()) {
                    ghTargetFolder = File(web.folderPath)
                    ghTargetSlug = File(web.folderPath).name
                    ghUserText = VfxGithubPages.username(appContext)
                    ghTokenText = ""
                    showGhSetup = true
                    vpsAppend("GitHub token setup khul gaya hai - token daal ke Save & Deploy karo.")
                } else {
                    vpsAppend("GitHub Pages deploy shuru...")
                    deployToGithub(File(web.folderPath), File(web.folderPath).name)
                }
            }
            low.contains("setup") || low.contains("real vps") || low.contains("asli vps") -> {
                scope.launch {
                    val f = withContext(Dispatchers.IO) { VfxVps.writeSetupScript(appContext) }
                    vpsAppend("Asli VPS setup script taiyar hai: " + f.absolutePath + "\nIse free Ubuntu/Debian VPS (Oracle Cloud Always Free / Hetzner) par chalao - site wahan 24x7 online rahegi, phone band ho tab bhi. Files bhejne ka tarika script ke andar likha hai.")
                }
            }
            low.contains("terminal") || low.contains("connect") -> {
                val entry = services.firstNotNullOfOrNull { VfxVps.runningEntry(it) }
                if (entry != null) {
                    ai.antigem.data.run.RunPanel.show(entry.id)
                    vpsAppend("Terminal khul gaya hai - " + entry.name + " ka live output dikh raha hoga.")
                } else {
                    vpsAppend("Abhi koi service running nahi hai - pehle start karo, phir terminal khulega.")
                }
            }
            low.contains("domain") || low.contains("public") || low.contains("online karo") -> {
                if (web == null) {
                    vpsAppend("Public domain ke liye pehle ek Web Server banao. Web service ko GitHub Pages par deploy karne se domain hamesha online rahega (phone band ho tab bhi).")
                } else {
                    val dom = VfxVps.publicDomain(web)
                    vpsAppend(if (dom.isNotBlank()) "Public domain: " + dom else "Abhi " + web.name + " ka koi public domain nahi hai. Uske card par GitHub Pages dabao - username.github.io wala hamesha-online domain banega. Local link: " + VfxVps.localUrl(web))
                }
            }
            else -> {
                vpsAppend("Soch raha hoon...")
                scope.launch {
                    val ans = runCatching {
                        withContext(Dispatchers.IO) {
                            VfxAiClient.ask(
                                appContext,
                                VfxAiClient.systemPromptFor(VfxMode.CODE) + "\nTum VFX AI VPS assistant ho. VPS status:\n" + VfxVps.statusReport(appContext) + "\nHinglish me short jawab do aur sahi commands batao (status, start/stop, deploy github, setup).",
                                raw, maxTokens = 500, mode = VfxMode.CODE
                            )
                        }
                    }.getOrNull()
                    vpsAppend("VPS AI: " + (ans?.takeIf { it.isNotBlank() } ?: "Abhi jawab nahi de paya (internet/AI key check karo). Ye commands try karo: status, start <naam>, stop all, deploy github, setup."))
                }
            }
        }
    }


    fun generate() {
        val idea = prompt.trim().ifBlank {
            examplesFor(mode).firstOrNull().orEmpty()
        }
        if (idea.isBlank()) {
            status = L.vfx.studio.promptHint
            return
        }
        lastPrompt = idea
        busy = true
        result = null
        playing = false
        scope.launch {
            try {
                val outcome: UiResult = when (mode) {
                    VfxMode.CHAT -> {
                        setStatus("AI brain soch raha hai…")
                        var answer: String? = null
                        if (useOnline) {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    VfxAiClient.ask(appContext, VfxAiClient.systemPromptFor(VfxMode.CHAT), idea, mode = VfxMode.CHAT)
                                }
                            }.onSuccess { answer = it }
                        }
                        val text = answer ?: VfxScriptEngine.chatFallback(idea)
                        val f = VfxFiles.newFile(appContext, "scripts", idea, "txt")
                        withContext(Dispatchers.IO) { f.writeText(text) }
                        UiResult("text", VfxPrompt.title(idea), body = text, file = f)
                    }
                    VfxMode.VIDEO -> {
                        setStatus("Script likh raha hoon…")
                        var scriptText: String? = null
                        if (useOnline) {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    VfxAiClient.ask(appContext, VfxAiClient.systemPromptFor(VfxMode.VIDEO), idea, mode = VfxMode.VIDEO)
                                }
                            }.onSuccess { scriptText = it }
                        }
                        val script = scriptText ?: VfxScriptEngine.videoScript(idea).fullText()
                        val scriptFile = VfxFiles.newFile(appContext, "scripts", idea, "txt")
                        withContext(Dispatchers.IO) { scriptFile.writeText(script) }
                        var aiVideoFile: File? = null
                        if (useOnline) {
                            val target = VfxFiles.newFile(appContext, "video", idea, "mp4")
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    VfxAiVideo.generate(appContext, idea, videoSeconds, target) { msg -> setStatus(msg) }
                                }
                            }.onSuccess { aiVideoFile = it }
                            if (aiVideoFile == null) {
                                setStatus("AI video nahi bana — built-in video bana raha hoon…")
                            }
                        }
                        val readyAiVideo = aiVideoFile
                        if (readyAiVideo != null) {
                            UiResult("video", VfxPrompt.title(idea), body = script, file = readyAiVideo)
                        } else {
                            setStatus("Video render ho raha hai — phone pe hi, thoda time lagega…")
                            val videoFile = VfxFiles.newFile(appContext, "video", idea, "mp4")
                            try {
                                withContext(Dispatchers.IO) {
                                    VfxVideoEngine.render(idea, videoSeconds, videoFile) { _, msg -> setStatus(msg) }
                                }
                                UiResult("video", VfxPrompt.title(idea), body = script, file = videoFile)
                            } catch (e: Exception) {
                                val html = VfxAnimationEngine.html(idea)
                                val htmlFile = VfxFiles.newFile(appContext, "animations", idea, "html")
                                withContext(Dispatchers.IO) { htmlFile.writeText(html) }
                                setStatus("MP4 nahi bana (" + (e.message ?: "encoder error") + ") — live animation file saved hai, wahi chalegi browser me!")
                                UiResult("html", VfxPrompt.title(idea), body = script, html = html, file = htmlFile)
                            }
                        }
                    }
                    VfxMode.MUSIC -> {
                        setStatus("Gaana likh raha hoon…")
                        var aiLyrics: String? = null
                        if (useOnline) {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    VfxAiClient.ask(appContext, VfxAiClient.systemPromptFor(VfxMode.MUSIC), idea, mode = VfxMode.MUSIC)
                                }
                            }.onSuccess { aiLyrics = it }
                        }
                        val songText = aiLyrics ?: VfxScriptEngine.song(idea).fullText()
                        val lyricsFile = VfxFiles.newFile(appContext, "scripts", idea, "txt")
                        withContext(Dispatchers.IO) { lyricsFile.writeText(songText) }
                        setStatus("Music ban raha hai — notes, beat aur dhun taiyaar ho rahi hai…")
                        val musicFile = VfxFiles.newFile(appContext, "music", idea, "wav")
                        withContext(Dispatchers.IO) {
                            VfxMusicEngine.render(idea, musicFile) { p -> setStatus("Music ban raha hai… " + p + "%") }
                        }
                        UiResult("music", VfxPrompt.title(idea), body = songText, file = musicFile)
                    }
                    VfxMode.GAME -> {
                        setStatus("Game design ho raha hai…")
                        var designText: String? = null
                        if (useOnline) {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    VfxAiClient.ask(appContext, VfxAiClient.systemPromptFor(VfxMode.GAME), idea, mode = VfxMode.GAME)
                                }
                            }.onSuccess { designText = it }
                        }
                        val design = VfxScriptEngine.gameDesign(idea)
                        val text = designText ?: design.fullText()
                        val designFile = VfxFiles.newFile(appContext, "scripts", idea, "txt")
                        val html = VfxGameEngine.html(idea)
                        val htmlFile = VfxFiles.newFile(appContext, "games", idea, "html")
                        withContext(Dispatchers.IO) {
                            designFile.writeText(text)
                            htmlFile.writeText(html)
                        }
                        UiResult("html", design.title + " — " + design.genreLabel, body = text, html = html, file = htmlFile)
                    }
                    VfxMode.ANIMATION -> {
                        setStatus("Animation script likh raha hoon…")
                        var scriptText: String? = null
                        if (useOnline) {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    VfxAiClient.ask(appContext, VfxAiClient.systemPromptFor(VfxMode.ANIMATION), idea, mode = VfxMode.ANIMATION)
                                }
                            }.onSuccess { scriptText = it }
                        }
                        val text = scriptText ?: VfxScriptEngine.animationScript(idea)
                        val scriptFile = VfxFiles.newFile(appContext, "scripts", idea, "txt")
                        val html = VfxAnimationEngine.html(idea)
                        val htmlFile = VfxFiles.newFile(appContext, "animations", idea, "html")
                        withContext(Dispatchers.IO) {
                            scriptFile.writeText(text)
                            htmlFile.writeText(html)
                        }
                        UiResult("html", VfxPrompt.title(idea), body = text, html = html, file = htmlFile)
                    }
                    VfxMode.IMAGE -> {
                        setStatus("Image ban rahi hai (free Flux AI)…")
                        val imagePrompt = if (useOnline) {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    VfxAiClient.ask(appContext, VfxAiClient.systemPromptFor(VfxMode.IMAGE), idea, maxTokens = 200, mode = VfxMode.IMAGE)
                                }
                            }.getOrNull() ?: idea
                        } else idea
                        val f = VfxFiles.newFile(appContext, "image", idea, "jpg")
                        withContext(Dispatchers.IO) {
                            VfxImageEngine.generate(imagePrompt, f) { msg -> setStatus(msg) }
                        }
                        UiResult("image", VfxPrompt.title(idea), body = imagePrompt, file = f)
                    }
                    VfxMode.CODE -> {
                        setStatus("Code likh raha hoon…")
                        val lang = VfxCodeEngine.detectLanguage(idea, codeLang)
                        var aiText: String? = null
                        if (useOnline) {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    VfxAiClient.ask(appContext, VfxAiClient.systemPromptFor(VfxMode.CODE), idea + "\n\nLanguage: " + VfxCodeEngine.languageLabel(lang) + ".", maxTokens = 2200, mode = VfxMode.CODE)
                                }
                            }.onSuccess { aiText = cleanCodeText(it) }
                        }
                        val cleaned = aiText?.takeIf { it.isNotBlank() }
                        if (cleaned != null) {
                            val ext = when (lang) {
                                "python" -> "py"; "node" -> "js"; "html" -> "html"; "bash" -> "sh"; "java" -> "java"; "kotlin" -> "kt"; else -> "txt"
                            }
                            val folder = File(VfxFiles.dir(appContext, "code"), VfxFiles.slug(idea)).apply { mkdirs() }
                            val mainFile = File(folder, "main." + ext)
                            withContext(Dispatchers.IO) { mainFile.writeText(cleaned) }
                            UiResult("code", VfxPrompt.title(idea) + " — " + VfxCodeEngine.languageLabel(lang), body = cleaned, file = mainFile, openFile = mainFile)
                        } else {
                            val project = VfxCodeEngine.generate(idea, codeLang)
                            val folder = File(VfxFiles.dir(appContext, "code"), VfxFiles.slug(idea)).apply { mkdirs() }
                            var firstFile: File? = null
                            val bundle = project.bundleText()
                            val bundleFile = File(folder, "ALL_CODE.txt")
                            withContext(Dispatchers.IO) {
                                for (f in project.files) {
                                    val out = File(folder, f.name)
                                    out.writeText(f.content)
                                    if (firstFile == null) firstFile = out
                                }
                                bundleFile.writeText(bundle)
                            }
                            UiResult("code", project.title + " — " + project.languageLabel, body = bundle, file = bundleFile, openFile = firstFile)
                        }
                    }
                    VfxMode.SCRIPT -> {
                        setStatus("Script likh raha hoon…")
                        var text: String? = null
                        if (useOnline) {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    VfxAiClient.ask(appContext, VfxAiClient.systemPromptFor(VfxMode.SCRIPT), idea, mode = VfxMode.SCRIPT)
                                }
                            }.onSuccess { text = it }
                        }
                        val full = text ?: VfxScriptEngine.videoScript(idea).fullText()
                        val f = VfxFiles.newFile(appContext, "scripts", idea, "txt")
                        withContext(Dispatchers.IO) { f.writeText(full) }
                        UiResult("text", VfxPrompt.title(idea), body = full, file = f)
                    }
                }
                result = outcome
                historyTick++
                if (!status.contains("MP4 nahi bana")) {
                    status = L.vfx.studio.done + " ✓  " + outcome.title
                }
            } catch (e: Exception) {
                status = L.vfx.studio.failed + ": " + (e.message ?: e.javaClass.simpleName)
            }
            busy = false
        }
    }

    val packNow = autoPack
    if (packNow != null) {
        Dialog(onDismissRequest = { autoPack = null }) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState())) {
                    Text(L.vfx.studio.autoPost, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    Text(packNow.bestTitle, style = MaterialTheme.typography.titleSmall)
                    Text(L.vfx.studio.autoPostBest + ": " + packNow.bestScore + "/100 · " + packNow.bestTime, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Text(packNow.description, style = MaterialTheme.typography.bodySmall, maxLines = 5)
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = {
                        autoPackFile?.let { VfxAutoPost.shareToYouTube(context, it, packNow.bestTitle, packNow.description) }
                        autoPack = null
                    }, modifier = Modifier.fillMaxWidth()) { Text(L.vfx.studio.uploadYouTube) }
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        autoPackFile?.let { VfxAutoPost.shareToInstagram(context, it, packNow.igCaption) }
                        autoPack = null
                    }, modifier = Modifier.fillMaxWidth()) { Text(L.vfx.studio.uploadInstagram) }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        clipboard.setText(AnnotatedString(VfxAutoPost.packText(packNow)))
                        Toast.makeText(context, L.vfx.studio.copied, Toast.LENGTH_SHORT).show()
                    }, modifier = Modifier.fillMaxWidth()) { Text(L.vfx.studio.copyPack) }
                    TextButton(onClick = { autoPack = null }, modifier = Modifier.fillMaxWidth()) { Text(L.common.close) }
                }
            }
        }
    }

    val domainEntries = remember(domainsTick, showDomains) { if (showDomains) VfxDomains.list(appContext) else emptyList() }
    if (showDomains) {
        Dialog(onDismissRequest = { showDomains = false }) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState())) {
                    Text(L.vfx.studio.myDomains, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(L.vfx.studio.domainsHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    if (domainEntries.isEmpty()) {
                        Text(L.vfx.studio.noCreations, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    for (entry in domainEntries) {
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(entry.slug, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(entry.localLink, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    if (entry.publicDomain.isNotBlank()) entry.publicDomain else L.vfx.studio.noPublicDomain,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (entry.publicDomain.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val main = entry.mainFile
                                    if (main != null) {
                                        TextButton(onClick = {
                                            scope.launch {
                                                val plan = runCatching {
                                                    withContext(Dispatchers.IO) { VfxLiveDeploy.prepare(main, entry.slug) }
                                                }.getOrNull()
                                                if (plan != null) {
                                                    if (ai.antigem.data.preferences.AuthPreferences.remoteShell) {
                                                        Toast.makeText(context, L.vfx.studio.liveKitReady, Toast.LENGTH_LONG).show()
                                                    } else {
                                                        val run = ai.antigem.data.run.RunManager.start(appContext, "Live — " + plan.slug, plan.command, plan.folder.absolutePath)
                                                        ai.antigem.data.run.RunPanel.show(run.id, plan.folder.absolutePath)
                                                        showDomains = false
                                                    }
                                                }
                                            }
                                        }) { Text(L.vfx.studio.liveTermux) }
                                    }
                                    TextButton(onClick = {
                                        clipboard.setText(AnnotatedString(entry.bestLink))
                                        Toast.makeText(context, L.vfx.studio.copied, Toast.LENGTH_SHORT).show()
                                    }) { Text(L.vfx.studio.copy) }
                                    TextButton(onClick = {
                                        editingDomain = entry
                                        editSlugText = entry.slug
                                        editPublicText = entry.publicDomain
                                    }) { Text(L.vfx.studio.editDomain) }
                                    TextButton(onClick = {
                                        if (VfxGithubPages.token(appContext).isBlank()) {
                                            ghTargetFolder = entry.folder
                                            ghTargetSlug = entry.slug
                                            ghUserText = VfxGithubPages.username(appContext)
                                            ghTokenText = ""
                                            showGhSetup = true
                                        } else {
                                            deployToGithub(entry.folder, entry.slug)
                                        }
                                    }) { Text(L.vfx.studio.ghPages) }
                                }
                                val mainForSwitch = entry.mainFile
                                if (mainForSwitch != null) {
                                    Spacer(Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(L.vfx.studio.alwaysOnline, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = VfxLiveDeploy.isAlwaysOnline(appContext, entry.folder.absolutePath),
                                            onCheckedChange = { on ->
                                                scope.launch {
                                                    if (on) {
                                                        val plan = withContext(Dispatchers.IO) { VfxLiveDeploy.prepare(mainForSwitch, entry.slug) }
                                                        VfxLiveDeploy.setAlwaysOnline(appContext, plan.folder.absolutePath, plan.command, plan.slug, true)
                                                    } else {
                                                        VfxLiveDeploy.setAlwaysOnline(appContext, entry.folder.absolutePath, "", "", false)
                                                    }
                                                    domainsTick++
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    TextButton(onClick = { showDomains = false }, modifier = Modifier.fillMaxWidth()) { Text(L.common.close) }
                }
            }
        }
    }
    if (showVps) {
        val vpsServices = remember(vpsTick, showVps) { if (showVps) VfxVps.services(appContext) else emptyList() }
        val vpsRunningCount = vpsServices.count { VfxVps.isRunning(it) }
        Dialog(onDismissRequest = { showVps = false }) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState())) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(L.vfx.studio.myVps, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { vpsTick++ }) { Text(L.vfx.studio.vpsRefresh) }
                    }
                    Text("Ubuntu 24.04 - " + vpsRunningCount + "/" + vpsServices.size + " running - IP " + VfxVps.localIp(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(value = vpsWebTitle, onValueChange = { vpsWebTitle = it }, label = { Text(L.vfx.studio.vpsWebName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        scope.launch {
                            val t = vpsWebTitle.trim().ifBlank { "My Website" }
                            withContext(Dispatchers.IO) { VfxVps.createWebServer(appContext, t, null) }
                            vpsWebTitle = ""
                            vpsTick++
                            vpsAppend(t + " web server ban gaya. Start dabao, phir Terminal se output dekho.")
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(L.vfx.studio.vpsNewWeb) }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = vpsCmdName, onValueChange = { vpsCmdName = it }, label = { Text(L.vfx.studio.vpsCmdName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = vpsCmdText, onValueChange = { vpsCmdText = it }, label = { Text(L.vfx.studio.vpsCmdText) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        scope.launch {
                            val n = vpsCmdName.trim().ifBlank { "Service" }
                            val c = vpsCmdText.trim()
                            if (c.isBlank()) {
                                vpsAppend("Pehle command likho (jaise: python3 bot.py).")
                            } else {
                                withContext(Dispatchers.IO) { VfxVps.createCommand(appContext, n, c) }
                                vpsCmdName = ""
                                vpsCmdText = ""
                                vpsTick++
                                vpsAppend(n + " service ban gayi.")
                            }
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(L.vfx.studio.vpsNewCmd) }
                    Spacer(Modifier.height(12.dp))
                    if (vpsServices.isEmpty()) {
                        Text(L.vfx.studio.vpsEmpty, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    for (svc in vpsServices) {
                        val entry = VfxVps.runningEntry(svc)
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(svc.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        if (entry != null) L.vfx.studio.vpsRunning + " - " + VfxVps.uptimeText(entry.startedAt) else L.vfx.studio.vpsStopped,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (entry != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (svc.kind == "web") {
                                        Text(VfxVps.localUrl(svc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        val dom = VfxVps.publicDomain(svc)
                                        if (dom.isNotBlank()) Text(dom, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (entry != null) {
                                        TextButton(onClick = { VfxVps.stop(svc); vpsTick++ }) { Text(L.vfx.studio.vpsStop) }
                                    } else {
                                        TextButton(onClick = { VfxVps.start(appContext, svc); vpsTick++; vpsAppend(svc.name + " start ho gaya.") }) { Text(L.vfx.studio.vpsStart) }
                                    }
                                    TextButton(onClick = {
                                        val e = VfxVps.runningEntry(svc)
                                        if (e != null) ai.antigem.data.run.RunPanel.show(e.id)
                                        else vpsAppend(svc.name + " running nahi hai - pehle Start karo.")
                                    }) { Text(L.vfx.studio.vpsTerminal) }
                                    if (svc.kind == "web") {
                                        TextButton(onClick = {
                                            if (VfxGithubPages.token(appContext).isBlank()) {
                                                ghTargetFolder = File(svc.folderPath)
                                                ghTargetSlug = File(svc.folderPath).name
                                                ghUserText = VfxGithubPages.username(appContext)
                                                ghTokenText = ""
                                                showGhSetup = true
                                            } else {
                                                vpsAppend("GitHub Pages deploy shuru...")
                                                deployToGithub(File(svc.folderPath), File(svc.folderPath).name)
                                            }
                                        }) { Text(L.vfx.studio.vpsGitHub) }
                                    }
                                    TextButton(onClick = { VfxVps.remove(appContext, svc); vpsTick++ }) { Text(L.vfx.studio.vpsDelete) }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(checked = svc.autoStart, onCheckedChange = { on -> VfxVps.setAutoStart(appContext, svc, on); vpsTick++ })
                                    Text(L.vfx.studio.alwaysOnline, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 8.dp))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(L.vfx.studio.vpsChatTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            if (vpsLog.isBlank()) L.vfx.studio.vpsChatHint else vpsLog,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp).height(170.dp).verticalScroll(rememberScrollState())
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = vpsChat, onValueChange = { vpsChat = it }, label = { Text(L.vfx.studio.vpsChatHint) }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(onClick = { val t = vpsChat; vpsChat = ""; vpsChatSend(t) }) { Text(L.vfx.studio.vpsSend) }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row {
                        TextButton(onClick = { vpsChatSend("status") }) { Text("Status") }
                        TextButton(onClick = { vpsChatSend("start all") }) { Text("Start all") }
                        TextButton(onClick = { vpsChatSend("stop all") }) { Text("Stop all") }
                    }
                    Row {
                        TextButton(onClick = { vpsChatSend("deploy github") }) { Text("GitHub deploy") }
                        TextButton(onClick = { vpsChatSend("setup real vps") }) { Text("Setup script") }
                        TextButton(onClick = { vpsChatSend("terminal connect") }) { Text("Terminal connect") }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(L.vfx.studio.vpsNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { showVps = false }, modifier = Modifier.fillMaxWidth()) { Text(L.common.close) }
                }
            }
        }
    }
    val editingNow = editingDomain
    if (editingNow != null) {
        Dialog(onDismissRequest = { editingDomain = null }) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(L.vfx.studio.editDomain, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = editSlugText, onValueChange = { editSlugText = it },
                        label = { Text(L.vfx.studio.domainName) }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editPublicText, onValueChange = { editPublicText = it },
                        label = { Text(L.vfx.studio.publicDomain) }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = {
                        val renamed = VfxDomains.rename(editingNow.folder, editSlugText)
                        VfxDomains.savePublicDomain(renamed, editPublicText)
                        domainsTick++
                        editingDomain = null
                        Toast.makeText(context, L.vfx.studio.domainSaved, Toast.LENGTH_SHORT).show()
                    }, modifier = Modifier.fillMaxWidth()) { Text(L.vfx.studio.saveDomain) }
                    TextButton(onClick = { editingDomain = null }, modifier = Modifier.fillMaxWidth()) { Text(L.common.close) }
                }
            }
        }
    }

    if (showGhSetup) {
        Dialog(onDismissRequest = { showGhSetup = false }) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState())) {
                    Text(L.vfx.studio.ghPages, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(L.vfx.studio.ghSetupHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = ghUserText, onValueChange = { ghUserText = it },
                        label = { Text(L.vfx.studio.ghUsername) }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = ghTokenText, onValueChange = { ghTokenText = it },
                        label = { Text(L.vfx.studio.ghToken) }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = {
                        VfxGithubPages.save(appContext, ghUserText, ghTokenText)
                        showGhSetup = false
                        val f = ghTargetFolder
                        if (f != null) deployToGithub(f, ghTargetSlug)
                    }, modifier = Modifier.fillMaxWidth()) { Text(L.vfx.studio.ghDeploySave) }
                    TextButton(onClick = { showGhSetup = false }, modifier = Modifier.fillMaxWidth()) { Text(L.common.close) }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.vfx_ai_logo),
                contentDescription = null,
                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(L.vfx.studio.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(L.vfx.studio.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = L.common.close)
            }
        }

        Spacer(Modifier.height(14.dp))

        // Mode chips
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (m in VfxMode.entries) {
                val selected = m == mode
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    onClick = { mode = m }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(modeIcon(m), contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            modeLabel(m),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // AI brain picker
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(L.vfx.studio.aiBrain, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(provider.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        if (brainExpanded) "▲" else "▼",
                        modifier = Modifier.clickable { brainExpanded = !brainExpanded }.padding(8.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Text(L.vfx.studio.onDevice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                if (brainExpanded) {
                    Spacer(Modifier.height(10.dp))
                    for (p in VfxCatalog.providers) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable {
                                providerId = p.id
                                if (p.defaultModel.isNotBlank()) modelText = p.defaultModel
                            }.padding(vertical = 5.dp)
                        ) {
                            RadioButton(selected = providerId == p.id, onClick = {
                                providerId = p.id
                                if (p.defaultModel.isNotBlank()) modelText = p.defaultModel
                            })
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(p.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        when {
                                            p.free -> L.vfx.studio.freeNoKey
                                            p.needsKey -> L.vfx.studio.needsKey
                                            else -> L.vfx.studio.onDevice.split("·")[0].trim()
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(L.vfx.studio.bestFor + ": " + p.bestFor, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (provider.needsKey) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = keyText, onValueChange = { keyText = it },
                            label = { Text(L.vfx.studio.apiKey) }, singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (provider.id == "custom") {
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = endpointText, onValueChange = { endpointText = it },
                                label = { Text(L.vfx.studio.endpoint) }, singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = modelText, onValueChange = { modelText = it },
                        label = { Text(L.vfx.studio.model) }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = mediaModelText, onValueChange = { mediaModelText = it },
                        label = { Text(L.vfx.studio.mediaModel) }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (provider.free) {
                        FreeModelChips(mediaModelText) { mediaModelText = it }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = codeModelText, onValueChange = { codeModelText = it },
                        label = { Text(L.vfx.studio.codeModel) }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (provider.free) {
                        FreeModelChips(codeModelText) { codeModelText = it }
                    }
                    if (provider.models.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (model in provider.models) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (modelText == model) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    onClick = { modelText = model }
                                ) {
                                    Text(
                                        model,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (modelText == model) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = {
                        VfxPrefs.save(appContext, providerId, modelText, keyText, endpointText)
                        VfxPrefs.savePurposeModels(appContext, mediaModelText, codeModelText)
                        Toast.makeText(context, L.vfx.studio.brainSaved, Toast.LENGTH_SHORT).show()
                    }) { Text(L.vfx.studio.saveBrain) }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Prompt
        Text(L.vfx.studio.promptLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = prompt, onValueChange = { prompt = it },
            placeholder = { Text(L.vfx.studio.promptHint) },
            modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 4
        )
        Spacer(Modifier.height(8.dp))
        Text(L.vfx.studio.examples, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (ex in examplesFor(mode)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    onClick = { prompt = ex }
                ) {
                    Text(ex, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (mode == VfxMode.CODE) {
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((id, label) in VfxCodeEngine.languages) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (codeLang == id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        onClick = { codeLang = id }
                    ) {
                        Text(label, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge,
                            color = if (codeLang == id) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (mode == VfxMode.VIDEO) {
            Spacer(Modifier.height(10.dp))
            Text(L.vfx.studio.videoSeconds, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (sec in listOf(3, 5, 8, 10)) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (videoSeconds == sec) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        onClick = { videoSeconds = sec }
                    ) {
                        Text(sec.toString() + "s", modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge,
                            color = if (videoSeconds == sec) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (mode != VfxMode.IMAGE) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = useOnline, onCheckedChange = { useOnline = it })
                Text(L.vfx.studio.useOnlineBrain, style = MaterialTheme.typography.bodyMedium)
            }
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { generate() },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(10.dp))
                Text(L.vfx.studio.creating)
            } else {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(L.vfx.studio.generate, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
        if (status.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        val current = result
        if (current != null) {
            Spacer(Modifier.height(16.dp))
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(current.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    when (current.kind) {
                        "image" -> {
                            val f = current.file
                            if (f != null) {
                                AsyncImage(
                                    model = f, contentDescription = null,
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp).clip(RoundedCornerShape(14.dp))
                                )
                            }
                        }
                        "video" -> {
                            val f = current.file
                            if (f != null) {
                                key(f.absolutePath) {
                                    AndroidView(
                                        factory = { ctx ->
                                            VideoView(ctx).apply {
                                                setVideoURI(Uri.fromFile(f))
                                                setMediaController(MediaController(ctx).apply { setAnchorView(this@apply) })
                                                requestFocus()
                                                setOnPreparedListener { it.isLooping = true; it.start() }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(14.dp))
                                    )
                                }
                            }
                        }
                        "music" -> {
                            val f = current.file
                            if (f != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Button(onClick = {
                                        try {
                                            if (playingPath != f.path) {
                                                player.reset()
                                                player.setDataSource(f.path)
                                                player.prepare()
                                                playingPath = f.path
                                            }
                                            if (playing) { player.pause(); playing = false } else { player.start(); playing = true }
                                        } catch (_: Exception) {
                                            playing = false
                                        }
                                    }) {
                                        Text(if (playing) "❚❚" else "▶", style = MaterialTheme.typography.titleSmall)
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (playing) L.vfx.studio.pause else L.vfx.studio.play)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Icon(Icons.Outlined.MusicNote, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(current.file.name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        "html" -> {
                            key(current.html.hashCode()) {
                                AndroidView(
                                    factory = { ctx ->
                                        WebView(ctx).apply {
                                            settings.javaScriptEnabled = true
                                            settings.domStorageEnabled = true
                                            loadDataWithBaseURL(null, current.html, "text/html", "UTF-8", null)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(340.dp).clip(RoundedCornerShape(14.dp))
                                )
                            }
                        }
                    }
                    if (current.body.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Box(modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                            Text(current.body, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        val copyText = current.body.ifBlank { current.html }
                        if (copyText.isNotBlank()) {
                            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surface, onClick = {
                                clipboard.setText(AnnotatedString(copyText))
                                Toast.makeText(context, L.vfx.studio.copied, Toast.LENGTH_SHORT).show()
                            }) {
                                Row(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(L.vfx.studio.copy, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surface, onClick = {
                            val brief = if (current.kind == "text" && mode == VfxMode.CHAT) {
                                current.body
                            } else if (current.body.isNotBlank()) {
                                current.body + "\n\n---\nOriginal idea: " + lastPrompt + "\n\n" + VfxScriptEngine.codeBrief(lastPrompt)
                            } else {
                                VfxScriptEngine.codeBrief(lastPrompt)
                            }
                            onSendToChat(brief)
                        }) {
                            Row(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(L.vfx.studio.sendToChat, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        val openTarget = current.openFile
                        if (openTarget != null) {
                            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surface, onClick = {
                                onOpenInIde(openTarget)
                            }) {
                                Row(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(L.vfx.studio.openIde, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        val mediaFile = current.file
                        if (mediaFile != null && (current.kind == "video" || current.kind == "image")) {
                            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surface, onClick = {
                                scope.launch {
                                    val pack = withContext(Dispatchers.IO) {
                                        val p = VfxAutoPost.analyze(lastPrompt.ifBlank { current.title }, current.kind, mediaFile)
                                        VfxAutoPost.savePack(mediaFile, p)
                                        p
                                    }
                                    autoPack = pack
                                    autoPackFile = mediaFile
                                }
                            }) {
                                Row(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(L.vfx.studio.autoPost, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        val liveTarget = openTarget?.takeIf { VfxLiveDeploy.isLiveServable(it) }
                        if (liveTarget != null) {
                            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surface, onClick = {
                                scope.launch {
                                    val plan = runCatching {
                                        withContext(Dispatchers.IO) { VfxLiveDeploy.prepare(liveTarget, current.title) }
                                    }.getOrElse {
                                        Toast.makeText(context, it.message ?: "Live kit nahi bana", Toast.LENGTH_LONG).show()
                                        null
                                    }
                                    if (plan != null) {
                                        if (ai.antigem.data.preferences.AuthPreferences.remoteShell) {
                                            Toast.makeText(context, L.vfx.studio.liveKitReady, Toast.LENGTH_LONG).show()
                                        } else {
                                            val run = ai.antigem.data.run.RunManager.start(appContext, "Live — " + plan.slug, plan.command, plan.folder.absolutePath)
                                            ai.antigem.data.run.RunPanel.show(run.id, plan.folder.absolutePath)
                                            Toast.makeText(context, L.vfx.studio.liveStarted, Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }
                            }) {
                                Row(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(L.vfx.studio.liveTermux, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        val file = current.file
                        if (file != null) {
                            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surface, onClick = {
                                runCatching { VfxFiles.share(context, file) }
                            }) {
                                Row(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(L.vfx.studio.share, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surface, onClick = {
                                runCatching { VfxFiles.open(context, file) }
                                    .onFailure { Toast.makeText(context, it.message ?: "No app found", Toast.LENGTH_SHORT).show() }
                            }) {
                                Row(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(L.vfx.studio.preview, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        OutlinedButton(onClick = { showDomains = true }, modifier = Modifier.fillMaxWidth()) {
            Text(L.vfx.studio.myDomains)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = { showVps = true }, modifier = Modifier.fillMaxWidth()) {
            Text(L.vfx.studio.myVps)
        }
        Spacer(Modifier.height(10.dp))
        Text(L.vfx.studio.creations, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        val creations = remember(historyTick) { VfxFiles.list(appContext) }
        if (creations.isEmpty()) {
            Text(L.vfx.studio.noCreations, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            val dateFmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
            for (c in creations) {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { runCatching { VfxFiles.open(context, c.file) } }.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            when (c.kind) {
                                "video" -> Icons.Outlined.Movie
                                "music" -> Icons.Outlined.MusicNote
                                "image" -> Icons.Outlined.Star
                                "html" -> Icons.Outlined.Code
                                "code" -> Icons.Outlined.Code
                                else -> Icons.Outlined.Description
                            },
                            contentDescription = null
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.file.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                c.label + " · " + formatSize(c.file.length()) + " · " + dateFmt.format(Date(c.file.lastModified())),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { runCatching { VfxFiles.share(context, c.file) } }) {
                            Icon(Icons.Outlined.Share, contentDescription = L.vfx.studio.share)
                        }
                        IconButton(onClick = {
                            runCatching { c.file.delete() }
                            if (playingPath == c.file.path) { runCatching { player.stop() }; playing = false; playingPath = null }
                            if (result?.file?.path == c.file.path) result = null
                            historyTick++
                        }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun FreeModelChips(current: String, onPick: (String) -> Unit) {
    Spacer(Modifier.height(6.dp))
    Text(L.vfx.studio.freeNoKey, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(4.dp))
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (model in listOf("openai-fast", "openai-large", "openai")) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (current == model) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                onClick = { onPick(model) }
            ) {
                Text(
                    model,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (current == model) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private fun cleanCodeText(text: String): String {
    var t = text.trim()
    if (t.startsWith("```")) {
        val nl = t.indexOf('\n')
        if (nl >= 0) t = t.substring(nl + 1)
        val trimmed = t.trimEnd()
        if (trimmed.endsWith("```")) t = trimmed.removeSuffix("```")
    }
    return t.trim()
}

private fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> bytes.toString() + " B"
    bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}
