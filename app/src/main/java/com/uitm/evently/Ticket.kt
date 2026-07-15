package com.uitm.evently

data class Ticket(
    val ticketId: String,
    val eventId: String,
    val title: String,
    val dateAndVenue: String,
    val status: String,
    val qrImageResId: Int = android.R.drawable.ic_dialog_info,
    val price: Double,
    val posterUrl: String? = null,
    val merit: String = "0.00"
)