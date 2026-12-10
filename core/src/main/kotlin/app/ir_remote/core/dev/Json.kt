package app.ir_remote.core.dev

/**
 * Minimal JSON reader and writer for import and export. Data only: the result is plain maps, lists, strings,
 * numbers, booleans and null, and nothing in it is ever evaluated. Numbers parse to [Long] when they are integers.
 */
object Json {
    class ParseException(message: String) : Exception(message)

    fun parse(text: String): Any? {
        val p = Parser(text)
        p.skip()
        val v = p.value(0)
        p.skip()
        if (p.i != text.length) throw ParseException("Unexpected text at ${p.i}")
        return v
    }

    fun write(value: Any?, indent: Boolean = true): String = StringBuilder().also { write(it, value, if (indent) 0 else -1) }.toString()

    private fun write(sb: StringBuilder, v: Any?, level: Int) {
        val nl = if (level >= 0) "\n" + "  ".repeat(level + 1) else ""
        val end = if (level >= 0) "\n" + "  ".repeat(level) else ""
        val next = if (level >= 0) level + 1 else -1
        when (v) {
            null -> sb.append("null")
            is String -> quote(sb, v)
            is Boolean, is Int, is Long -> sb.append(v.toString())
            is Map<*, *> -> if (v.isEmpty()) sb.append("{}") else {
                sb.append('{')
                v.entries.forEachIndexed { i, (k, x) ->
                    if (i > 0) sb.append(',')
                    sb.append(nl); quote(sb, k.toString()); sb.append(if (level >= 0) ": " else ":"); write(sb, x, next)
                }
                sb.append(end).append('}')
            }
            is List<*> -> if (v.isEmpty()) sb.append("[]") else if (v.all { it is Int || it is Long }) {
                sb.append('[').append(v.joinToString(", ")).append(']')
            } else {
                sb.append('[')
                v.forEachIndexed { i, x -> if (i > 0) sb.append(','); sb.append(nl); write(sb, x, next) }
                sb.append(end).append(']')
            }
            else -> throw IllegalArgumentException("Cannot write ${v::class.simpleName}")
        }
    }

    private fun quote(sb: StringBuilder, s: String) {
        sb.append('"')
        for (c in s) when {
            c == '"' -> sb.append("\\\"")
            c == '\\' -> sb.append("\\\\")
            c == '\n' -> sb.append("\\n")
            c == '\r' -> sb.append("\\r")
            c == '\t' -> sb.append("\\t")
            c < ' ' -> sb.append("\\u%04x".format(c.code))
            else -> sb.append(c)
        }
        sb.append('"')
    }

    private class Parser(val s: String) {
        var i = 0

        fun skip() { while (i < s.length && s[i].isWhitespace()) i++ }

        fun value(depth: Int): Any? {
            if (depth > 64) throw ParseException("Nested too deeply")
            if (i >= s.length) throw ParseException("Unexpected end")
            return when (val c = s[i]) {
                '{' -> obj(depth)
                '[' -> arr(depth)
                '"' -> str()
                't' -> lit("true", true)
                'f' -> lit("false", false)
                'n' -> lit("null", null)
                else -> if (c == '-' || c.isDigit()) num() else throw ParseException("Unexpected '$c' at $i")
            }
        }

        fun lit(word: String, v: Any?): Any? {
            if (!s.startsWith(word, i)) throw ParseException("Unexpected text at $i")
            i += word.length
            return v
        }

        fun num(): Any {
            val st = i
            if (s[i] == '-') i++
            while (i < s.length && (s[i].isDigit() || s[i] in ".eE+-")) i++
            val t = s.substring(st, i)
            return t.toLongOrNull() ?: t.toDoubleOrNull() ?: throw ParseException("Bad number '$t'")
        }

        fun str(): String {
            i++
            val sb = StringBuilder()
            while (true) {
                if (i >= s.length) throw ParseException("Unterminated string")
                val c = s[i++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (i >= s.length) throw ParseException("Unterminated string")
                        when (val e = s[i++]) {
                            '"', '\\', '/' -> sb.append(e)
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'u' -> {
                                val hex = s.substring(i, minOf(i + 4, s.length))
                                sb.append((hex.toIntOrNull(16) ?: throw ParseException("Bad escape")).toChar())
                                i += 4
                            }
                            else -> throw ParseException("Bad escape '\\$e'")
                        }
                    }
                    else -> sb.append(c)
                }
            }
        }

        fun arr(depth: Int): List<Any?> {
            i++
            val out = ArrayList<Any?>()
            skip()
            if (i < s.length && s[i] == ']') { i++; return out }
            while (true) {
                skip(); out += value(depth + 1); skip()
                if (i >= s.length) throw ParseException("Unterminated array")
                when (s[i++]) { ',' -> continue; ']' -> return out; else -> throw ParseException("Expected , or ] at ${i - 1}") }
            }
        }

        fun obj(depth: Int): Map<String, Any?> {
            i++
            val out = LinkedHashMap<String, Any?>()
            skip()
            if (i < s.length && s[i] == '}') { i++; return out }
            while (true) {
                skip()
                if (i >= s.length || s[i] != '"') throw ParseException("Expected key at $i")
                val k = str(); skip()
                if (i >= s.length || s[i++] != ':') throw ParseException("Expected : at ${i - 1}")
                skip(); out[k] = value(depth + 1); skip()
                if (i >= s.length) throw ParseException("Unterminated object")
                when (s[i++]) { ',' -> continue; '}' -> return out; else -> throw ParseException("Expected , or } at ${i - 1}") }
            }
        }
    }
}
