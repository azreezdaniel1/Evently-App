package com.uitm.evently

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

// Note: No import needed for Ticket since it's in the same package (com.uitm.evently)

class TicketFragment : Fragment() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_ticket, container, false)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val recyclerView = view.findViewById<RecyclerView>(R.id.ticketRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        val userId = auth.currentUser?.uid
        if (userId != null) {
            db.collection("Tickets")
                .whereEqualTo("userID", userId)
                .addSnapshotListener { snapshots, _ ->
                    if (snapshots != null) {
                        val tickets = mutableListOf<Ticket>()
                        for (doc in snapshots) {
                            val title = doc.getString("eventTitle") ?: "Event"
                            val date = doc.getString("eventDate") ?: ""
                            val venue = doc.getString("eventVenue") ?: ""
                            val status = doc.getString("status") ?: "ACTIVE"
                            val priceStr = doc.getString("eventPrice") ?: "0.00"
                            val price = priceStr.replace("RM", "").trim().toDoubleOrNull() ?: 0.0
                            val posterUrl = doc.getString("posterUrl")
                            val merit = doc.getString("eventMerit") ?: "0.75" // Default fallback

                            val ticketId = doc.id
                            val eventId = doc.getString("eventID") ?: ""

                            tickets.add(Ticket(
                                ticketId = ticketId,
                                eventId = eventId,
                                title = title,
                                dateAndVenue = "$date | $venue",
                                status = status,
                                price = price,
                                posterUrl = posterUrl,
                                merit = merit
                            ))
                        }
                        recyclerView.adapter = TicketAdapter(tickets)
                    }
                }
        }

        return view
    }
}