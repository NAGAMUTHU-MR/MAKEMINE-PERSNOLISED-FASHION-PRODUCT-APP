package com.example.makemine.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayOutputStream
import java.io.FileInputStream
import java.util.UUID

/**
 * Helper class for Firebase Storage operations
 */
object FirebaseStorageHelper {
    private val storage = FirebaseStorage.getInstance()
    private val storageRef = storage.reference
    
    init {
        try {
            // Check if storage is properly initialized
            Log.d("FirebaseStorageHelper", "Firebase Storage initialized")
        } catch (e: Exception) {

            Log.e("FirebaseStorageHelper", "Failed to initialize Firebase Storage: ${e.message}", e)
        }
    }
    
    /**
     * Upload a bitmap to Firebase Storage and return the download URL
     */
    suspend fun uploadPreviewImage(
        bitmap: Bitmap,
        userId: String,
        productId: Int,
        customizations: Map<String, String> = emptyMap()
    ): Result<String> {
        return try {
            Log.d("FirebaseStorageHelper", "Starting upload of preview image")
            
            // Generate a unique filename
            val customizationsHash = if (customizations.isNotEmpty()) {
                customizations.entries.sortedBy { it.key }.joinToString("_") { "${it.key}=${it.value}" }.hashCode()
            } else {
                0
            }
            val fileName = "cart_previews/${userId}/${productId}_${customizationsHash}_${UUID.randomUUID()}.jpg"
            val imageRef: StorageReference = storageRef.child(fileName)
            
            // Convert bitmap to byte array
            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, baos)
            val data = baos.toByteArray()
            
            Log.d("FirebaseStorageHelper", "Uploading to path: $fileName")
            
            // Upload the image
            val uploadTask = imageRef.putBytes(data).await()
            Log.d("FirebaseStorageHelper", "Upload completed: ${uploadTask.task.isSuccessful}")
            
            // Get download URL
            val downloadUri = imageRef.downloadUrl.await()
            Log.d("FirebaseStorageHelper", "Download URL obtained: $downloadUri")
            
            Result.success(downloadUri.toString())
        } catch (e: Exception) {
            Log.e("FirebaseStorageHelper", "Failed to upload preview image: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Convert base64 string to bitmap
     */
    fun base64ToBitmap(base64String: String): Bitmap? {
        return try {
            val cleanBase64 = if (base64String.startsWith("data:image/")) {
                base64String.substring(base64String.indexOf(",") + 1)
            } else {
                base64String
            }
            
            val decodedBytes = Base64.decode(cleanBase64, Base64.DEFAULT)
            android.graphics.BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
        } catch (e: Exception) {
            Log.e("FirebaseStorageHelper", "Failed to convert base64 to bitmap: ${e.message}", e)
            null
        }
    }
    
    /**
     * Upload an image from URI to Firebase Storage and return the download URL
     */
    suspend fun uploadImageFromUri(
        context: Context,
        imageUri: Uri,
        producerId: Int,
        productName: String
    ): Result<String> {
        return try {
            Log.d("FirebaseStorageHelper", "Starting upload of image from URI: $imageUri")
            
            // Check if user is authenticated
            val currentUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
            if (currentUser == null) {
                Log.e("FirebaseStorageHelper", "No authenticated user found")
                return Result.failure(Exception("User not authenticated"))
            }
            Log.d("FirebaseStorageHelper", "User authenticated: ${currentUser.uid}")
            
            // Generate a unique filename
            val fileName = "product_images/${producerId}/${productName.replace(" ", "_")}_${UUID.randomUUID()}.jpg"
            val imageRef: StorageReference = storageRef.child(fileName)
            
            Log.d("FirebaseStorageHelper", "Uploading to path: $fileName")
            
            // Convert URI to byte array with better error handling
            val inputStream = context.contentResolver.openInputStream(imageUri)
                ?: return Result.failure(Exception("Failed to open input stream for image URI"))
            
            val bytes = try {
                inputStream.readBytes()
            } catch (e: Exception) {
                inputStream.close()
                return Result.failure(Exception("Failed to read image data: ${e.message}"))
            } finally {
                inputStream.close()
            }
            
            if (bytes.isEmpty()) {
                return Result.failure(Exception("Image file is empty"))
            }
            
            Log.d("FirebaseStorageHelper", "Image data size: ${bytes.size} bytes")
            
            // Upload the image with detailed error handling
            val uploadTask = imageRef.putBytes(bytes).await()
            Log.d("FirebaseStorageHelper", "Upload completed successfully: ${uploadTask.task.isSuccessful}")
            Log.d("FirebaseStorageHelper", "Upload metadata: ${uploadTask.metadata}")
            
            // Get download URL
            val downloadUri = imageRef.downloadUrl.await()
            Log.d("FirebaseStorageHelper", "Download URL obtained: $downloadUri")
            
            Result.success(downloadUri.toString())
        } catch (e: Exception) {
            Log.e("FirebaseStorageHelper", "Failed to upload image from URI: ${e.message}", e)
            
            // Provide more specific error messages
            val errorMessage = when {
                e.message?.contains("Object does not exist at location") == true -> {
                    "Firebase Storage path issue. Please check storage rules and bucket configuration."
                }
                e.message?.contains("User does not have permission") == true -> {
                    "Permission denied. Please check Firebase Storage rules."
                }
                e.message?.contains("unauthorized") == true -> {
                    "Authentication required. Please make sure you're logged in."
                }
                e.message?.contains("quota") == true -> {
                    "Storage quota exceeded. Please check your Firebase plan."
                }
                e.message?.contains("network") == true -> {
                    "Network error. Please check your internet connection."
                }
                else -> {
                    "Upload failed: ${e.message}"
                }
            }
            
            Result.failure(Exception(errorMessage))
        }
    }
    
    /**
     * Get a download URL for an existing image
     */
    suspend fun getImageDownloadUrl(imagePath: String): Result<String> {
        return try {
            val imageRef = storageRef.child(imagePath)
            val downloadUri = imageRef.downloadUrl.await()
            Result.success(downloadUri.toString())
        } catch (e: Exception) {
            Log.e("FirebaseStorageHelper", "Failed to get download URL: ${e.message}", e)
            Result.failure(e)
        }
    }
}
