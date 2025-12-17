package com.example.makemine.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Helper function to display images that can be either URLs, base64 strings, or URIs
 */
@Composable
fun ProductImage(
    imageUrl: String?,
    imageBase64: String? = null,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit
) {
    val context = LocalContext.current
    
    // Debug logging
    android.util.Log.d("ProductImage", "imageUrl: $imageUrl")
    android.util.Log.d("ProductImage", "imageBase64 length: ${imageBase64?.length ?: 0}")
    android.util.Log.d("ProductImage", "imageBase64 is null: ${imageBase64 == null}")
    android.util.Log.d("ProductImage", "imageBase64 is empty: ${imageBase64?.isEmpty()}")
    
    // Determine the image source with size validation
    val imageSource = when {
        !imageBase64.isNullOrBlank() && imageBase64.length > 50 && imageBase64.length < 200000 -> {
            android.util.Log.d("ProductImage", "Using base64 image (${imageBase64.length} chars)")
            // Extract the base64 part if it's a data URL
            val cleanBase64 = if (imageBase64.startsWith("data:image/")) {
                imageBase64.substring(imageBase64.indexOf(',') + 1)
            } else {
                imageBase64
            }
            android.util.Log.d("ProductImage", "Clean base64 length: ${cleanBase64.length}")
            cleanBase64
        }
        !imageBase64.isNullOrBlank() && imageBase64.length >= 200000 -> {
            android.util.Log.w("ProductImage", "Base64 image too large (${imageBase64.length} chars), skipping")
            null
        }
        !imageUrl.isNullOrBlank() && imageUrl.startsWith("data:image/") && imageUrl.length < 200000 -> {
            android.util.Log.d("ProductImage", "Using data URL")
            imageUrl
        }
        !imageUrl.isNullOrBlank() && imageUrl.startsWith("file://") -> {
            android.util.Log.w("ProductImage", "Skipping file:// URL - file may not exist: $imageUrl")
            null
        }
        !imageUrl.isNullOrBlank() && imageUrl.startsWith("/") -> {
            android.util.Log.w("ProductImage", "Skipping absolute file path - file may not exist: $imageUrl")
            null
        }
        !imageUrl.isNullOrBlank() && imageUrl != "base64_image" -> {
            android.util.Log.d("ProductImage", "Using regular URL: $imageUrl")
            imageUrl
        }
        else -> {
            android.util.Log.d("ProductImage", "No image source available")
            null
        }
    }
    
    if (imageSource != null) {
        // Check if this is a clean base64 string (no data URL prefix)
        val isCleanBase64 = !imageSource.startsWith("data:") && imageSource.length > 100
        
        if (isCleanBase64) {
            // Load clean base64 string by converting to bitmap first
            val bitmap = try {
                val byteArray = android.util.Base64.decode(imageSource, android.util.Base64.DEFAULT)
                android.graphics.BitmapFactory.decodeByteArray(byteArray, 0, byteArray.size)
            } catch (e: Exception) {
                android.util.Log.e("ProductImage", "Error decoding base64: ${e.message}", e)
                null
            }
            
            if (bitmap != null) {
                android.util.Log.d("ProductImage", "Successfully decoded base64 to bitmap: ${bitmap.width}x${bitmap.height}")
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = contentDescription,
                    modifier = modifier,
                    contentScale = contentScale
                )
            } else {
                android.util.Log.e("ProductImage", "Failed to decode base64 to bitmap")
                // Show placeholder
                Image(
                    painter = ColorPainter(Color(0xFFEDEDED)),
                    contentDescription = contentDescription,
                    modifier = modifier
                )
            }
        } else {
            // Use Coil for data URLs and regular URLs
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageSource)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale,
                placeholder = ColorPainter(Color(0xFFEDEDED)),
                error = ColorPainter(Color(0xFFEDEDED)),
                onError = { error ->
                    android.util.Log.e("ProductImage", "Image loading error: ${error.result.throwable.message}", error.result.throwable)
                },
                onSuccess = { success ->
                    android.util.Log.d("ProductImage", "Image loaded successfully")
                }
            )
        }
    } else {
        // Placeholder when no image is available
        Image(
            painter = ColorPainter(Color(0xFFEDEDED)),
            contentDescription = contentDescription,
            modifier = modifier
        )
    }
}
