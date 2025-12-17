package com.example.makemine.ui.theme

import androidx.compose.ui.graphics.Color

// Brand palette per Image 3 prompt
// Primary background gradient
val PurpleStart = Color(0xFF7F00FF)     // #7F00FF
val PurpleEnd = Color(0xFFE100FF)       // #E100FF
// Light blue background gradient (alternate theme per request)
val LightBlueStart = Color(0xFFA1C4FD)  // #A1C4FD
val LightBlueEnd = Color(0xFFC2E9FB)    // #C2E9FB

// Accent gradient (progress, highlights)
val AccentOrange = Color(0xFFFF9A3D)    // #FF9A3D
val AccentOrangeLight = Color(0xFFFF6A00) // #FF6A00

// Buttons & text colors
val ButtonPurple = Color(0xFF6A0DAD)    // #6A0DAD (button text/icons on white)
val HeadingPurple = Color(0xFF3D0066)   // #3D0066
val BodyGray = Color(0xFF666666)        // #666666
val CardLavender = Color(0xFFF3E8FF)    // #F3E8FF
val OnPrimary = Color(0xFFFFFFFF)

// Legacy colors kept for backward compatibility (if referenced elsewhere)
val SkyBlue = Color(0xFF4EA8DE)
val SoftAqua = Color(0xFFA9F1DF)
val CoralPink = Color(0xFFFF6B6B)
val Peach = Color(0xFFFFD6A5)
val Lavender = Color(0xFFC77DFF)
val MintGreen = Color(0xFF38B000)

// Material3 mapping
val PrimaryColor = ButtonPurple
val SecondaryColor = AccentOrange
val TertiaryColor = PurpleEnd
val LightBodyText = BodyGray
val OnBackground = BodyGray

// Optional soft variants retained
val SoftPink = Color(0xFFFFDEE9)
val LightPeach = Color(0xFFFFB6B9)
val BlushPink = Color(0xFFFF9AA2)
val LightRose = Color(0xFFFFD1DC)
val AccentLavender = Color(0xFFE0BBE4)
val PastelPink = Color(0xFFFF9AA2)
