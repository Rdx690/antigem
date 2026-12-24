package ai.antigem.data.vfx

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * The on-device VFX renderer: draws the prompt's theme (rain, fire, galaxy, ocean, neon, aurora,
 * gold, nature, dark fog, love hearts) frame by frame on a Bitmap canvas and encodes a real MP4
 * with MediaCodec — no server, no key, works offline. If the phone's encoder refuses, it throws
 * and the studio falls back to saving the live HTML animation instead of failing silently.
 */
object VfxVideoEngine {

    private const val W = 854
    private const val H = 480
    private const val FPS = 15

    fun render(
        prompt: String,
        seconds: Int,
        outFile: File,
        onProgress: (Int, String) -> Unit = { _, _ -> }
    ): File {
        val theme = VfxPrompt.theme(prompt)
        val title = VfxPrompt.title(prompt)
        val flavour = VfxPrompt.flavourWord(prompt)
        val seed = VfxPrompt.seed(prompt)
        val totalFrames = (seconds * FPS).coerceIn(FPS * 2, FPS * 15)
        outFile.parentFile?.mkdirs()
        if (outFile.exists()) outFile.delete()

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        var muxer: MediaMuxer? = null
        var muxStarted = false
        var track = -1
        try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, W, H).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar)
                setInteger(MediaFormat.KEY_BIT_RATE, 5_000_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val info = MediaCodec.BufferInfo()
            fun drain(endOfStream: Boolean): Boolean {
                var sawEos = false
                while (true) {
                    val idx = encoder.dequeueOutputBuffer(info, if (endOfStream) 10_000 else 0)
                    when (idx) {
                        MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxStarted) {
                                track = muxer!!.addTrack(encoder.outputFormat)
                                muxer!!.start()
                                muxStarted = true
                            }
                        }
                        MediaCodec.INFO_TRY_AGAIN_LATER -> return sawEos
                        else -> if (idx >= 0) {
                            val out = encoder.getOutputBuffer(idx)
                            if (out != null && info.size > 0 && muxStarted && track >= 0) {
                                out.position(info.offset)
                                out.limit(info.offset + info.size)
                                muxer!!.writeSampleData(track, out, info)
                            }
                            val eos = (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                            encoder.releaseOutputBuffer(idx, false)
                            if (eos) sawEos = true
                            if (eos && endOfStream) return true
                        }
                    }
                }
            }

            val bitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val pixels = IntArray(W * H)
            val rnd = Random(seed)
            val stars = Array(90) { floatArrayOf(rnd.nextFloat() * W, rnd.nextFloat() * H, rnd.nextFloat() * 6.28f, 0.6f + rnd.nextFloat() * 2.2f) }
            val motes = Array(70) { floatArrayOf(rnd.nextFloat() * W, rnd.nextFloat() * H, rnd.nextFloat() * 6.28f, 0.6f + rnd.nextFloat() * 2.8f) }

            for (frame in 0 until totalFrames) {
                val t = frame.toDouble() / FPS
                drawFrame(canvas, theme, title, flavour, t, seconds.toDouble(), stars, motes, seed)
                bitmap.getPixels(pixels, 0, W, 0, 0, W, H)

                val inputIdx = encoder.dequeueInputBuffer(10_000)
                if (inputIdx < 0) throw IllegalStateException("Video encoder is busy — please try again.")
                val input = encoder.getInputBuffer(inputIdx) ?: throw IllegalStateException("No encoder input buffer.")
                rgbToI420(pixels, input)
                val ptsUs = (frame * 1_000_000L) / FPS
                encoder.queueInputBuffer(inputIdx, 0, W * H * 3 / 2, ptsUs, 0)
                drain(false)
                onProgress((frame * 100) / totalFrames, "Rendering video — frame " + (frame + 1) + "/" + totalFrames + " (" + theme.label + ")")
            }
            // end of stream
            val eosIdx = encoder.dequeueInputBuffer(10_000)
            if (eosIdx >= 0) {
                encoder.queueInputBuffer(eosIdx, 0, 0, (totalFrames * 1_000_000L) / FPS, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            }
            var guard = 0
            while (guard++ < 40) {
                if (drain(true)) break
            }
            bitmap.recycle()
        } catch (e: Exception) {
            runCatching { if (outFile.exists()) outFile.delete() }
            throw IllegalStateException("Video render failed: " + (e.message ?: e.javaClass.simpleName), e)
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            runCatching { if (muxStarted) muxer?.stop() }
            runCatching { muxer?.release() }
        }
        if (!outFile.exists() || outFile.length() < 10_000) {
            throw IllegalStateException("Video encoder produced no file on this phone. The live animation file was saved instead — share that!")
        }
        return outFile
    }

    /** RGB (ARGB IntArray) → I420 planar (Y, then U, then V at quarter resolution). */
    private fun rgbToI420(pixels: IntArray, out: java.nio.ByteBuffer) {
        val ySize = W * H
        val uvSize = (W / 2) * (H / 2)
        if (out.capacity() < ySize + 2 * uvSize) throw IllegalStateException("Encoder buffer too small.")
        out.clear()
        for (y in 0 until H) {
            val row = y * W
            for (x in 0 until W) {
                val px = pixels[row + x]
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val yy = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).coerceIn(16, 235)
                out.put(row + x, yy.toByte())
                if (x % 2 == 0 && y % 2 == 0) {
                    val u = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).coerceIn(1, 254)
                    val v = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).coerceIn(1, 254)
                    val chroma = ySize + (y / 2) * (W / 2) + (x / 2)
                    out.put(chroma, u.toByte())
                    out.put(chroma + uvSize, v.toByte())
                }
            }
        }
    }

    private fun skyColors(theme: VfxTheme): IntArray = when (theme) {
        VfxTheme.RAIN -> intArrayOf(Color.rgb(8, 47, 73), Color.rgb(12, 74, 110), Color.rgb(3, 24, 42))
        VfxTheme.FIRE -> intArrayOf(Color.rgb(26, 5, 5), Color.rgb(59, 10, 6), Color.rgb(124, 45, 18))
        VfxTheme.GALAXY -> intArrayOf(Color.rgb(11, 16, 38), Color.rgb(30, 27, 75), Color.rgb(76, 29, 149))
        VfxTheme.OCEAN -> intArrayOf(Color.rgb(12, 74, 110), Color.rgb(22, 78, 99), Color.rgb(8, 51, 68))
        VfxTheme.NEON -> intArrayOf(Color.rgb(46, 16, 101), Color.rgb(112, 26, 68), Color.rgb(15, 10, 46))
        VfxTheme.NATURE -> intArrayOf(Color.rgb(5, 46, 22), Color.rgb(20, 83, 45), Color.rgb(4, 60, 30))
        VfxTheme.GOLD -> intArrayOf(Color.rgb(69, 26, 3), Color.rgb(120, 53, 15), Color.rgb(80, 40, 5))
        VfxTheme.DARK -> intArrayOf(Color.rgb(2, 6, 23), Color.rgb(30, 41, 59), Color.rgb(2, 6, 23))
        VfxTheme.LOVE -> intArrayOf(Color.rgb(80, 7, 36), Color.rgb(131, 24, 67), Color.rgb(60, 5, 25))
        VfxTheme.AURORA -> intArrayOf(Color.rgb(11, 16, 38), Color.rgb(19, 27, 58), Color.rgb(6, 40, 31))
    }

    private fun drawFrame(
        canvas: Canvas, theme: VfxTheme, title: String, flavour: String,
        t: Double, duration: Double, stars: Array<FloatArray>, motes: Array<FloatArray>, seed: Int
    ) {
        val sky = skyColors(theme)
        val g = LinearGradient(0f, 0f, 0f, H.toFloat(), sky, floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        val bgPaint = Paint().apply { shader = g }
        canvas.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bgPaint)

        // breathing centre glow
        val pulse = 0.75 + 0.25 * sin(t * 0.9)
        val glowR = max(W, H) * 0.45f
        val rg = RadialGradient(W / 2f, H * 0.46f, glowR, intArrayOf(withAlpha(Color.WHITE, (34 * pulse).toInt()), withAlpha(Color.WHITE, 0)), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, W.toFloat(), H.toFloat(), Paint().apply { shader = rg })

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (theme) {
            VfxTheme.RAIN -> {
                paint.strokeWidth = 1.6f
                for ((i, m) in motes.withIndex()) {
                    val speed = 620.0 + (m[2] * 60)
                    var y = (m[1] + speed * t) % (H + 30) - 15
                    val x = (m[0] - t * 90) % (W + 40)
                    val xx = if (x < 0) x + W + 40 else x
                    paint.color = withAlpha(Color.rgb(186, 230, 253), 150)
                    canvas.drawLine(xx.toFloat(), y.toFloat(), (xx - 6).toFloat(), (y + 22).toFloat(), paint)
                    if (seed % 3 == 0 && i % 9 == 0) { // sparkle burst where drops land
                        paint.color = withAlpha(Color.rgb(253, 224, 71), 170)
                        canvas.drawCircle(xx.toFloat(), (H - 14).toFloat(), 3f, paint)
                    }
                }
            }
            VfxTheme.FIRE -> {
                for (m in motes) {
                    var y = (m[1] - (140 + m[2] * 40) * t) % (H + 24)
                    if (y < 0) y += H + 24
                    val x = m[0] + sin(t * 2.2 + m[2]) * 14
                    val flicker = 0.55 + 0.45 * abs(sin(t * 5 + m[2] * 3))
                    paint.color = flameColor(m[2], (flicker * 230).toInt())
                    canvas.drawCircle(x.toFloat(), y.toFloat(), m[3] * 2.1f, paint)
                }
            }
            VfxTheme.GALAXY -> {
                for (s in stars) {
                    val tw = 0.45 + 0.55 * abs(sin(t * (1 + s[2] % 2) + s[2] * 3))
                    paint.color = withAlpha(Color.WHITE, (tw * 255).toInt())
                    canvas.drawCircle(s[0], s[1], s[3], paint)
                }
                // shooting star
                val sx = ((t * 260 + (seed % 400)) % (W + 360)) - 180
                val sy = 50 + (seed % 120) + t * 34 % 120
                paint.strokeWidth = 3f
                paint.color = withAlpha(Color.WHITE, 220)
                canvas.drawLine(sx.toFloat(), sy.toFloat(), (sx - 64).toFloat(), (sy - 26).toFloat(), paint)
                paint.color = withAlpha(Color.WHITE, 120)
                canvas.drawLine(sx.toFloat(), (sy + 4).toFloat(), (sx - 42).toFloat(), (sy - 14).toFloat(), paint)
            }
            VfxTheme.OCEAN -> {
                for (layer in 0..2) {
                    val baseY = H * (0.62 + layer * 0.12)
                    val amp = (7 + layer * 4).toDouble()
                    val path = Path()
                    path.moveTo(0f, H.toFloat())
                    var x = 0
                    while (x <= W) {
                        val y = baseY + sin(x / 95.0 + t * (0.9 + layer * 0.35) + layer * 1.7) * amp
                        path.lineTo(x.toFloat(), y.toFloat())
                        x += 10
                    }
                    path.lineTo(W.toFloat(), H.toFloat())
                    path.closePath()
                    paint.color = withAlpha(when (layer) { 0 -> Color.rgb(45, 212, 191); 1 -> Color.rgb(34, 160, 190); else -> Color.rgb(14, 116, 144) }, 120 + layer * 40)
                    canvas.drawPath(path, paint)
                }
                for (m in motes.take(34)) { // rising bubbles
                    var y = (m[1] - (46 + m[2] * 12) * t) % (H * 0.75)
                    if (y < 0) y += H * 0.75
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 1.6f
                    paint.color = withAlpha(Color.WHITE, 150)
                    canvas.drawCircle((m[0] + sin(t * 2 + m[2]) * 6).toFloat(), y.toFloat(), m[3] * 1.8f, paint)
                    paint.style = Paint.Style.FILL
                }
            }
            VfxTheme.NEON -> {
                val horizon = H * 0.64f
                val sunR = min(W, H) * 0.30f
                val sg = LinearGradient(0f, horizon - sunR * 2, 0f, horizon, intArrayOf(Color.rgb(245, 158, 11), Color.rgb(236, 72, 153), Color.rgb(139, 92, 246)), Shader.TileMode.CLAMP)
                paint.shader = sg
                canvas.drawArc(W / 2f - sunR, horizon - sunR, W / 2f + sunR, horizon + sunR, 180f, 180f, true, paint)
                paint.shader = null
                paint.strokeWidth = 2f
                paint.color = withAlpha(Color.rgb(34, 211, 238), 200)
                for (i in 0..8) {
                    val yy = horizon + Math.pow(i / 8.0, 1.8).toFloat() * (H - horizon)
                    canvas.drawLine(0f, yy, W.toFloat(), yy, paint)
                }
                for (gx in -8..8) {
                    canvas.drawLine(W / 2f + gx * 20, horizon, W / 2f + gx * W * 0.16f, H.toFloat(), paint)
                }
                for (s in stars.take(40)) {
                    paint.color = withAlpha(Color.WHITE, 160)
                    canvas.drawCircle(s[0], s[1] * 0.5f, s[3] * 0.8f, paint)
                }
            }
            VfxTheme.NATURE -> {
                for (m in motes) {
                    var y = (m[1] + (52 + m[2] * 20) * t) % (H + 28)
                    if (y < 0) y += H + 28
                    val x = m[0] + sin(t * 1.5 + m[2] * 2) * 26
                    canvas.save()
                    canvas.translate(x.toFloat(), y.toFloat())
                    canvas.rotate(((m[2] * 57 + t * (20 + m[3] * 8)) % 360).toFloat())
                    paint.color = petalColor(m[2], 200)
                    canvas.drawOval(RectF(-m[3] * 6, -m[3] * 3, m[3] * 6, m[3] * 3), paint)
                    canvas.restore()
                }
            }
            VfxTheme.GOLD -> {
                for (m in motes) {
                    var y = (m[1] + (66 + m[2] * 26) * t) % (H + 28)
                    if (y < 0) y += H + 28
                    val tw = 0.4 + 0.6 * abs(sin(t * 2.4 + m[2] * 4))
                    drawSparkle(canvas, paint, (m[0] + sin(t + m[2]) * 10).toFloat(), y.toFloat(), ((4 + m[3] * 3) * (0.6f + 0.4f * tw.toFloat())).toFloat(), Color.rgb(253, 224, 71), (tw * 240).toInt())
                }
                for (s in stars.take(26)) {
                    canvas.save()
                    canvas.translate(s[0], s[1])
                    canvas.rotate(((s[2] * 71 + t * 40) % 360).toFloat())
                    paint.color = withAlpha(Color.rgb(251, 191, 36), 220)
                    canvas.drawRect(RectF(-7f, -3.5f, 7f, 3.5f), paint)
                    canvas.restore()
                }
            }
            VfxTheme.DARK -> {
                paint.color = withAlpha(Color.rgb(226, 232, 240), 235)
                canvas.drawCircle(W * 0.78f, H * 0.20f, 30f, paint)
                paint.color = withAlpha(Color.rgb(30, 41, 59), 120)
                canvas.drawCircle(W * 0.78f - 12, H * 0.20f - 6, 26f, paint)
                for (f in 0..4) {
                    val fx = ((f * W * 0.24 + t * 26 * (if (f % 2 == 0) 1 else -1)) % (W + 300) + W + 300) % (W + 300) - 150
                    paint.color = withAlpha(Color.rgb(203, 213, 225), 34)
                    canvas.drawOval(RectF((fx - 160).toFloat(), H * (0.52f + f * 0.09f) - 24f, (fx + 160).toFloat(), H * (0.52f + f * 0.09f) + 24f), paint)
                }
                for (s in stars.take(46)) {
                    val tw = 0.3 + 0.5 * abs(sin(t + s[2] * 3))
                    paint.color = withAlpha(Color.WHITE, (tagg(tw) * 255).toInt())
                    canvas.drawCircle(s[0], s[1], s[3] * 0.8f, paint)
                }
            }
            VfxTheme.LOVE -> {
                for (m in motes) {
                    var y = (m[1] - (44 + m[2] * 18) * t) % (H + 34)
                    if (y < 0) y += H + 34
                    val x = m[0] + sin(t * 1.7 + m[2] * 2) * 18
                    drawHeart(canvas, paint, x.toFloat(), y.toFloat(), 4 + m[3] * 3.4f, heartColor(m[2], 215))
                }
            }
            VfxTheme.AURORA -> {
                for (b in 0..2) {
                    val path = Path()
                    val baseY = H * (0.20 + b * 0.10)
                    path.moveTo(0f, baseY.toFloat())
                    var x = 0
                    while (x <= W) {
                        val y = baseY + sin(x / (150.0 - b * 22) + t * (0.35 + b * 0.14) + b * 2.1) * (22 + b * 9)
                        path.lineTo(x.toFloat(), y.toFloat())
                        x += 12
                    }
                    for (x2 in W downTo 0 step 12) {
                        val y2 = baseY + 30 + sin(x2 / 170.0 - t * 0.28 + b) * 18
                        path.lineTo(x2.toFloat(), y2.toFloat())
                    }
                    path.closePath()
                    paint.color = withAlpha(when (b) { 0 -> Color.rgb(52, 211, 153); 1 -> Color.rgb(167, 139, 250); else -> Color.rgb(103, 232, 249) }, 52)
                    canvas.drawPath(path, paint)
                }
                for (s in stars) {
                    val tw = 0.4 + 0.6 * abs(sin(t * 1.4 + s[2] * 3))
                    paint.color = withAlpha(Color.WHITE, (tw * 255).toInt())
                    canvas.drawCircle(s[0], s[1] * 0.55f, s[3], paint)
                }
            }
        }

        // burst ring — the magic moment at ~1.5s
        if (t in 1.4..2.6) {
            val k = ((t - 1.4) / 1.2).toFloat()
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3.5f
            paint.color = withAlpha(Color.WHITE, (200 * (1 - k)).toInt())
            canvas.drawCircle(W / 2f, H * 0.46f, 20f + k * min(W, H) * 0.34f, paint)
            paint.style = Paint.Style.FILL
            for (i in 0..9) {
                val a = i * 0.628 + t * 0.4
                drawSparkle(canvas, paint, (W / 2 + cos(a) * (30 + k * min(W, H) * 0.3)).toFloat(), (H * 0.46 + sin(a) * (30 + k * min(W, H) * 0.3) * 0.62).toFloat(), 10 * (1 - k) + 3, Color.WHITE, (230 * (1 - k)).toInt())
            }
        }

        // title block (fades/scales in during the first 1.2s, holds till a gentle fade near the end)
        val fadeIn = (t / 1.2).coerceIn(0.0, 1.0)
        val fadeOut = ((duration - t) / 0.8).coerceIn(0.0, 1.0)
        val alpha = (min(fadeIn, fadeOut) * 255).toInt().coerceIn(0, 255)
        if (alpha > 0) {
            val ease = 1 - Math.pow(1 - fadeIn, 3.0)
            val scale = (0.86 + 0.14 * ease).toFloat()
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val ts = (790f / max(title.length, 8)).coerceIn(30f, 62f)
            textPaint.textSize = ts
            textPaint.letterSpacing = 0.06f
            canvas.save()
            canvas.translate(W / 2f, H * 0.46f)
            canvas.scale(scale, scale)
            textPaint.setShadowLayer(20f, 0f, 3f, Color.BLACK)
            textPaint.color = withAlpha(Color.WHITE, alpha)
            canvas.drawText(title, 0f, 0f, textPaint)
            textPaint.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
            textPaint.textSize = ts * 0.42f
            textPaint.typeface = android.graphics.Typeface.DEFAULT
            textPaint.color = withAlpha(Color.WHITE, (alpha * 0.85).toInt())
            canvas.drawText(flavour, 0f, ts * 0.85f, textPaint)
            canvas.restore()
            textPaint.color = withAlpha(Color.WHITE, (alpha * 0.55).toInt())
        }

        // top tag + bottom progress
        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(Color.WHITE, 150)
            textSize = 15f
            letterSpacing = 0.34f
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        }
        canvas.drawText("VFX AI STUDIO", 18f, 30f, tagPaint)
        val prog = (t / duration).toFloat().coerceIn(0f, 1f)
        val barPaint = Paint().apply { color = withAlpha(Color.WHITE, 46) }
        canvas.drawRect(18f, H - 26f, W - 18f, H - 20f, barPaint)
        barPaint.color = withAlpha(Color.WHITE, 225)
        canvas.drawRect(18f, H - 26f, 18f + (W - 36) * prog, H - 20f, barPaint)

        // vignette
        val vg = RadialGradient(W / 2f, H / 2f, min(W, H) * 0.38f, W / 2f, H / 2f, max(W, H) * 0.78f,
            intArrayOf(withAlpha(Color.BLACK, 0), withAlpha(Color.BLACK, 105)), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, W.toFloat(), H.toFloat(), Paint().apply { shader = vg })
    }

    private fun tagg(v: Double): Double = v.coerceIn(0.0, 1.0)

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun flameColor(phase: Float, alpha: Int): Int {
        val k = abs(sin(phase * 7.0)).toFloat()
        return if (k > 0.66f) withAlpha(Color.rgb(250, 204, 21), alpha)
        else if (k > 0.33f) withAlpha(Color.rgb(251, 146, 60), alpha)
        else withAlpha(Color.rgb(248, 113, 113), alpha)
    }

    private fun petalColor(phase: Float, alpha: Int): Int {
        val k = abs(sin(phase * 9.0)).toFloat()
        return if (k > 0.66f) withAlpha(Color.rgb(249, 168, 212), alpha)
        else if (k > 0.33f) withAlpha(Color.rgb(134, 239, 172), alpha)
        else withAlpha(Color.rgb(253, 224, 71), alpha)
    }

    private fun heartColor(phase: Float, alpha: Int): Int {
        val k = abs(sin(phase * 11.0)).toFloat()
        return if (k > 0.5f) withAlpha(Color.rgb(253, 164, 175), alpha) else withAlpha(Color.rgb(249, 168, 212), alpha)
    }

    private fun drawSparkle(canvas: Canvas, paint: Paint, x: Float, y: Float, s: Float, color: Int, alpha: Int) {
        paint.color = withAlpha(color, alpha)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.8f
        canvas.drawLine(x - s, y, x + s, y, paint)
        canvas.drawLine(x, y - s, x, y + s, paint)
        paint.style = Paint.Style.FILL
        canvas.drawCircle(x, y, s * 0.18f, paint)
    }

    private fun drawHeart(canvas: Canvas, paint: Paint, x: Float, y: Float, s: Float, color: Int) {
        paint.color = color
        val path = Path()
        path.moveTo(x, y + s * 0.9f)
        path.cubicTo(x - s * 1.4f, y + s * 0.1f, x - s * 0.7f, y - s * 0.9f, x, y - s * 0.25f)
        path.cubicTo(x + s * 0.7f, y - s * 0.9f, x + s * 1.4f, y + s * 0.1f, x, y + s * 0.9f)
        path.closePath()
        canvas.drawPath(path, paint)
    }
}
