package com.jpweytjens.barberfish.log

private val unescapes = escapes.entries.associate { (char, escaped) -> escaped[1] to char }

/**
 * The fields of one logfmt line, the reverse of [logfmtRecord]: quoted values are unescaped, and a
 * word without `=` is skipped.
 */
fun parseLogfmt(line: String): Map<String, String> {
    // By hand rather than with a Regex: the export page reads every line of the log, and for 3.4 MB
    // of it a regex took 15 s on a Karoo 3, in a release build, where this takes half a second.
    val fields = LinkedHashMap<String, String>()
    var at = 0
    while (at < line.length) {
        val keyEnd = line.indexFrom(at) { isSpace(it) || it == '"' || it == '=' }
        if (keyEnd > at && line.getOrNull(keyEnd) == '=') {
            val start = keyEnd + 1
            val end = valueEnd(line, start)
            fields[line.substring(at, keyEnd)] = unquoted(line.substring(start, end))
            at = end
        }
        // On to the next word, past whatever of this one is not a field.
        at = line.indexFrom(line.indexFrom(at, ::isSpace)) { !isSpace(it) }
    }
    return fields
}

private fun isSpace(c: Char): Boolean = c == ' ' || c in '\t'..'\r'

private inline fun String.indexFrom(start: Int, matches: (Char) -> Boolean): Int {
    var i = start
    while (i < length && !matches(this[i])) i++
    return i
}

/** Where the value from [start] ends: past its closing quote, or at the next space or quote. */
private fun valueEnd(line: String, start: Int): Int {
    if (line.getOrNull(start) == '"') {
        var i = start + 1
        while (i < line.length && line[i] != '"') i += if (line[i] == '\\') 2 else 1
        // A quote that never closes leaves the value empty.
        return if (i < line.length) i + 1 else start
    }
    return line.indexFrom(start) { isSpace(it) || it == '"' }
}

private fun unquoted(value: String): String {
    val inner = if (value.startsWith('"')) value.substring(1, value.length - 1) else value
    return if ('\\' in inner && inner.length < value.length) unescaped(inner) else inner
}

private fun unescaped(text: String): String = buildString {
    var i = 0
    while (i < text.length) {
        val escaped = text[i] == '\\'
        if (escaped) i++
        append(if (escaped) unescapes[text[i]] ?: text[i] else text[i])
        i++
    }
}
