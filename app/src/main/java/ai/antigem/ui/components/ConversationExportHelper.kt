package ai.antigem.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.core.content.FileProvider
import ai.antigem.data.remote.AgyHubClient
import ai.antigem.domain.chat.TrajectoryEngine
import ai.antigem.domain.model.ChatMessage
import ai.antigem.domain.model.MessageRole
import ai.antigem.domain.model.ToolCall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import ai.antigem.i18n.L

object ConversationExportHelper {
    private const val TAG = "ConversationExport"

    enum class ExportFormat(val extension: String, val mimeType: String, private val displayNameText: () -> String) {
        MARKDOWN("md", "text/markdown", { L.components.conversationExportHelper.markdownMd }),
        HTML("html", "text/html", { L.components.conversationExportHelper.standaloneHtmlHtml }),
        PDF("pdf", "application/pdf", { "PDF (.pdf)" })
    ;
    val displayName: String get() = displayNameText()
}

    /**
     * Exports a conversation by ID, saving it to Downloads/VFX AI/Exports and opening it.
     * [loadAgentMessages]: set for a Claude / OpenCode / Codex chat, which loads its messages from that agent (its
     * errors are shown as they are); null for an Antigravity chat, which loads from the hub.
     */
    suspend fun exportConversation(
        context: Context,
        conversationId: String,
        title: String,
        format: ExportFormat,
        loadAgentMessages: (suspend () -> List<ChatMessage>)? = null,
        agyHubClient: AgyHubClient = AgyHubClient(),
        snackbarHostState: SnackbarHostState? = null
    ) = withContext(Dispatchers.IO) {
        try {
            val messages: List<ChatMessage> = if (loadAgentMessages != null) {
                loadAgentMessages()
            } else {
                // Fetch trajectory steps from hub and parse
                val stepsRes = agyHubClient.getCascadeTrajectorySteps(conversationId)
                if (stepsRes.isSuccess) {
                    val engine = TrajectoryEngine()
                    engine.ingestStepsDirect(stepsRes.getOrThrow(), conversationId)
                } else {
                    withContext(Dispatchers.Main) {
                        AppToastHelper.showToast(L.components.conversationExportHelper.failedToLoadConversationValue(stepsRes.exceptionOrNull()?.message), ChatToastType.ERROR)
                    }
                    return@withContext
                }
            }

            if (messages.isEmpty()) {
                withContext(Dispatchers.Main) {
                    AppToastHelper.showToast(L.components.conversationExportHelper.noMessagesToExport, ChatToastType.INFO)
                }
                return@withContext
            }

            val fileName = ConversationExportCore.sanitizeExportFileName(title, format.extension)

            val bytes = when (format) {
                ExportFormat.MARKDOWN -> ConversationExportCore.generateMarkdown(title, conversationId, messages).toByteArray(Charsets.UTF_8)
                ExportFormat.HTML -> ConversationExportCore.generateHtml(title, conversationId, messages).toByteArray(Charsets.UTF_8)
                ExportFormat.PDF -> generatePdf(title, conversationId, messages)
            }

            // Save to Downloads/VFX AI/Exports through MediaStore on modern Android.
            val (savedUri, mimeType, savedFileName) = saveToAntiGemExports(context, fileName, bytes, format.mimeType)

            withContext(Dispatchers.Main) {
                if (savedUri != null) {
                    if (snackbarHostState != null) {
                        val result = snackbarHostState.showSnackbar(
                            message = L.components.conversationExportHelper.savedfilenameSavedToDownloadsAntigem(savedFileName),
                            actionLabel = L.common.open,
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            openFile(context, savedUri, mimeType)
                        }
                    } else {
                        AppToastHelper.showToast(L.components.conversationExportHelper.savedfilenameSavedToDownloadsAntigem(savedFileName), ChatToastType.SUCCESS)
                        openFile(context, savedUri, mimeType)
                    }
                } else {
                    AppToastHelper.showToast(L.components.conversationExportHelper.failedToSaveExportToDownloads, ChatToastType.ERROR)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Export failed: ${e.message}", e)
            withContext(Dispatchers.Main) {
                AppToastHelper.showToast(L.components.conversationExportHelper.exportErrorMessage(e.message), ChatToastType.ERROR)
            }
        }
    }

    private fun openFile(context: Context, uri: Uri, mimeType: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, L.components.conversationExportHelper.openExportedConversation).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Log.w(TAG, "No default app to open file: ${e.message}")
            try {
                Toast.makeText(context, L.components.conversationExportHelper.noAppFoundToOpenFile, Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {}
        }
    }

    private fun saveToAntiGemExports(
        context: Context,
        fileName: String,
        bytes: ByteArray,
        mimeType: String
    ): Triple<Uri?, String, String> {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/VFX AI/Exports")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }

                val resolver = context.contentResolver
                val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val itemUri = resolver.insert(collection, contentValues) ?: return Triple(null, mimeType, fileName)

                resolver.openOutputStream(itemUri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                }

                contentValues.clear()
                contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(itemUri, contentValues, null, null)

                return Triple(itemUri, mimeType, fileName)
            } else {
                val downloadsDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "VFX AI/Exports")
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                val targetFile = File(downloadsDir, fileName)
                targetFile.writeBytes(bytes)

                val fileUri = try {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", targetFile)
                } catch (_: Exception) {
                    Uri.fromFile(targetFile)
                }
                return Triple(fileUri, mimeType, fileName)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving to VFX AI/Exports: ${e.message}", e)
            return Triple(null, mimeType, fileName)
        }
    }

    /** Creates a dependency-free A4 PDF so export works offline without a third-party app. */
    private fun generatePdf(title: String, conversationId: String, messages: List<ChatMessage>): ByteArray {
        val document = PdfDocument()
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(30, 36, 48)
            textSize = 11f
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(20, 65, 120)
            textSize = 14f
            isFakeBoldText = true
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            textSize = 20f
            isFakeBoldText = true
        }
        val lines = ArrayList<Pair<String, Paint>>()
        lines += (title.ifBlank { "VFX AI Conversation" } to titlePaint)
        lines += ("Conversation ID: $conversationId" to bodyPaint)
        lines += ("Generated by VFX AI" to bodyPaint)
        lines += ("" to bodyPaint)
        for (message in messages) {
            val role = when (message.role) {
                MessageRole.USER -> "User"
                MessageRole.ASSISTANT -> "Assistant"
                MessageRole.SYSTEM -> "System"
                else -> message.role.name
            }
            lines += (role to headingPaint)
            val thoughtText = message.thoughtText
            if (!thoughtText.isNullOrBlank()) lines += ("Thinking: ${thoughtText.trim()}" to bodyPaint)
            if (message.attachments.isNotEmpty()) lines += ("Attachments: ${message.attachments.joinToString { it.name }}" to bodyPaint)
            if (message.content.isNotBlank()) lines += (message.content.trim() to bodyPaint)
            for (tool in message.toolCalls) {
                lines += ("Tool: ${tool.name}  ${tool.command}" to bodyPaint)
                if (tool.output.isNotBlank()) lines += (tool.output.trim() to bodyPaint)
            }
            lines += ("" to bodyPaint)
        }

        val pageWidth = 595
        val pageHeight = 842
        val left = 40f
        val right = 555f
        val top = 48f
        val bottom = 796f
        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas
        var y = top
        fun newPage() {
            document.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            page = document.startPage(pageInfo)
            canvas = page.canvas
            y = top
        }
        for ((rawText, paint) in lines) {
            val text = rawText.replace('\t', ' ').replace('\r', ' ')
            if (text.isEmpty()) {
                y += 12f
                if (y > bottom) newPage()
                continue
            }
            var remaining = text
            while (remaining.isNotEmpty()) {
                val count = paint.breakText(remaining, true, right - left, null).coerceAtLeast(1)
                var cut = count.coerceAtMost(remaining.length)
                if (cut < remaining.length) {
                    val space = remaining.lastIndexOf(' ', cut - 1)
                    if (space > 0) cut = space
                }
                val part = remaining.substring(0, cut).trimEnd()
                if (y + 18f > bottom) newPage()
                canvas.drawText(part, left, y, paint)
                y += if (paint === titlePaint) 28f else 17f
                remaining = remaining.substring(cut).trimStart()
            }
        }
        document.finishPage(page)
        val output = java.io.ByteArrayOutputStream()
        document.writeTo(output)
        document.close()
        return output.toByteArray()
    }
}
