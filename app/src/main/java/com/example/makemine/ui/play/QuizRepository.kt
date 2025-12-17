package com.example.makemine.ui.play

import kotlin.random.Random

object QuizRepository {
    val all: List<Question> = listOf(
        // Fabric (1-15)
        Question(1, "For daily wear, which fabric do you reach for first?", listOf("Cotton", "Linen", "Rayon", "Blends"), QuizCategory.FABRIC),
        Question(2, "In summer, what fabric feels the coolest to you?", listOf("Linen", "Cotton", "Chiffon", "Viscose"), QuizCategory.FABRIC),
        Question(3, "For festive outfits, which fabric vibe do you love most?", listOf("Silk", "Satin", "Velvet", "Organza"), QuizCategory.FABRIC),
        Question(4, "For cozy winter wear, what do you prefer?", listOf("Wool", "Fleece", "Knits", "Thermal blends"), QuizCategory.FABRIC),
        Question(5, "How do you feel about shiny/glossy fabrics?", listOf("Love them", "Sometimes", "Only for parties", "Prefer matte"), QuizCategory.FABRIC),
        Question(6, "Do you prefer breathable natural fabrics or performance synthetics?", listOf("Natural (cotton/linen)", "Performance (poly/spandex)", "Mix of both"), QuizCategory.FABRIC),
        Question(7, "Is wrinkle-free fabric a must for you?", listOf("Yes, always", "Nice to have", "Not important"), QuizCategory.FABRIC),
        Question(8, "How much stretch do you like in your clothes?", listOf("High stretch", "Some stretch", "No stretch", "Depends on item"), QuizCategory.FABRIC),
        Question(9, "For casual days, do you enjoy denim?", listOf("Yes, all the time", "Sometimes", "Only light denim", "Not really"), QuizCategory.FABRIC),
        Question(10, "Do you value easy-care, machine-washable fabrics?", listOf("Absolutely", "Usually", "Only for basics", "I don’t mind handwash"), QuizCategory.FABRIC),
        Question(11, "Eco-friendly fabrics appeal to you the most when they are…", listOf("Organic cotton", "Bamboo/lyocell", "Recycled poly", "Any sustainable option"), QuizCategory.FABRIC),
        Question(12, "For evening wear, which texture do you prefer?", listOf("Velvet", "Satin", "Chiffon", "Crepe"), QuizCategory.FABRIC),
        Question(13, "For structured outfits, which fabric family do you prefer?", listOf("Twill/denim", "Poplin", "Crepe", "Jacquard"), QuizCategory.FABRIC),
        Question(14, "For airy silhouettes, which fabric wins?", listOf("Georgette", "Chiffon", "Lawn cotton", "Linen"), QuizCategory.FABRIC),
        Question(15, "Which premium fabric feels most luxurious to you?", listOf("Silk", "Velvet", "Satin", "Cashmere"), QuizCategory.FABRIC),

        // Style (16-30)
        Question(16, "Which everyday clothing style matches your vibe?", listOf("Casual", "Smart casual", "Formal", "Streetwear"), QuizCategory.STYLE),
        Question(17, "Do you prefer traditional wear or western wear?", listOf("Traditional", "Western", "Fusion of both", "Depends on occasion"), QuizCategory.STYLE),
        Question(18, "How do you feel about fusion/Indo-western styles?", listOf("Love them", "Sometimes", "Only for events", "Prefer classic styles"), QuizCategory.STYLE),
        Question(19, "Your ideal fit most days is…", listOf("Relaxed/oversized", "Regular", "Tailored/slim", "Varies by outfit"), QuizCategory.STYLE),
        Question(20, "Do you enjoy sporty/athleisure outfits?", listOf("Daily", "On weekends", "For workouts only", "Not my style"), QuizCategory.STYLE),
        Question(21, "Minimalist vs statement styles—what’s your pick?", listOf("Minimalist", "Mostly minimalist", "Balanced mix", "Statement-loving"), QuizCategory.STYLE),
        Question(22, "Do you like embroidered detailing?", listOf("Yes, subtle", "Yes, bold", "Sometimes", "Prefer clean lines"), QuizCategory.STYLE),
        Question(23, "For work, which style do you lean towards?", listOf("Formal", "Business casual", "Smart casual", "Creative casual"), QuizCategory.STYLE),
        Question(24, "Layering pieces you enjoy:", listOf("Blazers", "Shrugs/cardigans", "Denim jackets", "Longline vests"), QuizCategory.STYLE),
        Question(25, "Weekend uniform—what’s most you?", listOf("Jeans + tee", "Kurta set", "Dress/jumpsuit", "Hoodie + joggers"), QuizCategory.STYLE),
        Question(26, "Plain vs printed clothing—what’s your mood?", listOf("Mostly plain", "Mostly prints", "Mix of both", "Depends on occasion"), QuizCategory.STYLE),
        Question(27, "Do you like designer-inspired statement pieces?", listOf("Yes, love statements", "Sometimes", "Rarely", "Prefer timeless basics"), QuizCategory.STYLE),
        Question(28, "Skirt/dress lengths you prefer:", listOf("Mini", "Knee-length", "Midi", "Maxi"), QuizCategory.STYLE),
        Question(29, "Tops you reach for most:", listOf("Basic tees", "Shirts/blouses", "Kurtis", "Crop/boxy tops"), QuizCategory.STYLE),
        Question(30, "Comfort vs style—what wins on a busy day?", listOf("Comfort first", "Balanced", "Style first"), QuizCategory.STYLE),

        // Color & Print (31-44)
        Question(31, "Which color palette feels most like you?", listOf("Brights", "Pastels", "Neutrals", "Earthy tones"), QuizCategory.COLOR_PRINT),
        Question(32, "Prints you love wearing the most:", listOf("Floral", "Geometric", "Abstract", "Solid only"), QuizCategory.COLOR_PRINT),
        Question(33, "Checks or stripes—your pick?", listOf("Checks", "Stripes", "Both", "Neither"), QuizCategory.COLOR_PRINT),
        Question(34, "Are you into monochrome outfits?", listOf("Yes, often", "Sometimes", "Rarely", "Prefer multi-color"), QuizCategory.COLOR_PRINT),
        Question(35, "Which color do you pick for party nights?", listOf("Black", "Red", "Metallics", "Jewel tones"), QuizCategory.COLOR_PRINT),
        Question(36, "Do you enjoy tie-dye or dip-dye looks?", listOf("Love them", "Occasionally", "Only in casuals", "Not my style"), QuizCategory.COLOR_PRINT),
        Question(37, "Pastel shades you adore:", listOf("Blush pink", "Mint", "Lavender", "Powder blue"), QuizCategory.COLOR_PRINT),
        Question(38, "How do you feel about neon colors?", listOf("Love bold neons", "Small neon accents", "Rarely", "Avoid"), QuizCategory.COLOR_PRINT),
        Question(39, "Animal prints in your wardrobe?", listOf("Yes, statement pieces", "Subtle accents", "Maybe accessories", "No"), QuizCategory.COLOR_PRINT),
        Question(40, "Favorite neutral base for outfits:", listOf("Beige", "White", "Black", "Grey"), QuizCategory.COLOR_PRINT),
        Question(41, "For summer daywear, which color family do you gravitate to?", listOf("Pastels", "Whites", "Brights", "Earthy lights"), QuizCategory.COLOR_PRINT),
        Question(42, "Print scale you prefer most:", listOf("Tiny ditsy", "Medium prints", "Bold large prints", "Solid"), QuizCategory.COLOR_PRINT),
        Question(43, "Do metallic shades (gold/silver/bronze) excite you?", listOf("Yes, statement outfits", "Only accents", "Only accessories", "No"), QuizCategory.COLOR_PRINT),
        Question(44, "Dark rich tones you wear often:", listOf("Navy", "Maroon", "Bottle green", "Charcoal"), QuizCategory.COLOR_PRINT),

        // Occasion & Lifestyle (45-55)
        Question(45, "If we styled a look for you, what occasion is most frequent?", listOf("Office", "Daily casual", "Party", "Travel"), QuizCategory.OCCASION),
        Question(46, "For office days, what outfit formula do you prefer?", listOf("Shirt + trousers", "Kurta set", "Blazer + dress", "Smart separates"), QuizCategory.OCCASION),
        Question(47, "When traveling, your clothing priority is…", listOf("Comfort", "Wrinkle-free", "Stylish photos", "Light packing"), QuizCategory.OCCASION),
        Question(48, "Do you often shop specifically for weddings/festive events?", listOf("Yes, frequently", "Sometimes", "Rarely", "Only when needed"), QuizCategory.OCCASION),
        Question(49, "Partywear you’re drawn to most:", listOf("Gowns/dresses", "Sharara/lehenga", "Jumpsuits", "Elegant suits"), QuizCategory.OCCASION),
        Question(50, "At home, your lounge look is usually…", listOf("Co-ord sets", "Tee + shorts", "Kurta + palazzos", "Track set"), QuizCategory.OCCASION),
        Question(51, "For fitness/active days, what do you prefer?", listOf("Leggings + tank", "Tracks + tee", "Shorts set", "Athleisure co-ord"), QuizCategory.OCCASION),
        Question(52, "Do you buy seasonal collections?", listOf("Yes, summer + winter", "Only winter", "Only summer", "Not really"), QuizCategory.OCCASION),
        Question(53, "Travel-friendly features you value most:", listOf("Wrinkle-free", "Quick-dry", "Multi-style pieces", "Lightweight"), QuizCategory.OCCASION),
        Question(54, "Work-from-home style preference:", listOf("Comfy basics", "Smart top only", "Co-ords", "Kurta sets"), QuizCategory.OCCASION),
        Question(55, "Do you shop more for everyday clothing or special occasions?", listOf("Everyday", "Mostly everyday", "Balanced", "Special occasions"), QuizCategory.OCCASION),

        // Accessories & Extras (56-70)
        Question(56, "How do you usually accessorize your outfits?", listOf("Minimal jewelry", "Statement pieces", "Mix and match", "Depends on day"), QuizCategory.ACCESSORIES),
        Question(57, "Your go-to earrings style:", listOf("Studs", "Hoops", "Danglers", "Traditional jhumkas"), QuizCategory.ACCESSORIES),
        Question(58, "Preferred handbag type for daily use:", listOf("Tote", "Crossbody", "Backpack", "Shoulder bag"), QuizCategory.ACCESSORIES),
        Question(59, "Belts as a style element—yay or nay?", listOf("Love them", "Sometimes", "Only with dresses", "Rarely"), QuizCategory.ACCESSORIES),
        Question(60, "Footwear you wear most often:", listOf("Sneakers", "Flats/sandals", "Heels", "Loafers"), QuizCategory.ACCESSORIES),
        Question(61, "Do you enjoy scarves/shawls as add-ons?", listOf("Yes, often", "Sometimes", "Only in winter", "Not really"), QuizCategory.ACCESSORIES),
        Question(62, "Watch preference that fits your style:", listOf("Classic analog", "Smartwatch", "Minimal band", "No watch"), QuizCategory.ACCESSORIES),
        Question(63, "Jewelry preference with ethnic wear:", listOf("Traditional sets", "Statement piece only", "Minimal accents", "None"), QuizCategory.ACCESSORIES),
        Question(64, "Sunglasses style you gravitate to:", listOf("Aviator", "Cat-eye", "Round", "Wayfarer"), QuizCategory.ACCESSORIES),
        Question(65, "Do you like matching accessories to outfits?", listOf("Always coordinate", "Prefer contrast", "Sometimes", "No preference"), QuizCategory.ACCESSORIES),
        Question(66, "Hair accessories you enjoy:", listOf("Claw clips", "Headbands", "Scrunchies", "Minimal pins"), QuizCategory.ACCESSORIES),
        Question(67, "Bracelets/rings preference:", listOf("Delicate stackables", "Bold cuffs", "Occasional wear", "Skip jewelry"), QuizCategory.ACCESSORIES),
        Question(68, "Do you like anklets or toe rings with traditional outfits?", listOf("Yes, both", "Only anklets", "Only toe rings", "Not my style"), QuizCategory.ACCESSORIES),
        Question(69, "Handbag color strategy you prefer:", listOf("Neutral basics", "Bold pops", "Seasonal shades", "Match outfit"), QuizCategory.ACCESSORIES),
        Question(70, "Shoe color strategy you prefer:", listOf("Neutrals", "Statement colors", "Metallics", "Mix of all"), QuizCategory.ACCESSORIES),

        // Additional mixed but categorized (71-75)
        Question(71, "Which fabric finish do you like for party blouses/tops?", listOf("Sequin", "Satin", "Velvet", "Sheer/mesh"), QuizCategory.FABRIC),
        Question(72, "Kurta/kameez silhouette you prefer:", listOf("Straight cut", "A-line", "Anarkali", "Co-ord style"), QuizCategory.STYLE),
        Question(73, "Bottoms you find most flattering:", listOf("High-rise jeans", "Palazzos", "Cigarette pants", "Wide-leg trousers"), QuizCategory.STYLE),
        Question(74, "Outerwear you’d add to your cart first:", listOf("Denim jacket", "Blazer", "Bomber", "Longline coat"), QuizCategory.STYLE),
        Question(75, "Which color accent do you enjoy adding to neutrals?", listOf("Red", "Cobalt", "Emerald", "Gold"), QuizCategory.COLOR_PRINT),
    )

    fun pickBalanced7(): List<Question> {
        val categories = QuizCategory.values().toList()
        val byCat = categories.associateWith { cat -> all.filter { it.category == cat }.shuffled() }

        val picked = mutableListOf<Question>()
        // Ensure at least 1 per category (5)
        categories.forEach { cat ->
            byCat[cat]?.firstOrNull()?.let { picked.add(it) }
        }
        // Fill remaining up to 7 from remaining pool without duplicates
        val remainingPool = all.filter { it !in picked }.shuffled()
        picked.addAll(remainingPool.take(7 - picked.size))
        // Shuffle final order for variety
        return picked.shuffled(Random)
    }
}
