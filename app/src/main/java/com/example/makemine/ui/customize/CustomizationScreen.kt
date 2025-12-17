@file:Suppress("SpellCheckingInspection")
package com.example.makemine.ui.customize

import android.annotation.SuppressLint
import android.content.ContentValues
import android.graphics.Bitmap as AndroidBitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Base64
import android.view.View
import android.webkit.WebView
import android.webkit.WebSettings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import android.graphics.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.makemine.data.CartRepository
import com.example.makemine.data.FirebaseAuthRepository
import com.example.makemine.data.FirebaseStorageHelper
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.core.view.drawToBitmap
import com.example.makemine.R
import com.example.makemine.ui.components.ScreenGradientBackground
import com.example.makemine.ui.theme.LightBlueEnd
import com.example.makemine.ui.theme.LightBlueStart
import kotlin.math.max
import kotlin.math.min

// Utilities: Auto remove flat background (white, light gray, or any near-uniform color from image borders)
// Updated to use exact shirt color for blending instead of white
private fun chromaKeyWhiteToAlpha(src: AndroidBitmap, threshold: Int = 245, soften: Int = 18, shirtColor: Color? = null): AndroidBitmap {
    val w = src.width
    val h = src.height
    val out = src.copy(AndroidBitmap.Config.ARGB_8888, true)
    val pixels = IntArray(w * h)
    out.getPixels(pixels, 0, w, 0, 0, w, h)

    // 1) Sample border pixels to estimate background color
    var accR = 0; var accG = 0; var accB = 0; var count = 0
    fun sample(x: Int, y: Int) {
        if (x in 0 until w && y in 0 until h) {
            val c = pixels[y * w + x]
            accR += (c ushr 16) and 0xFF
            accG += (c ushr 8) and 0xFF
            accB += c and 0xFF
            count++
        }
    }
    val stepX = (w / 10).coerceAtLeast(1)
    val stepY = (h / 10).coerceAtLeast(1)
    for (x in 0 until w step stepX) { sample(x, 0); sample(x, h - 1) }
    for (y in 0 until h step stepY) { sample(0, y); sample(w - 1, y) }
    val bgR = if (count > 0) accR / count else 255
    val bgG = if (count > 0) accG / count else 255
    val bgB = if (count > 0) accB / count else 255

    // If border is very bright and desaturated, treat as whiteish
    val bgMax = maxOf(bgR, bgG, bgB)
    val bgMin = minOf(bgR, bgG, bgB)
    val bgChroma = bgMax - bgMin
    val isWhiteish = bgMax >= (threshold - 10) && bgChroma <= 20

    // 2) Walk pixels and knock out background using either white/gray rule or auto bg color tolerance
    val tol = 42 // base tolerance for color difference to bg (more aggressive)
    for (i in pixels.indices) {
        val c = pixels[i]
        val r = (c ushr 16) and 0xFF
        val g = (c ushr 8) and 0xFF
        val b = c and 0xFF

        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val chroma = max - min
        val luminance = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        val saturation = if (max == 0) 0f else chroma.toFloat() / max.toFloat()

        val nearWhite = r >= threshold && g >= threshold && b >= threshold
        val nearLightGray = (max >= (threshold - 24)) && (chroma <= 22)

        val dR = kotlin.math.abs(r - bgR)
        val dG = kotlin.math.abs(g - bgG)
        val dB = kotlin.math.abs(b - bgB)
        val dist = maxOf(dR, dG, dB) // Chebyshev distance is cheap
        val nearBgColor = dist <= tol

        // Also treat very bright, low-saturation pixels as background
        val brightDesaturated = (luminance >= 0.90f && saturation <= 0.22f)

        if (nearWhite || nearLightGray || (!isWhiteish && nearBgColor) || brightDesaturated) {
            // Blend with exact shirt color instead of making fully transparent
            if (shirtColor != null) {
                val shirtR = (shirtColor.red * 255).toInt().coerceIn(0, 255)
                val shirtG = (shirtColor.green * 255).toInt().coerceIn(0, 255)
                val shirtB = (shirtColor.blue * 255).toInt().coerceIn(0, 255)
                
                // Use exact shirt color for background pixels
                pixels[i] = (0xFF shl 24) or (shirtR shl 16) or (shirtG shl 8) or shirtB
            } else {
                // Fully transparent on clear background (fallback)
                pixels[i] = (0x00 shl 24) or (r shl 16) or (g shl 8) or b
            }
        } else if (
            // Feather edges for bright or near-bg pixels
            (r >= threshold - soften && g >= threshold - soften && b >= threshold - soften) ||
            (!isWhiteish && dist <= tol + 18)
        ) {
            val base = if (!isWhiteish) (255 - (dist * 7)).coerceIn(0, 255) else (255 - max + (threshold - soften)).coerceIn(0, 255)
            if (shirtColor != null && base < 255) {
                // Blend with exact shirt color for semi-transparent pixels
                val shirtR = (shirtColor.red * 255).toInt().coerceIn(0, 255)
                val shirtG = (shirtColor.green * 255).toInt().coerceIn(0, 255)
                val shirtB = (shirtColor.blue * 255).toInt().coerceIn(0, 255)
                
                val a = base
                // Mix the shirt color with the original pixel based on alpha
                val alpha = (255 - a) / 255f
                val blendedR = (shirtR * alpha + r * (1 - alpha)).toInt().coerceIn(0, 255)
                val blendedG = (shirtG * alpha + g * (1 - alpha)).toInt().coerceIn(0, 255)
                val blendedB = (shirtB * alpha + b * (1 - alpha)).toInt().coerceIn(0, 255)
                
                pixels[i] = (a shl 24) or (blendedR shl 16) or (blendedG shl 8) or blendedB
            } else {
                val a = base
                pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
    }
    out.setPixels(pixels, 0, w, 0, 0, w, h)
    return out
}

private fun capturePreviewBitmap(rootView: View, bounds: Rect, maxDimPx: Int = 1024): AndroidBitmap? {
    val w = bounds.width()
    val h = bounds.height()
    if (w <= 0 || h <= 0) return null

    val scale = min(1f, maxDimPx.toFloat() / max(w, h).toFloat())
    val outW = (w * scale).toInt().coerceAtLeast(1)
    val outH = (h * scale).toInt().coerceAtLeast(1)

    val bitmap = AndroidBitmap.createBitmap(outW, outH, AndroidBitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.scale(scale, scale)
    canvas.translate(-bounds.left.toFloat(), -bounds.top.toFloat())
    rootView.draw(canvas)
    return bitmap
}

private fun flattenOnWhite(src: AndroidBitmap): AndroidBitmap {
    val out = AndroidBitmap.createBitmap(src.width, src.height, AndroidBitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    canvas.drawColor(android.graphics.Color.WHITE)
    canvas.drawBitmap(src, 0f, 0f, null)
    return out
}

private fun captureTShirtPreview(
    context: android.content.Context,
    productType: String,
    sleeve: SleeveType,
    baseColor: Color,
    fabric: Fabric,
    addons: List<AddOn>,
    sizePx: Int = 420
): AndroidBitmap {
    val bmp = AndroidBitmap.createBitmap(sizePx, sizePx, AndroidBitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    
    // Draw background gradient (same as UI)
    val gradient = android.graphics.LinearGradient(
        0f, 0f, 0f, sizePx.toFloat(),
        intArrayOf(
            android.graphics.Color.argb(255, 247, 247, 247), // F7F7F7
            android.graphics.Color.argb(255, 234, 234, 234)  // EAEAEA
        ),
        null,
        android.graphics.Shader.TileMode.CLAMP
    )
    val bgPaint = android.graphics.Paint().apply {
        shader = gradient
    }
    canvas.drawRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat(), bgPaint)
    
    // Draw rounded corners (same as UI)
    val cornerRadius = 20f * (sizePx / 420f) // Scale corner radius
    val cornerPaint = android.graphics.Paint().apply {
        color = android.graphics.Color.TRANSPARENT
        isAntiAlias = true
        xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
    }
    canvas.drawRoundRect(android.graphics.RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), cornerRadius, cornerRadius, cornerPaint)
    
    // Reset xfermode for normal drawing
    cornerPaint.xfermode = null
    
    // Use exact same logic as TShirtPreview
    val w = sizePx.toFloat()
    val h = sizePx.toFloat()
    
    // Base body size (same as UI)
    var bodyWidth = w * 0.65f * 0.95f // Account for fillMaxWidth(0.95f)
    var bodyHeight = h * 0.75f
    // In oversized mode, scale the entire shirt
    if (sleeve == SleeveType.OVERSIZED) {
        val scale = 1.12f
        bodyWidth *= scale
        bodyHeight *= scale
    }
    val bodyLeft = (w - bodyWidth) / 2f
    val bodyTop = (h - bodyHeight) / 2f + h * 0.02f

    val shirtColor = android.graphics.Color.argb(
        255,
        (baseColor.red * 255).toInt().coerceIn(0, 255),
        (baseColor.green * 255).toInt().coerceIn(0, 255),
        (baseColor.blue * 255).toInt().coerceIn(0, 255)
    )
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        style = android.graphics.Paint.Style.FILL
        this.color = shirtColor
    }
    val outline = android.graphics.Paint().apply {
        isAntiAlias = true
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 6f
        this.color = android.graphics.Color.argb(120, 0, 0, 0)
    }

    // Draw sleeves (same as UI)
    when (productType) {
        "Night Dress" -> {
            // Night dress shape
            val dressPath = android.graphics.Path().apply {
                moveTo(bodyLeft, bodyTop)
                lineTo(bodyLeft + bodyWidth * 0.15f, bodyTop - bodyHeight * 0.05f)
                lineTo(bodyLeft + bodyWidth * 0.35f, bodyTop)
                lineTo(bodyLeft + bodyWidth * 0.65f, bodyTop)
                lineTo(bodyLeft + bodyWidth * 0.85f, bodyTop - bodyHeight * 0.05f)
                lineTo(bodyLeft + bodyWidth, bodyTop)
                lineTo(bodyLeft + bodyWidth * 0.95f, bodyTop + bodyHeight * 0.45f)
                lineTo(bodyLeft + bodyWidth * 0.85f, bodyTop + bodyHeight)
                lineTo(bodyLeft + bodyWidth * 0.15f, bodyTop + bodyHeight)
                lineTo(bodyLeft + bodyWidth * 0.05f, bodyTop + bodyHeight * 0.45f)
                close()
            }
            canvas.drawPath(dressPath, paint)
            canvas.drawPath(dressPath, outline)
        }
        else -> {
            // T-shirt sleeves (same as UI)
            val sleeveWidth = bodyWidth * 0.46f
            val sleeveHeight = bodyHeight * 0.26f
            val sleeveTop = bodyTop + h * 0.02f
            
            // Left sleeve
            drawRoundRectOnCanvas(canvas, bodyLeft - sleeveWidth * 0.85f, sleeveTop, sleeveWidth, sleeveHeight, 28f, shirtColor)
            // Right sleeve  
            drawRoundRectOnCanvas(canvas, bodyLeft + bodyWidth - sleeveWidth * 0.15f, sleeveTop, sleeveWidth, sleeveHeight, 28f, shirtColor)
            
            // Main body (same as UI)
            val bodyPath = android.graphics.Path().apply {
                moveTo(bodyLeft, bodyTop + bodyHeight * 0.15f)
                lineTo(bodyLeft - bodyWidth * 0.08f, bodyTop + bodyHeight * 0.1f)
                lineTo(bodyLeft - bodyWidth * 0.06f, bodyTop + bodyHeight * 0.05f)
                lineTo(bodyLeft - bodyWidth * 0.02f, bodyTop)
                lineTo(bodyLeft + bodyWidth * 0.08f, bodyTop - bodyHeight * 0.03f)
                lineTo(bodyLeft + bodyWidth * 0.25f, bodyTop)
                lineTo(bodyLeft + bodyWidth * 0.35f, bodyTop + bodyHeight * 0.02f)
                lineTo(bodyLeft + bodyWidth * 0.65f, bodyTop + bodyHeight * 0.02f)
                lineTo(bodyLeft + bodyWidth * 0.75f, bodyTop)
                lineTo(bodyLeft + bodyWidth * 0.92f, bodyTop - bodyHeight * 0.03f)
                lineTo(bodyLeft + bodyWidth * 0.98f, bodyTop)
                lineTo(bodyLeft + bodyWidth + bodyWidth * 0.02f, bodyTop + bodyHeight * 0.05f)
                lineTo(bodyLeft + bodyWidth + bodyWidth * 0.06f, bodyTop + bodyHeight * 0.1f)
                lineTo(bodyLeft + bodyWidth, bodyTop + bodyHeight * 0.15f)
                lineTo(bodyLeft + bodyWidth * 0.95f, bodyTop + bodyHeight)
                lineTo(bodyLeft + bodyWidth * 0.85f, bodyTop + bodyHeight)
                lineTo(bodyLeft + bodyWidth * 0.15f, bodyTop + bodyHeight)
                lineTo(bodyLeft + bodyWidth * 0.05f, bodyTop + bodyHeight)
                close()
            }
            canvas.drawPath(bodyPath, paint)
            canvas.drawPath(bodyPath, outline)
        }
    }

    fun colorToAndroid(c: Color): Int {
        return android.graphics.Color.argb(
            255,
            (c.red * 255).toInt().coerceIn(0, 255),
            (c.green * 255).toInt().coerceIn(0, 255),
            (c.blue * 255).toInt().coerceIn(0, 255)
        )
    }

    // Draw add-ons (same as UI)
    addons.forEach { addOn ->
        canvas.save()
        // Position add-ons relative to the body area like in UI preview
        val bitmapX = bodyLeft + bodyWidth * 0.5f + addOn.offsetX
        val bitmapY = bodyTop + bodyHeight * 0.3f + addOn.offsetY
        
        canvas.translate(bitmapX, bitmapY)
        canvas.rotate(addOn.rotationDeg)
        canvas.scale(addOn.scale, addOn.scale)

        when (addOn.type) {
            AddOnType.Text -> {
                val textPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    style = android.graphics.Paint.Style.FILL
                    color = colorToAndroid(addOn.textStyles.color)
                    textAlign = android.graphics.Paint.Align.CENTER
                    textSize = android.util.TypedValue.applyDimension(
                        android.util.TypedValue.COMPLEX_UNIT_SP,
                        addOn.textStyles.fontSize.toFloat(),
                        context.resources.displayMetrics
                    )
                    typeface = when (addOn.textStyles.fontFamily) {
                        com.example.makemine.ui.customize.FontFamily.SANS_SERIF -> android.graphics.Typeface.SANS_SERIF
                        com.example.makemine.ui.customize.FontFamily.SERIF -> android.graphics.Typeface.SERIF
                        com.example.makemine.ui.customize.FontFamily.MONOSPACE -> android.graphics.Typeface.MONOSPACE
                        com.example.makemine.ui.customize.FontFamily.CURSIVE -> android.graphics.Typeface.defaultFromStyle(android.graphics.Typeface.ITALIC)
                        else -> android.graphics.Typeface.DEFAULT
                    }
                    isFakeBoldText = true
                }
                canvas.drawText(addOn.text, 0f, 0f, textPaint)
            }
            AddOnType.Pocket -> {
                val pocketPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    style = android.graphics.Paint.Style.FILL
                    color = if (addOn.bgBlend) shirtColor else android.graphics.Color.argb(255, 189, 189, 189)
                }
                val w = 90f * (sizePx / 420f)
                val h = 100f * (sizePx / 420f)
                drawRoundRectOnCanvas(canvas, -w / 2f, -h / 2f, w, h, 14f, pocketPaint.color)
            }
            AddOnType.Logo, AddOnType.Embroidery -> {
                val uriStr = addOn.imageUri
                if (uriStr.isNotBlank()) {
                    val srcBmp: AndroidBitmap? = runCatching {
                        if (uriStr.startsWith("file:///android_asset/")) {
                            val rel = uriStr.removePrefix("file:///android_asset/")
                            context.assets.open(rel).use { s -> BitmapFactory.decodeStream(s) }
                        } else {
                            context.contentResolver.openInputStream(uriStr.toUri())?.use { s ->
                                BitmapFactory.decodeStream(s)
                            }
                        }
                    }.getOrNull()
                    srcBmp?.let { bmp ->
                        val processed = if (addOn.bgBlend) {
                            chromaKeyWhiteToAlpha(
                                src = bmp,
                                threshold = addOn.chromaKeyThreshold.coerceAtMost(240),
                                soften = 25,
                                shirtColor = baseColor
                            )
                        } else {
                            bmp
                        }

                        val baseSize = (64f * (sizePx / 420f)).toInt().coerceAtLeast(1)
                        val targetW = baseSize
                        val targetH = ((processed.height.toFloat() / processed.width.toFloat()) * baseSize)
                            .toInt()
                            .coerceAtLeast(1)
                        val scaled = AndroidBitmap.createScaledBitmap(processed, targetW, targetH, true)

                        canvas.drawBitmap(scaled, -scaled.width / 2f, -scaled.height / 2f, null)
                    }
                }
            }
        }
        canvas.restore()
    }
    
    return bmp
}

private fun renderCustomizationPreviewBitmap(
    context: android.content.Context,
    productType: String,
    baseColor: Color,
    addons: List<AddOn>,
    sizePx: Int = 420
): AndroidBitmap {
    val bmp = AndroidBitmap.createBitmap(sizePx, sizePx, AndroidBitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(android.graphics.Color.WHITE)

    // Use exact same logic as TShirtPreview
    val w = sizePx.toFloat()
    val h = sizePx.toFloat()
    
    // Base body size (same as UI)
    var bodyWidth = w * 0.65f
    var bodyHeight = h * 0.75f
    // In oversized mode, scale the entire shirt, not just the sleeves
    if (productType != "Night Dress") {
        val scale = 1.12f // Assuming oversized for now
        bodyWidth *= scale
        bodyHeight *= scale
    }
    val bodyLeft = (w - bodyWidth) / 2f
    val bodyTop = (h - bodyHeight) / 2f + h * 0.02f

    val shirtColor = android.graphics.Color.argb(
        255,
        (baseColor.red * 255).toInt().coerceIn(0, 255),
        (baseColor.green * 255).toInt().coerceIn(0, 255),
        (baseColor.blue * 255).toInt().coerceIn(0, 255)
    )
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        style = android.graphics.Paint.Style.FILL
        this.color = shirtColor
    }
    val outline = android.graphics.Paint().apply {
        isAntiAlias = true
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 6f
        this.color = android.graphics.Color.argb(120, 0, 0, 0)
    }

    // Draw sleeves (same as UI)
    when (productType) {
        "Night Dress" -> {
            // Night dress shape
            val dressPath = android.graphics.Path().apply {
                moveTo(bodyLeft, bodyTop)
                lineTo(bodyLeft + bodyWidth * 0.15f, bodyTop - bodyHeight * 0.05f)
                lineTo(bodyLeft + bodyWidth * 0.35f, bodyTop)
                lineTo(bodyLeft + bodyWidth * 0.65f, bodyTop)
                lineTo(bodyLeft + bodyWidth * 0.85f, bodyTop - bodyHeight * 0.05f)
                lineTo(bodyLeft + bodyWidth, bodyTop)
                lineTo(bodyLeft + bodyWidth * 0.95f, bodyTop + bodyHeight * 0.45f)
                lineTo(bodyLeft + bodyWidth * 0.85f, bodyTop + bodyHeight)
                lineTo(bodyLeft + bodyWidth * 0.15f, bodyTop + bodyHeight)
                lineTo(bodyLeft + bodyWidth * 0.05f, bodyTop + bodyHeight * 0.45f)
                close()
            }
            canvas.drawPath(dressPath, paint)
            canvas.drawPath(dressPath, outline)
        }
        else -> {
            // T-shirt sleeves (same as UI)
            val sleeveWidth = bodyWidth * 0.46f
            val sleeveHeight = bodyHeight * 0.26f
            val sleeveTop = bodyTop + h * 0.02f
            
            // Left sleeve
            drawRoundRectOnCanvas(canvas, bodyLeft - sleeveWidth * 0.85f, sleeveTop, sleeveWidth, sleeveHeight, 28f, shirtColor)
            // Right sleeve  
            drawRoundRectOnCanvas(canvas, bodyLeft + bodyWidth - sleeveWidth * 0.15f, sleeveTop, sleeveWidth, sleeveHeight, 28f, shirtColor)
            
            // Main body (same as UI)
            val bodyPath = android.graphics.Path().apply {
                moveTo(bodyLeft, bodyTop + bodyHeight * 0.15f)
                lineTo(bodyLeft - bodyWidth * 0.08f, bodyTop + bodyHeight * 0.1f)
                lineTo(bodyLeft - bodyWidth * 0.06f, bodyTop + bodyHeight * 0.05f)
                lineTo(bodyLeft - bodyWidth * 0.02f, bodyTop)
                lineTo(bodyLeft + bodyWidth * 0.08f, bodyTop - bodyHeight * 0.03f)
                lineTo(bodyLeft + bodyWidth * 0.25f, bodyTop)
                lineTo(bodyLeft + bodyWidth * 0.35f, bodyTop + bodyHeight * 0.02f)
                lineTo(bodyLeft + bodyWidth * 0.65f, bodyTop + bodyHeight * 0.02f)
                lineTo(bodyLeft + bodyWidth * 0.75f, bodyTop)
                lineTo(bodyLeft + bodyWidth * 0.92f, bodyTop - bodyHeight * 0.03f)
                lineTo(bodyLeft + bodyWidth * 0.98f, bodyTop)
                lineTo(bodyLeft + bodyWidth + bodyWidth * 0.02f, bodyTop + bodyHeight * 0.05f)
                lineTo(bodyLeft + bodyWidth + bodyWidth * 0.06f, bodyTop + bodyHeight * 0.1f)
                lineTo(bodyLeft + bodyWidth, bodyTop + bodyHeight * 0.15f)
                lineTo(bodyLeft + bodyWidth * 0.95f, bodyTop + bodyHeight)
                lineTo(bodyLeft + bodyWidth * 0.85f, bodyTop + bodyHeight)
                lineTo(bodyLeft + bodyWidth * 0.15f, bodyTop + bodyHeight)
                lineTo(bodyLeft + bodyWidth * 0.05f, bodyTop + bodyHeight)
                close()
            }
            canvas.drawPath(bodyPath, paint)
            canvas.drawPath(bodyPath, outline)
        }
    }

    fun colorToAndroid(c: Color): Int {
        return android.graphics.Color.argb(
            255,
            (c.red * 255).toInt().coerceIn(0, 255),
            (c.green * 255).toInt().coerceIn(0, 255),
            (c.blue * 255).toInt().coerceIn(0, 255)
        )
    }

    // Draw add-ons (same as UI)
    addons.forEach { addOn ->
        canvas.save()
        // Position add-ons relative to the body area like in UI preview
        val bitmapX = bodyLeft + bodyWidth * 0.5f + addOn.offsetX
        val bitmapY = bodyTop + bodyHeight * 0.3f + addOn.offsetY
        
        canvas.translate(bitmapX, bitmapY)
        canvas.rotate(addOn.rotationDeg)
        canvas.scale(addOn.scale, addOn.scale)

        when (addOn.type) {
            AddOnType.Text -> {
                val textPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    style = android.graphics.Paint.Style.FILL
                    color = colorToAndroid(addOn.textStyles.color)
                    textAlign = android.graphics.Paint.Align.CENTER
                    textSize = android.util.TypedValue.applyDimension(
                        android.util.TypedValue.COMPLEX_UNIT_SP,
                        addOn.textStyles.fontSize.toFloat(),
                        context.resources.displayMetrics
                    )
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
                canvas.drawText(addOn.text, 0f, 0f, textPaint)
            }
            AddOnType.Pocket -> {
                val pocketPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    style = android.graphics.Paint.Style.FILL
                    color = if (addOn.bgBlend) shirtColor else android.graphics.Color.argb(255, 189, 189, 189)
                }
                val w = 90f
                val h = 100f
                drawRoundRectOnCanvas(canvas, -w / 2f, -h / 2f, w, h, 14f, pocketPaint.color)
            }
            AddOnType.Logo, AddOnType.Embroidery -> {
                val uriStr = addOn.imageUri
                if (uriStr.isNotBlank()) {
                    val srcBmp: AndroidBitmap? = runCatching {
                        if (uriStr.startsWith("file:///android_asset/")) {
                            val rel = uriStr.removePrefix("file:///android_asset/")
                            context.assets.open(rel).use { s -> BitmapFactory.decodeStream(s) }
                        } else {
                            context.contentResolver.openInputStream(uriStr.toUri())?.use { s ->
                                BitmapFactory.decodeStream(s)
                            }
                        }
                    }.getOrNull()
                    srcBmp?.let { bmp ->
                        val processed = if (addOn.bgBlend) {
                            chromaKeyWhiteToAlpha(
                                src = bmp,
                                threshold = addOn.chromaKeyThreshold.coerceAtMost(240),
                                soften = 25,
                                shirtColor = baseColor
                            )
                        } else {
                            bmp
                        }

                        val baseSize = (64f * (sizePx / 420f)).toInt().coerceAtLeast(1)
                        val targetW = baseSize
                        val targetH = ((processed.height.toFloat() / processed.width.toFloat()) * baseSize)
                            .toInt()
                            .coerceAtLeast(1)
                        val scaled = AndroidBitmap.createScaledBitmap(processed, targetW, targetH, true)

                        canvas.drawBitmap(scaled, -scaled.width / 2f, -scaled.height / 2f, null)
                    }
                }
            }
        }

        canvas.restore()
    }

    return bmp
}

private fun drawRoundRectOnCanvas(canvas: Canvas, left: Float, top: Float, width: Float, height: Float, radius: Float, color: Int) {
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        style = android.graphics.Paint.Style.FILL
        this.color = color
    }
    android.graphics.RectF(left, top, left + width, top + height).let { rect ->
        canvas.drawRoundRect(rect, radius, radius, paint)
    }
}

private fun savePreviewJpegToInternalStorage(context: android.content.Context, bitmap: AndroidBitmap): String? {
    return runCatching {
        val dir = File(context.filesDir, "cart_previews").apply { mkdirs() }
        val file = File(dir, "preview_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            flattenOnWhite(bitmap).compress(AndroidBitmap.CompressFormat.JPEG, 85, out)
        }
        Uri.fromFile(file).toString()
    }.getOrNull()
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun NightDress3DPreview(selectedColor: Color, logoDataUrl: String?) {
    val context = LocalContext.current
    var pageLoaded by remember { mutableStateOf(false) }
    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.cacheMode = WebSettings.LOAD_NO_CACHE
            settings.allowFileAccess = true
            @Suppress("DEPRECATION")
            run {
                settings.allowFileAccessFromFileURLs = true
                settings.allowUniversalAccessFromFileURLs = true
            }
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            webViewClient = object : android.webkit.WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) { pageLoaded = true }
            }
            loadUrl("file:///android_asset/nightdress.html")
        }
    }

    fun toHex(c: Color): String {
        val r = (c.red * 255).toInt().coerceIn(0, 255)
        val g = (c.green * 255).toInt().coerceIn(0, 255)
        val b = (c.blue * 255).toInt().coerceIn(0, 255)
        return String.format("#%02X%02X%02X", r, g, b)
    }

    LaunchedEffect(pageLoaded, selectedColor) {
        if (pageLoaded) {
            val hex = toHex(selectedColor)
            webView.evaluateJavascript("window.DressAPI && DressAPI.setColor('$hex')", null)
        }
    }
    LaunchedEffect(pageLoaded, logoDataUrl) {
        if (pageLoaded) {
            val url = logoDataUrl ?: ""
            webView.evaluateJavascript("window.DressAPI && DressAPI.setLogo('$url')", null)
        }
    }

    AndroidView(
        factory = { webView },
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Shirt3DPreview(selectedColor: Color, logoDataUrl: String?) {
    val context = LocalContext.current
    var pageLoaded by remember { mutableStateOf(false) }
    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.cacheMode = WebSettings.LOAD_NO_CACHE
            settings.allowFileAccess = true
            @Suppress("DEPRECATION")
            run {
                settings.allowFileAccessFromFileURLs = true
                settings.allowUniversalAccessFromFileURLs = true
            }
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            webViewClient = object : android.webkit.WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) { pageLoaded = true }
            }
            loadUrl("file:///android_asset/shirt.html")
        }
    }

    fun toHex(c: Color): String {
        val r = (c.red * 255).toInt().coerceIn(0, 255)
        val g = (c.green * 255).toInt().coerceIn(0, 255)
        val b = (c.blue * 255).toInt().coerceIn(0, 255)
        return String.format("#%02X%02X%02X", r, g, b)
    }

    LaunchedEffect(pageLoaded, selectedColor) {
        if (pageLoaded) {
            val hex = toHex(selectedColor)
            webView.evaluateJavascript("window.ShirtAPI && ShirtAPI.setColor('$hex')", null)
        }
    }
    LaunchedEffect(pageLoaded, logoDataUrl) {
        if (pageLoaded) {
            val url = logoDataUrl ?: ""
            webView.evaluateJavascript("window.ShirtAPI && ShirtAPI.setLogo('$url')", null)
        }
    }

    AndroidView(
        factory = { webView },
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
    )
}

private fun AndroidBitmap?.asImageBitmapSafe(): ImageBitmap? = this?.asImageBitmap()

@Composable
fun CustomizationScreen(onBack: () -> Unit = {}, editingCartItem: CartRepository.CartItem? = null, onNavigateToPayment: (CartRepository.CartItem) -> Unit = {}) {
    var selected by remember { mutableStateOf("T-Shirt") }

    // Step states
    var sleeve by remember { mutableStateOf(SleeveType.HALF) }
    // Default base color is black (constant)
    val baseColor = Color(0xFF212121)
    var customColor by remember { mutableStateOf<Color?>(null) }
    var fabric by remember { mutableStateOf(Fabric.Cotton) }
    var addons by remember { mutableStateOf(listOf<AddOn>()) }
    var selectedAddOnId by remember { mutableStateOf<Long?>(null) }
    // Text dialog state
    var showTextDialog by remember { mutableStateOf(false) }
    var inputText by remember { mutableStateOf(TextFieldValue("")) }
    var selectedFont by remember { mutableStateOf(com.example.makemine.ui.customize.FontFamily.DEFAULT) }
    var selectedFontSize by remember { mutableStateOf(16) }
    var selectedTextColor by remember { mutableStateOf(Color.Black) }
    var showEmbroiderySheet by remember { mutableStateOf(false) }
    var replaceTargetId by remember { mutableStateOf<Long?>(null) }

    val context = LocalContext.current
    val rootView = LocalView.current
    val scope = rememberCoroutineScope()
    var previewBounds by remember { mutableStateOf(android.graphics.Rect(0, 0, 0, 0)) }
    var tshirtBounds by remember { mutableStateOf(android.graphics.Rect(0, 0, 0, 0)) }
    var use3D by remember { mutableStateOf(false) }

    // Load customizations from editing cart item if available
    LaunchedEffect(editingCartItem) {
        editingCartItem?.let { cartItem ->
            // Debug: Log the cart item data
            android.util.Log.d("CustomizationScreen", "Loading cart item: ${cartItem.name}")
            android.util.Log.d("CustomizationScreen", "Customizations: ${cartItem.customizations}")
            
            // Load add-ons first
            val loadedAddons = mutableListOf<AddOn>()
            var addonIndex = 0
            
            while (true) {
                val textKey = "addon_${addonIndex}_text"
                val typeKey = "addon_${addonIndex}_type"
                val imageUriKey = "addon_${addonIndex}_image_uri"
                
                if (cartItem.customizations.containsKey(textKey) || 
                    cartItem.customizations.containsKey(typeKey)) {
                    
                    val text = cartItem.customizations[textKey] ?: ""
                    val typeStr = cartItem.customizations[typeKey] ?: "Text"
                    val imageUri = cartItem.customizations[imageUriKey] ?: ""
                    val offsetX = cartItem.customizations["addon_${addonIndex}_offset_x"]?.toFloatOrNull() ?: 0f
                    val offsetY = cartItem.customizations["addon_${addonIndex}_offset_y"]?.toFloatOrNull() ?: 0f
                    val scale = cartItem.customizations["addon_${addonIndex}_scale"]?.toFloatOrNull() ?: 1f
                    val rotation = cartItem.customizations["addon_${addonIndex}_rotation"]?.toFloatOrNull() ?: 0f
                    
                    val type = when (typeStr) {
                        "Logo" -> AddOnType.Logo
                        "Embroidery" -> AddOnType.Embroidery
                        "Pocket" -> AddOnType.Pocket
                        else -> AddOnType.Text
                    }
                    
                    val addOn = AddOn(
                        id = System.currentTimeMillis() + addonIndex,
                        type = type,
                        text = text,
                        imageUri = imageUri,
                        offsetX = offsetX,
                        offsetY = offsetY,
                        scale = scale,
                        rotationDeg = rotation
                    )
                    
                    loadedAddons.add(addOn)
                    android.util.Log.d("CustomizationScreen", "Loaded addon: $type, text: $text")
                    
                    addonIndex++
                } else {
                    break
                }
            }
            
            addons = loadedAddons
            
            // Load basic customizations from cart item
            cartItem.customizations.forEach { (key, value) ->
                android.util.Log.d("CustomizationScreen", "Loading: $key = $value")
                when (key) {
                    "product_type" -> {
                        selected = value
                        android.util.Log.d("CustomizationScreen", "Set product type to: $value")
                    }
                    "sleeve" -> {
                        sleeve = when (value) {
                            "SLEEVELESS" -> SleeveType.SLEEVELESS
                            "HALF" -> SleeveType.HALF
                            "FULL" -> SleeveType.FULL
                            "OVERSIZED" -> SleeveType.OVERSIZED
                            else -> SleeveType.HALF
                        }
                        android.util.Log.d("CustomizationScreen", "Set sleeve to: $sleeve")
                    }
                    "base_color" -> {
                        try {
                            val colorValue = value.toLongOrNull(16)
                            if (colorValue != null) {
                                customColor = Color(colorValue.toLong())
                                android.util.Log.d("CustomizationScreen", "Set color to: $colorValue")
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("CustomizationScreen", "Error parsing color: $value", e)
                        }
                    }
                    "fabric" -> {
                        fabric = when (value) {
                            "Cotton" -> Fabric.Cotton
                            "Polyester" -> Fabric.Polyester
                            "Linen" -> Fabric.Linen
                            else -> Fabric.Cotton
                        }
                        android.util.Log.d("CustomizationScreen", "Set fabric to: $fabric")
                    }
                    // Skip addon keys as they're handled above
                    else -> {
                        if (!key.startsWith("addon_")) {
                            android.util.Log.d("CustomizationScreen", "Skipping unknown key: $key")
                        }
                    }
                }
            }
            
            android.util.Log.d("CustomizationScreen", "Loaded ${loadedAddons.size} addons")
        }
    }

    val pickLogo = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            val id = System.currentTimeMillis()
            // Positional args: id, type, text, imageUri, offsetX, offsetY, scale
            addons = addons + AddOn(id, AddOnType.Logo, "", it.toString(), -30f, 0f, 1f)
            selectedAddOnId = id
        }
    }

    val pickEmbroidery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            val id = System.currentTimeMillis()
            addons = addons + AddOn(id, AddOnType.Embroidery, imageUri = it.toString(), offsetX = -20f, offsetY = -20f, scale = 1f)
            selectedAddOnId = id
            showEmbroiderySheet = false
        }
    }

    val pickEmbroideryReplace = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        val target = replaceTargetId
        if (uri != null && target != null) {
            addons = addons.map { if (it.id == target) it.copy(imageUri = uri.toString()) else it }
            selectedAddOnId = target
        }
        replaceTargetId = null
        showEmbroiderySheet = false
    }

    ScreenGradientBackground(colors = listOf(LightBlueStart, LightBlueEnd)) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("Back") }
                Text("Customization", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.width(48.dp))
            }

            // Category buttons
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("T-Shirt", "Night Dress", "Jeans", "Shirt", "Frock").forEach { label ->
                    FilterChip(
                        selected = selected == label,
                        onClick = { selected = label },
                        label = { Text(label) }
                    )
                }
            }

            // Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                if (selected == "T-Shirt") {
                    if (use3D) {
                        TShirt3DPreview(
                            selectedColor = customColor ?: baseColor,
                            logoDataUrl = addons.firstOrNull { it.type == AddOnType.Logo && it.imageUri.isNotEmpty() }?.imageUri?.let { uriStr ->
                                // Convert to base64 data URL
                                try {
                                    context.contentResolver.openInputStream(uriStr.toUri())?.use { s ->
                                        val bytes = s.readBytes()
                                        "data:image/png;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
                                    }
                                } catch (e: Exception) { null }
                            }
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(420.dp)
                        ) {
                            TShirtPreview(
                                sleeve = sleeve,
                                effectiveColor = (customColor ?: baseColor),
                                fabric = fabric,
                                addons = addons,
                                selectedId = selectedAddOnId,
                                onSelectAddOn = { selectedAddOnId = it },
                                onUpdateAddOn = { id, updated -> addons = addons.map { if (it.id == id) updated else it } },
                                onBoundsUpdate = { bounds -> previewBounds = bounds }
                            )
                        }
                    }
                } else if (selected == "Night Dress") {
                    if (use3D) {
                        NightDress3DPreview(
                            selectedColor = customColor ?: baseColor,
                            logoDataUrl = addons.firstOrNull { it.type == AddOnType.Logo && it.imageUri.isNotEmpty() }?.imageUri?.let { uriStr ->
                                try {
                                    context.contentResolver.openInputStream(uriStr.toUri())?.use { s ->
                                        val bytes = s.readBytes()
                                        "data:image/png;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
                                    }
                                } catch (e: Exception) { null }
                            }
                        )
                    } else {
                        DressPreview(
                            effectiveColor = (customColor ?: baseColor),
                            fabric = fabric,
                            addons = addons,
                            selectedId = selectedAddOnId,
                            onSelectAddOn = { selectedAddOnId = it },
                            onUpdateAddOn = { id, updated -> addons = addons.map { if (it.id == id) updated else it } }
                        )
                    }
                } else if (selected == "Shirt") {
                    if (use3D) {
                        Shirt3DPreview(
                            selectedColor = customColor ?: baseColor,
                            logoDataUrl = addons.firstOrNull { it.type == AddOnType.Logo && it.imageUri.isNotEmpty() }?.imageUri?.let { uriStr ->
                                try {
                                    context.contentResolver.openInputStream(uriStr.toUri())?.use { s ->
                                        val bytes = s.readBytes()
                                        "data:image/png;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
                                    }
                                } catch (e: Exception) { null }
                            }
                        )
                    } else {
                        ShirtPreview(
                            effectiveColor = (customColor ?: baseColor),
                            fabric = fabric,
                            addons = addons,
                            selectedId = selectedAddOnId,
                            onSelectAddOn = { selectedAddOnId = it },
                            onUpdateAddOn = { id, updated -> addons = addons.map { if (it.id == id) updated else it } }
                        )
                    }
                } else {
                    Text("Select a category to view preview", fontWeight = FontWeight.SemiBold)
                }
            }

            // Selected add-on control panel (below preview)
            val selectedAddOn = addons.firstOrNull { it.id == selectedAddOnId }
            if (selectedAddOn != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Selected Item Controls", style = MaterialTheme.typography.titleMedium)
                        // Resize
                        var scaleLocal by remember(selectedAddOn.id, selectedAddOn.scale) { mutableFloatStateOf(selectedAddOn.scale) }
                        Slider(value = scaleLocal, onValueChange = { v -> scaleLocal = v; addons = addons.map { if (it.id == selectedAddOn.id) it.copy(scale = v) else it } }, valueRange = 0.5f..2.0f)
                        Text("Resize")
                        
                        // Rotate
                        var rotLocal by remember(selectedAddOn.id, selectedAddOn.rotationDeg) { mutableFloatStateOf(selectedAddOn.rotationDeg) }
                        Slider(value = rotLocal, onValueChange = { v -> rotLocal = v; addons = addons.map { if (it.id == selectedAddOn.id) it.copy(rotationDeg = v) else it } }, valueRange = -180f..180f)
                        Text("Rotate")
                        
                        // Updated to include pockets in the blending options
                        if (selectedAddOn.type == AddOnType.Embroidery || selectedAddOn.type == AddOnType.Logo || selectedAddOn.type == AddOnType.Pocket) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Blend BG")
                                Switch(checked = selectedAddOn.bgBlend, onCheckedChange = { checked -> addons = addons.map { if (it.id == selectedAddOn.id) it.copy(bgBlend = checked) else it } })
                            }
                            // Only show threshold slider for embroidery and logos (not pockets)
                            if (selectedAddOn.type == AddOnType.Embroidery || selectedAddOn.type == AddOnType.Logo) {
                                Text("BG Threshold")
                                var thrLocal by remember(selectedAddOn.id, selectedAddOn.chromaKeyThreshold) { mutableIntStateOf(selectedAddOn.chromaKeyThreshold) }
                                Slider(value = thrLocal.toFloat(), onValueChange = { v -> thrLocal = v.toInt(); addons = addons.map { if (it.id == selectedAddOn.id) it.copy(chromaKeyThreshold = v.toInt()) else it } }, valueRange = 180f..255f)
                            }
                        }
                        
                        // Pocket type selection
                        if (selectedAddOn.type == AddOnType.Pocket) {
                            Text("Pocket Type", style = MaterialTheme.typography.titleMedium)
                            FlowRowWrap { 
                                PocketType.entries.forEach { pocketType ->
                                    FilterChip(
                                        selected = selectedAddOn.pocketType == pocketType,
                                        onClick = { 
                                            addons = addons.map { 
                                                if (it.id == selectedAddOn.id) it.copy(pocketType = pocketType) else it 
                                            } 
                                        },
                                        label = { Text(pocketType.name) }
                                    )
                                }
                            }
                        }
                        
                        // Text style options
                        if (selectedAddOn.type == AddOnType.Text) {
                            Text("Text Color", style = MaterialTheme.typography.titleMedium)
                            ColorPalettePicker(
                                initial = selectedAddOn.textStyles.color,
                                onChange = { color ->
                                    val newTextStyles = selectedAddOn.textStyles.copy(color = color)
                                    addons = addons.map { 
                                        if (it.id == selectedAddOn.id) it.copy(textStyles = newTextStyles) else it 
                                    }
                                }
                            )
                            
                            Text("Font Size", style = MaterialTheme.typography.titleMedium)
                            var fontSizeLocal by remember(selectedAddOn.id, selectedAddOn.textStyles.fontSize) { mutableIntStateOf(selectedAddOn.textStyles.fontSize) }
                            Slider(
                                value = fontSizeLocal.toFloat(), 
                                onValueChange = { v -> 
                                    fontSizeLocal = v.toInt()
                                    val newTextStyles = selectedAddOn.textStyles.copy(fontSize = v.toInt())
                                    addons = addons.map { 
                                        if (it.id == selectedAddOn.id) it.copy(textStyles = newTextStyles) else it 
                                    }
                                }, 
                                valueRange = 8f..32f
                            )
                            Text("Size: ${fontSizeLocal}pt")
                        }
                        
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(onClick = { replaceTargetId = selectedAddOn.id; showEmbroiderySheet = true }) { Text("Replace") }
                            OutlinedButton(onClick = {
                                addons = addons.filterNot { it.id == selectedAddOn.id }
                                selectedAddOnId = null
                            }) { Text("Delete") }
                        }
                    }
                }
            }

            // Controls
            Text("Sleeve Type", style = MaterialTheme.typography.titleMedium)
            FlowRowWrap { SleeveType.entries.forEach { opt ->
                AssistChip(
                    label = { Text(opt.label) },
                    onClick = { sleeve = opt },
                    leadingIcon = {},
                    colors = if (sleeve == opt) AssistChipDefaults.assistChipColors(containerColor = Color(0xFFD1C4E9)) else AssistChipDefaults.assistChipColors()
                )
            } }

            Text("Color Palette", style = MaterialTheme.typography.titleMedium)
            ColorPalettePicker(
                initial = customColor ?: baseColor,
                onChange = { customColor = it }
            )

            Text("Fabric", style = MaterialTheme.typography.titleMedium)
            FlowRowWrap { Fabric.entries.forEach { f ->
                FilterChip(selected = fabric == f, onClick = { fabric = f }, label = { Text(f.label) })
            } }

            // Toggle 3D
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("3D Preview (beta)", style = MaterialTheme.typography.titleMedium)
                Switch(checked = use3D, onCheckedChange = { use3D = it })
            }

            Text("Add-ons", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showTextDialog = true }) { Text("Printed Text") }
                // Updated pocket button to show dropdown with pocket types
                var showPocketDropdown by remember { mutableStateOf(false) }
                Box {
                    Button(onClick = { showPocketDropdown = true }) { Text("Pocket") }
                    DropdownMenu(
                        expanded = showPocketDropdown,
                        onDismissRequest = { showPocketDropdown = false }
                    ) {
                        PocketType.entries.forEach { pocketType ->
                            DropdownMenuItem(
                                text = { Text(pocketType.name) },
                                onClick = {
                                    val id = System.currentTimeMillis()
                                    addons = addons + AddOn(
                                        id = id, 
                                        type = AddOnType.Pocket, 
                                        offsetX = 0f, 
                                        offsetY = 0f, 
                                        scale = 1f,
                                        pocketType = pocketType
                                    )
                                    selectedAddOnId = id
                                    showPocketDropdown = false
                                }
                            )
                        }
                    }
                }
                Button(onClick = { replaceTargetId = null; showEmbroiderySheet = true }) { Text("Embroidery") }
                Button(onClick = { pickLogo.launch("image/*") }) { Text("Logo") }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                OutlinedButton(onClick = {
                    addons = emptyList()
                    selectedAddOnId = null
                }) { Text("Reset Add-ons") }

                val addonsPrice = addons.fold(0) { acc, it ->
                    acc + when (it.type) {
                        AddOnType.Text -> 80
                        AddOnType.Logo -> 150
                        AddOnType.Embroidery -> 100
                        AddOnType.Pocket -> 60
                    }
                }
                val price = 499 + addonsPrice
                Text("Price: ₹$price", fontWeight = FontWeight.Bold)
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    // Capture entire root and crop to preview bounds
                    try {
                        val full = rootView.drawToBitmap()
                        val left = previewBounds.left.coerceAtLeast(0)
                        val top = previewBounds.top.coerceAtLeast(0)
                        val width = (previewBounds.right - previewBounds.left).coerceAtLeast(1)
                        val height = (previewBounds.bottom - previewBounds.top).coerceAtLeast(1)
                        val cropped = AndroidBitmap.createBitmap(full, left, top, width.coerceAtMost(full.width - left), height.coerceAtMost(full.height - top))

                        // Save to MediaStore
                        val name = "tshirt_${System.currentTimeMillis()}.png"
                        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val values = ContentValues().apply {
                                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MineKart")
                            }
                            context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        } else null

                        if (uri != null) {
                            context.contentResolver.openOutputStream(uri)?.use { out ->
                                cropped.compress(AndroidBitmap.CompressFormat.PNG, 100, out)
                            }
                            Toast.makeText(context, "Saved to Gallery", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Saved (scoped)", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(context, "Save failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }, modifier = Modifier.weight(1f)) { Text("Save & Share") }
                Button(onClick = {
                    scope.launch {
                        try {
                            // Check if preview bounds are valid
                            if (previewBounds.width() <= 0 || previewBounds.height() <= 0) {
                                Toast.makeText(context, "Please wait for preview to load", Toast.LENGTH_SHORT).show()
                                return@launch
                            }
                            
                            // Build customization details first (needed for upload)
                            val customizations = mutableMapOf<String, String>()
                            customizations["product_type"] = selected
                            customizations["sleeve"] = sleeve.name
                            customizations["fabric"] = fabric.name
                            customizations["base_color"] = (customColor ?: baseColor).value.toString()
                            
                            // Add add-on details
                            addons.forEachIndexed { index, addOn ->
                                customizations["addon_${index}_type"] = addOn.type.name
                                customizations["addon_${index}_text"] = addOn.text
                                customizations["addon_${index}_image_uri"] = addOn.imageUri
                                customizations["addon_${index}_offset_x"] = addOn.offsetX.toString()
                                customizations["addon_${index}_offset_y"] = addOn.offsetY.toString()
                                customizations["addon_${index}_scale"] = addOn.scale.toString()
                                customizations["addon_${index}_rotation"] = addOn.rotationDeg.toString()
                            }

                            val previewBitmap: AndroidBitmap? = runCatching {
                                captureTShirtPreview(
                                    context = context,
                                    productType = selected,
                                    sleeve = sleeve,
                                    baseColor = (customColor ?: baseColor),
                                    fabric = fabric,
                                    addons = addons,
                                    sizePx = 420
                                )
                            }.getOrNull() ?: runCatching {
                                renderCustomizationPreviewBitmap(
                                    context = context,
                                    productType = selected,
                                    baseColor = (customColor ?: baseColor),
                                    addons = addons,
                                    sizePx = 420
                                )
                            }.getOrNull()
                            
                            android.util.Log.d("Customization", "Preview bitmap generated: ${previewBitmap != null}")
                            android.util.Log.d("Customization", "Preview bitmap size: ${previewBitmap?.width}x${previewBitmap?.height}")

                            val previewBase64 = previewBitmap?.let { bmp ->
                                runCatching {
                                    android.util.Log.d("Customization", "Starting Firebase Storage upload")
                                    // Try to upload to Firebase Storage first
                                    val userId = FirebaseAuthRepository.currentUser?.uid ?: "default_user"
                                    android.util.Log.d("Customization", "User ID: $userId")
                                    val result = FirebaseStorageHelper.uploadPreviewImage(
                                        bitmap = bmp,
                                        userId = userId,
                                        productId = -1, // Custom item
                                        customizations = customizations
                                    )
                                    if (result.isSuccess) {
                                        val url = result.getOrNull() ?: ""
                                        android.util.Log.d("Customization", "Firebase Storage upload successful: $url")
                                        url
                                    } else {
                                        android.util.Log.d("Customization", "Firebase Storage upload failed, falling back to base64")
                                        // Fallback to base64 if upload fails
                                        val stream = ByteArrayOutputStream()
                                        bmp.compress(AndroidBitmap.CompressFormat.PNG, 100, stream)
                                        val base64 = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
                                        val dataUrl = "data:image/png;base64,$base64"
                                        android.util.Log.d("Customization", "Base64 fallback successful, length: ${dataUrl.length}")
                                        dataUrl
                                    }
                                }.getOrElse { e ->
                                    android.util.Log.e("Customization", "Both Firebase Storage and base64 failed: ${e.message}", e)
                                    ""
                                }
                            } ?: run {
                                android.util.Log.e("Customization", "No preview bitmap generated")
                                ""
                            }
                            
                            android.util.Log.d("Customization", "Final previewBase64: ${if (previewBase64.isNotEmpty()) "HAS_DATA" else "EMPTY_OR_NULL"}")

                            val previewFileUri = previewBitmap?.let { bmp ->
                                savePreviewJpegToInternalStorage(context, bmp)
                            }
                            
                            val addonsPrice = addons.fold(0) { acc, it ->
                                acc + when (it.type) {
                                    AddOnType.Text -> 80
                                    AddOnType.Logo -> 150
                                    AddOnType.Embroidery -> 100
                                    AddOnType.Pocket -> 60
                                }
                            }
                            val price = 499 + addonsPrice
                            
                            // Add to cart with preview and customizations
                            val uniqueProductId = "${selected.hashCode()}_${customizations.entries.hashCode()}".hashCode()
                            android.util.Log.d("CustomizationScreen", "Generated unique productId: $uniqueProductId")
                            android.util.Log.d("CustomizationScreen", "Customizations for duplicate check: $customizations")
                            CartRepository.addItem(
                                productId = uniqueProductId, // Unique hash based on product + customizations
                                name = "Custom $selected",
                                priceInr = price,
                                imageUrl = previewFileUri ?: "",
                                sellerName = "Custom Design",
                                quantity = 1,
                                previewImageUrl = previewBase64,
                                customizations = customizations,
                                notes = "Custom designed $selected with ${addons.size} add-ons"
                            )
                            
                            Toast.makeText(context, "Added to cart successfully!", Toast.LENGTH_SHORT).show()
                        } catch (e: Exception) {
                            Toast.makeText(context, "Failed to add to cart: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }, modifier = Modifier.weight(1f)) { Text("Add to Cart") }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    scope.launch {
                        try {
                            // Check if preview bounds are valid
                            if (previewBounds.width() <= 0 || previewBounds.height() <= 0) {
                                Toast.makeText(context, "Please wait for preview to load", Toast.LENGTH_SHORT).show()
                                return@launch
                            }
                            
                            // Build customization details first (needed for upload)
                            val customizations = mutableMapOf<String, String>()
                            customizations["product_type"] = selected
                            customizations["sleeve"] = sleeve.name
                            customizations["fabric"] = fabric.name
                            customizations["base_color"] = (customColor ?: baseColor).value.toString()
                            
                            // Add add-on details
                            addons.forEachIndexed { index, addOn ->
                                customizations["addon_${index}_type"] = addOn.type.name
                                customizations["addon_${index}_text"] = addOn.text
                                customizations["addon_${index}_image_uri"] = addOn.imageUri
                                customizations["addon_${index}_offset_x"] = addOn.offsetX.toString()
                                customizations["addon_${index}_offset_y"] = addOn.offsetY.toString()
                                customizations["addon_${index}_scale"] = addOn.scale.toString()
                                customizations["addon_${index}_rotation"] = addOn.rotationDeg.toString()
                            }

                            val previewBitmap: AndroidBitmap? = runCatching {
                                captureTShirtPreview(
                                    context = context,
                                    productType = selected,
                                    sleeve = sleeve,
                                    baseColor = (customColor ?: baseColor),
                                    fabric = fabric,
                                    addons = addons,
                                    sizePx = 420
                                )
                            }.getOrNull() ?: runCatching {
                                renderCustomizationPreviewBitmap(
                                    context = context,
                                    productType = selected,
                                    baseColor = (customColor ?: baseColor),
                                    addons = addons,
                                    sizePx = 420
                                )
                            }.getOrNull()
                            
                            android.util.Log.d("Customization", "BUY NOW - Preview bitmap generated: ${previewBitmap != null}")
                            android.util.Log.d("Customization", "BUY NOW - Preview bitmap size: ${previewBitmap?.width}x${previewBitmap?.height}")

                            val previewBase64 = previewBitmap?.let { bmp ->
                                runCatching {
                                    android.util.Log.d("Customization", "BUY NOW - Starting Firebase Storage upload")
                                    // Try to upload to Firebase Storage first
                                    val userId = FirebaseAuthRepository.currentUser?.uid ?: "default_user"
                                    android.util.Log.d("Customization", "BUY NOW - User ID: $userId")
                                    val result = FirebaseStorageHelper.uploadPreviewImage(
                                        bitmap = bmp,
                                        userId = userId,
                                        productId = -1, // Custom item
                                        customizations = customizations
                                    )
                                    if (result.isSuccess) {
                                        val url = result.getOrNull() ?: ""
                                        android.util.Log.d("Customization", "BUY NOW - Firebase Storage upload successful: $url")
                                        url
                                    } else {
                                        android.util.Log.d("Customization", "BUY NOW - Firebase Storage upload failed, falling back to base64")
                                        // Fallback to base64 if upload fails
                                        val stream = ByteArrayOutputStream()
                                        bmp.compress(AndroidBitmap.CompressFormat.PNG, 100, stream)
                                        val base64 = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
                                        val dataUrl = "data:image/png;base64,$base64"
                                        android.util.Log.d("Customization", "BUY NOW - Base64 fallback successful, length: ${dataUrl.length}")
                                        dataUrl
                                    }
                                }.getOrElse { e ->
                                    android.util.Log.e("Customization", "BUY NOW - Both Firebase Storage and base64 failed: ${e.message}", e)
                                    ""
                                }
                            } ?: run {
                                android.util.Log.e("Customization", "BUY NOW - No preview bitmap generated")
                                ""
                            }
                            
                            android.util.Log.d("Customization", "BUY NOW - Final previewBase64: ${if (previewBase64.isNotEmpty()) "HAS_DATA" else "EMPTY_OR_NULL"}")

                            val previewFileUri = previewBitmap?.let { bmp ->
                                savePreviewJpegToInternalStorage(context, bmp)
                            }
                            
                            val addonsPrice = addons.fold(0) { acc, it ->
                                acc + when (it.type) {
                                    AddOnType.Text -> 80
                                    AddOnType.Logo -> 150
                                    AddOnType.Embroidery -> 100
                                    AddOnType.Pocket -> 60
                                }
                            }
                            val price = 499 + addonsPrice
                            
                            // Create cart item and navigate to payment
                            val uniqueProductId = "${selected.hashCode()}_${customizations.entries.hashCode()}".hashCode()
                            val cartItem = CartRepository.CartItem(
                                id = uniqueProductId.toString(), // Unique hash based on product + customizations
                                name = "Custom $selected",
                                priceInr = price,
                                imageUrl = previewFileUri ?: "", // No base image for custom items
                                sellerName = "Custom Design",
                                quantity = 1,
                                previewImageUrl = previewBase64,
                                customizations = customizations,
                                notes = "Custom designed $selected with ${addons.size} add-ons"
                            )
                            
                            // Navigate to payment screen instead of placing order directly
                            onNavigateToPayment(cartItem)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Failed to place order: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Place Order")
            }
        }
    }

    if (showTextDialog) {
        AlertDialog(
            onDismissRequest = { showTextDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    val content = inputText.text.trim()
                    if (content.isNotEmpty()) {
                        val id = System.currentTimeMillis()
                        addons = addons + AddOn(
                            id = id,
                            type = AddOnType.Text,
                            text = content,
                            textStyles = TextStyles(
                                color = selectedTextColor,
                                fontSize = selectedFontSize,
                                fontFamily = selectedFont
                            )
                        )
                        selectedAddOnId = id
                    }
                    inputText = TextFieldValue("")
                    showTextDialog = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showTextDialog = false }) { Text("Cancel") } },
            title = { Text("Add Printed Text") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Text input
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Your text") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    // Font selector
                    FontSelector(
                        selectedFont = selectedFont,
                        onFontSelected = { font -> selectedFont = font },
                        selectedText = inputText.text.ifEmpty { "Sample" }
                    )
                    
                    // Font size selector
                    FontSizeSelector(
                        selectedSize = selectedFontSize,
                        onSizeSelected = { selectedFontSize = it }
                    )
                    
                    // Color selector (simplified)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Color:")
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(Color.Black, Color.White, Color.Red, Color.Blue, Color.Green).forEach { color ->
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(color)
                                        .border(
                                            width = if (selectedTextColor == color) 2.dp else 1.dp,
                                            color = if (selectedTextColor == color) Color.Blue else Color.Gray
                                        )
                                        .clickable { selectedTextColor = color }
                                )
                            }
                        }
                    }
                }
            }
        )
    }

    if (showEmbroiderySheet) {
        EmbroideryBottomSheet(
            onDismiss = { showEmbroiderySheet = false },
            onPickUpload = {
                if (replaceTargetId != null) pickEmbroideryReplace.launch("image/*") else pickEmbroidery.launch("image/*")
            },
            onSelectAsset = { assetPath ->
                val target = replaceTargetId
                if (target != null) {
                    addons = addons.map { if (it.id == target) it.copy(imageUri = assetPath) else it }
                    selectedAddOnId = target
                } else {
                    val id = System.currentTimeMillis()
                    addons = addons + AddOn(id, AddOnType.Embroidery, imageUri = assetPath, offsetX = -20f, offsetY = -10f, scale = 1f)
                    selectedAddOnId = id
                }
                replaceTargetId = null
                showEmbroiderySheet = false
            }
        )
    }
}

@Composable
private fun DressPreview(
    effectiveColor: Color,
    fabric: Fabric,
    addons: List<AddOn>,
    selectedId: Long?,
    onSelectAddOn: (Long?) -> Unit,
    onUpdateAddOn: (Long, AddOn) -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth(0.95f)
            .aspectRatio(3f / 4.2f)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFF7F7F7), Color(0xFFEAEAEA))))
            .drawWithContent {
                drawContent()
                val w = size.width
                val h = size.height
                val bodyTop = h * 0.12f
                val bodyWidthTop = w * 0.45f
                val bodyWidthBottom = w * 0.75f
                val centerX = w / 2f
                // Define body dimensions for neck calculation
                val bodyWidth = bodyWidthTop
                val bodyHeight = h * 0.28f
                val bodyLeft = centerX - bodyWidth / 2f
            // Bodice
            drawRoundRect(
                color = effectiveColor,
                topLeft = Offset(centerX - bodyWidthTop / 2f, bodyTop),
                size = Size(bodyWidthTop, h * 0.28f),
                cornerRadius = CornerRadius(28f, 28f)
            )

            // Skirt trapezoid
            val skirtTopY = bodyTop + h * 0.26f
            val skirtHeight = h * 0.5f
            drawPath(
                path = Path().apply {
                    moveTo(centerX - bodyWidthTop / 2f, skirtTopY)
                    lineTo(centerX + bodyWidthTop / 2f, skirtTopY)
                    lineTo(centerX + bodyWidthBottom / 2f, skirtTopY + skirtHeight)
                    lineTo(centerX - bodyWidthBottom / 2f, skirtTopY + skirtHeight)
                    close()
                },
                color = effectiveColor
            )

            // Neck opening (knockout look using a lighter overlay)
            val neckWidth = bodyWidth * 0.35f
            val neckHeight = bodyHeight * 0.12f
            val neckLeft = bodyLeft + (bodyWidth - neckWidth) / 2f
            val neckTop = bodyTop - neckHeight * 0.2f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.85f),
                topLeft = Offset(neckLeft, neckTop),
                size = Size(neckWidth, neckHeight),
                cornerRadius = CornerRadius(26f, 26f)
            )
        }
            .clip(RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {

        when (fabric) {
            Fabric.Cotton -> Box(Modifier.matchParentSize().background(Color.White.copy(alpha = 0.02f)))
            Fabric.Linen -> Box(Modifier.matchParentSize().background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.06f), Color.Transparent))))
            Fabric.Polyester -> Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.Transparent))))
        }

        addons.forEach { item ->
            AddOnView(
                addOn = item,
                selected = item.id == selectedId,
                onSelect = { onSelectAddOn(item.id) },
                onUpdate = { onUpdateAddOn(item.id, it) },
                shirtColor = effectiveColor
            )
        }
    }
}

@Composable
private fun ShirtPreview(
    effectiveColor: Color,
    fabric: Fabric,
    addons: List<AddOn>,
    selectedId: Long?,
    onSelectAddOn: (Long?) -> Unit,
    onUpdateAddOn: (Long, AddOn) -> Unit
) {
    Box(
        Modifier
            .fillMaxWidth(0.95f)
            .aspectRatio(3f / 4f)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFF7F7F7), Color(0xFFEAEAEA))))
            .drawWithContent {
                drawContent()
                val w = size.width
                val h = size.height
                val bodyWidth = w * 0.62f
                val bodyHeight = h * 0.70f
                val bodyLeft = (w - bodyWidth) / 2f
                val bodyTop = (h - bodyHeight) / 2f + h * 0.04f
                // Sleeves
                val sleeveW = bodyWidth * 0.42f
                val sleeveH = bodyHeight * 0.30f
                drawRoundRect(
                    color = effectiveColor, 
                    topLeft = Offset(bodyLeft - sleeveW * 0.85f, bodyTop + h * 0.02f), 
                    size = Size(sleeveW, sleeveH), 
                    cornerRadius = CornerRadius(26f, 26f)
                )
                drawRoundRect(
                    color = effectiveColor, 
                    topLeft = Offset(bodyLeft + bodyWidth - sleeveW * 0.15f, bodyTop + h * 0.02f), 
                    size = Size(sleeveW, sleeveH), 
                    cornerRadius = CornerRadius(26f, 26f)
                )

                // Body
                drawRoundRect(
                    color = effectiveColor, 
                    topLeft = Offset(bodyLeft, bodyTop), 
                    size = Size(bodyWidth, bodyHeight), 
                    cornerRadius = CornerRadius(34f, 34f)
                )

                // Collar V shape
                val cx = w / 2f
                val collarH = h * 0.09f
                val collarW = bodyWidth * 0.36f
                drawPath(
                    path = Path().apply {
                        moveTo(cx - collarW / 2f, bodyTop - collarH * 0.2f)
                        lineTo(cx, bodyTop + collarH * 0.6f)
                        lineTo(cx + collarW / 2f, bodyTop - collarH * 0.2f)
                    },
                    color = Color.White.copy(alpha = 0.85f),
                    style = Stroke(width = 10f)
                )
            }
            .clip(RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {

        when (fabric) {
            Fabric.Cotton -> Box(Modifier.matchParentSize().background(Color.White.copy(alpha = 0.02f)))
            Fabric.Linen -> Box(Modifier.matchParentSize().background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.06f), Color.Transparent))))
            Fabric.Polyester -> Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.Transparent))))
        }

        addons.forEach { item ->
            AddOnView(
                addOn = item,
                selected = item.id == selectedId,
                onSelect = { onSelectAddOn(item.id) },
                onUpdate = { onUpdateAddOn(item.id, it) },
                shirtColor = effectiveColor
            )
        }
    }
}

private enum class SleeveType(val label: String, val resId: Int) {
    // Set resId = 0 to avoid unresolved drawable dependencies; Canvas draws the silhouette.
    HALF("Half", 0),
    FULL("Full", 0),
    SLEEVELESS("Sleeveless", 0),
    OVERSIZED("Oversized", 0)
}

private enum class Fabric(val label: String) { Cotton("Cotton"), Linen("Linen"), Polyester("Polyester") }

private enum class AddOnType { Text, Logo, Embroidery, Pocket }

// Added pocket types enum
private enum class PocketType {
    Basic, 
    Patch, 
    SquarePatch, 
    Rounded, 
    Angled, 
    RibTop, 
    ULine, 
    PatchWithZipper, 
    CargoBox, 
    Pleated, 
    BasicFlap
}

// Enhanced font selection component with categories
@Composable
private fun FontSelector(
    selectedFont: com.example.makemine.ui.customize.FontFamily,
    onFontSelected: (com.example.makemine.ui.customize.FontFamily) -> Unit,
    selectedText: String = "Sample"
) {
    Column {
        Text("Select Font:", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(8.dp))
        
        // Group fonts by category
        val fontsByCategory = com.example.makemine.ui.customize.FontFamily.entries.groupBy { it.category }
        
        LazyColumn(
            modifier = Modifier.height(200.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            fontsByCategory.forEach { (category: String, fonts: List<com.example.makemine.ui.customize.FontFamily>) ->
                item {
                    Text(
                        text = category,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                items(fonts) { font ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onFontSelected(font) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedFont == font,
                            onClick = { onFontSelected(font) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = font.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = font.fontFamily
                        )
                        if (selectedFont == font) {
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(Icons.Default.Check, contentDescription = "Selected")
                        }
                    }
                }
            }
        }
    }
}

// Font size selector component
@Composable
private fun FontSizeSelector(
    selectedSize: Int,
    onSizeSelected: (Int) -> Unit
) {
    Column {
        Text("Font Size:", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(8.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf(12, 16, 20, 24, 32).forEach { size ->
                FilterChip(
                    onClick = { onSizeSelected(size) },
                    label = { Text("${size}sp") },
                    selected = selectedSize == size
                )
            }
        }
    }
}
// Enhanced font family options for text embroidery - similar to PicsArt variety
private enum class FontFamily(val displayName: String, val fontFamily: androidx.compose.ui.text.font.FontFamily, val category: String) {
    // Basic fonts
    DEFAULT("Default", androidx.compose.ui.text.font.FontFamily.Default, "Basic"),
    SERIF("Serif", androidx.compose.ui.text.font.FontFamily.Serif, "Basic"),
    SANS_SERIF("Sans Serif", androidx.compose.ui.text.font.FontFamily.SansSerif, "Basic"),
    MONOSPACE("Monospace", androidx.compose.ui.text.font.FontFamily.Monospace, "Basic"),
    CURSIVE("Cursive", androidx.compose.ui.text.font.FontFamily.Cursive, "Basic"),
    
    // Style categories (using system fonts as placeholders)
    BOLD("Bold Style", androidx.compose.ui.text.font.FontFamily.SansSerif, "Bold"),
    ITALIC("Italic Style", androidx.compose.ui.text.font.FontFamily.Serif, "Elegant"),
    MODERN("Modern", androidx.compose.ui.text.font.FontFamily.SansSerif, "Modern"),
    VINTAGE("Vintage", androidx.compose.ui.text.font.FontFamily.Serif, "Vintage"),
    HANDWRITING("Handwriting", androidx.compose.ui.text.font.FontFamily.Cursive, "Handwritten"),
    DECORATIVE("Decorative", androidx.compose.ui.text.font.FontFamily.Default, "Decorative"),
    MINIMAL("Minimal", androidx.compose.ui.text.font.FontFamily.SansSerif, "Minimal"),
    ARTISTIC("Artistic", androidx.compose.ui.text.font.FontFamily.Cursive, "Artistic")
}

// Added text style data class
private data class TextStyles(
    val color: Color = Color.Black,
    val fontSize: Int = 16,
    val fontFamily: com.example.makemine.ui.customize.FontFamily = com.example.makemine.ui.customize.FontFamily.DEFAULT
)

private data class AddOn(
    val id: Long,
    val type: AddOnType,
    val text: String = "",
    val imageUri: String = "",
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val bgBlend: Boolean = true,
    val chromaKeyThreshold: Int = 250,
    // Added pocket type and text styles
    val pocketType: PocketType = PocketType.Basic,
    val textStyles: TextStyles = TextStyles()
)

@Composable
private fun TShirtPreview(
    sleeve: SleeveType,
    effectiveColor: Color,
    fabric: Fabric,
    addons: List<AddOn>,
    selectedId: Long?,
    onSelectAddOn: (Long?) -> Unit,
    onUpdateAddOn: (Long, AddOn) -> Unit,
    onBoundsUpdate: (android.graphics.Rect) -> Unit = {}
) {
    val baseRes = sleeve.resId

    var rotation by remember { mutableFloatStateOf(0f) }
    val animated by animateFloatAsState(targetValue = rotation, animationSpec = tween(180), label = "rot")

    Box(
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .aspectRatio(3f / 4f)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFF7F7F7), Color(0xFFEAEAEA))))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, drag ->
                        change.consume()
                        rotation = (rotation + drag.x / 3f).coerceIn(-60f, 60f)
                    }
                )
            }
            .graphicsLayer { rotationY = animated; cameraDistance = 14 * density }
            .onGloballyPositioned { coordinates ->
                val pos = coordinates.positionInRoot()
                val sz = coordinates.size
                onBoundsUpdate(android.graphics.Rect(pos.x.toInt(), pos.y.toInt(), (pos.x + sz.width).toInt(), (pos.y + sz.height).toInt()))
            },
        contentAlignment = Alignment.Center
    ) {
        // Draw T-shirt silhouette first (background layer)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    val w = size.width
                    val h = size.height
                    // Base body size
                    var bodyWidth = w * 0.65f
                    var bodyHeight = h * 0.75f
                    // In oversized mode, scale the entire shirt, not just the sleeves
                    if (sleeve == SleeveType.OVERSIZED) {
                        val scale = 1.12f
                        bodyWidth *= scale
                        bodyHeight *= scale
                    }
                    val bodyLeft = (w - bodyWidth) / 2f
                    val bodyTop = (h - bodyHeight) / 2f + h * 0.02f

                    // Sleeves vary by selection (draw first so body overlaps nicely)
                    when (sleeve) {
                        SleeveType.SLEEVELESS -> {
                            // No sleeves, slightly round the arm openings by overlay
                            // Intentionally draw nothing here for a clean sleeveless look
                        }
                        SleeveType.HALF -> {
                            val sleeveWidth = bodyWidth * 0.46f
                            val sleeveHeight = bodyHeight * 0.26f
                            val sleeveTop = bodyTop + h * 0.02f
                            // Left sleeve
                            drawRoundRect(
                                color = effectiveColor,
                                topLeft = Offset(bodyLeft - sleeveWidth * 0.85f, sleeveTop),
                                size = Size(sleeveWidth, sleeveHeight),
                                cornerRadius = CornerRadius(28f, 28f)
                            )
                            // Right sleeve
                            drawRoundRect(
                                color = effectiveColor,
                                topLeft = Offset(bodyLeft + bodyWidth - sleeveWidth * 0.15f, sleeveTop),
                                size = Size(sleeveWidth, sleeveHeight),
                                cornerRadius = CornerRadius(28f, 28f)
                            )
                        }
                        SleeveType.FULL -> {
                            // Full sleeve: emphasize length, not width
                            val sleeveWidth = bodyWidth * 0.38f
                            val sleeveHeight = bodyHeight * 0.62f // longer sleeves
                            val sleeveTop = bodyTop - h * 0.02f
                            // Left sleeve (lowered to align with long sleeve)
                            drawRoundRect(
                                color = effectiveColor,
                                topLeft = Offset(bodyLeft - sleeveWidth * 0.80f, sleeveTop),
                                size = Size(sleeveWidth, sleeveHeight),
                                cornerRadius = CornerRadius(30f, 30f)
                            )
                            // Right sleeve
                            drawRoundRect(
                                color = effectiveColor,
                                topLeft = Offset(bodyLeft + bodyWidth - sleeveWidth * 0.20f, sleeveTop),
                                size = Size(sleeveWidth, sleeveHeight),
                                cornerRadius = CornerRadius(30f, 30f)
                            )
                        }
                        SleeveType.OVERSIZED -> {
                            // With body already scaled above, keep sleeves proportional (not just fatter)
                            val sleeveWidth = bodyWidth * 0.46f
                            val sleeveHeight = bodyHeight * 0.34f
                            val sleeveTop = bodyTop + h * 0.0f
                            // Left sleeve
                            drawRoundRect(
                                color = effectiveColor,
                                topLeft = Offset(bodyLeft - sleeveWidth * 0.85f, sleeveTop),
                                size = Size(sleeveWidth, sleeveHeight),
                                cornerRadius = CornerRadius(32f, 32f)
                            )
                            // Right sleeve
                            drawRoundRect(
                                color = effectiveColor,
                                topLeft = Offset(bodyLeft + bodyWidth - sleeveWidth * 0.15f, sleeveTop),
                                size = Size(sleeveWidth, sleeveHeight),
                                cornerRadius = CornerRadius(32f, 32f)
                            )
                        }
                    }

                    // Body
                    drawRoundRect(
                        color = effectiveColor,
                        topLeft = Offset(bodyLeft, bodyTop),
                        size = Size(bodyWidth, bodyHeight),
                        cornerRadius = CornerRadius(x = 36f, y = 36f)
                    )

                    // Neck opening (knockout look using a lighter overlay)
                    val neckWidth = bodyWidth * 0.35f
                    val neckHeight = bodyHeight * 0.12f
                    val neckLeft = bodyLeft + (bodyWidth - neckWidth) / 2f
                    val neckTop = bodyTop - neckHeight * 0.2f
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.85f),
                        topLeft = Offset(neckLeft, neckTop),
                        size = Size(neckWidth, neckHeight),
                        cornerRadius = CornerRadius(32f, 32f)
                    )

                    // Outline for definition
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.08f),
                        topLeft = Offset(bodyLeft, bodyTop),
                        size = Size(bodyWidth, bodyHeight),
                        cornerRadius = CornerRadius(36f, 36f),
                        style = Stroke(width = 3f)
                    )
                }
        ) {
            // If a drawable resource exists, optionally overlay it tinted to add detail
            if (baseRes != 0) {
                Image(
                    painter = painterResource(id = baseRes),
                    contentDescription = "T-shirt base",
                    modifier = Modifier.fillMaxSize(0.95f),
                    colorFilter = if (effectiveColor != Color.White) ColorFilter.tint(effectiveColor.copy(alpha = 0.9f)) else null
                )
            }

            when (fabric) {
                Fabric.Cotton -> Box(Modifier.matchParentSize().background(Color.White.copy(alpha = 0.02f)))
                Fabric.Linen -> Box(Modifier.matchParentSize().background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.06f), Color.Transparent))))
                Fabric.Polyester -> Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.Transparent))))
            }
        }

        // Render add-ons on top (foreground layer)
        addons.forEach { item ->
            AddOnView(
                addOn = item,
                selected = item.id == selectedId,
                onSelect = { onSelectAddOn(item.id) },
                onUpdate = { onUpdateAddOn(item.id, it) },
                shirtColor = effectiveColor
            )
        }
    }
}

@Composable
private fun AddOnView(addOn: AddOn, selected: Boolean, onSelect: () -> Unit, onUpdate: (AddOn) -> Unit, shirtColor: Color? = null) {
    // Keep local gesture state in sync with parent-provided props so that
    // external controls (sliders/toggles) immediately reflect on the canvas.
    var offsetX by remember(addOn.id, addOn.offsetX) { mutableFloatStateOf(addOn.offsetX) }
    var offsetY by remember(addOn.id, addOn.offsetY) { mutableFloatStateOf(addOn.offsetY) }
    var scale by remember(addOn.id, addOn.scale) { mutableFloatStateOf(addOn.scale) }
    var rotation by remember(addOn.id, addOn.rotationDeg) { mutableFloatStateOf(addOn.rotationDeg) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(addOn.id) {
                        detectDragGestures(
                            onDragStart = { onSelect() },
                            onDrag = { change, drag ->
                                change.consume()
                                offsetX += drag.x
                                offsetY += drag.y
                                onUpdate(addOn.copy(offsetX = offsetX, offsetY = offsetY, scale = scale, rotationDeg = rotation))
                            }
                        )
            },
        contentAlignment = Alignment.Center
    ) {
        val content: @Composable () -> Unit = when (addOn.type) {
            AddOnType.Text -> {
                { 
                    Text(
                        addOn.text, 
                        color = addOn.textStyles.color, 
                        fontSize = addOn.textStyles.fontSize.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = addOn.textStyles.fontFamily.fontFamily,
                        modifier = Modifier.background(
                            if (addOn.textStyles.color == Color.White) 
                                Color.Black.copy(alpha = 0.3f) 
                            else 
                                Color.Transparent
                        ),
                        style = TextStyle(
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.5f),
                                offset = Offset(1f, 1f),
                                blurRadius = 2f
                            )
                        )
                    )
                }
            }
            AddOnType.Pocket -> {
                { 
                    // Updated pocket implementation with different pocket types
                    val pocketColor = if (shirtColor != null && addOn.bgBlend) shirtColor else Color(0xFFBDBDBD)
                    
                    Box(
                        Modifier
                            .size((60 * scale).dp)
                            .then(
                                when (addOn.pocketType) {
                                    PocketType.Basic -> Modifier.clip(RoundedCornerShape(8.dp))
                                    PocketType.Patch -> Modifier.clip(RoundedCornerShape(4.dp))
                                    PocketType.SquarePatch -> Modifier.clip(RoundedCornerShape(0.dp))
                                    PocketType.Rounded -> Modifier.clip(RoundedCornerShape(16.dp))
                                    PocketType.Angled -> Modifier.clip(RoundedCornerShape(0.dp)) // Will be customized with canvas
                                    PocketType.RibTop -> Modifier.clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 0.dp, bottomEnd = 0.dp))
                                    PocketType.ULine -> Modifier.clip(RoundedCornerShape(0.dp)) // Will be customized with canvas
                                    PocketType.PatchWithZipper -> Modifier.clip(RoundedCornerShape(4.dp))
                                    PocketType.CargoBox -> Modifier.clip(RoundedCornerShape(0.dp))
                                    PocketType.Pleated -> Modifier.clip(RoundedCornerShape(0.dp))
                                    PocketType.BasicFlap -> Modifier.clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 0.dp, bottomEnd = 0.dp))
                                }
                            )
                            .background(pocketColor)
                    ) {
                        // Add special drawing for certain pocket types
                        when (addOn.pocketType) {
                            PocketType.Angled -> {
                                androidx.compose.foundation.Canvas(
                                    modifier = Modifier.fillMaxSize(),
                                    onDraw = {
                                        val strokeWidth = 2f
                                        drawLine(
                                            color = Color.Black.copy(alpha = 0.3f),
                                            start = Offset(0f, size.height * 0.3f),
                                            end = Offset(size.width * 0.3f, 0f),
                                            strokeWidth = strokeWidth
                                        )
                                        drawLine(
                                            color = Color.Black.copy(alpha = 0.3f),
                                            start = Offset(size.width, size.height * 0.3f),
                                            end = Offset(size.width * 0.7f, 0f),
                                            strokeWidth = strokeWidth
                                        )
                                    }
                                )
                            }
                            PocketType.ULine -> {
                                androidx.compose.foundation.Canvas(
                                    modifier = Modifier.fillMaxSize(),
                                    onDraw = {
                                        val strokeWidth = 2f
                                        // Draw U-shaped line at the top
                                        drawLine(
                                            color = Color.Black.copy(alpha = 0.3f),
                                            start = Offset(size.width * 0.2f, size.height * 0.1f),
                                            end = Offset(size.width * 0.2f, size.height * 0.3f),
                                            strokeWidth = strokeWidth
                                        )
                                        drawLine(
                                            color = Color.Black.copy(alpha = 0.3f),
                                            start = Offset(size.width * 0.2f, size.height * 0.3f),
                                            end = Offset(size.width * 0.8f, size.height * 0.3f),
                                            strokeWidth = strokeWidth
                                        )
                                        drawLine(
                                            color = Color.Black.copy(alpha = 0.3f),
                                            start = Offset(size.width * 0.8f, size.height * 0.3f),
                                            end = Offset(size.width * 0.8f, size.height * 0.1f),
                                            strokeWidth = strokeWidth
                                        )
                                    }
                                )
                            }
                            PocketType.PatchWithZipper -> {
                                androidx.compose.foundation.Canvas(
                                    modifier = Modifier.fillMaxSize(),
                                    onDraw = {
                                        val strokeWidth = 2f
                                        // Draw zipper line in the middle
                                        drawLine(
                                            color = Color.Black.copy(alpha = 0.5f),
                                            start = Offset(size.width * 0.5f, size.height * 0.2f),
                                            end = Offset(size.width * 0.5f, size.height * 0.8f),
                                            strokeWidth = strokeWidth
                                        )
                                        // Draw zipper teeth
                                        for (i in 0..4) {
                                            val y = size.height * 0.2f + (i.toFloat() * size.height * 0.15f)
                                            drawLine(
                                                color = Color.Black.copy(alpha = 0.5f),
                                                start = Offset(size.width * 0.45f, y),
                                                end = Offset(size.width * 0.55f, y),
                                                strokeWidth = strokeWidth
                                            )
                                        }
                                    }
                                )
                            }
                            PocketType.CargoBox -> {
                                androidx.compose.foundation.Canvas(
                                    modifier = Modifier.fillMaxSize(),
                                    onDraw = {
                                        val strokeWidth = 2f
                                        // Draw box lines to make it look like a cargo pocket
                                        drawRect(
                                            color = Color.Black.copy(alpha = 0.2f),
                                            style = Stroke(width = strokeWidth)
                                        )
                                        // Draw internal box
                                        drawRect(
                                            color = Color.Black.copy(alpha = 0.2f),
                                            topLeft = Offset(size.width * 0.2f, size.height * 0.2f),
                                            size = Size(size.width * 0.6f, size.height * 0.6f),
                                            style = Stroke(width = strokeWidth)
                                        )
                                    }
                                )
                            }
                            PocketType.Pleated -> {
                                androidx.compose.foundation.Canvas(
                                    modifier = Modifier.fillMaxSize(),
                                    onDraw = {
                                        val strokeWidth = 1f
                                        // Draw pleats
                                        for (i in 1..3) {
                                            val x = size.width * (i.toFloat() / 4.0f)
                                            drawLine(
                                                color = Color.Black.copy(alpha = 0.2f),
                                                start = Offset(x, 0f),
                                                end = Offset(x, size.height),
                                                strokeWidth = strokeWidth
                                            )
                                        }
                                    }
                                )
                            }
                            else -> {
                                // For other pocket types, no additional drawing needed
                            }
                        }
                    }
                }
            }
            AddOnType.Embroidery -> {
                {
                    val context = LocalContext.current
                    val img: ImageBitmap? = remember(addOn.imageUri, addOn.bgBlend, addOn.chromaKeyThreshold, shirtColor) {
                        try {
                            if (addOn.imageUri.startsWith("file:///android_asset/")) {
                                val rel = addOn.imageUri.removePrefix("file:///android_asset/")
                                context.assets.open(rel).use { s ->
                                    BitmapFactory.decodeStream(s)?.let { bmp ->
                                        // Improved background blending for embroidery using exact shirt color
                                        val processedBmp = if (addOn.bgBlend) {
                                            // Use a lower threshold for better blending on short backgrounds
                                            chromaKeyWhiteToAlpha(bmp, addOn.chromaKeyThreshold.coerceAtMost(240), 25, shirtColor)
                                        } else {
                                            bmp
                                        }
                                        processedBmp.asImageBitmapSafe()
                                    }
                                }
                            } else {
                                context.contentResolver.openInputStream(addOn.imageUri.toUri())?.use { stream ->
                                    BitmapFactory.decodeStream(stream)?.let { bmp ->
                                        // Improved background blending for embroidery using exact shirt color
                                        val processedBmp = if (addOn.bgBlend) {
                                            // Use a lower threshold for better blending on short backgrounds
                                            chromaKeyWhiteToAlpha(bmp, addOn.chromaKeyThreshold.coerceAtMost(240), 25, shirtColor)
                                        } else {
                                            bmp
                                        }
                                        processedBmp.asImageBitmapSafe()
                                    }
                                }
                            }
                        } catch (e: Exception) { null }
                    }
                    if (img != null) {
                        Image(
                            bitmap = img,
                            contentDescription = "Embroidery",
                            modifier = Modifier.size((64 * scale).dp)
                        )
                    } else {
                        Box(Modifier.size((56 * scale).dp))
                    }
                }
            }
            AddOnType.Logo -> {
                {
                    if (addOn.imageUri.isNotEmpty()) {
                        val context = LocalContext.current
                        val img: ImageBitmap? = remember(addOn.imageUri, addOn.bgBlend, addOn.chromaKeyThreshold, shirtColor) {
                            try {
                                context.contentResolver.openInputStream(addOn.imageUri.toUri())?.use { stream ->
                                    BitmapFactory.decodeStream(stream)?.let { bmp ->
                                        (if (addOn.bgBlend) chromaKeyWhiteToAlpha(bmp, addOn.chromaKeyThreshold, 18, shirtColor) else bmp).asImageBitmapSafe()
                                    }
                                }
                            } catch (e: Exception) { null }
                        }
                        if (img != null) {
                            Image(
                                bitmap = img,
                                contentDescription = "Logo",
                                modifier = Modifier.size((64 * scale).dp)
                            )
                        } else {
                            Box(Modifier.size((56 * scale).dp))
                        }
                    } else {
                        Box(Modifier.size((56 * scale).dp))
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .offset {
                    // Drag offsets are already in pixels; provide IntOffset in px
                    IntOffset(kotlin.math.round(offsetX).toInt(), kotlin.math.round(offsetY).toInt())
                }
                .graphicsLayer { rotationZ = rotation }
                .then(if (selected) Modifier.background(Color.Yellow.copy(alpha = 0.2f)) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            content()
        }

        // Overlay controls removed; a dedicated panel is shown below the preview now
    }
}

@Composable
private fun FlowRowWrap(content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EmbroideryBottomSheet(onDismiss: () -> Unit, onPickUpload: () -> Unit, onSelectAsset: (String) -> Unit) {
    val samples = remember {
        List(20) { idx ->
            val n = (idx + 1).toString().padStart(2, '0')
            "file:///android_asset/img/emb$n.png"
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Embroidery Gallery", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPickUpload) { Text("Upload Embroidery") }
                OutlinedButton(onClick = onDismiss) { Text("Close") }
            }
            val chunked = samples.chunked(4)
            chunked.forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { uri ->
                        EmbroideryThumb(uri = uri, modifier = Modifier.weight(1f), onClick = { onSelectAsset(uri) })
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun EmbroideryThumb(uri: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val context = LocalContext.current
    val img: ImageBitmap? = remember(uri) {
        try {
            if (uri.startsWith("file:///android_asset/")) {
                val rel = uri.removePrefix("file:///android_asset/")
                context.assets.open(rel).use { s ->
                    val bmp = BitmapFactory.decodeStream(s)
                    // Improved background blending for embroidery thumbnails using a default color
                    val processed = if (bmp != null) chromaKeyWhiteToAlpha(bmp, 240, 25, Color(0xFF212121)) else bmp
                    processed.asImageBitmapSafe()
                }
            } else {
                context.contentResolver.openInputStream(uri.toUri()).use { stream ->
                    if (stream != null) {
                        val bmp = BitmapFactory.decodeStream(stream)
                        // Improved background blending for embroidery thumbnails using a default color
                        val processed = if (bmp != null) chromaKeyWhiteToAlpha(bmp, 240, 25, Color(0xFF212121)) else bmp
                        processed.asImageBitmapSafe()
                    } else null
                }
            }
        } catch (e: Exception) { null }
    }
    Box(
        modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF1F1F1))
            .clickable { onClick() }
            .border(1.dp, Color(0x22000000), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (img != null) {
            Image(bitmap = img, contentDescription = "Embroidery", modifier = Modifier.fillMaxSize().padding(8.dp))
        } else {
            Text("Asset", color = Color.Gray)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")


@Composable
private fun TShirt3DPreview(selectedColor: Color, logoDataUrl: String?) {
    val context = LocalContext.current
    var pageLoaded by remember { mutableStateOf(false) }
    // Keep a single WebView instance
    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.cacheMode = WebSettings.LOAD_NO_CACHE
            // Allow loading local files (model + images) from file:///android_asset
            settings.allowFileAccess = true
            @Suppress("DEPRECATION")
            run {
                // These are safe in an in-app WebView since we only load our own asset HTML
                settings.allowFileAccessFromFileURLs = true
                settings.allowUniversalAccessFromFileURLs = true
            }
            // Optional: allow HTTPS resources from CDNs
            run { settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE }
            // Optional: make WebView background transparent to blend with Compose card
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            // Surface console logs to Logcat for diagnostics
            webChromeClient = object : android.webkit.WebChromeClient() {
                override fun onConsoleMessage(cm: android.webkit.ConsoleMessage): Boolean {
                    android.util.Log.d("TShirt3D", "${cm.message()} @${cm.sourceId()}:${cm.lineNumber()}")
                    return super.onConsoleMessage(cm)
                }
            }
            // Ensure JS runs after page is ready
            webViewClient = object : android.webkit.WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    pageLoaded = true
                }
            }
            loadUrl("file:///android_asset/tshirt.html")
        }
    }

    // Helper to convert Compose Color to hex string
    fun toHex(c: Color): String {
        val r = (c.red * 255).toInt().coerceIn(0, 255)
        val g = (c.green * 255).toInt().coerceIn(0, 255)
        val b = (c.blue * 255).toInt().coerceIn(0, 255)
        return String.format("#%02X%02X%02X", r, g, b)
    }

    // Push updates to WebView when color or logo changes
    LaunchedEffect(pageLoaded, selectedColor) {
        if (pageLoaded) {
            val hex = toHex(selectedColor)
            webView.evaluateJavascript("window.TShirtAPI && TShirtAPI.setColor('$hex')", null)
        }
    }
    LaunchedEffect(logoDataUrl) { /* keep key order consistent */ }
    LaunchedEffect(pageLoaded, logoDataUrl) {
        if (pageLoaded) {
            val url = logoDataUrl ?: ""
            webView.evaluateJavascript("window.TShirtAPI && TShirtAPI.setLogo('$url')", null)
        }
    }

    AndroidView(
        factory = { webView },
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
    )
}

// Standalone color palette picker (swatches + gradient drag area)
@Composable
fun ColorPalettePicker(initial: Color, onChange: (Color) -> Unit) {
    var current by remember(initial) { mutableStateOf(initial) }

    val swatches = listOf(
        Color(0xFFFF0000), Color(0xFFFF7F00), Color(0xFFFFFF00), Color(0xFF00FF00), Color(0xFF00FFFF), Color(0xFF0000FF), Color(0xFF8B00FF),
        Color(0xFFFFFFFF), Color(0xFFEEEEEE), Color(0xFFCCCCCC), Color(0xFF999999), Color(0xFF666666), Color(0xFF333333), Color(0xFF000000)
    )

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            swatches.forEach { c ->
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(c)
                        .border(
                            width = if (current == c) 2.dp else 1.dp, 
                            color = Color.Black.copy(alpha = if (current == c) 0.8f else 0.3f), 
                            shape = RoundedCornerShape(6.dp)
                        )
                        .clickable { current = c; onChange(c) }
                )
            }
        }

        val pickerHeight = 160.dp
        val hueBrush = Brush.horizontalGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red))
        var boxSize by remember { mutableStateOf(IntSize.Zero) }
        Box(
            Modifier
                .fillMaxWidth()
                .height(pickerHeight)
                .clip(RoundedCornerShape(12.dp))
                .background(hueBrush)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f))),
                        topLeft = Offset.Zero,
                        size = this.size
                    )
                }
                .onSizeChanged { boxSize = it }
                .pointerInput(Unit) {
                    detectDragGestures(onDrag = { change, _ ->
                        val w = if (boxSize.width > 0) boxSize.width.toFloat() else 1f
                        val h = if (boxSize.height > 0) boxSize.height.toFloat() else 1f
                        val x = (change.position.x / w).coerceIn(0f, 1f)
                        val y = (change.position.y / h).coerceIn(0f, 1f)
                        val c = hsvToColor(h = x * 360f, s = 1f, v = 1f - y)
                        current = c
                        onChange(c)
                    })
                }
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(current)
                    .border(1.dp, Color.Black.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
            )
            Text("Selected", modifier = Modifier.align(Alignment.CenterVertically))
        }
    }
}

fun hsvToColor(h: Float, s: Float, v: Float): Color {
    val c = v * s
    val x = c * (1 - kotlin.math.abs(((h / 60f) % 2) - 1))
    val m = v - c
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color((r1 + m), (g1 + m), (b1 + m))
}
