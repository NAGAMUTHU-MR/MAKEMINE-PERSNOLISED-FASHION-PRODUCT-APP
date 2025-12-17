package com.example.makemine.ui.product

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import com.example.makemine.data.SelectedProductRepository
import com.example.makemine.data.CartRepository
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    onBack: () -> Unit,
    onAddToCart: () -> Unit,
    onBuyNow: () -> Unit
) {
    val selected by SelectedProductRepository.current.collectAsState()
    val scope = rememberCoroutineScope()
    val product = selected ?: run {
        // Nothing selected
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No product selected")
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(product.name) }, navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Top
        ) {
            AsyncImage(
                model = product.imageUrl,
                contentDescription = product.name,
                modifier = Modifier.fillMaxWidth().height(260.dp),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.height(12.dp))
            Text(text = product.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            product.sellerName?.let { Text("Seller: $it", style = MaterialTheme.typography.labelLarge) }
            Spacer(Modifier.height(8.dp))
            Text(text = "₹${product.priceInr}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            product.description?.let { desc ->
                Text("About this item", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(desc)
                Spacer(Modifier.height(12.dp))
            }

            if (product.attributes.isNotEmpty()) {
                Text("Product details", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                product.attributes.forEach { (k, v) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(k)
                        Text(v)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Row(Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        // Fix: Use addItem method and call it from a coroutine scope
                        scope.launch {
                            CartRepository.addItem(
                                productId = product.id,
                                name = product.name,
                                priceInr = product.priceInr,
                                imageUrl = product.imageUrl,
                                sellerName = product.sellerName
                            )
                        }
                        onAddToCart()
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Add to Cart") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = onBuyNow, modifier = Modifier.weight(1f)) { Text("Buy Now") }
            }
        }
    }
}