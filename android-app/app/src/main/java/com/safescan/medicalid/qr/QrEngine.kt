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
import android.text.TextPaint
import android.text.TextUtils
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
     * Renders a sharp 1080x1920 lockscreen-ready Emergency Medical ID card PNG natively on device.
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

        // Ambient cyan radial glow behind QR
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width / 2f, 840f, 520f,
                intArrayOf(Color.argb(64, 0, 213, 236), Color.argb(16, 0, 180, 200), Color.TRANSPARENT),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(width / 2f, 840f, 520f, glowPaint)

        // Subtle grid pattern + frame
        val frameRect = RectF(44f, 44f, width - 44f, height - 44f)
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.argb(95, 0, 213, 236)
        }
        canvas.drawRoundRect(frameRect, 44f, 44f, framePaint)

        // Corner accent brackets
        drawCornerBrackets(canvas, 44f, 44f, width - 44f, height - 44f, 70f)

        // 2. Header shield emblem + Brand
        drawShieldEmblem(canvas, 128f, 134f, 42f)

        val boldType = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val regType = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = boldType
        }
        canvas.drawText("SAFESCAN", 188f, 140f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00D5EC")
            textSize = 20f
            typeface = boldType
            letterSpacing = 0.06f
        }
        canvas.drawText("EMERGENCY MEDICAL ID", 188f, 174f, subPaint)

        // Red SOS pill (top right)
        val sosRect = RectF(width - 270f, 102f, width - 86f, 154f)
        val sosPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DC2626") }
        canvas.drawRoundRect(sosRect, 26f, 26f, sosPaint)
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = boldType
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("SOS / ICE", sosRect.centerX(), sosRect.centerY() + 8f, pillTextPaint)

        // Divider
        val divPaint = Paint().apply {
            color = Color.argb(38, 255, 255, 255)
            strokeWidth = 2f
        }
        canvas.drawLine(90f, 210f, width - 90f, 210f, divPaint)

        // 3. Patient Summary Box
        val pBox = RectF(84f, 238f, width - 84f, 470f)
        val pFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(232, 15, 23, 42) }
        val pBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.argb(80, 0, 213, 236)
        }
        canvas.drawRoundRect(pBox, 28f, 28f, pFill)
        canvas.drawRoundRect(pBox, 28f, 28f, pBorder)

        val nameTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 48f
            typeface = boldType
        }
        val ellipsizedName = TextUtils.ellipsize(profile.name, nameTextPaint, width - 260f, TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipsizedName, 124f, 308f, nameTextPaint)

        // Blood pill
        val bloodRect = RectF(124f, 336f, 368f, 388f)
        canvas.drawRoundRect(bloodRect, 26f, 26f, sosPaint)
        canvas.drawText("BLOOD: ${profile.bloodType}", bloodRect.centerX(), bloodRect.centerY() + 8f, pillTextPaint)

        // Allergies pill
        val hasAllergies = profile.allergies.isNotEmpty()
        val allergyRect = RectF(386f, 336f, width - 124f, 388f)
        val allergyBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (hasAllergies) Color.argb(65, 239, 68, 68) else Color.argb(60, 16, 185, 129)
        }
        canvas.drawRoundRect(allergyRect, 26f, 26f, allergyBgPaint)
        val allergyTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (hasAllergies) Color.parseColor("#FCA5A5") else Color.parseColor("#6EE7B7")
            textSize = 21f
            typeface = boldType
        }
        val allergyRaw = if (hasAllergies) "ALLERGIES: ${profile.allergies.joinToString(", ")}" else "NO KNOWN ALLERGIES"
        val allergyLabel = TextUtils.ellipsize(allergyRaw, allergyTextPaint, allergyRect.width() - 32f, TextUtils.TruncateAt.END).toString()
        val aw = allergyTextPaint.measureText(allergyLabel)
        canvas.drawText(allergyLabel, allergyRect.centerX() - aw / 2f, allergyRect.centerY() + 7f, allergyTextPaint)

        val condPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(200, 226, 232, 240)
            textSize = 22f
            typeface = regType
        }
        val condLine = buildString {
            if (profile.organDonor) append("ORGAN DONOR  •  ")
            if (profile.conditions.isNotBlank()) append("Conditions: ${profile.conditions}")
            else append("Paramedics: Scan QR code below for offline medical info & ICE contacts")
        }
        val ellipsizedCond = TextUtils.ellipsize(condLine, condPaint, width - 256f, TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipsizedCond, 124f, 438f, condPaint)

        // 4. Center QR White Card
        val qrOuter = RectF(150f, 502f, width - 150f, 1170f)
        val qrOuterFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(242, 10, 17, 30) }
        val qrOuterBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.argb(150, 0, 213, 236)
        }
        canvas.drawRoundRect(qrOuter, 36f, 36f, qrOuterFill)
        canvas.drawRoundRect(qrOuter, 36f, 36f, qrOuterBorder)

        val scanTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00D5EC")
            textSize = 23f
            typeface = boldType
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText("SCAN WITHOUT UNLOCKING PHONE", width / 2f, 558f, scanTitle)

        val qrWhiteBox = RectF(260f, 588f, width - 260f, 1148f)
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(qrWhiteBox, 26f, 26f, whitePaint)

        val qrBmp = generateQrBitmap(profile.buildShareUrl(compact = false), profile.buildShareUrl(compact = true), 520)
        val dstQr = RectF(qrWhiteBox.left + 20f, qrWhiteBox.top + 20f, qrWhiteBox.right - 20f, qrWhiteBox.bottom - 20f)
        canvas.drawBitmap(qrBmp, null, dstQr, Paint(Paint.FILTER_BITMAP_FLAG))

        // 5. Primary ICE Emergency Contacts Box
        val iceBox = RectF(84f, 1210f, width - 84f, 1690f)
        canvas.drawRoundRect(iceBox, 28f, 28f, pFill)
        canvas.drawRoundRect(iceBox, 28f, 28f, pBorder)

        val iceHdrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#10B981")
            textSize = 24f
            typeface = boldType
            letterSpacing = 0.07f
        }
        canvas.drawText("EMERGENCY CONTACTS (ICE)", 124f, 1266f, iceHdrPaint)

        val contactsToShow = profile.contacts.take(3)
        var cy = 1310f
        contactsToShow.forEach { contact ->
            val rowRect = RectF(120f, cy, width - 120f, cy + 104f)
            val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(180, 30, 41, 59) }
            canvas.drawRoundRect(rowRect, 20f, 20f, rowPaint)

            val cNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 30f
                typeface = boldType
            }
            val cMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00D5EC")
                textSize = 26f
                typeface = boldType
            }
            val titleTxt = "${contact.name} (${contact.relation})"
            canvas.drawText(
                TextUtils.ellipsize(titleTxt, cNamePaint, rowRect.width() - 48f, TextUtils.TruncateAt.END).toString(),
                148f,
                cy + 44f,
                cNamePaint
            )
            canvas.drawText(contact.phone, 148f, cy + 84f, cMetaPaint)
            cy += 118f
        }

        // 6. Footer safety banner
        val footerRect = RectF(84f, 1732f, width - 84f, 1834f)
        val footerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(55, 0, 213, 236) }
        canvas.drawRoundRect(footerRect, 22f, 22f, footerBg)
        val fText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f
            typeface = boldType
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("WORKS 100% OFFLINE • NATIONAL SOS: 112 • AMBULANCE: 108", width / 2f, footerRect.centerY() + 8f, fText)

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
        canvas.drawRoundRect(RectF(cx - 5f, cy - 16f, cx + 5f, cy + 16f), 3f, 3f, crossPaint)
        canvas.drawRoundRect(RectF(cx - 16f, cy - 5f, cx + 16f, cy + 5f), 3f, 3f, crossPaint)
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
