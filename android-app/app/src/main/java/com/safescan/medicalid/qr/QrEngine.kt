package com.safescan.medicalid.qr

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.safescan.medicalid.data.MedicalProfile
import java.io.File
import java.io.FileOutputStream

object QrEngine {

    fun generateQrBitmap(payload: String, fallbackPayload: String? = null, sizePx: Int = 640): Bitmap {
        val candidates = buildList {
            add(payload to ErrorCorrectionLevel.M)
            add(payload to ErrorCorrectionLevel.L)
            if (!fallbackPayload.isNullOrBlank() && fallbackPayload != payload) {
                add(fallbackPayload to ErrorCorrectionLevel.M)
                add(fallbackPayload to ErrorCorrectionLevel.L)
            }
        }
        val writer = QRCodeWriter()
        for ((text, ecLevel) in candidates) {
            val matrix = runCatching {
                writer.encode(
                    text,
                    BarcodeFormat.QR_CODE,
                    sizePx,
                    sizePx,
                    mapOf(
                        EncodeHintType.ERROR_CORRECTION to ecLevel,
                        EncodeHintType.MARGIN to 2,
                        EncodeHintType.CHARACTER_SET to "UTF-8"
                    )
                )
            }.getOrNull() ?: continue

            val w = matrix.width
            val h = matrix.height
            val pixels = IntArray(w * h)
            for (y in 0 until h) {
                val offset = y * w
                for (x in 0 until w) {
                    pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
        }
        return Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
        }
    }

    /**
     * Renders a privacy-safe 1080x1920 Lock Screen QR Wallpaper (QR code only — hides mobile numbers
     * and personal medical details on the locked screen until a responder scans it).
     */
    fun renderEmergencyCardBitmap(profile: MedicalProfile): Bitmap {
        val width = 1080
        val height = 1920
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Deep navy slate vertical gradient background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(Color.parseColor("#070D18"), Color.parseColor("#0B1528"), Color.parseColor("#050A12")),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Ambient cyan radial glow centered behind the QR card (clock-safe lower-middle zone)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width / 2f, 1020f, 520f,
                intArrayOf(Color.argb(64, 0, 213, 236), Color.argb(16, 0, 180, 200), Color.TRANSPARENT),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(width / 2f, 1020f, 520f, glowPaint)

        // Sleek outer frame + corner brackets (top 0..500 stays dark/clear for lock-screen clock)
        val frameRect = RectF(44f, 44f, width - 44f, height - 44f)
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.argb(72, 0, 213, 236)
        }
        canvas.drawRoundRect(frameRect, 44f, 44f, framePaint)
        drawCornerBrackets(canvas, 44f, 44f, width - 44f, height - 44f, 68f)

        val boldType = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val regType = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

        // 2. Non-personal SafeScan identifier pill (keeps Android lock-screen clock clear above y=520)
        val pillRect = RectF(width / 2f - 285f, 528f, width / 2f + 285f, 602f)
        val glassFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 10, 17, 30) }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.argb(140, 0, 213, 236)
        }
        canvas.drawRoundRect(pillRect, 37f, 37f, glassFill)
        canvas.drawRoundRect(pillRect, 37f, 37f, pillBorder)

        drawShieldEmblem(canvas, pillRect.left + 52f, pillRect.centerY(), 20f)

        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 23f
            typeface = boldType
            letterSpacing = 0.06f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("SAFESCAN • EMERGENCY ID", pillRect.centerX() + 20f, pillRect.centerY() + 8f, badgeTextPaint)

        // 3. Center High-Contrast QR Card (QR ONLY — zero personal text or mobile numbers)
        val qrOuter = RectF(135f, 636f, width - 135f, 1436f)
        val qrOuterFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(245, 10, 17, 30) }
        val qrOuterBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.argb(175, 0, 213, 236)
        }
        canvas.drawRoundRect(qrOuter, 42f, 42f, qrOuterFill)
        canvas.drawRoundRect(qrOuter, 42f, 42f, qrOuterBorder)
        drawCornerBrackets(canvas, 152f, 653f, width - 152f, 1419f, 44f)

        val qrWhiteBox = RectF(190f, 686f, width - 190f, 1386f)
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(qrWhiteBox, 30f, 30f, whitePaint)

        val qrBmp = generateQrBitmap(profile.buildShareUrl(compact = false), profile.buildShareUrl(compact = true), 640)
        val dstQr = RectF(qrWhiteBox.left + 28f, qrWhiteBox.top + 28f, qrWhiteBox.right - 28f, qrWhiteBox.bottom - 28f)
        canvas.drawBitmap(qrBmp, null, dstQr, Paint(Paint.FILTER_BITMAP_FLAG))

        // 4. Minimal anonymous scan prompt below QR (bottom y=1560..1920 stays clear for shortcuts/fingerprint)
        val scanPromptPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00D5EC")
            textSize = 26f
            typeface = boldType
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText("SCAN QR CODE • WORKS OFFLINE", width / 2f, 1492f, scanPromptPaint)

        val privacyNotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 21f
            typeface = regType
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Medical details & ICE numbers open only when scanned", width / 2f, 1532f, privacyNotePaint)

        return bitmap
    }

    private fun drawCornerBrackets(canvas: Canvas, l: Float, t: Float, r: Float, b: Float, len: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 9f
            color = Color.parseColor("#00D5EC")
            strokeCap = Paint.Cap.ROUND
        }
        val off = 18f
        // Top-left
        canvas.drawLine(l + off, t + off + len, l + off, t + off, p)
        canvas.drawLine(l + off, t + off, l + off + len, t + off, p)
        // Top-right
        canvas.drawLine(r - off - len, t + off, r - off, t + off, p)
        canvas.drawLine(r - off, t + off, r - off, t + off + len, p)
        // Bottom-left
        canvas.drawLine(l + off, b - off - len, l + off, b - off, p)
        canvas.drawLine(l + off, b - off, l + off + len, b - off, p)
        // Bottom-right
        canvas.drawLine(r - off - len, b - off, r - off, b - off, p)
        canvas.drawLine(r - off, b - off - len, r - off, b - off, p)
    }

    private fun drawShieldEmblem(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val shieldPath = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r * 0.88f, cy - r * 0.56f)
            quadTo(cx + r * 0.88f, cy + r * 0.45f, cx, cy + r * 1.02f)
            quadTo(cx - r * 0.88f, cy + r * 0.45f, cx - r * 0.88f, cy - r * 0.56f)
            close()
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 0, 213, 236) }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = Color.parseColor("#00D5EC")
        }
        canvas.drawPath(shieldPath, fill)
        canvas.drawPath(shieldPath, stroke)

        val crossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val barHalfLen = r * 0.38f
        val barHalfThick = r * 0.12f
        canvas.drawRoundRect(RectF(cx - barHalfThick, cy - barHalfLen, cx + barHalfThick, cy + barHalfLen), 3f, 3f, crossPaint)
        canvas.drawRoundRect(RectF(cx - barHalfLen, cy - barHalfThick, cx + barHalfLen, cy + barHalfThick), 3f, 3f, crossPaint)
    }

    fun setAsLockScreenWallpaper(context: Context, cardBitmap: Bitmap): Pair<Boolean, String> {
        return runCatching {
            val wm = WallpaperManager.getInstance(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                wm.setBitmap(cardBitmap, null, true, WallpaperManager.FLAG_LOCK)
                true to "Emergency QR Card set as your Lock Screen Wallpaper!"
            } else {
                wm.setBitmap(cardBitmap)
                true to "Emergency QR Card set as wallpaper!"
            }
        }.getOrElse {
            false to "Please save the card and set it as Lock Screen from Gallery."
        }
    }

    fun saveCardToGallery(context: Context, cardBitmap: Bitmap, profileName: String): Boolean {
        val safeName = profileName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifEmpty { "EmergencyID" }
        val fileName = "SafeScan_${safeName}_${System.currentTimeMillis()}.png"
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/SafeScan")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    cardBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                true
            }.getOrDefault(false)
        } else {
            // Legacy devices (API 24-28): trigger share chooser with saved cache PNG to avoid storage permission
            shareCardBitmap(context, cardBitmap, profileName)
            true
        }
    }

    fun shareCardBitmap(context: Context, cardBitmap: Bitmap, profileName: String) {
        runCatching {
            val cardsDir = File(context.cacheDir, "cards").apply { mkdirs() }
            val file = File(cardsDir, "safescan_emergency_card.png")
            FileOutputStream(file).use { out ->
                cardBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "$profileName — SafeScan Emergency Medical ID")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Save or Share Emergency Card"))
        }
    }

    fun decodeQrFromBitmap(bitmap: Bitmap): String? {
        val scaled = if (bitmap.width > 1200 || bitmap.height > 1200) {
            val ratio = 1200f / maxOf(bitmap.width, bitmap.height)
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * ratio).toInt(), (bitmap.height * ratio).toInt(), true)
        } else {
            bitmap
        }
        val intArray = IntArray(scaled.width * scaled.height)
        scaled.getPixels(intArray, 0, scaled.width, 0, 0, scaled.width, scaled.height)
        val source = RGBLuminanceSource(scaled.width, scaled.height, intArray)
        return tryDecodeSources(source)
    }

    fun decodeQrFromYuv(data: ByteArray, width: Int, height: Int): String? {
        val source = PlanarYUVLuminanceSource(data, width, height, 0, 0, width, height, false)
        return tryDecodeSources(source)
    }

    private fun tryDecodeSources(source: com.google.zxing.LuminanceSource): String? {
        val reader = MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                    DecodeHintType.TRY_HARDER to true
                )
            )
        }
        return runCatching {
            reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
        }.getOrElse {
            runCatching {
                reader.decodeWithState(BinaryBitmap(HybridBinarizer(source.invert()))).text
            }.getOrNull()
        }
    }
}
