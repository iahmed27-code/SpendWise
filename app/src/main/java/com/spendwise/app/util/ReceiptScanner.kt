package com.spendwise.app.util

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Locale

data class ReceiptScanResult(
    val amount: Double?,
    val dateMillis: Long?,
    val rawText: String
)

object ReceiptScanner {
    private val priorityKeywords = listOf(
        "grand total", "net total", "total due", "amount due", "total amount", "total", "balance due"
    )
    private val secondaryKeywords = listOf(
        "amount", "sum", "balance", "due", "paid", "subtotal", "mada", "visa", "mastercard", "cash"
    )
    private val amountRegex = Regex("""(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})|\d{1,7}(?:[.,]\d{1,2})?)""")
    private val dateRegexes = listOf(
        Regex("""(\d{4}[-/]\d{1,2}[-/]\d{1,2})""") to listOf("yyyy-MM-dd", "yyyy/MM/dd"),
        Regex("""(\d{1,2}[-/]\d{1,2}[-/]\d{4})""") to listOf("dd/MM/yyyy", "MM/dd/yyyy", "dd-MM-yyyy", "MM-dd-yyyy"),
        Regex("""(\d{1,2}[-/]\d{1,2}[-/]\d{2})""") to listOf("dd/MM/yy", "MM/dd/yy", "dd-MM-yy", "MM-dd-yy"),
        Regex("""(\d{1,2}\s+[A-Za-z]{3,9}\s+\d{4})""") to listOf("dd MMM yyyy", "dd MMMM yyyy"),
        Regex("""([A-Za-z]{3,9}\s+\d{1,2},?\s+\d{4})""") to listOf("MMM dd, yyyy", "MMM dd yyyy", "MMMM dd, yyyy")
    )

    suspend fun scanReceipt(context: Context, imageUri: Uri): ReceiptScanResult {
        val image = InputImage.fromFilePath(context, imageUri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val visionText = recognizer.process(image).await()
        val normalized = normalizeDigits(visionText.text)
        val extractedAmount = extractAmount(normalized)
        val extractedDate = extractDateMillis(normalized)
        return ReceiptScanResult(
            amount = extractedAmount,
            dateMillis = extractedDate,
            rawText = normalized
        )
    }

    private fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun extractAmount(text: String): Double? {
        val lines = text.lines()
        findAmountOnKeywordLines(lines, priorityKeywords)?.let { return it }
        findAmountOnKeywordLines(lines, secondaryKeywords)?.let { return it }

        val decimalRegex = Regex("""(\d{1,6}[.,]\d{2})""")
        val allDecimals = decimalRegex.findAll(text)
            .mapNotNull { it.groupValues[1].replace(",", ".").toDoubleOrNull() }
            .filter { it > 0.0 && it < 1000000.0 }
            .toList()
        if (allDecimals.isNotEmpty()) return allDecimals.maxOrNull()

        return amountRegex.findAll(text)
            .mapNotNull { parseAmountToken(it.groupValues[1]) }
            .filter { it > 0.0 && it < 1000000.0 }
            .maxOrNull()
    }

    private fun findAmountOnKeywordLines(lines: List<String>, keywords: List<String>): Double? {
        for (i in lines.indices.reversed()) {
            val lower = lines[i].lowercase(Locale.ENGLISH)
            if (keywords.any { lower.contains(it) }) {
                val sameLine = amountRegex.findAll(lines[i])
                    .mapNotNull { parseAmountToken(it.groupValues[1]) }
                    .filter { it > 0.0 }
                    .toList()
                if (sameLine.isNotEmpty()) return sameLine.last()

                if (i + 1 < lines.size) {
                    val nextLine = amountRegex.findAll(lines[i + 1])
                        .mapNotNull { parseAmountToken(it.groupValues[1]) }
                        .filter { it > 0.0 }
                        .toList()
                    if (nextLine.isNotEmpty()) return nextLine.first()
                }
            }
        }
        return null
    }

    private fun parseAmountToken(token: String): Double? {
        val cleaned = if (token.contains(",") && token.contains(".")) {
            token.replace(",", "")
        } else {
            token.replace(",", ".")
        }
        return cleaned.toDoubleOrNull()
    }

    fun extractDateMillis(text: String): Long? {
        for ((regex, formats) in dateRegexes) {
            val match = regex.find(text) ?: continue
            val candidate = match.groupValues[1]
            for (pattern in formats) {
                try {
                    val sdf = SimpleDateFormat(pattern, Locale.ENGLISH).apply {
                        isLenient = false
                    }
                    val parsed = sdf.parse(candidate)
                    if (parsed != null) return parsed.time
                } catch (_: Exception) {
                }
            }
        }
        return null
    }
}
