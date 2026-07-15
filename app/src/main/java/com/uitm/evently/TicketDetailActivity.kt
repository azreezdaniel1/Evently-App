package com.uitm.evently

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.*
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class TicketDetailActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private fun isEventPast(dateStr: String): Boolean {
        return try {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val cleanDate = dateStr.substring(0, 10)
            val eventDate = sdf.parse(cleanDate)
            eventDate?.before(Date()) ?: false
        } catch (e: Exception) { false }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ticket_detail)

        // Intent Extras
        val ticketId = intent.getStringExtra("TICKET_ID") ?: ""
        val eventId = intent.getStringExtra("EVENT_ID") ?: ""
        val ticketTitle = intent.getStringExtra("TICKET_TITLE") ?: "Event"
        val ticketDate = intent.getStringExtra("TICKET_DATE") ?: "TBA"
        var ticketStatus = intent.getStringExtra("TICKET_STATUS") ?: "ACTIVE"
        val ticketPrice = intent.getDoubleExtra("TICKET_PRICE", 0.0)

        // UI Elements
        val titleText = findViewById<TextView>(R.id.detailTicketTitle)
        val dateText = findViewById<TextView>(R.id.detailTicketDate)
        val statusText = findViewById<TextView>(R.id.detailTicketStatus)
        val meritText = findViewById<TextView>(R.id.detailTicketMerit)
        val priceText = findViewById<TextView>(R.id.detailTicketPrice)
        val resaleButton = findViewById<Button>(R.id.resaleTicketButton)
        val backButton = findViewById<LinearLayout>(R.id.ticketDetailBackButton)
        val viewDetailsButton = findViewById<Button>(R.id.viewEventDetailsButton)
        val scanButton = findViewById<TextView>(R.id.btnScanCheckIn) // Ensure this ID is in your XML
        val qrCodeImage = findViewById<ImageView>(R.id.qrCodeImage)

        titleText.text = ticketTitle
        dateText.text = ticketDate
        priceText.text = String.format("RM %.2f", ticketPrice)
        backButton.setOnClickListener { finish() }

        var eventMeritValue = 0.75

        // Fetch Event Data
        if (eventId.isNotEmpty()) {
            db.collection("Events").document(eventId).get()
                .addOnSuccessListener { doc ->
                    val meritRate = doc.getString("merit") ?: "0.75"
                    eventMeritValue = meritRate.toDoubleOrNull() ?: 0.75
                    meritText.text = "Merit: $meritRate"
                }
        }

        fun updateUI(status: String) {
            // Priority 1: Check if event is missed
            if (isEventPast(ticketDate) && status != "USED") {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) // Allow screenshots
                statusText.text = "MISSED"
                statusText.setTextColor(Color.GRAY)
                resaleButton.visibility = View.GONE
                scanButton.visibility = View.GONE

                // Dim the image
                qrCodeImage.setImageResource(android.R.drawable.ic_dialog_info)
                qrCodeImage.alpha = 0.2f
                return
            }

            statusText.text = status
            when (status) {
                "ACTIVE" -> {
                    // Block screenshots
                    window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
                    statusText.setTextColor(Color.parseColor("#4CAF50"))
                    resaleButton.visibility = View.VISIBLE
                    resaleButton.text = "LIST FOR RESALE"
                    scanButton.visibility = View.VISIBLE
                    resaleButton.setBackgroundColor(Color.parseColor("#FF9800"))

                    // --- SHOW THE REAL QR CODE ---
                    qrCodeImage.setImageResource(R.drawable.ticket_qr)
                    qrCodeImage.alpha = 1.0f // Fully visible
                    qrCodeImage.setPadding(0, 0, 0, 0)
                }
                "PENDING RESALE" -> {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    statusText.setTextColor(Color.parseColor("#FF9800"))
                    resaleButton.visibility = View.VISIBLE
                    resaleButton.text = "CANCEL RESALE"
                    resaleButton.setBackgroundColor(Color.GRAY)
                    scanButton.visibility = View.GONE

                    // --- FADE THE QR CODE (It's locked in resale) ---
                    qrCodeImage.setImageResource(R.drawable.ticket_qr)
                    qrCodeImage.alpha = 0.2f
                }
                "USED" -> {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    statusText.text = "USED"
                    statusText.setTextColor(Color.GRAY)
                    resaleButton.visibility = View.GONE
                    scanButton.visibility = View.GONE

                    // --- REVERT TO PLACEHOLDER ---
                    qrCodeImage.setImageResource(android.R.drawable.ic_dialog_info)
                    qrCodeImage.alpha = 0.2f
                }
                "SOLD" -> {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    statusText.setTextColor(Color.GRAY)
                    resaleButton.visibility = View.GONE
                    scanButton.visibility = View.GONE

                    // --- REVERT TO PLACEHOLDER ---
                    qrCodeImage.setImageResource(android.R.drawable.ic_dialog_info)
                    qrCodeImage.alpha = 0.2f
                }
            }
        }

        updateUI(ticketStatus)

        // Scan Logic
        scanButton.setOnClickListener {
            val userId = auth.currentUser?.uid ?: return@setOnClickListener
            val ticketRef = db.collection("Tickets").document(ticketId)
            val userRef = db.collection("Users").document(userId)

            db.runTransaction { transaction ->
                transaction.update(ticketRef, "status", "USED")
                transaction.update(userRef, "totalActivity", FieldValue.increment(1))
                transaction.update(userRef, "meritBalance", FieldValue.increment(eventMeritValue))
                null
            }.addOnSuccessListener {
                ticketStatus = "USED"
                updateUI(ticketStatus)
                Toast.makeText(this, "Check-in successful!", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, CheckInSuccessActivity::class.java)
                startActivity(intent)
                finish()
            }.addOnFailureListener {
                Toast.makeText(this, "Check-in failed.", Toast.LENGTH_SHORT).show()
            }
        }

        // View Details Logic
        viewDetailsButton.setOnClickListener {
            viewDetailsButton.text = "LOADING..."
            viewDetailsButton.isEnabled = false
            db.collection("Events").document(eventId).get().addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val intent = Intent(this, DashboardActivity::class.java)
                    intent.putExtra("OPEN_EVENT_DETAIL", true)
                    intent.putExtra("EVENT_ID", eventId)
                    intent.putExtra("EVENT_TITLE", doc.getString("title") ?: "")
                    intent.putExtra("EVENT_DATE", doc.getString("dateTime") ?: "")
                    intent.putExtra("EVENT_VENUE", doc.getString("venue") ?: "")

                    val rawPrice = doc.getString("price") ?: "0.00"
                    val priceVal = rawPrice.replace("RM", "").trim().toDoubleOrNull() ?: 0.0
                    intent.putExtra("EVENT_PRICE", String.format("RM %.2f", priceVal))
                    intent.putExtra("EVENT_DESC", doc.getString("description") ?: "")
                    intent.putExtra("POSTER_URL", doc.getString("posterUrl") ?: "")
                    intent.putExtra("EVENT_MERIT", doc.getString("merit") ?: "0.75")

                    val orgId = doc.getString("organizerID") ?: ""
                    if (orgId.isNotEmpty()) {
                        db.collection("Users").document(orgId).get().addOnSuccessListener { userDoc ->
                            intent.putExtra("EVENT_ORGANIZER", userDoc.getString("clubName") ?: userDoc.getString("name") ?: "Organizer")
                            startActivity(intent)
                            finish()
                        }
                    } else {
                        startActivity(intent)
                        finish()
                    }
                }
            }
        }

        // Resale Logic
        resaleButton.setOnClickListener {
            val eventRef = db.collection("Events").document(eventId)
            val ticketRef = db.collection("Tickets").document(ticketId)

            if (ticketStatus == "ACTIVE") {
                val resaleAmount = ticketPrice * 0.95
                AlertDialog.Builder(this)
                    .setTitle("List Ticket for Resale")
                    .setMessage("List this ticket for resale? You will receive 95% of the original price to your wallet once sold.")
                    .setPositiveButton("CONFIRM") { _, _ ->
                        db.runTransaction { transaction ->
                            transaction.update(ticketRef, "status", "PENDING RESALE")
                            transaction.update(eventRef, "soldTickets", FieldValue.increment(-1))
                            null
                        }.addOnSuccessListener {
                            ticketStatus = "PENDING RESALE"
                            updateUI(ticketStatus)
                            Toast.makeText(this, "Ticket moved to Resale Queue!", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .setNegativeButton("CANCEL", null)
                    .show()
            } else if (ticketStatus == "PENDING RESALE") {
                AlertDialog.Builder(this)
                    .setTitle("Cancel Resale")
                    .setMessage("Remove this ticket from the resale queue?")
                    .setPositiveButton("CONFIRM") { _, _ ->
                        db.runTransaction { transaction ->
                            transaction.update(ticketRef, "status", "ACTIVE")
                            transaction.update(eventRef, "soldTickets", FieldValue.increment(1))
                            null
                        }.addOnSuccessListener {
                            ticketStatus = "ACTIVE"
                            updateUI(ticketStatus)
                            Toast.makeText(this, "Ticket is active again!", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .setNegativeButton("CANCEL", null)
                    .show()
            }
        }
    }
}