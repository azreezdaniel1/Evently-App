package com.uitm.evently

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

// The Data Class
data class NotificationData(
    val title: String,
    val message: String,
    val timeAgo: String,
    val type: String // "REMINDER", "INFO", "INCOME"
)

class NotificationAdapter(private val notifications: List<NotificationData>) :
    RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder>() {

    class NotificationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val titleText: TextView = itemView.findViewById(R.id.notificationTitle) // Check your XML IDs
        val messageText: TextView = itemView.findViewById(R.id.notificationMessage)
        val timeText: TextView = itemView.findViewById(R.id.notificationTime)
        val iconImage: ImageView = itemView.findViewById(R.id.notificationIcon)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationViewHolder {
        // Ensure this matches the name of your item XML layout for notifications
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_notification, parent, false)
        return NotificationViewHolder(view)
    }

    override fun onBindViewHolder(holder: NotificationViewHolder, position: Int) {
        val currentItem = notifications[position]

        holder.titleText.text = currentItem.title
        holder.messageText.text = currentItem.message
        holder.timeText.text = currentItem.timeAgo

        // Dynamically change icon based on type
        when (currentItem.type) {
            "REMINDER" -> {
                holder.iconImage.setImageResource(android.R.drawable.ic_popup_reminder)
                holder.iconImage.setColorFilter(Color.parseColor("#6200EE")) // Purple
            }
            "INFO" -> {
                holder.iconImage.setImageResource(android.R.drawable.ic_dialog_info)
                holder.iconImage.setColorFilter(Color.parseColor("#6200EE"))
            }
            "INCOME" -> {
                holder.iconImage.setImageResource(android.R.drawable.ic_input_add)
                holder.iconImage.setColorFilter(Color.parseColor("#4CAF50")) // Green for money
            }
        }
    }

    override fun getItemCount() = notifications.size
}