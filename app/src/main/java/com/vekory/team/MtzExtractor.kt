package com.vekory.team

import java.io.*
import java.util.zip.*

// ملف mtz عبارة عن zip، وملف icons اللي جواه zip كمان
object MtzExtractor {
    private val image = Regex(".*\\.(png|jpe?g|webp)$", RegexOption.IGNORE_CASE)

    fun extract(input: InputStream, output: OutputStream): Int {
        var count = 0
        ZipOutputStream(output).use { out ->
            fun walk(zip: ZipInputStream, prefix: String) {
                while (true) {
                    val e = zip.nextEntry ?: break
                    val name = prefix + e.name
                    if (e.name == "icons" && prefix.isEmpty()) walk(ZipInputStream(zip), "icons/")
                    else if (!e.isDirectory && image.matches(name) && ".." !in name &&
                        (name.startsWith("wallpaper/") || name.startsWith("icons/"))) {
                        out.putNextEntry(ZipEntry(name)); zip.copyTo(out); out.closeEntry(); count++
                    }
                }
            }
            walk(ZipInputStream(input), "")
        }
        require(count > 0)
        return count
    }
}
