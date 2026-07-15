package com.uitm.evently

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

data class EventPerformance(val title: String, val tickets: Int, val revenue: Double)

class AnalyticsFragment : Fragment(R.layout.fragment_analytics) {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        val userId = auth.currentUser?.uid ?: return

        val rejectedContainer = view.findViewById<LinearLayout>(R.id.rejectedEventsContainer)
        val tvTotalRevenue = view.findViewById<TextView>(R.id.totalRevenue)
        val tvTotalTickets = view.findViewById<TextView>(R.id.totalTickets)

        val recyclerView = view.findViewById<RecyclerView>(R.id.analyticsRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(context)

        db.collection("Events")
            .whereEqualTo("organizerID", userId)
            .whereEqualTo("status", "Approved")
            .addSnapshotListener { snapshots, error ->
                if (error != null || !isAdded) return@addSnapshotListener

                val performanceList = mutableListOf<EventPerformance>()
                var totalRevenue = 0.0
                var totalTickets = 0

                if (snapshots != null) {
                    for (doc in snapshots) {
                        val title = doc.getString("title") ?: "Event"

                        val soldTickets = doc.getLong("soldTickets") ?: 0L
                        // THE FIX: Pull totalSalesCount for revenue math, matching the Dashboard
                        val totalSalesCount = doc.getLong("totalSalesCount") ?: soldTickets

                        val priceStr = doc.getString("price") ?: "0.0"
                        val price = priceStr.toDoubleOrNull() ?: 0.0

                        // Calculate revenue strictly using the locked-in totalSalesCount
                        val eventRevenue = totalSalesCount.toDouble() * price

                        performanceList.add(EventPerformance(title, soldTickets.toInt(), eventRevenue))

                        totalTickets += soldTickets.toInt()
                        totalRevenue += eventRevenue
                    }
                }

                tvTotalRevenue.text = "RM ${"%.2f".format(totalRevenue)}"
                tvTotalTickets.text = totalTickets.toString()

                recyclerView.adapter = AnalyticsAdapter(performanceList)
            }

        db.collection("Events")
            .whereEqualTo("organizerID", userId)
            .whereEqualTo("status", "Rejected")
            .addSnapshotListener { snapshots, error ->
                if (error != null || !isAdded) return@addSnapshotListener
                rejectedContainer.removeAllViews()
                if (snapshots != null) {
                    for (doc in snapshots) {
                        addRejectedEvent(rejectedContainer, doc.getString("title") ?: "Rejected Event", doc.id)
                    }
                }
            }
    }

    private fun addRejectedEvent(container: LinearLayout, name: String, eventId: String) {
        val card = com.google.android.material.card.MaterialCardView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(0, 0, 0, 16.dpToPx())
            }
            radius = 12.dpToPx().toFloat()
            cardElevation = 1.dpToPx().toFloat()
            setCardBackgroundColor(android.graphics.Color.parseColor("#EEEEEE"))
            alpha = 0.7f
        }

        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 16.dpToPx())
            gravity = android.view.Gravity.CENTER_VERTICAL
        }

        val icon = android.widget.ImageView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(40.dpToPx(), 40.dpToPx())
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setColorFilter(android.graphics.Color.GRAY)
        }

        val nameTv = TextView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = 16.dpToPx()
            }
            text = name
            setTextColor(android.graphics.Color.GRAY)
            textSize = 16f
        }

        layout.addView(icon)
        layout.addView(nameTv)
        card.addView(layout)

        card.setOnClickListener {
            val intent = Intent(requireContext(), AdminEventDetailActivity::class.java)
            intent.putExtra("EVENT_ID", eventId)
            startActivity(intent)
        }

        container.addView(card)
    }

    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
}