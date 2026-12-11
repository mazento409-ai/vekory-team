package com.vekory.team

import java.io.InputStream
import java.util.zip.ZipInputStream

object MtzExtractor {
    private val image = Regex(".*\\.(png|jpe?g|webp)$", RegexOption.IGNORE_CASE)

    fun read(input: InputStream): Map<String, ByteArray> {
        val files = linkedMapOf<String, ByteArray>()
        fun walk(zip: ZipInputStream, prefix: String) {
            while (true) {
                val e = zip.nextEntry ?: break
                val name = prefix + e.name
                if (e.name == "icons" && prefix.isEmpty()) walk(ZipInputStream(zip), "icons/")
                else if (!e.isDirectory && image.matches(name) && ".." !in name &&
                    (name.startsWith("wallpaper/") || name.startsWith("icons/"))) files[name] = zip.readBytes()
            }
        }
        walk(ZipInputStream(input), "")
        require(files.isNotEmpty())
        return files
    }
}
