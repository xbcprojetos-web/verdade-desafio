package com.example.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * VisualTransformation para formatação automática de data no padrão DD/MM/AAAA (00/00/0000).
 * O campo armazena apenas dígitos numéricos puros (máximo 8 dígitos), evitando deformações,
 * pulos de cursor e bugs ao digitar com teclados de software (Gboard, Samsung, etc).
 */
class DateMaskTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text.filter { it.isDigit() }.take(8)
        val builder = StringBuilder()
        for (i in raw.indices) {
            builder.append(raw[i])
            if (i == 1 || i == 3) {
                builder.append("/")
            }
        }
        val transformed = builder.toString()

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, raw.length)
                return when {
                    clamped <= 1 -> clamped
                    clamped <= 3 -> (clamped + 1).coerceAtMost(transformed.length)
                    clamped <= 8 -> (clamped + 2).coerceAtMost(transformed.length)
                    else -> transformed.length
                }
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, transformed.length)
                return when {
                    clamped <= 2 -> clamped.coerceAtMost(raw.length)
                    clamped <= 5 -> (clamped - 1).coerceAtMost(raw.length)
                    clamped <= 10 -> (clamped - 2).coerceAtMost(raw.length)
                    else -> raw.length
                }
            }
        }

        return TransformedText(AnnotatedString(transformed), offsetMapping)
    }
}

/**
 * Formata os dígitos brutos para formato persistente "DD/MM/AAAA".
 */
fun formatRawDigitsToDate(digits: String): String {
    val clean = digits.filter { it.isDigit() }.take(8)
    return when {
        clean.isEmpty() -> ""
        clean.length <= 2 -> clean
        clean.length <= 4 -> "${clean.substring(0, 2)}/${clean.substring(2)}"
        else -> "${clean.substring(0, 2)}/${clean.substring(2, 4)}/${clean.substring(4)}"
    }
}
