package com.example.makemine.ui.play

enum class QuizCategory { FABRIC, STYLE, COLOR_PRINT, OCCASION, ACCESSORIES }

data class Question(
    val id: Int,
    val question: String,
    val options: List<String>,
    val category: QuizCategory
)
