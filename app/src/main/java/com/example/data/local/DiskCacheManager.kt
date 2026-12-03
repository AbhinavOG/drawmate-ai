package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object DiskCacheManager {
  private const val CACHE_DIR_NAME = "drawmate_cache"
  private const val MAX_CACHE_SIZE_MB = 100
  private const val MAX_MEMORY_CACHE_SIZE = 16 * 1024 * 1024 // 16 MB

  private val memoryCache = object : LruCache<String, Bitmap>(MAX_MEMORY_CACHE_SIZE) {
    override fun sizeOf(key: String, value: Bitmap): Int {
      return value.byteCount
    }
  }

  private fun cacheDir(context: Context): File =
    File(context.cacheDir, CACHE_DIR_NAME).apply { if (!exists()) mkdirs() }

  fun putMemoryCache(key: String, bitmap: Bitmap) {
    if (memoryCache.get(key) == null) {
      memoryCache.put(key, bitmap)
    }
  }

  fun getMemoryCache(key: String): Bitmap? = memoryCache.get(key)

  fun removeMemoryCache(key: String) {
    memoryCache.remove(key)
  }

  suspend fun putDiskCache(context: Context, key: String, bytes: ByteArray) = withContext(Dispatchers.IO) {
    val file = File(cacheDir(context), "${key}.bin")
    FileOutputStream(file).use { out -> out.write(bytes) }
  }

  suspend fun getDiskCache(context: Context, key: String): ByteArray? = withContext(Dispatchers.IO) {
    val file = File(cacheDir(context), "${key}.bin")
    if (!file.exists()) return@withContext null
    FileInputStream(file).use { input ->
      val bytes = ByteArray(input.available())
      input.read(bytes)
      bytes
    }
  }

  suspend fun deleteDiskCache(context: Context, key: String) = withContext(Dispatchers.IO) {
    File(cacheDir(context), "${key}.bin").delete()
  }

  suspend fun clearDiskCache(context: Context) = withContext(Dispatchers.IO) {
    cacheDir(context).listFiles()?.forEach { it.delete() }
  }

  suspend fun getCacheSize(context: Context): Long = withContext(Dispatchers.IO) {
    var size = 0L
    cacheDir(context).listFiles()?.forEach { size += it.length() }
    size
  }

  fun getCacheSizeMb(context: Context): String {
    val bytes = cacheDir(context).listFiles()?.sumOf { it.length() } ?: 0L
    return "${(bytes / 1024f / 1024f).coerceIn(0f, 999f).toInt()} MB"
  }
}