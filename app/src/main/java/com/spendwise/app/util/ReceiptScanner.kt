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
    private val totalKeywords = listOf("total", "amount", "sum", "balance", "due", "paid", "subtotal")
    private val amountRegex = Regex("""(\d{1,6}(?:[.,]\d{2}))""")
    private val dateRegexes = listOf(
        Regex("""(\d{4}[-/]\d{1,2}[-/]\d{1,2})""") to listOf("yyyy-MM-dd", "yyyy/MM/dd"),
        Regex("""(\d{1,2}[-/]\d{1,2}[-/]\d{4})""") to listOf("dd/MM/yyyy", "MM/dd/yyyy", "dd-MM-yyyy", "MM-dd-yyyy"),
        Regex("""(\d{1,2}[-/]\d{1,2}[-/]\d{2})""") to listOf("dd/MM/yy", "MM/dd/yy", "dd-MM-yy", "MM-dd-yy")
    )

    suspend fun scanReceipt(context: Context, imageUri: Uri): ReceiptScanResult {
        val image = InputImage.fromFilePath(context, imageUri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val visionText = recognizer.process(image).await()
        val rawText = visionText.text
        val extractedAmount = extractAmount(rawText)
        val extractedDate = extractDateMillis(rawText)
        return ReceiptScanResult(
            amount = extractedAmount,
            dateMillis = extractedDate,
            rawText = rawText
        )
    }

    fun extractAmount(text: String): Double? {
        val lines = text.lines()
        for (line in lines) {
            val lower = line.lowercase(Locale.ENGLISH)
            if (totalKeywords.any { lower.contains(it) }) {
                val matches = amountRegex.findAll(line).toList()
                if (matches.isNotEmpty()) {
                    val value = matches.last().groupValues[1].replace(",", ".").toDoubleOrNull()
                    if (value != null && value > 0.0) return value
                }
            }
        }
        val allAmounts = amountRegex.findAll(text)
            .mapNotNull { it.groupValues[1].replace(",", ".").toDoubleOrNull() }
            .filter { it > 0.0 }
            .toList()
        return allAmounts.maxOrNull()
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
