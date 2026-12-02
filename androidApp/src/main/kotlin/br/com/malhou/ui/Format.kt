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
