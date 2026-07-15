package com.uitm.evently

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AnalyticsAdapter(private val events: List<EventPerformance>) : RecyclerView.Adapter<AnalyticsAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.eventTitle)
        val tickets: TextView = view.findViewById(R.id.ticketsSold)
        val revenue: TextView = view.findViewById(R.id.revenueSold)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_event_analytics, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = events[position]
        holder.title.text = item.title
        holder.tickets.text = "${item.tickets} Sold"
        holder.revenue.text = "RM ${"%.2f".format(item.revenue)}"
    }

    override fun getItemCount() = events.size
}