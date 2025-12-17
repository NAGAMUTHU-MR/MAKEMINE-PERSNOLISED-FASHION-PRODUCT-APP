package com.example.makemine.ui.play

data class MemoryItem(
    val id: Int,
    val name: String,
    val image: String,
    val isBonus: Boolean = false
)

object MemoryAssets {
    val items: List<MemoryItem> = listOf(
        MemoryItem(1, "Blazer", "blazer.png"),
        MemoryItem(2, "Cotton", "cotton.png"),
        MemoryItem(3, "Denim", "denim.png"),
        MemoryItem(4, "Dress", "dress.png"),
        MemoryItem(5, "Hoodie", "hoodie.png"),
        MemoryItem(6, "Jeans", "jeans.png"),
        MemoryItem(7, "Kurta", "kurta.png"),
        MemoryItem(8, "Saree", "saree.png"),
        MemoryItem(9, "Shoes", "shoes.png"),
        MemoryItem(10, "Silk", "silk.png"),
        MemoryItem(11, "Skirt", "skirt.png"),
        MemoryItem(12, "Velvet", "velvet.png")
    )
    
    // JSON format for reference
    val itemsJson = """
    [
        {"id": 1, "name": "Blazer", "image": "blazer.png"},
        {"id": 2, "name": "Cotton", "image": "cotton.png"},
        {"id": 3, "name": "Denim", "image": "denim.png"},
        {"id": 4, "name": "Dress", "image": "dress.png"},
        {"id": 5, "name": "Hoodie", "image": "hoodie.png"},
        {"id": 6, "name": "Jeans", "image": "jeans.png"},
        {"id": 7, "name": "Kurta", "image": "kurta.png"},
        {"id": 8, "name": "Saree", "image": "saree.png"},
        {"id": 9, "name": "Shoes", "image": "shoes.png"},
        {"id": 10, "name": "Silk", "image": "silk.png"},
        {"id": 11, "name": "Skirt", "image": "skirt.png"},
        {"id": 12, "name": "Velvet", "image": "velvet.png"}
    ]
    """.trimIndent()
}
