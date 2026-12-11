package com.vekory.team

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.net.Uri
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import java.util.zip.*

fun editIcon(bytes: ByteArray, shape: Int, blue: Boolean): ByteArray {
    if (shape == 0 && !blue) return bytes
    val src = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return bytes
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val c = Canvas(out)
    if (shape != 0) {
        val r = minOf(src.width, src.height) * if (shape == 1) 0.5f else 0.25f
        c.clipPath(Path().apply { addRoundRect(0f, 0f, src.width.toFloat(), src.height.toFloat(), r, r, Path.Direction.CW) })
    }
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    if (blue) p.colorFilter = PorterDuffColorFilter(0x772196F3, PorterDuff.Mode.SRC_ATOP)
    c.drawBitmap(src, 0f, 0f, p)
    return ByteArrayOutputStream().also { out.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
}

// بيحفظ في التنزيلات: Vekory Team ثم Vekory Team 1 ثم 2
fun saveTheme(context: Context, files: Map<String, ByteArray>, shape: Int, blue: Boolean): Pair<String, Uri> {
    val prefs = context.getSharedPreferences("vekory", 0)
    val n = prefs.getInt("count", 0)
    val name = if (n == 0) "Vekory Team" else "Vekory Team $n"
    val values = ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, "$name.zip")
        put(MediaStore.Downloads.MIME_TYPE, "application/zip")
    }
    val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)!!
    ZipOutputStream(context.contentResolver.openOutputStream(uri)!!).use { zip ->
        files.forEach { (path, data) ->
            val icon = path.startsWith("icons/")
            val final = if (icon) editIcon(data, shape, blue) else data
            zip.putNextEntry(ZipEntry(path)); zip.write(final); zip.closeEntry()
        }
    }
    prefs.edit().putInt("count", n + 1).apply()
    return name to uri
}
