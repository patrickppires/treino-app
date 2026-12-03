package br.com.malhou.ui

import java.text.Normalizer
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val localePt = Locale.forLanguageTag("pt-BR")
private val dateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", localePt)
private val dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", localePt)

fun formatEpoch(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(dateTimeFormatter)

fun formatIsoDate(iso: String): String = java.time.LocalDate.parse(iso).format(dateFormatter)

fun maskBirthInput(raw: String): String {
    val digits = raw.filter { it.isDigit() }.take(8)
    val out = StringBuilder()
    digits.forEachIndexed { index, char ->
        if (index == 2 || index == 4) out.append('/')
        out.append(char)
    }
    return out.toString()
}

fun birthInputToIso(text: String): String? {
    val match = Regex("""(\d{2})/(\d{2})/(\d{4})""").matchEntire(text) ?: return null
    val day = match.groupValues[1].toInt()
    val month = match.groupValues[2].toInt()
    val year = match.groupValues[3].toInt()
    return try {
        java.time.LocalDate.of(year, month, day).toString()
    } catch (_: java.time.DateTimeException) {
        null
    }
}

fun isoToBirthInput(iso: String): String {
    val date = java.time.LocalDate.parse(iso)
    return "%02d/%02d/%04d".format(date.dayOfMonth, date.monthValue, date.year)
}

fun String.foldPt(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD)
        .replace("\\p{Mn}+".toRegex(), "")
        .lowercase(localePt)

sealed class LoadParse {
    data class Ok(val kg: Double?) : LoadParse()

    data object Invalid : LoadParse()
}

fun parseLoad(text: String): LoadParse {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return LoadParse.Ok(null)
    val value = trimmed.replace(',', '.').toDoubleOrNull() ?: return LoadParse.Invalid
    return LoadParse.Ok(value)
}

fun formatKg(value: Double): String {
    val rounded = if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
    return rounded.replace('.', ',')
}
