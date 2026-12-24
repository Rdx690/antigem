package ai.antigem.data.vfx

import kotlin.random.Random

data class VfxScene(
    val time: String,
    val heading: String,
    val visual: String,
    val camera: String,
    val dialogue: String,
    val effects: String,
    val sound: String
)

data class VfxVideoScript(
    val title: String,
    val theme: VfxTheme,
    val flavour: String,
    val scenes: List<VfxScene>,
    val renderNotes: String
) {
    fun fullText(): String = buildString {
        appendLine("# " + title)
        appendLine()
        appendLine("Theme: " + theme.label + " · Mood word: " + flavour)
        appendLine("Format: ${scenes.size} scenes · about ${scenes.size * 6} seconds · 16:9 for YouTube/shorts poster (also exported 480p here)")
        appendLine()
        for ((i, s) in scenes.withIndex()) {
            appendLine("## Scene " + (i + 1) + " — " + s.time + " · " + s.heading)
            appendLine("Visual: " + s.visual)
            appendLine("Camera: " + s.camera)
            if (s.dialogue.isNotBlank()) appendLine("Dialogue / VO: \"" + s.dialogue + "\"")
            appendLine("VFX: " + s.effects)
            appendLine("Sound: " + s.sound)
            appendLine()
        }
        appendLine("## Render notes")
        appendLine(renderNotes)
        appendLine()
        appendLine("Made with VFX AI Studio. Tip: tap \"Send to AI chat\" and your coding agent can turn a scene into a full animated web film / game / app project.")
    }
}

data class VfxSong(
    val title: String,
    val genre: String,
    val theme: VfxTheme,
    val chordsLine: String,
    val lyrics: String
) {
    fun fullText(): String = buildString {
        appendLine("# " + title)
        appendLine()
        appendLine("Genre: " + genre + " · Theme: " + theme.label)
        appendLine("Chords: " + chordsLine)
        appendLine()
        appendLine(lyrics.trim())
        appendLine()
        appendLine("— The audio track with this song is saved next to these lyrics (Music mode). Play it in the studio or share it anywhere.")
    }
}

data class VfxGameDesign(
    val title: String,
    val genreId: String,
    val genreLabel: String,
    val howToPlay: List<String>,
    val features: List<String>
) {
    fun fullText(): String = buildString {
        appendLine("# " + title + " — " + genreLabel)
        appendLine()
        appendLine("## How to play")
        for (line in howToPlay) appendLine("- " + line)
        appendLine()
        appendLine("## Inside the game")
        for (line in features) appendLine("- " + line)
        appendLine()
        appendLine("The playable file is saved with this design. Preview it in the studio, share the HTML file, or tap \"Send to AI chat\" to grow it into a full project (levels, sounds, save data) with your coding agent.")
    }
}

/**
 * The built-in writer: a full production script, song lyrics, game design, animation timeline and
 * agent-ready code brief from one prompt — offline, instantly, in Hindi-flavoured English when the
 * prompt is Hinglish. When an online AI brain is chosen the studio asks it first and only falls
 * back to this engine when the network or key is unavailable.
 */
object VfxScriptEngine {

    private fun pick(prompt: String, bank: List<String>): String {
        val rnd = Random(VfxPrompt.seed(prompt))
        return bank[rnd.nextInt(bank.size)]
    }

    // ---------------------------------------------------------------- video

    fun videoScript(prompt: String): VfxVideoScript {
        val theme = VfxPrompt.theme(prompt)
        val title = VfxPrompt.title(prompt)
        val flavour = VfxPrompt.flavourWord(prompt)
        val (world, hero, magic, climax) = when (theme) {
            VfxTheme.RAIN -> Quad(
                "a city street after-dark, neon signs melting into puddles",
                "a lone figure under a glowing umbrella, rain turning to light threads around them",
                "each raindrop bursts into tiny golden sparkles on the ground",
                "the whole sky clears in one shining sweep and a rainbow of light cuts across"
            )
            VfxTheme.FIRE -> Quad(
                "a dark volcanic plain, embers drifting like slow snow",
                "a phoenix of pure flame rising from the cracked ground",
                "the phoenix shakes a rain of sparks over the valley",
                "a ring of fire blooms outward and lights the entire sky orange-gold"
            )
            VfxTheme.GALAXY -> Quad(
                "deep space, a purple nebula breathing over a silent planet",
                "a tiny ship riding a comet trail of stardust toward a bright star",
                "the ship dips through the nebula and comes out wrapped in light",
                "a supernova bloom fills the screen, then settles into a calm starfield with the title"
            )
            VfxTheme.OCEAN -> Quad(
                "underwater light rays falling through deep blue water",
                "a glowing turtle gliding over a coral city of light",
                "a swirl of bubbles rises and turns into a spiral of pearls",
                "the surface breaks open and sunlight floods the whole ocean gold"
            )
            VfxTheme.NEON -> Quad(
                "a synthwave grid city under a giant chrome sun",
                "a neon runner racing a light-cycle across the grid",
                "the runner jumps a canyon of light and leaves a ribbon of pink and cyan",
                "the whole grid ignites like a circuit board and the skyline pulses to the beat"
            )
            VfxTheme.NATURE -> Quad(
                "a misty green valley at sunrise, petals floating on the breeze",
                "a deer of light stepping out of the morning mist",
                "flowers open in a wave wherever the deer passes",
                "a bloom-burst of petals rises into the sky and rains colour down"
            )
            VfxTheme.GOLD -> Quad(
                "a grand celebration stage showered in golden light",
                "a fountain of sparks erupting like a festival firework tree",
                "golden confetti spirals down around the title in slow motion",
                "one giant diamond sparkle fills the screen, then opens into the title card"
            )
            VfxTheme.DARK -> Quad(
                "a fog-drowned graveyard under a pale moon",
                "a lantern swinging in the mist, its light bending around shadows",
                "the fog splits into two walls of mist revealing a stairway of light",
                "thousands of tiny lights rise from the fog like freed fireflies"
            )
            VfxTheme.LOVE -> Quad(
                "a soft pink-purple sky over a quiet rooftop garden",
                "two silhouettes under a canopy of string lights, hearts rising like bubbles",
                "a shower of glowing hearts drifts up and merges into one bright heart",
                "the merged heart bursts into sparkles that spell the title"
            )
            VfxTheme.AURORA -> Quad(
                "a silent arctic lake under a dancing aurora sky",
                "ribbons of green and violet light folding over the mountains",
                "the aurora's reflection shatters into glittering light on the water",
                "the whole sky opens into a slow, breathing wave of colour behind the title"
            )
        }
        val openLine = pick(prompt, listOf(
            "Some things you feel first, and only understand later.",
            "Yeh kahani wahan se shuru hoti hai, jahan har raat ek naya magic chhupaa hota hai.",
            "Har scene ke peeche ek chhota sa jadoo chhupa hai — bas dekhna aana chahiye."
        ))
        val endLine = pick(prompt, listOf(
            "And that is how the night learned to glow.",
            "Aur usi raat se, $flavour ne chamakna seekh liya.".replace("\$flavour", flavour),
            "Magic ends. The feeling stays."
        ))
        val scenes = listOf(
            VfxScene("0–3s", "Opening — the world wakes", "Slow reveal of " + world + ", title \"" + title + "\" fades in letter by letter.",
                "Drone push-in, very slow, slight handheld breathing", "", "Colour grade: " + theme.label + " palette; light fog/haze cards; film grain 10%",
                "Soft wind/room tone, one deep cinematic boom at 2.5s"),
            VfxScene("3–9s", "The hero moment", " enters frame: " + hero + ".",
                "Orbit 180° around the subject, easing out", "", "Volumetric light shafts; particles matched to theme: " + theme.label,
                "Music theme enters, strings/pad swell"),
            VfxScene("9–15s", "The magic turn", hero.replaceFirstChar { it.uppercase() } + " — " + magic + ".",
                "Dolly-zoom (vertigo) on the magic beat, then whip-pan to detail", "$openLine",
                "Sparkle/flare pass on the beat; subtle chromatic aberration on highlights",
                "Beat drop / riser into the magic moment"),
            VfxScene("15–21s", "Climax", "Everything peaks: " + climax + ".",
                "Fast crane up and away, ending high and wide", "", "Full particle bloom; light bloom threshold low; slow-motion 48fps ramp on the peak frame",
                "Full music + whoosh on the bloom"),
            VfxScene("21–24s", "Title card / outro", "The light settles; \"" + title + "\" holds centre screen over the fading glow.",
                "Locked-off, gentle breathing zoom 100% → 103%", endLine,
                "Fade glow to 40%; leave a soft vignette; end on a clean logo-safe frame",
                "Music resolves to a warm major chord, reverb tail out")
        )
        val renderNotes = when (theme) {
            VfxTheme.RAIN -> "Rain streaks 120 drops/frame, puddle sparkle bursts on ground hits; grade cold blue → warm gold at climax. Export: H.264, 24fps, loudness −14 LUFS."
            VfxTheme.FIRE -> "Ember particles rising with turbulence, heat-glow bloom on highlights only; grade black-teal → orange. Export: H.264, 24fps."
            VfxTheme.GALAXY -> "Starfield parallax (3 layers), twinkle by sine phase, one comet streak; grade deep-violet. Export: H.264, 24fps."
            VfxTheme.OCEAN -> "God-ray cones from surface, sine wave layers at frame bottom, rising bubbles; grade deep blue → sun gold. Export: H.264, 24fps."
            VfxTheme.NEON -> "Perspective grid, gradient sun, glow pass (duplicate layer, screen blend); grade magenta/cyan. Export: H.264, 24fps."
            VfxTheme.GOLD -> "Confetti + 4-point sparkles, gold glints on every beat; grade warm white/gold. Export: H.264, 24fps."
            VfxTheme.DARK -> "Drifting fog ellipses at 20% alpha, pale moon glow, vignette heavy; grade desaturated blue-grey. Export: H.264, 24fps."
            VfxTheme.LOVE -> "Heart sprites rising on sine paths, pink bokeh; grade rose/violet. Export: H.264, 24fps."
            VfxTheme.NATURE -> "Petal/leaf sprites with rotation, god-ray through trees; grade fresh green/gold. Export: H.264, 24fps."
            VfxTheme.AURORA -> "Layered translucent sine ribbons, reflection shimmer; grade emerald/violet on near-black. Export: H.264, 24fps."
        }
        return VfxVideoScript(title, theme, flavour, scenes, renderNotes)
    }

    private data class Quad(val world: String, val hero: String, val magic: String, val climax: String)

    // ---------------------------------------------------------------- song

    /** Genre profile shared with the music synth: id, display name, bpm and chord display. */
    fun genreOf(prompt: String): Triple<String, String, Int> {
        val p = prompt.lowercase()
        fun has(vararg w: String) = w.any { it in p }
        return when {
            has("lofi", "lo-fi", "chill", "relax", "coffee", "rainy night lofi") -> Triple("lofi", "Lofi / Chill", 76)
            has("sad", "bewafa", "breakup", "rona", "dukh", "heartbreak", "alone", "akela") -> Triple("sad", "Sad / Emotional", 72)
            has("bhajan", "devotional", "bhakti", "mandir", "pooja", "aarti", "shiv", "krishna", "ram", "god") -> Triple("devotional", "Devotional", 84)
            has("party", "dance", "dj", "club", "bhangra", "wedding", "shaadi dance") -> Triple("party", "Party / Dance", 118)
            has("rap", "hiphop", "hip-hop") -> Triple("rap", "Hip-Hop / Rap", 92)
            has("rock", "guitar rock", "metal") -> Triple("rock", "Rock", 124)
            has("electronic", "edm", "techno", "synthwave") -> Triple("electronic", "Electronic", 122)
            has("pyaar", "love", "romantic", "romance", "ishq", "mohabbat", "dil") -> Triple("romantic", "Romantic", 88)
            else -> Triple("pop", "Pop", 100)
        }
    }

    fun chordsLine(genreId: String): String = when (genreId) {
        "lofi" -> "F maj7 – E7 – A minor7 – D minor7 (jazzy lofi loop)"
        "sad" -> "A minor – F – C – G (slow emotional)"
        "devotional" -> "D – G – A – D (bhajan feel, harmonium-style)"
        "party" -> "C – G – A minor – F (four-on-the-floor)"
        "rap" -> "D minor – D minor – B♭ – C (dark bounce)"
        "rock" -> "E – G – A – B (power chords)"
        "electronic" -> "A minor – F – C – G (synthwave)"
        "romantic" -> "C – A minor – F – G (soft romantic)"
        else -> "C – G – A minor – F (classic pop)"
    }

    fun song(prompt: String): VfxSong {
        val theme = VfxPrompt.theme(prompt)
        val title = VfxPrompt.title(prompt)
        val flavour = VfxPrompt.flavourWord(prompt)
        val (genreId, genreLabel, _) = genreOf(prompt)
        val rnd = Random(VfxPrompt.seed(prompt))

        val imagery = when (theme) {
            VfxTheme.RAIN -> listOf(
                "Baarish ki boondein jaise dil pe girti hain",
                "Bheegi hui sadkon pe teri yaadein chalti hain",
                "Har boond mein ek kahani, har pal mein ek naya rang"
            )
            VfxTheme.FIRE -> listOf(
                "Seene mein aag hai, aankhon mein sitare",
                "Jab dil jalta hai, toh raasta bhi roshan hota hai",
                "Angaare seedi ban jaate hain manzil jaane ke liye"
            )
            VfxTheme.GALAXY -> listOf(
                "Taaron ke beech kahin kho gaya hai mera dil",
                "Chaand ki roshni mein tera chehra chamkta hai",
                "Aakash jitna bada hai ye pyaar mera"
            )
            VfxTheme.OCEAN -> listOf(
                "Lehron ke saath behta hai mera har khwaab",
                "Samundar ki gehraai mein chhupa hai mera sukoon",
                "Har leher tera naam lekar kinare se takraati hai"
            )
            VfxTheme.NEON -> listOf(
                "Neon lights mein chamakta hai mera sheher",
                "Raton ko jaagte hain khwaab humare",
                "Digital duniya mein bhi dil wahi purana hai"
            )
            VfxTheme.NATURE -> listOf(
                "Phoolon ki khushboo mein tera ehsaas hai",
                "Hawa ke jhonke mein teri hansi goonjti hai",
                "Pedon ki chaaon mein baita hoon teri yaad liye"
            )
            VfxTheme.GOLD -> listOf(
                "Sunehri dhoop mein chamakta hai har pal",
                "Tere saath har din ek jashn jaisa hai",
                "Chamakta sitara hai tu meri raat ka"
            )
            VfxTheme.DARK -> listOf(
                "Andhere mein bhi ek diye ki aas hai",
                "Raat kitni bhi lambi ho, subah aati hai",
                "Tootey hue dil se hi roshni nikalti hai"
            )
            VfxTheme.LOVE -> listOf(
                "Teri muskurahat pe dil fida hai mera",
                "Har pal tujhe soch ke din guzarta hai",
                "Pyaar mein dooba hai ye dil bechaara"
            )
            VfxTheme.AURORA -> listOf(
                "Aasmaan mein rangon ka jadoo chhaya hai",
                "Umeedein roshan hain jaise aurora ki lehrein",
                "Har andheri raat ke baad rang aata hai"
            )
        }
        fun img(offset: Int): String = imagery[(rnd.nextInt(imagery.size) + offset).mod(imagery.size)]
        val hook = when (genreId) {
            "devotional" -> "Om namah, mann mein shanti hai,\nTeri bhakti me mili bandagi hai,\nHar saans mein tera hi naam hai,\n" + flavour + " ke saath mera har kaam hai."
            "party" -> "Nacho nacho sare, mood hai full party,\n" + flavour + " wala feel, scene hai bilkul hearty,\nLights chamkein, beat chale zor se,\nAaj raat ka scene set hai pure flow se!"
            "sad" -> "Toot gaya dil, reh gayi tanhai,\nYaadon ke saaye mein guzri ye raat,\n" + flavour + " ka dard ab sehna nahi,\nAansu chhupake muskurana pada."
            "rap" -> "Flow mera tez, beat pe main raaj,\nMehnat ka phal hai, aaj mera taaj,\n" + flavour + " wali story, sun le tu aaj,\nDuniya ko dikha dunga apna andaaz."
            else -> img(0) + ",\n" + img(1) + ",\n" + title + " — yehi hai mera gaana,\n" + flavour + " ke rangon mein dooba ye zamaana."
        }
        val lyrics = """
[Intro — spoken, soft]
$flavour… ye kahani teri aur meri hai.

[Verse 1]
${img(1)}
Dil ki har dhadkan mein tera naam goonjta hai,
Jo baat labon par kabhi aayi nahi,
Wo ankhon se har raat keh jaati hai.

[Pre-Chorus]
Thodi si hawa, thoda sa junoon,
Mil jaaye jo tu, mil jaaye sukoon.

[Chorus]
$hook

[Verse 2]
${img(2)}
Rahon mein kaante ho ya phool khilein,
Tera saath ho toh har manzil mile.
Waqt badal jaaye, duniya badal jaaye,
Par ye dil tere liye hi dhadke.

[Bridge — slow]
Jab raat akele ho, aur khamoshi ho,
Teri yaad ki chaandni saath hoti hai.

[Final Chorus]
$hook

[Outro]
$flavour… aur ek nayi subah ka waada.
"""
        return VfxSong(title, genreLabel, theme, chordsLine(genreId), lyrics)
    }

    // ---------------------------------------------------------------- game / animation / code

    fun gameDesign(prompt: String): VfxGameDesign {
        val title = VfxPrompt.title(prompt)
        val flavour = VfxPrompt.flavourWord(prompt)
        val genreId = VfxGameEngine.detect(prompt)
        val (label, how, features) = when (genreId) {
            "snake" -> Triple(
                "Snake",
                listOf("Arrow keys / WASD or swipe buttons se saanp ko ghumao", "Khana khao, score badhao, speed har level pe badhegi", "Deewar ya apne shareer se takrao toh game over"),
                listOf("Smooth grid movement with a glowing \"$flavour\" theme", "High-score saved on the phone", "Pause button and instant restart")
            )
            "shooter" -> Triple(
                "Space Shooter",
                listOf("Left/right arrows ya drag karke ship ghumao", "Space / auto-fire se goli chalao, dushmanon ko girao", "3 lives hain — poore khatam hue toh game over"),
                listOf("Particle explosions on every hit", "Enemies get faster every wave", "Touch controls for phones, keyboard for PC")
            )
            "memory" -> Triple(
                "Memory Match",
                listOf("Cards pe tap karke do ek-jaise symbols dhoondho", "Kam moves mein saare pairs milaao, timer chalega", "Saare pairs milte hi jeet — rating milegi"),
                listOf("Shuffle every new game", "Best score saved", "Gentle flip animations")
            )
            else -> Triple(
                "Endless Runner",
                listOf("Space / tap karein toh hero jump karega", "Rukavaton se bacho, taare/stars collect karo (+10)", "Speed har second badhegi — kitni der survive karte ho?"),
                listOf("One-button controls: perfect on phone and PC", "Day-by-day speed ramp and "+ "best score saved", "Theme-colour world from your prompt: $flavour")
            )
        }
        return VfxGameDesign(title, genreId, label, how, features)
    }

    fun animationScript(prompt: String): String {
        val theme = VfxPrompt.theme(prompt)
        val title = VfxPrompt.title(prompt)
        val flavour = VfxPrompt.flavourWord(prompt)
        return """
# Animation — $title
Theme: ${theme.label} · Mood word: $flavour

## Timeline
- 0.0s  Fade in: title rises from below with a soft ease-out, background glow blooms.
- 0.5s  Particles enter by theme (${theme.label}): slow drift + twinkle, depth layers (far small, near big).
- 1.5s  A hero particle burst at centre — the "magic moment" — ring expands and fades.
- 3.0s  Gentle camera breathe: whole scene scales 100% → 104% and back (infinite, 6s loop).
- 4.0s  Subtitle word "$flavour" types in under the title, letter by letter with a caret blink.
- Loop  Seamless: particles wrap edges; glow pulses between 70%–100% alpha on a 3s sine.

## Layers (back → front)
1. Vertical gradient sky (${theme.label} palette)
2. Far particles (60, alpha 0.35)
3. Glow orbs (5, radial gradient, screen blend)
4. Near particles (40, alpha 0.9, slight motion blur by drawing a short trail)
5. Title + subtitle (DOM overlay, CSS keyframes — editable in the HTML file)

## Motion rules
- Easing: ease-out cubic for entrances, sine for breathing/pulsing.
- Nothing moves faster than 240px/s — calm, premium feel.
- Tap anywhere replays the intro; a Replay button sits bottom-right in the saved HTML.

The playable animation file is saved next to this script — preview it right here in the studio.
""".trimIndent()
    }

    /**
     * The brief handed to a coding agent (Antigravity / Claude Code / Codex / OpenCode / DSH) so it
     * builds the REAL full project — this is the studio's "best working method": VFX writes the
     * plan, the agent writes and runs the code in the IDE/terminal, you preview in the browser.
     */
    fun codeBrief(prompt: String): String {
        val title = VfxPrompt.title(prompt)
        val theme = VfxPrompt.theme(prompt)
        val flavour = VfxPrompt.flavourWord(prompt)
        return """
Build this for me completely, run it, and show me the preview:

# $title
User idea (in their words): "$prompt"

## What to build
- A complete, working project for: $flavour (theme: ${theme.label})
- Work out the right form yourself (web app / game / animation / tool) and pick a simple, reliable stack that runs on this phone.
- Everything must work with one tap: no missing files, no broken imports, no placeholder buttons.

## Must include
1. The full experience from the idea above, polished UI (smooth animations, good spacing, readable on a phone screen).
2. Touch + keyboard/mouse controls where relevant.
3. Score/progress/state saved so reopening keeps it.
4. A short README in the project: what it is, how to run it, how to customise (colours/text).

## How to deliver
- Create the files in a new folder named from the title, run the project, and open the preview.
- Then summarise: what you built, how to use it, and 3 ideas to extend it next.

Start now — plan briefly, then build the whole thing.
""".trimIndent()
    }

    /** Guidance shown when CHAT mode has no online brain: exactly how to get a real answer in one tap. */
    fun chatFallback(prompt: String): String =
        """
You asked: $prompt

The VFX AI brain is not connected right now (no API key set, or offline). Do this — it takes 10 seconds:

1. Pick a brain above: "Auto" / Pollinations Free needs no key at all. Or paste your own key (OpenRouter / Groq / Gemini / DeepSeek / OpenAI) — the key stays only on this phone.
2. Or tap "Send to AI chat" below: your coding agent (Antigravity, Claude Code, Codex, OpenCode, DeepSeek Harness or the on-device model) will answer and can also BUILD it for you in the IDE.

${codeBrief(prompt)}
""".trimIndent()
}
