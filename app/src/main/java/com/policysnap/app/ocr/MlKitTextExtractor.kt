package com.policysnap.app.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MlKitTextExtractor(private val context: Context) {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun extractTextFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
        val image = InputImage.fromFilePath(context, uri)
        val result = recognizer.process(image).await()
        result.text
    }

    /**
     * Generates a realistic printed Indian policy premium receipt image locally so users
     * can test the complete ML Kit OCR -> parse -> edit -> Google Sheets pipeline immediately.
     */
    suspend fun createSampleReceiptUri(): Uri = withContext(Dispatchers.IO) {
        val width = 1080
        val height = 1320
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        canvas.drawColor(Color.WHITE)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B3B38")
        }
        canvas.drawRect(0f, 0f, width.toFloat(), 210f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CCFBF1")
            textSize = 28f
            typeface = Typeface.SANS_SERIF
        }
        canvas.drawText("LIC OF INDIA", 72f, 96f, titlePaint)
        canvas.drawText("Renewal Premium Payment Receipt", 72f, 152f, subtitlePaint)

        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 31f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 2f
        }

        val rows = listOf(
            "Customer Name" to "Rajesh Kumar Sharma",
            "Policy No" to "845219037",
            "Plan Name" to "Jeevan Anand (915)",
            "Mobile" to "+91 9820412345",
            "Receipt Date" to "30 Dec 2026",
            "Next Due Date" to "30 Dec 2027",
            "Total Premium" to "Rs. 24,850.00",
            "Status" to "Payment Successful"
        )

        var y = 278f
        rows.forEach { (label, value) ->
            canvas.drawText("$label: $value", 72f, y + 36f, valuePaint.apply {
                textSize = 31f
            })
            y += 66f
            canvas.drawLine(72f, y, width - 72f, y, dividerPaint)
            y += 46f
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 24f
            typeface = Typeface.SANS_SERIF
        }
        canvas.drawText("Thank you for paying your premium on time.", 72f, height - 100f, footerPaint)
        canvas.drawText("Sample receipt generated locally by PolicySnap.", 72f, height - 60f, footerPaint)

        val dir = File(context.cacheDir, "captures").apply { mkdirs() }
        val file = File(dir, "sample_receipt_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()
        Uri.fromFile(file)
    }
}
