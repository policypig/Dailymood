package com.example.dailymood

data class MoodModel(
    val id: Int = -1,
    val mood: String, // e.g., "Happy", "Sad", "Neutral"
    val note: String,
    val date: String
)