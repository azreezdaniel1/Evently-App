package com.uitm.evently

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class NotificationFragment : Fragment(R.layout.fragment_notification) {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: NotificationAdapter
    private val notificationList = mutableListOf<NotificationData>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        val userId = auth.currentUser?.uid ?: return

        // Back Button Fix
        val backButton = view.findViewById<LinearLayout>(R.id.notificationBackButton)
        backButton?.setOnClickListener {
            (activity as? DashboardActivity)?.switchToTab("HOME")
        }

        // Setup RecyclerView
        recyclerView = view.findViewById(R.id.notificationRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = NotificationAdapter(notificationList)
        recyclerView.adapter = adapter

        fetchNotifications(userId)
    }

    private fun fetchNotifications(userId: String) {
        notificationList.clear()

        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.time

        // 1. Fetch Income Notifications
        db.collection("Notifications").whereEqualTo("userID", userId).get()
            .addOnSuccessListener { docs ->
                for (doc in docs) {
                    notificationList.add(
                        NotificationData(
                            doc.getString("title") ?: "Notification",
                            doc.getString("message") ?: "",
                            "Recent",
                            "INCOME"
                        )
                    )
                }
                updateUIState() // Refresh visibility
            }

        // 2. Fetch Event Reminders
        db.collection("Events").whereEqualTo("status", "Approved").get()
            .addOnSuccessListener { events ->
                db.collection("Tickets").whereEqualTo("userID", userId).whereEqualTo("status", "ACTIVE").get()
                    .addOnSuccessListener { tickets ->
                        val myEventIds = tickets.documents.mapNotNull { it.getString("eventID") }

                        for (event in events) {
                            val dateStr = event.getString("dateTime") ?: continue
                            val title = event.getString("title") ?: "Event"
                            try {
                                val eventDateStr = dateStr.substring(0, 10)
                                val eventDate = sdf.parse(eventDateStr)
                                if (eventDate != null) {
                                    val daysLeft = TimeUnit.DAYS.convert(eventDate.time - today.time, TimeUnit.MILLISECONDS)
                                    if (daysLeft in 0..2 && myEventIds.contains(event.id)) {
                                        notificationList.add(NotificationData("Upcoming Event Reminder", "Reminder: '$title' is in $daysLeft days.", "${daysLeft}d left", "REMINDER"))
                                    }
                                    if (daysLeft in 3..5) {
                                        notificationList.add(NotificationData("Closing Soon!", "Registration for '$title' closes in $daysLeft days.", "${daysLeft}d left", "INFO"))
                                    }
                                }
                            } catch (e: Exception) {}
                        }
                        updateUIState() // Refresh visibility
                    }
            }
    }

    // This checks the list and updates the screen visibility
    private fun updateUIState() {
        adapter.notifyDataSetChanged()
        val emptyLayout = view?.findViewById<LinearLayout>(R.id.emptyStateLayout)
        val recycler = view?.findViewById<RecyclerView>(R.id.notificationRecyclerView)

        if (notificationList.isNotEmpty()) {
            recycler?.visibility = View.VISIBLE
            emptyLayout?.visibility = View.GONE
        } else {
            recycler?.visibility = View.GONE
            emptyLayout?.visibility = View.VISIBLE
        }
    }
}