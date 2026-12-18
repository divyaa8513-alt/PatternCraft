package com.example.pdf

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.BackOpeningStyle
import com.example.model.BodyMeasurements
import com.example.model.DraftedPattern
import com.example.model.GarmentCategory
import com.example.model.MeasurementUnit
import com.example.model.NecklineStyle
import com.example.model.TailoringGuide
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

data class PdfExportResult(
    val fileName: String,
    val shareUri: Uri,
    val savedToDownloads: Boolean
)

object PdfGuideExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    fun exportGuidePdf(
        context: Context,
        category: GarmentCategory,
        measurements: BodyMeasurements,
        unit: MeasurementUnit,
        neckline: NecklineStyle,
        backOpening: BackOpeningStyle,
        pattern: DraftedPattern,
        guide: TailoringGuide
    ): PdfExportResult {
        val document = PdfDocument()
        try {
            // PAGE 1: Header, Measurement Table, 2D Drafting Blueprint & Formulas
            val page1Info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page1 = document.startPage(page1Info)
            drawPageOne(
                canvas = page1.canvas,
                category = category,
                measurements = measurements,
                unit = unit,
                neckline = neckline,
                backOpening = backOpening,
                pattern = pattern,
                guide = guide
            )
            document.finishPage(page1)

            // PAGE 2: Beginner-Friendly 4-Stage Cutting & Stitching Guide
            val page2Info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create()
            val page2 = document.startPage(page2Info)
            drawPageTwo(
                canvas = page2.canvas,
                category = category,
                unit = unit,
                neckline = neckline,
                backOpening = backOpening,
                guide = guide
            )
            document.finishPage(page2)

            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val fileName = "PatternCraft_${category.displayName}_$stamp.pdf"

            // Always save a clean shareable copy inside cache/guides/ for FileProvider opening/sharing
            val guidesDir = File(context.cacheDir, "guides").apply { mkdirs() }
            val cacheFile = File(guidesDir, fileName)
            FileOutputStream(cacheFile).use { out ->
                document.writeTo(out)
            }
            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheFile
            )

            // Also save directly to public Downloads via zero-permission MediaStore on Android 10+
            var savedDownloads = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/PatternCraft")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val downloadUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (downloadUri != null) {
                    resolver.openOutputStream(downloadUri)?.use { out ->
                        cacheFile.inputStream().use { input -> input.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(downloadUri, values, null, null)
                    savedDownloads = true
                }
            }

            return PdfExportResult(
                fileName = fileName,
                shareUri = shareUri,
                savedToDownloads = savedDownloads
            )
        } finally {
            document.close()
        }
    }

    private fun drawPageOne(
        canvas: Canvas,
        category: GarmentCategory,
        measurements: BodyMeasurements,
        unit: MeasurementUnit,
        neckline: NecklineStyle,
        backOpening: BackOpeningStyle,
        pattern: DraftedPattern,
        guide: TailoringGuide
    ) {
        val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18202B")
            textSize = 10f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18202B")
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D4E89")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#535D6B")
            textSize = 9.5f
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C9C1B0")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#F4F1EA")
            style = Paint.Style.FILL
        }

        // Top Architectural Title Block
        canvas.drawRect(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 56f, headerBgPaint)
        canvas.drawRect(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 56f, borderPaint)
        canvas.drawText("PATTERNCRAFT · ${category.displayName.uppercase()} DRAFTING BLUEPRINT", MARGIN + 12f, MARGIN + 24f, titlePaint)
        val styleLine = if (category.isLowerBodyOnly) {
            "Unit: ${unit.label} · Seam Allowance: ${unit.format(category.seamAllowanceCm)} · Fabric: ${guide.fabricMetersStandardWidth} m (44\")"
        } else {
            "Front: ${neckline.label} · Back: ${backOpening.label} · Fabric: ${guide.fabricMetersStandardWidth} m (44\")"
        }
        canvas.drawText(styleLine, MARGIN + 12f, MARGIN + 42f, mutedPaint)

        // Left Column: Personal Measurements Table
        var y = MARGIN + 76f
        canvas.drawText("PERSONAL MEASUREMENTS (${unit.symbol.uppercase()})", MARGIN, y, subtitlePaint)
        y += 8f
        val tableW = 210f
        val rowH = 22f
        val fields = category.requiredFields
        fields.forEachIndexed { idx, field ->
            val top = y + idx * rowH
            if (idx % 2 == 0) {
                canvas.drawRect(MARGIN, top, MARGIN + tableW, top + rowH, headerBgPaint)
            }
            canvas.drawRect(MARGIN, top, MARGIN + tableW, top + rowH, borderPaint)
            canvas.drawText(field.label, MARGIN + 8f, top + 15f, inkPaint)
            val valPaint = Paint(inkPaint).apply {
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(unit.format(measurements.get(field)), MARGIN + tableW - 8f, top + 15f, valPaint)
        }

        // Right Column: 2D Architectural Blueprint Box
        val bpLeft = MARGIN + tableW + 18f
        val bpTop = MARGIN + 68f
        val bpRight = PAGE_WIDTH - MARGIN
        val bpBottom = bpTop + 260f
        drawPdfBlueprint(canvas, bpLeft, bpTop, bpRight, bpBottom, category, measurements, neckline, pattern)

        // Formulas & Math Breakdown Section below
        var fy = max(y + fields.size * rowH + 26f, bpBottom + 24f)
        canvas.drawText("DRAFTING FORMULAS & MATH BREAKDOWN", MARGIN, fy, subtitlePaint)
        fy += 14f

        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D4E89")
            textSize = 9f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        pattern.nodes.forEach { node ->
            if (fy > PAGE_HEIGHT - MARGIN - 28f) return@forEach
            canvas.drawText("• ${node.segmentTitle}: ${unit.format(node.valueCm)}", MARGIN, fy, monoPaint)
            fy += 12f
            fy = drawWrappedText(canvas, "   Formula: ${node.formula} | ${node.mathBreakdown}", MARGIN, fy, PAGE_WIDTH - 2 * MARGIN, mutedPaint, 11.5f)
            fy += 4f
        }

        // Footer
        canvas.drawText("Generated by PatternCraft · Page 1 of 2", MARGIN, PAGE_HEIGHT - 18f, mutedPaint)
    }

    private fun drawPdfBlueprint(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        category: GarmentCategory,
        m: BodyMeasurements,
        neckline: NecklineStyle,
        pattern: DraftedPattern
    ) {
        val gridPaint = Paint().apply {
            color = Color.parseColor("#E3DDD1")
            strokeWidth = 0.6f
        }
        val boxBorder = Paint().apply {
            color = Color.parseColor("#C9C1B0")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRect(left, top, right, bottom, boxBorder)

        var gx = left + 16f
        while (gx < right) {
            canvas.drawLine(gx, top, gx, bottom, gridPaint)
            gx += 16f
        }
        var gy = top + 16f
        while (gy < bottom) {
            canvas.drawLine(left, gy, right, gy, gridPaint)
            gy += 16f
        }

        val pad = 22f
        val pLeft = left + pad
        val pTop = top + pad + 10f
        val pBottom = bottom - pad
        val pH = pBottom - pTop
        val aspect = (pattern.patternWidthCm / pattern.patternLengthCm).toFloat().coerceIn(0.32f, 0.9f)
        val pW = (pH * aspect).coerceAtMost(right - left - 2 * pad)

        val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18202B")
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
        }
        val foldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B64336")
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
            pathEffect = DashPathEffect(floatArrayOf(6f, 4f), 0f)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B64336")
            textSize = 8f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        val path = Path()
        if (category.isLowerBodyOnly) {
            path.moveTo(pLeft, pTop)
            path.lineTo(pLeft + pW * 0.62f, pTop)
            path.lineTo(pLeft + pW * 0.78f, pTop + pH * 0.25f)
            path.quadTo(pLeft + pW * 0.85f, pTop + pH * 0.34f, pLeft + pW, pTop + pH * 0.34f)
            path.lineTo(pLeft + pW * 0.82f, pBottom)
            path.lineTo(pLeft, pBottom)
            path.close()
            canvas.drawText("OUTSEAM GRAINLINE", pLeft, pTop - 6f, labelPaint)
        } else {
            val neckDrop = (neckline.dropCm / pattern.patternLengthCm).toFloat().coerceIn(0.08f, 0.35f) * pH
            val neckW = pW * 0.30f
            val shW = pW * 0.60f
            val armY = pTop + pH * 0.26f
            path.moveTo(pLeft, pTop + neckDrop)
            path.quadTo(pLeft + neckW * 0.85f, pTop + neckDrop, pLeft + neckW, pTop)
            path.lineTo(pLeft + shW, pTop + pH * 0.03f)
            path.quadTo(pLeft + shW * 0.9f, armY, pLeft + pW * 0.84f, armY)
            path.lineTo(pLeft + pW, pBottom)
            path.lineTo(pLeft, pBottom)
            path.close()
            canvas.drawText("CUT ON FOLD", pLeft, pTop - 6f, labelPaint)
        }
        canvas.drawPath(path, cutPaint)
        canvas.drawLine(pLeft, pTop - 2f, pLeft, pBottom + 4f, foldPaint)

        // Dimension node dots
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D4E89")
            style = Paint.Style.FILL
        }
        pattern.nodes.forEach { node ->
            if (node.id != "sleeve") {
                val nx = pLeft + node.anchorX * pW
                val ny = pTop + node.anchorY * pH
                canvas.drawCircle(nx, ny, 3.2f, dotPaint)
            }
        }
    }

    private fun drawPageTwo(
        canvas: Canvas,
        category: GarmentCategory,
        unit: MeasurementUnit,
        neckline: NecklineStyle,
        backOpening: BackOpeningStyle,
        guide: TailoringGuide
    ) {
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18202B")
            textSize = 16f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val stagePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D4E89")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18202B")
            textSize = 10f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#535D6B")
            textSize = 9.5f
        }

        var y = MARGIN + 16f
        canvas.drawText("${category.displayName.uppercase()} — BEGINNER STEP-BY-STEP GUIDE", MARGIN, y, titlePaint)
        y += 16f
        val designNote = if (category.isLowerBodyOnly) {
            "Unit: ${unit.label} · Wide/Standard Fabric: ${guide.fabricMetersWideWidth}m / ${guide.fabricMetersStandardWidth}m"
        } else {
            "Neckline: ${neckline.label} · Back: ${backOpening.label} · Fabric: ${guide.fabricMetersStandardWidth}m"
        }
        canvas.drawText(designNote, MARGIN, y, mutedPaint)
        y += 20f

        canvas.drawText("TOOLS CHECKLIST", MARGIN, y, stagePaint)
        y += 14f
        val toolsLine = guide.toolsNeeded.joinToString("  •  ")
        y = drawWrappedText(canvas, toolsLine, MARGIN, y, PAGE_WIDTH - 2 * MARGIN, bodyPaint, 13f)
        y += 14f

        guide.stages.forEach { section ->
            if (y > PAGE_HEIGHT - MARGIN - 40f) return@forEach
            canvas.drawText(section.stage.title.uppercase(), MARGIN, y, stagePaint)
            y += 14f
            section.steps.forEachIndexed { idx, step ->
                if (y > PAGE_HEIGHT - MARGIN - 20f) return@forEachIndexed
                y = drawWrappedText(
                    canvas = canvas,
                    text = "${idx + 1}. $step",
                    x = MARGIN + 8f,
                    startY = y,
                    maxWidth = PAGE_WIDTH - 2 * MARGIN - 8f,
                    paint = bodyPaint,
                    lineHeight = 13.5f
                )
                y += 3f
            }
            y += 10f
        }

        canvas.drawText("Generated by PatternCraft · Page 2 of 2", MARGIN, PAGE_HEIGHT - 18f, mutedPaint)
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        paint: Paint,
        lineHeight: Float
    ): Float {
        val words = text.split(" ")
        var line = StringBuilder()
        var y = startY
        for (word in words) {
            val testLine = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(testLine) > maxWidth && line.isNotEmpty()) {
                canvas.drawText(line.toString(), x, y, paint)
                y += lineHeight
                line = StringBuilder(word)
            } else {
                line = StringBuilder(testLine)
            }
        }
        if (line.isNotEmpty()) {
            canvas.drawText(line.toString(), x, y, paint)
            y += lineHeight
        }
        return y
    }
}
