package ir.baios.toolbox.suite

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.security.SecureRandom
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

internal val random = SecureRandom()
internal fun normalizeDigits(s: String): String = s.map { c ->
    when (c) {
        in '۰'..'۹' -> ('0'.code + (c - '۰')).toChar()
        in '٠'..'٩' -> ('0'.code + (c - '٠')).toChar()
        '٫' -> '.'
        else -> c
    }
}.joinToString("").replace("٬", "")

internal class Inputs(private val values: List<String>) {
    operator fun get(index: Int): String = values[index]
    fun n(i: Int): Double = normalizeDigits(this[i].trim()).toDoubleOrNull()?.takeIf { it.isFinite() } ?: error("number")
    fun nonnegative(i: Int): Double = n(i).also { require(it >= 0.0) }
    fun positive(i: Int): Double = n(i).also { require(it > 0.0) }
    fun int(i: Int, min: Int, max: Int): Int = (normalizeDigits(this[i].trim()).toIntOrNull() ?: error("integer")).also { require(it in min..max) }
    fun date(i: Int): LocalDate = LocalDate.parse(normalizeDigits(this[i].trim()))
    fun lines(i: Int): List<String> = this[i].lines().map { it.trim() }.filter { it.isNotEmpty() }
    fun numbers(i: Int): List<Double> = normalizeDigits(this[i]).trim().split(Regex("[\\s,;،]+"))
        .filter { it.isNotBlank() }.map { it.toDoubleOrNull()?.takeIf { it.isFinite() } ?: error("number") }
        .also { require(it.isNotEmpty() && it.size <= 10000) }
}
internal fun fmt(n: Double): String {
    require(n.isFinite())
    return BigDecimal.valueOf(n).round(MathContext(12)).stripTrailingZeros().toPlainString()
}
internal fun money(n: Double): String {
    require(n.isFinite())
    return BigDecimal.valueOf(n).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
}
internal fun generatePassword(length: Int): String {
    require(length in 12..128)
    val groups = listOf("ABCDEFGHJKLMNPQRSTUVWXYZ", "abcdefghijkmnopqrstuvwxyz", "23456789", "!@#%&*+-=?")
    val all = groups.joinToString("")
    val result = groups.map { it[random.nextInt(it.length)] }.toMutableList()
    repeat(length - result.size) { result += all[random.nextInt(all.length)] }
    java.util.Collections.shuffle(result, random)
    return result.joinToString("")
}

/* RFC-style quoting, embedded newlines and escaped double quotes; bounded rows and columns. */
internal fun parseCsv(input: String, delimiter: Char = ','): List<List<String>> {
    require(input.isNotEmpty())
    val rows = mutableListOf<List<String>>()
    val row = mutableListOf<String>()
    val cell = StringBuilder()
    var quoted = false
    var afterQuote = false
    var i = 0
    fun endCell() {
        row.add(cell.toString())
        require(row.size <= 300)
        cell.clear()
        afterQuote = false
    }
    fun endRow() {
        endCell()
        rows.add(row.toList())
        require(rows.size <= 1000)
        row.clear()
    }
    while (i < input.length) {
        val c = input[i]
        if (quoted) {
            if (c == '"') {
                if (i + 1 < input.length && input[i + 1] == '"') { cell.append('"'); i++ }
                else { quoted = false; afterQuote = true }
            } else cell.append(c)
        } else when {
            c == delimiter -> endCell()
            c == '\r' || c == '\n' -> {
                endRow()
                if (c == '\r' && i+1 < input.length && input[i+1] == '\n') i++
            }
            c == '"' && cell.isEmpty() && !afterQuote -> quoted = true
            c == '"' || afterQuote -> error("malformed CSV")
            else -> cell.append(c)
        }
        i++
    }
    require(!quoted)
    if (row.isNotEmpty() || cell.isNotEmpty() || afterQuote || (!input.endsWith('\n') && !input.endsWith('\r'))) endRow()
    require(rows.isNotEmpty())
    return rows
}
internal fun encodeCsv(rows: List<List<String>>, delimiter: Char = ','): String {
    require(rows.sumOf { it.size } <= 100000)
    return rows.joinToString("\n") { row ->
        row.joinToString(delimiter.toString()) { cell ->
            if (cell.any { it == delimiter || it == '"' || it == '\n' || it == '\r' }) "\"" + cell.replace("\"", "\"\"") + "\"" else cell
        }
    }
}
internal fun parseJson(input: String): Any {
    val tokener = JSONTokener(input.trim())
    val value = tokener.nextValue() ?: JSONObject.NULL
    require(tokener.nextClean() == '\u0000')
    return value
}
internal fun renderJson(value: Any, pretty: Boolean): String = when(value) {
    is JSONObject -> if (pretty) value.toString(2) else value.toString()
    is JSONArray -> if (pretty) value.toString(2) else value.toString()
    is String -> JSONObject.quote(value)
    else -> value.toString()
}
internal fun formatJson(input: String, mode: String): String {
    val value = parseJson(input)
    return if (mode == "اعتبارسنجی") "قابل پردازش با تجزیه‌گر JSON" else renderJson(value, mode == "خوانا")
}
internal fun sortJson(value: Any, depth: Int = 0): Any {
    require(depth < 100)
    return when(value) {
        is JSONObject -> JSONObject().apply {
            value.keys().asSequence().toList().sorted().forEach { put(it, sortJson(value.get(it),depth+1)) }
        }
        is JSONArray -> JSONArray().apply { for(i in 0 until value.length()) put(sortJson(value.get(i),depth+1)) }
        else -> value
    }
}
internal fun csvToJson(input: String): String {
    val rows = parseCsv(input)
    val header = rows.first()
    require(header.all { it.isNotBlank() } && header.distinct().size == header.size)
    val result = JSONArray()
    rows.drop(1).forEach { row ->
        require(row.size == header.size)
        result.put(JSONObject().apply { header.forEachIndexed { i,key -> put(key,row[i]) } })
    }
    return result.toString(2)
}
internal fun jsonToCsv(input: String): String {
    val array = parseJson(input) as? JSONArray ?: error("array")
    require(array.length() in 1..1000)
    val entries = List(array.length()) { i -> array.getJSONObject(i) }
    val keys = entries.flatMap { it.keys().asSequence().toList() }.distinct()
    require(keys.isNotEmpty() && keys.size <= 300 && keys.size * entries.size <= 100000)
    return encodeCsv(listOf(keys) + entries.map { obj -> keys.map { key ->
        if (!obj.has(key) || obj.isNull(key)) "" else obj.get(key).also { require(it !is JSONObject && it !is JSONArray) }.toString()
    } })
}
