package com.uitm.evently

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.android.material.appbar.CollapsingToolbarLayout
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class EventDetailFragment : Fragment() {

    // --- ADDED THIS HELPER FUNCTION ---
    private fun isEventPast(dateStr: String): Boolean {
        return try {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val cleanDate = dateStr.substring(0, 10)
            val eventDate = sdf.parse(cleanDate)
            eventDate?.before(Date()) ?: false
        } catch (e: Exception) { false }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_event_detail, container, false)

        val collapsingToolbar = view.findViewById<CollapsingToolbarLayout>(R.id.collapsingToolbar)
        val posterImage = view.findViewById<ImageView>(R.id.eventDetailPoster)
        val meritText = view.findViewById<TextView>(R.id.eventDetailMerit)
        val organizerText = view.findViewById<TextView>(R.id.eventDetailOrganizer)
        val priceText = view.findViewById<TextView>(R.id.eventDetailPriceText)
        val actionButton = view.findViewById<Button>(R.id.buyTicketButton)
        val backButton = view.findViewById<ImageView>(R.id.eventDetailBackButton)

        // Get data from Bundle
        val eventTitle = arguments?.getString("EVENT_TITLE") ?: "Unknown Event"
        val eventOrganizer = arguments?.getString("EVENT_ORGANIZER") ?: "Organizer TBA"
        val eventPrice = arguments?.getString("EVENT_PRICE") ?: "RM 0.00"
        val eventMerit = arguments?.getString("EVENT_MERIT") ?: "Merit: 0.00"
        val eventDate = arguments?.getString("EVENT_DATE") ?: "Date TBA"
        val eventVenue = arguments?.getString("EVENT_VENUE") ?: "Venue TBA"
        val eventDesc = arguments?.getString("EVENT_DESC") ?: "No description available."
        val eventImage = arguments?.getInt("EVENT_IMAGE") ?: 0
        val posterUrl = arguments?.getString("POSTER_URL")
        val eventId = arguments?.getString("EVENT_ID") ?: ""

        // Set UI
        collapsingToolbar.title = eventTitle
        organizerText.text = "By: $eventOrganizer"
        priceText.text = eventPrice
        meritText.text = "Merit: $eventMerit"
        view.findViewById<TextView>(R.id.eventDetailDate).text = "🕒 $eventDate"
        view.findViewById<TextView>(R.id.eventDetailVenue).text = "📍 $eventVenue"
        view.findViewById<TextView>(R.id.eventDetailDescription).text = eventDesc

        // --- ADDED THIS CHECK ---
        if (isEventPast(eventDate)) {
            actionButton.text = "CLOSED"
            actionButton.setBackgroundColor(Color.GRAY)
            actionButton.isEnabled = false
            // We still need to load the image/UI, so we continue instead of returning
        }

        if (!posterUrl.isNullOrEmpty()) {
            Glide.with(this).load(posterUrl).into(posterImage)
        } else if (eventImage != 0) {
            posterImage.setImageResource(eventImage)
        }

        backButton.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        // --- SMART ROUTING LOGIC ---
        // Only run this if the event is NOT closed
        if (!isEventPast(eventDate)) {
            actionButton.text = "LOADING..."
            actionButton.isEnabled = false
            actionButton.setBackgroundColor(Color.GRAY)

            val currentUserUid = FirebaseAuth.getInstance().currentUser?.uid
            val db = FirebaseFirestore.getInstance()

            if (currentUserUid != null && eventId.isNotEmpty()) {
                db.collection("Tickets")
                    .whereEqualTo("eventID", eventId)
                    .whereEqualTo("userID", currentUserUid)
                    .whereIn("status", listOf("ACTIVE", "PENDING RESALE"))
                    .get()
                    .addOnSuccessListener { ownedDocs ->
                        if (!ownedDocs.isEmpty) {
                            val myTicket = ownedDocs.documents[0]
                            val ticketId = myTicket.id
                            val ticketStatus = myTicket.getString("status") ?: "ACTIVE"

                            actionButton.text = "VIEW E-TICKET"
                            actionButton.setBackgroundColor(Color.parseColor("#4CAF50"))
                            actionButton.isEnabled = true
                            actionButton.setOnClickListener {
                                val intent = Intent(requireContext(), TicketDetailActivity::class.java)
                                intent.putExtra("TICKET_ID", ticketId)
                                intent.putExtra("EVENT_ID", eventId)
                                intent.putExtra("TICKET_TITLE", eventTitle)
                                intent.putExtra("TICKET_DATE", eventDate)
                                intent.putExtra("TICKET_STATUS", ticketStatus)
                                intent.putExtra("TICKET_PRICE", eventPrice.replace("RM", "").trim().toDoubleOrNull() ?: 0.0)
                                startActivity(intent)
                            }
                        } else {
                            db.collection("Tickets")
                                .whereEqualTo("eventID", eventId)
                                .whereEqualTo("status", "PENDING RESALE")
                                .limit(1)
                                .get()
                                .addOnSuccessListener { resaleDocs ->
                                    var isResaleAvailable = false
                                    var resaleSellerUid = ""
                                    var resaleTicketId = ""

                                    if (!resaleDocs.isEmpty) {
                                        val doc = resaleDocs.documents[0]
                                        isResaleAvailable = true
                                        resaleSellerUid = doc.getString("userID") ?: ""
                                        resaleTicketId = doc.id
                                    }

                                    actionButton.text = "BUY TICKET"
                                    actionButton.setBackgroundColor(Color.parseColor("#6200EE"))
                                    actionButton.isEnabled = true
                                    actionButton.setOnClickListener {
                                        val intent = Intent(requireContext(), CheckoutActivity::class.java)
                                        intent.putExtra("TRANSACTION_TYPE", "PURCHASE")
                                        intent.putExtra("EVENT_ID", eventId)
                                        intent.putExtra("EVENT_TITLE", eventTitle)
                                        intent.putExtra("EVENT_ORGANIZER", eventOrganizer)
                                        intent.putExtra("EVENT_PRICE", eventPrice)
                                        intent.putExtra("EVENT_MERIT", eventMerit)
                                        intent.putExtra("EVENT_DATE", eventDate)
                                        intent.putExtra("EVENT_VENUE", eventVenue)
                                        intent.putExtra("POSTER_URL", posterUrl)

                                        if (isResaleAvailable) {
                                            intent.putExtra("IS_RESALE", true)
                                            intent.putExtra("SELLER_UID", resaleSellerUid)
                                            intent.putExtra("OLD_TICKET_ID", resaleTicketId)
                                        }
                                        startActivity(intent)
                                    }
                                }
                        }
                    }
            }
        }

        return view
    }

    override fun onResume() {
        super.onResume()
        (activity as? DashboardActivity)?.setBottomNavVisibility(false)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        (activity as? DashboardActivity)?.setBottomNavVisibility(true)
    }
}