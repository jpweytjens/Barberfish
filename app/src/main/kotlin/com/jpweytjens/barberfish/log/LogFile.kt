package com.jpweytjens.barberfish.log

import java.io.File

/**
 * The debug log on disk: lines go to [CURRENT] until the next one would take it past [capBytes],
 * then current becomes [PREVIOUS] and a fresh current starts. At most two files, so the log never
 * holds more than twice the cap. Not thread-safe: one writer, which is the file tree's thread.
 */
class LogFile(private val dir: File, private val capBytes: Long = 2L * 1024 * 1024) {
    private val current = File(dir, CURRENT)
    private val previous = File(dir, PREVIOUS)

    /**
     * Appends [line]. When it starts a fresh current file, the [header] lines go first, so either
     * file opens with them.
     */
    fun append(line: String, header: List<String> = emptyList()) {
        val bytes = (line + "\n").toByteArray(Charsets.UTF_8)
        dir.mkdirs()
        if (current.length() > 0 && current.length() + bytes.size > capBytes) {
            current.renameTo(previous)
            header.forEach { current.appendBytes((it + "\n").toByteArray(Charsets.UTF_8)) }
        }
        current.appendBytes(bytes)
    }

    fun size(): Long = current.length() + previous.length()

    /** Previous then current: the whole log, oldest line first. */
    fun joined(): ByteArray =
        listOf(previous, current)
            .filter { it.exists() }
            .fold(ByteArray(0)) { acc, f ->
                acc + f.readBytes()
            }

    fun delete() {
        current.delete()
        previous.delete()
    }

    companion object {
        const val CURRENT = "barberfish-current.log"
        const val PREVIOUS = "barberfish-previous.log"
    }
}
