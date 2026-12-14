package ru.sixthcup.evotor.data

import java.io.File
import java.io.FileOutputStream

/** Атомарная запись небольших JSON-файлов состояния: temp + fsync + rename. */
object AtomicFile {
    @Synchronized
    fun writeText(file: File, text: String) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        FileOutputStream(tmp).use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
            out.fd.sync()
        }
        if (!tmp.renameTo(file)) {
            file.delete()
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
        }
    }

    fun readText(file: File): String? = try {
        if (file.isFile && file.length() > 0L) file.readText() else null
    } catch (_: Throwable) {
        null
    }
}
