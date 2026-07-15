package com.uitm.evently

import android.content.Intent
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import java.text.SimpleDateFormat
import java.util.*

class TicketAdapter(private val ticketList: List<Ticket>) : RecyclerView.Adapter<TicketAdapter.TicketViewHolder>() {

    // --- ADDED HELPER FUNCTION ---
    private fun isEventPast(dateStr: String): Boolean {
        return try {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val cleanDate = dateStr.substring(0, 10)
            val eventDate = sdf.parse(cleanDate)
            eventDate?.before(Date()) ?: false
        } catch (e: Exception) { false }
    }

    class TicketViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val titleText: TextView = itemView.findViewById(R.id.ticketEventTitle)
        val dateText: TextView = itemView.findViewById(R.id.ticketEventDate)
        val statusText: TextView = itemView.findViewById(R.id.ticketStatus)
        val qrImage: ImageView = itemView.findViewById(R.id.ticketQrImage)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TicketViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_ticket, parent, false)
        return TicketViewHolder(view)
    }

    override fun onBindViewHolder(holder: TicketViewHolder, position: Int) {
        val currentTicket = ticketList[position]

        // --- UPDATED LOGIC ---
        val displayStatus = if (isEventPast(currentTicket.dateAndVenue)) "MISSED" else currentTicket.status

        holder.titleText.text = currentTicket.title
        holder.dateText.text = currentTicket.dateAndVenue
        holder.statusText.text = displayStatus

        if (!currentTicket.posterUrl.isNullOrEmpty()) {
            Glide.with(holder.itemView.context)
                .load(currentTicket.posterUrl)
                .into(holder.qrImage)
        } else {
            holder.qrImage.setImageResource(currentTicket.qrImageResId)
        }

        holder.itemView.alpha = 1.0f

        // --- UPDATED WHEN BLOCK ---
        when (displayStatus) {
            "ACTIVE" -> {
                holder.statusText.setTextColor(Color.parseColor("#4CAF50"))
            }
            "PENDING RESALE" -> {
                holder.statusText.setTextColor(Color.parseColor("#FF9800"))
            }
            "SOLD", "USED" -> {
                holder.statusText.setTextColor(Color.GRAY)
                holder.itemView.alpha = 0.5f
            }
            "MISSED" -> {
                holder.statusText.setTextColor(Color.GRAY)
                holder.itemView.alpha = 0.5f
            }
            else -> {
                holder.statusText.setTextColor(Color.GRAY)
                holder.itemView.alpha = 0.5f
            }
        }

        holder.itemView.setOnClickListener {
            val intent = Intent(holder.itemView.context, TicketDetailActivity::class.java)
            intent.putExtra("TICKET_ID", currentTicket.ticketId)
            intent.putExtra("EVENT_ID", currentTicket.eventId)
            intent.putExtra("TICKET_TITLE", currentTicket.title)
            intent.putExtra("TICKET_DATE", currentTicket.dateAndVenue)
            intent.putExtra("TICKET_STATUS", currentTicket.status)
            intent.putExtra("TICKET_PRICE", currentTicket.price)
            intent.putExtra("TICKET_MERIT", currentTicket.merit)
            holder.itemView.context.startActivity(intent)
        }
    }

    override fun getItemCount() = ticketList.size
}