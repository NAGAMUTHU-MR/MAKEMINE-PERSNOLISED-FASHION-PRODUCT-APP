package com.example.makemine.ui.producer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.makemine.data.FirebaseAuthRepository
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.example.makemine.ui.components.ScreenGradientBackground
import com.example.makemine.ui.components.GradientButton
import com.example.makemine.ui.theme.LightBlueStart
import com.example.makemine.ui.theme.LightBlueEnd
import androidx.compose.material.icons.filled.Add
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.ContentScale
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.makemine.data.ProductRepository
import com.example.makemine.data.FirebaseStorageHelper
import android.util.Base64
import java.io.ByteArrayOutputStream
import android.graphics.BitmapFactory
import android.graphics.Bitmap

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyProductsScreen(
    onBack: () -> Unit,
    onNavigateToRecommendations: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val producer = FirebaseAuthRepository.currentProducer
    var showAddProductForm by remember { mutableStateOf(false) }
    var productName by remember { mutableStateOf("") }
    var productDescription by remember { mutableStateOf("") }
    var productSize by remember { mutableStateOf("") }
    var productPrice by remember { mutableStateOf("") }
    var productImageUri by remember { mutableStateOf<Uri?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    // Image picker launcher
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            productImageUri = it
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Products") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showAddProductForm = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Product")
                    }
                }
            )
        }
    ) { padding ->
        if (producer == null) {
            Box(
                Modifier.fillMaxSize().padding(padding), 
                contentAlignment = Alignment.Center
            ) {
                Text("Please log in as Producer to access this page.")
            }
            return@Scaffold
        }

        ScreenGradientBackground(colors = listOf(LightBlueStart, LightBlueEnd)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (showAddProductForm) {
                    // Add Product Form
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Add New Product",
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        OutlinedTextField(
                            value = productName,
                            onValueChange = { productName = it },
                            label = { Text("Product Name") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = productDescription,
                            onValueChange = { productDescription = it },
                            label = { Text("Description") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            maxLines = 5
                        )

                        OutlinedTextField(
                            value = productSize,
                            onValueChange = { productSize = it },
                            label = { Text("Size (e.g., S, M, L, XL or Custom)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = productPrice,
                            onValueChange = { productPrice = it },
                            label = { Text("Price (INR)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = KeyboardType.Number
                            )
                        )

                        // Image Upload Section
                        Text(
                            text = "Product Image",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .border(
                                    width = 2.dp,
                                    color = MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { imagePickerLauncher.launch("image/*") },
                            contentAlignment = Alignment.Center
                        ) {
                            if (productImageUri != null) {
                                Image(
                                    painter = rememberAsyncImagePainter(
                                        ImageRequest.Builder(LocalContext.current)
                                            .data(productImageUri)
                                            .build()
                                    ),
                                    contentDescription = "Selected product image",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add Image",
                                        modifier = Modifier.size(48.dp),
                                        tint = MaterialTheme.colorScheme.outline
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Tap to select image from gallery",
                                        color = MaterialTheme.colorScheme.outline,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }

                        errorMessage?.let { msg ->
                            Text(
                                text = msg,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }

                        successMessage?.let { msg ->
                            Text(
                                text = msg,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            GradientButton(
                                text = if (isLoading) "Posting..." else "Post Product",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    if (productName.isBlank() || productDescription.isBlank() || 
                                        productSize.isBlank() || productPrice.isBlank() || productImageUri == null) {
                                        errorMessage = "All fields including image are required"
                                        return@GradientButton
                                    }

                                    val price = productPrice.toIntOrNull()
                                    if (price == null || price <= 0) {
                                        errorMessage = "Please enter a valid price"
                                        return@GradientButton
                                    }

                                    isLoading = true
                                    errorMessage = null
                                    
                                    // Implement actual product posting logic
                                    android.util.Log.d("MyProductsScreen", "Posting product: $productName")
                                    android.util.Log.d("MyProductsScreen", "Product image URI: $productImageUri")
                                    
                                    scope.launch {
                                        try {
                                            // Get current producer info
                                            val currentProducer = FirebaseAuthRepository.currentProducer
                                            if (currentProducer == null) {
                                                errorMessage = "Producer not logged in"
                                                isLoading = false
                                                return@launch
                                            }
                                            
                                            // Convert image URI to base64 string for database storage
                                            val imageBase64 = try {
                                                val inputStream = context.contentResolver.openInputStream(productImageUri!!)
                                                val originalBitmap = BitmapFactory.decodeStream(inputStream)
                                                inputStream?.close()
                                                
                                                if (originalBitmap == null) {
                                                    throw Exception("Failed to decode image")
                                                }
                                                
                                                // Calculate target size to keep base64 under 100KB
                                                val maxSizeKB = 100
                                                val targetWidth: Int
                                                val targetHeight: Int
                                                
                                                // Scale down if image is too large
                                                if (originalBitmap.width > 800 || originalBitmap.height > 800) {
                                                    val ratio = kotlin.math.min(800.0 / originalBitmap.width, 800.0 / originalBitmap.height)
                                                    targetWidth = (originalBitmap.width * ratio).toInt()
                                                    targetHeight = (originalBitmap.height * ratio).toInt()
                                                } else {
                                                    targetWidth = originalBitmap.width
                                                    targetHeight = originalBitmap.height
                                                }
                                                
                                                val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, targetWidth, targetHeight, true)
                                                
                                                // Try different quality levels to get under size limit
                                                var quality = 70
                                                var base64String = ""
                                                var byteArray: ByteArray
                                                
                                                do {
                                                    val baos = ByteArrayOutputStream()
                                                    scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                                                    byteArray = baos.toByteArray()
                                                    val sizeKB = byteArray.size / 1024
                                                    
                                                    android.util.Log.d("MyProductsScreen", "Image compression: quality=$quality, size=${sizeKB}KB")
                                                    
                                                    if (sizeKB <= maxSizeKB || quality <= 20) {
                                                        base64String = "data:image/jpeg;base64," + Base64.encodeToString(byteArray, Base64.NO_WRAP)
                                                        break
                                                    }
                                                    
                                                    quality -= 10
                                                } while (quality >= 20)
                                                
                                                if (base64String.isEmpty()) {
                                                    throw Exception("Failed to compress image to acceptable size")
                                                }
                                                
                                                android.util.Log.d("MyProductsScreen", "Final base64 size: ${base64String.length} chars")
                                                base64String
                                            } catch (e: Exception) {
                                                android.util.Log.e("MyProductsScreen", "Failed to convert image to base64: ${e.message}", e)
                                                errorMessage = "Failed to process image: ${e.message}"
                                                isLoading = false
                                                return@launch
                                            }
                                            
                                            android.util.Log.d("MyProductsScreen", "Image converted to base64 successfully, size: ${imageBase64.length} chars")
                                            
                                            // Add product to Firebase Database with base64 image
                                            ProductRepository.addProduct(
                                                producerId = currentProducer.uid.hashCode(), // Use UID hash as producer ID
                                                name = productName,
                                                description = productDescription,
                                                priceInr = price,
                                                stock = 100, // Default stock
                                                imageUrl = "base64_image", // Placeholder for base64 images
                                                imageBase64 = imageBase64, // Store actual base64 data
                                                material = null,
                                                pattern = null,
                                                fitType = productSize, // Use size as fitType
                                                sleeveType = null,
                                                collarStyle = null,
                                                length = null,
                                                about = productDescription
                                            )
                                            
                                            android.util.Log.d("MyProductsScreen", "Product added to database successfully")
                                            android.util.Log.d("MyProductsScreen", "Product data: name=$productName, price=$price, base64 size=${imageBase64.length}")
                                            
                                            isLoading = false
                                            successMessage = "Product posted successfully!"
                                            
                                            // Clear form after successful posting
                                            productName = ""
                                            productDescription = ""
                                            productSize = ""
                                            productPrice = ""
                                            productImageUri = null
                                            
                                            // Navigate to recommendations after delay
                                            kotlinx.coroutines.delay(1500)
                                            showAddProductForm = false
                                            successMessage = null
                                            onNavigateToRecommendations()
                                            
                                        } catch (e: Exception) {
                                            android.util.Log.e("MyProductsScreen", "Failed to post product: ${e.message}", e)
                                            errorMessage = "Failed to post product: ${e.message}"
                                            isLoading = false
                                        }
                                    }
                                },
                                enabled = !isLoading
                            )

                            GradientButton(
                                text = "Cancel",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showAddProductForm = false
                                    // Clear form
                                    productName = ""
                                    productDescription = ""
                                    productSize = ""
                                    productPrice = ""
                                    productImageUri = null
                                    errorMessage = null
                                    successMessage = null
                                }
                            )
                        }
                    }
                } else {
                    // Products List View
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Welcome, ${producer.name}!",
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )

                        Text(
                            text = "Manage your products here. Posted products will appear in customer recommendations.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(bottom = 24.dp)
                        )

                        // TODO: Display list of producer's products
                        Text(
                            text = "Your posted products will appear here",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }
        }
    }
}
