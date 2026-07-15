package com.uitm.evently

data class Event(
    val title: String,
    val organizer: String,
    val price: String,
    val merit: String,
    val imageResId: Int = 0,
    val posterUrl: String? = null,
    val id: String? = null,
    val category: String = "",
    val date: String = "",
    val venue: String = "",
    val description: String = "",
    val isOwned: Boolean = false
)