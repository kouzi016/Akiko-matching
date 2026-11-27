package koji.akiko_matching.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import koji.akiko_matching.model.newUUID
import java.io.ByteArrayOutputStream
import java.io.File

/** プロフィール画像は iOS 版と同じく端末ローカルに保存する */
object ProfileImageStore {
    private lateinit var appContext: Context
    private val cache = mutableMapOf<String, Bitmap?>()

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private val directory: File
        get() = File(appContext.filesDir, "ProfileImages").apply { mkdirs() }

    fun save(data: ByteArray, preferredFilename: String? = null): String? {
        val filename = preferredFilename ?: "${newUUID()}.jpg"
        return try {
            File(directory, filename).writeBytes(data)
            cache.remove(filename)
            filename
        } catch (e: Exception) {
            null
        }
    }

    fun load(filename: String): Bitmap? {
        if (cache.containsKey(filename)) return cache[filename]
        val file = File(directory, filename)
        val bitmap = if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        cache[filename] = bitmap
        return bitmap
    }

    fun delete(filename: String?) {
        filename ?: return
        File(directory, filename).delete()
        cache.remove(filename)
    }

    fun deleteAll() {
        directory.listFiles()?.forEach { it.delete() }
        cache.clear()
    }

    /** フォトピッカーで選んだ画像を読み込み、向きを補正して JPEG データにする */
    fun loadJpegData(context: Context, uri: Uri, maxSize: Int = 1024): ByteArray? {
        return try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= maxSize && bounds.outHeight / (sample * 2) >= maxSize) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            var bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null

            val orientation = resolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (degrees != 0f) {
                val m = Matrix().apply { postRotate(degrees) }
                bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, m, true)
            }
            ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                out.toByteArray()
            }
        } catch (e: Exception) {
            null
        }
    }
}
