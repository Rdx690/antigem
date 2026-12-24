package ai.antigem.data.vfx

import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

data class VfxMusicResult(
    val file: File,
    val genreLabel: String,
    val bpm: Int,
    val chordsLine: String,
    val seconds: Double
)

/**
 * The on-device music composer: chords, bass, melody, kick/hat/snare — rendered to a real WAV file
 * from the prompt alone (works offline, no key, same prompt = same song). The style follows the
 * words: lofi, sad, party, devotional, rap, rock, electronic, romantic or pop.
 */
object VfxMusicEngine {

    private data class Profile(
        val bpm: Int,
        val chordsMidi: List<Int>,      // chord roots, one per bar, repeating
        val minor: Boolean,              // scale flavour for the melody
        val kickEveryBeat: Boolean,
        val snare: Boolean,
        val leadGain: Float,
        val padGain: Float
    )

    private fun profileFor(prompt: String): Pair<String, Profile> {
        val (id, _, bpm) = VfxScriptEngine.genreOf(prompt)
        val profile = when (id) {
            "lofi" -> Profile(bpm, listOf(41, 40, 45, 38), minor = true, kickEveryBeat = false, snare = true, leadGain = 0.13f, padGain = 0.10f)
            "sad" -> Profile(bpm, listOf(45, 41, 36, 43), minor = true, kickEveryBeat = false, snare = false, leadGain = 0.16f, padGain = 0.12f)
            "devotional" -> Profile(bpm, listOf(38, 43, 45, 38), minor = false, kickEveryBeat = false, snare = false, leadGain = 0.15f, padGain = 0.14f)
            "party" -> Profile(bpm, listOf(36, 43, 45, 41), minor = true, kickEveryBeat = true, snare = true, leadGain = 0.15f, padGain = 0.10f)
            "rap" -> Profile(bpm, listOf(38, 38, 34, 36), minor = true, kickEveryBeat = false, snare = true, leadGain = 0.12f, padGain = 0.13f)
            "rock" -> Profile(bpm, listOf(40, 43, 45, 47), minor = true, kickEveryBeat = true, snare = true, leadGain = 0.17f, padGain = 0.08f)
            "electronic" -> Profile(bpm, listOf(45, 41, 36, 43), minor = true, kickEveryBeat = true, snare = true, leadGain = 0.16f, padGain = 0.09f)
            "romantic" -> Profile(bpm, listOf(36, 45, 41, 43), minor = false, kickEveryBeat = false, snare = false, leadGain = 0.15f, padGain = 0.13f)
            else -> Profile(bpm, listOf(36, 43, 45, 41), minor = false, kickEveryBeat = false, snare = true, leadGain = 0.15f, padGain = 0.11f)
        }
        return id to profile
    }

    private fun freq(midi: Int): Double = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)

    // major [0,2,4,5,7,9,11], natural minor [0,2,3,5,7,8,10] — two octaves for the melody walk
    private fun scaleSteps(minor: Boolean): IntArray =
        if (minor) intArrayOf(0, 2, 3, 5, 7, 8, 10, 12, 14, 15, 17, 19, 22, 24)
        else intArrayOf(0, 2, 4, 5, 7, 9, 11, 12, 14, 16, 17, 19, 21, 23)

    /**
     * Renders [bars] bars to [outFile] (16-bit PCM WAV, 22050 Hz mono). [onProgress] gets 0..100.
     * Structure: quiet intro bar, then the loop — the same progression the lyrics are written over.
     */
    fun render(prompt: String, outFile: File, bars: Int = 8, onProgress: (Int) -> Unit = {}): VfxMusicResult {
        val (genreId, profile) = profileFor(prompt)
        val bpm = profile.bpm
        val sampleRate = 22050
        val beatSec = 60.0 / bpm
        val totalSec = bars * 4 * beatSec
        val totalSamples = (totalSec * sampleRate).toInt()
        val samples = FloatArray(totalSamples)

        val rnd = Random(VfxPrompt.seed(prompt) * 31 + 7)
        val steps = scaleSteps(profile.minor)
        val eighthsPerBar = 8
        val totalEighths = bars * eighthsPerBar
        // melody: a seeded random walk on the scale over the current chord root, with rests
        val melodyMidi = IntArray(totalEighths) { -1 }
        var degree = 7
        val chordBaseMidi = 57 // A3 area; notes are snapped relative to each bar's chord below
        for (i in 0 until totalEighths) {
            if (i % 8 == 0 && i > 0) degree = (degree + rnd.nextInt(-3, 4)).coerceIn(2, steps.size - 3)
            if (rnd.nextFloat() < 0.72f) {
                val chordRoot = profile.chordsMidi[(i / 8) % profile.chordsMidi.size]
                val offset = (chordRoot - 36) // keep the melody near the chord colour
                melodyMidi[i] = chordBaseMidi + steps[degree] - 12 + (offset % 12)
                degree = (degree + rnd.nextInt(-2, 3)).coerceIn(0, steps.size - 1)
            }
        }
        val noteLen = (beatSec / 2 * sampleRate).toInt() // eighth notes

        val noiseRnd = Random(VfxPrompt.seed(prompt) * 977 + 13)
        var lastBar = -1
        for (s in 0 until totalSamples) {
            val tSec = s.toDouble() / sampleRate
            val beatFloat = tSec / beatSec
            val bar = (beatFloat / 4).toInt().coerceAtMost(bars - 1)
            val beatInBar = ((beatFloat % 4.0) + 4.0) % 4.0
            if (bar != lastBar) {
                lastBar = bar
                onProgress((bar * 100) / bars)
            }
            val rootMidi = profile.chordsMidi[bar % profile.chordsMidi.size]
            val introFade = (tSec / (beatSec * 2)).coerceIn(0.0, 1.0).toFloat() // first 2 beats fade in
            val outroFade = (((totalSec - tSec) / (beatSec * 2)).coerceIn(0.0, 1.0)).toFloat()
            val master = introFade * outroFade

            var v = 0.0
            // pad: triad (root, third, fifth) as soft sines, slow bar envelope
            val third = if (profile.minor) 3 else 4
            val barPhase = (beatInBar / 4.0)
            val padEnv = sin(PI * barPhase).coerceAtLeast(0.12) * 0.9 + 0.1
            v += profile.padGain * padEnv * (
                sin(2 * PI * freq(rootMidi + 12) * tSec) +
                    sin(2 * PI * freq(rootMidi + 12 + third) * tSec) +
                    sin(2 * PI * freq(rootMidi + 19) * tSec)
                ) / 3.0
            // bass: chord root on every beat, short pluck envelope
            val beatPhase = beatInBar % 1.0
            val bassEnv = exp(-beatPhase * 4.0)
            v += 0.24 * bassEnv * sin(2 * PI * freq(rootMidi) * tSec)
            // lead melody (eighth-note grid)
            val stepIdx = (tSec / (beatSec / 2)).toInt().coerceIn(0, totalEighths - 1)
            val midi = melodyMidi[stepIdx]
            if (midi > 0) {
                val inNote = (s - stepIdx * noteLen).coerceAtLeast(0)
                val nPhase = inNote.toDouble() / noteLen.coerceAtLeast(1)
                val env = exp(-nPhase * 2.2) * (if (nPhase < 0.08) (nPhase / 0.08) else 1.0)
                val f = freq(midi)
                v += profile.leadGain * env * (sin(2 * PI * f * tSec) + 0.35 * sin(4 * PI * f * tSec))
            }
            // kick: pitch-dropping sine thump
            val kickActive = profile.kickEveryBeat || beatInBar.toInt() == 0 || beatInBar.toInt() == 2
            if (kickActive) {
                val kp = beatPhase * beatSec
                if (kp < 0.16) {
                    val kf = 45.0 + 95.0 * exp(-kp * 30.0)
                    v += 0.5 * exp(-kp * 22.0) * sin(2 * PI * kf * kp)
                }
            }
            // snare on beats 2 & 4 (0-indexed 1 & 3), hats on off-beat eighths
            val eighthPhase = (beatInBar * 2) % 1.0
            if (profile.snare && (beatInBar.toInt() == 1 || beatInBar.toInt() == 3)) {
                val sp = beatPhase * beatSec
                if (sp < 0.14) v += 0.22 * exp(-sp * 26.0) * (noiseRnd.nextFloat() * 2f - 1f)
            }
            if (eighthPhase > 0.5) {
                val hp = (eighthPhase - 0.5) * beatSec / 2
                if (hp < 0.05) v += 0.07 * exp(-hp * 60.0) * (noiseRnd.nextFloat() * 2f - 1f)
            }
            samples[s] = (tanh(v * master * 1.4) * 0.85).toFloat()
        }
        onProgress(100)

        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { out ->
            val dataBytes = samples.size * 2
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray(Charsets.US_ASCII))
            header.putInt(36 + dataBytes)
            header.put("WAVE".toByteArray(Charsets.US_ASCII))
            header.put("fmt ".toByteArray(Charsets.US_ASCII))
            header.putInt(16)
            header.putShort(1) // PCM
            header.putShort(1) // mono
            header.putInt(sampleRate)
            header.putInt(sampleRate * 2)
            header.putShort(2)
            header.putShort(16)
            header.put("data".toByteArray(Charsets.US_ASCII))
            header.putInt(dataBytes)
            out.write(header.array())
            val chunk = ByteBuffer.allocate(8192).order(ByteOrder.LITTLE_ENDIAN)
            for (sample in samples) {
                val clamped = (sample * 32767f).toInt().coerceIn(-32768, 32767)
                chunk.putShort(clamped.toShort())
                if (!chunk.hasRemaining()) {
                    chunk.flip()
                    out.write(chunk.array(), 0, chunk.remaining())
                    chunk.clear()
                }
            }
            if (chunk.position() > 0) {
                chunk.flip()
                out.write(chunk.array(), 0, chunk.remaining())
            }
        }
        return VfxMusicResult(outFile, VfxScriptEngine.genreOf(prompt).second, bpm, VfxScriptEngine.chordsLine(genreId), totalSec)
    }
}
