package com.example.makemine.ui.recommendations

import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import android.content.Context
import org.json.JSONArray
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.painter.ColorPainter
import java.text.NumberFormat
import java.util.Locale
import androidx.compose.runtime.collectAsState
import com.example.makemine.data.ProductRepository
import com.example.makemine.data.FakeAuthRepository
import com.example.makemine.ui.components.ProductImage
// no local drawable resources needed
data class Product(
    val id: Int,
    val name: String,
    val priceInr: Int, // price in Rupees
    val imageUrl: String,
    val imageBase64: String? = null, // Add base64 image support
    val rating: Float = 4.2f, // Default rating
    val reviews: Int = 125, // Default number of reviews
    val sellerName: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecommendationsScreen(onBack: () -> Unit, onProductClick: () -> Unit) {
    val context = LocalContext.current
    var products by remember { mutableStateOf<List<Product>>(emptyList()) }
    // Fix: Add initial value for collectAsState
    val producerProducts by ProductRepository.products.collectAsState(initial = emptyList())

    // Load from assets once
    LaunchedEffect(Unit) {
        products = loadProductsFromAssets(context).ifEmpty { defaultProducts() }
    }

    // Add debugging for producer products
    LaunchedEffect(producerProducts) {
        android.util.Log.d("RecommendationsScreen", "Producer products updated: ${producerProducts.size} items")
        producerProducts.forEach { product ->
            android.util.Log.d("RecommendationsScreen", "Producer product: ${product.name}, hasImage: ${product.imageBase64 != null}")
        }
    }

    // Merge producer products into list at composable scope
    val mergedProducts = remember(products, producerProducts) {
        android.util.Log.d("RecommendationsScreen", "Producer products count: ${producerProducts.size}")
        android.util.Log.d("RecommendationsScreen", "Static products count: ${products.size}")
        
        val mappedProducer = producerProducts.map { np ->
            val seller = FakeAuthRepository.getProducerNameById(np.producerId)
            android.util.Log.d("RecommendationsScreen", "Mapping product: ${np.name}, seller: $seller")
            Product(
                id = 10_000 + np.id,
                name = np.name,
                priceInr = np.priceInr,
                imageUrl = np.imageUrl,
                imageBase64 = np.imageBase64, // Include base64 image data
                sellerName = seller
            )
        }
        val result = products + mappedProducer
        android.util.Log.d("RecommendationsScreen", "Total merged products count: ${result.size}")
        result
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Dresses for You", 
                        style = MaterialTheme.typography.titleLarge
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .padding(padding),
            contentPadding = PaddingValues(4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(mergedProducts) { product ->
                ProductItem(product = product, onClick = {
                    // Build selected product with attributes if we have them in repo
                    // Fix: We need to access the producer products through the state
                    val repoItem = producerProducts.firstOrNull { 10_000 + it.id == product.id }
                    val attrs = buildMap<String, String> {
                        repoItem?.material?.let { put("Material composition", it) }
                        repoItem?.pattern?.let { put("Pattern", it) }
                        repoItem?.fitType?.let { put("Fit type", it) }
                        repoItem?.sleeveType?.let { put("Sleeve type", it) }
                        repoItem?.collarStyle?.let { put("Collar style", it) }
                        repoItem?.length?.let { put("Length", it) }
                    }
                    com.example.makemine.data.SelectedProductRepository.set(
                        com.example.makemine.data.SelectedProductRepository.SelectedProduct(
                            id = product.id,
                            name = product.name,
                            priceInr = product.priceInr,
                            imageUrl = product.imageUrl,
                            sellerName = product.sellerName,
                            description = repoItem?.about,
                            attributes = attrs
                        )
                    )
                    onProductClick()
                })
            }
        }
    }
}

@Composable
fun ProductItem(product: Product, onClick: () -> Unit = {}) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.7f)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            // Product Image
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.LightGray.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                ProductImage(
                    imageUrl = product.imageUrl,
                    imageBase64 = product.imageBase64,
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            // Product Details
            Spacer(modifier = Modifier.height(8.dp))
            
            // Product Name
            Text(
                text = product.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            
            // Rating
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Text(
                    text = "${product.rating}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFFA41C)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "(${product.reviews})",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }
            
            // Price
            Text(
                text = formatInr(product.priceInr),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFB12704)
                )
            )
            // Seller label
            product.sellerName?.let { seller ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Seller: $seller",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatInr(amount: Int): String {
    val nf = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    return nf.format(amount)
}

private fun loadProductsFromAssets(ctx: Context): List<Product> = try {
    val json = ctx.assets.open("products.json").bufferedReader().use { it.readText() }
    val arr = JSONArray(json)
    buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val name = o.optString("name")
            val price = o.optInt("priceInr", 999)
            val image = o.optString("image")
            val url = "file:///android_asset/dresses/$image"
            add(Product(i + 1, name, price, url))
        }
    }
} catch (e: Exception) {
    emptyList()
}

// Fallback list if JSON missing
private fun defaultProducts(): List<Product> = listOf(
    Product(1, "Elegant Floral Dress", 1199, "file:///android_asset/dresses/dress01.jpg"),
    Product(2, "Summer Floral Maxi Dress", 1399, "file:///android_asset/dresses/dress02.jpg")
    // Add more or keep minimal; main source is products.json
)
