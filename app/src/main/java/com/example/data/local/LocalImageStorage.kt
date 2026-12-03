package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.R
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalImageStorage(private val context: Context) {
  val referencesDir: File
    get() = File(context.filesDir, "references").apply { if (!exists()) mkdirs() }

  private val cameraCacheDir: File
    get() = File(context.cacheDir, "camera").apply { if (!exists()) mkdirs() }

  fun createTempCameraUri(): Pair<Uri, File> {
    val tempFile = File(cameraCacheDir, "capture_${UUID.randomUUID()}.jpg")
    val authority = "${context.packageName}.fileprovider"
    val uri = FileProvider.getUriForFile(context, authority, tempFile)
    return uri to tempFile
  }

  suspend fun saveUriToLocalStudio(uri: Uri): String? =
    withContext(Dispatchers.IO) {
      runCatching {
          val resolver = context.contentResolver
          val orientation =
            resolver.openInputStream(uri)?.use { stream ->
              runCatching {
                  ExifInterface(stream)
                    .getAttributeInt(
                      ExifInterface.TAG_ORIENTATION,
                      ExifInterface.ORIENTATION_NORMAL,
                    )
                }
                .getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL

          val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
          resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
          }

          val maxEdge = 2048
          var sampleSize = 1
          val width = boundsOptions.outWidth
          val height = boundsOptions.outHeight
          if (width > maxEdge || height > maxEdge) {
            while ((width / sampleSize) > maxEdge || (height / sampleSize) > maxEdge) {
              sampleSize *= 2
            }
          }

          val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
          val decoded =
            resolver.openInputStream(uri)?.use { stream ->
              BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext null

          val orientedBitmap = rotateBitmapIfNeeded(decoded, orientation)
          val finalBitmap = scaleDownIfNeeded(orientedBitmap, maxEdge)
          val outputFile = File(referencesDir, "ref_${UUID.randomUUID()}.jpg")
          FileOutputStream(outputFile).use { out ->
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
          }
          if (finalBitmap !== orientedBitmap) orientedBitmap.recycle()
          if (orientedBitmap !== decoded) decoded.recycle()
          finalBitmap.recycle()
          outputFile.absolutePath
        }
        .getOrNull()
    }

  suspend fun deleteLocalFileIfOwned(imagePath: String) =
    withContext(Dispatchers.IO) {
      if (imagePath.startsWith(DRAWABLE_PREFIX)) return@withContext
      runCatching {
        val file = File(imagePath)
        if (file.exists() && file.parentFile?.absolutePath == referencesDir.absolutePath) {
          file.delete()
        }
      }
    }

  fun deleteTempFile(file: File?) {
    if (file != null && file.exists()) {
      file.delete()
    }
  }

  private fun scaleDownIfNeeded(bitmap: Bitmap, maxEdge: Int): Bitmap {
    val maxDim = maxOf(bitmap.width, bitmap.height)
    if (maxDim <= maxEdge) return bitmap
    val ratio = maxEdge.toFloat() / maxDim.toFloat()
    val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
    val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
  }

  private fun rotateBitmapIfNeeded(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
      ExifInterface.ORIENTATION_TRANSPOSE -> {
        matrix.postRotate(90f)
        matrix.postScale(-1f, 1f)
      }
      ExifInterface.ORIENTATION_TRANSVERSE -> {
        matrix.postRotate(270f)
        matrix.postScale(-1f, 1f)
      }
      else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
  }

  companion object {
    const val DRAWABLE_PREFIX = "drawable://"

    fun resolveDrawableResId(context: Context, imagePath: String): Int? {
      if (!imagePath.startsWith(DRAWABLE_PREFIX)) return null
      val name = imagePath.removePrefix(DRAWABLE_PREFIX)
      val id = context.resources.getIdentifier(name, "drawable", context.packageName)
      return if (id != 0) id else null
    }

    fun resolveDrawableResId(imagePath: String): Int? {
      if (!imagePath.startsWith(DRAWABLE_PREFIX)) return null
      val name = imagePath.removePrefix(DRAWABLE_PREFIX)
      return runCatching {
        Class.forName("com.aistudio.drawmate.kzmwpq.R\$drawable").getField(name).getInt(null)
      }.getOrNull() ?: runCatching {
        Class.forName("com.example.R\$drawable").getField(name).getInt(null)
      }.getOrNull()
    }
  }
}
