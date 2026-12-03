package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PdfExportResult(
  val filePath: String,
  val uri: Uri,
  val success: Boolean,
  val error: String? = null
)

object PdfExportManager {

  suspend fun exportDrawingToPdf(
    context: Context,
    bitmap: Bitmap,
    title: String,
    includeMetadata: Boolean = true
  ): PdfExportResult = withContext(Dispatchers.IO) {
    try {
      val document = PdfDocument()
      val pageInfo = PdfDocument.PageInfo.Builder(
        bitmap.width,
        bitmap.height,
        1
      ).create()

      val page = document.startPage(pageInfo)
      val canvas = page.canvas
      canvas.drawBitmap(bitmap, 0f, 0f, null)

      if (includeMetadata) {
        val paint = android.graphics.Paint()
        paint.color = android.graphics.Color.BLACK
        paint.textSize = 12f
        canvas.drawText(
          "DrawMate AI - $title",
          16f,
          bitmap.height - 16f,
          paint
        )
        canvas.drawText(
          "Exported ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())}",
          16f,
          bitmap.height - 32f,
          paint
        )
      }

      document.finishPage(page)

      val exportDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "DrawMateAI")
      if (!exportDir.exists()) exportDir.mkdirs()

      val safeTitle = title.replace(Regex("[^A-Za-z0-9_-]"), "_").take(28).ifBlank { "DrawMate_Study" }
      val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
      val outputFile = File(exportDir, "${safeTitle}_$timestamp.pdf")

      FileOutputStream(outputFile).use { out ->
        document.writeTo(out)
      }
      document.close()

      val shareUri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        outputFile
      )

      PdfExportResult(
        filePath = outputFile.absolutePath,
        uri = shareUri,
        success = true
      )
    } catch (e: Exception) {
      PdfExportResult(
        filePath = "",
        uri = Uri.EMPTY,
        success = false,
        error = "${e.javaClass.simpleName}: ${e.message ?: ""}"
      )
    }
  }

  suspend fun exportProjectToPdf(
    context: Context,
    project: DrawingProjectData,
    referenceTitle: String
  ): PdfExportResult = withContext(Dispatchers.IO) {
    PdfExportResult(
      filePath = "",
      uri = Uri.EMPTY,
      success = false,
      error = "Project PDF export not yet implemented"
    )
  }
}