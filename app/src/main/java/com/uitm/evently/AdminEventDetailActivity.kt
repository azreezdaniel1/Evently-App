package com.uitm.evently

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class AdminEventDetailActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private var eventId: String? = null
    private var organizerId: String = ""
    private var docUrl: String = ""
    private var posterUrl: String = "" // Add this!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_event_detail)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        eventId = intent.getStringExtra("EVENT_ID")

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        val isViewOnly = intent.getBooleanExtra("VIEW_ONLY", false)
        if (isViewOnly) {
            val actionContainer = findViewById<android.widget.LinearLayout>(R.id.actionButtonsContainer)
            actionContainer.visibility = android.view.View.GONE
        }

        // --- NEW BUTTON LOGIC ---
        findViewById<MaterialButton>(R.id.btnViewPoster).setOnClickListener {
            if (posterUrl.isNotEmpty()) {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(posterUrl))
                startActivity(intent)
            } else {
                Toast.makeText(this, "No poster available.", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<MaterialButton>(R.id.btnViewDoc).setOnClickListener {
            if (docUrl.isNotEmpty()) {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(docUrl))
                startActivity(intent)
            } else {
                Toast.makeText(this, "No document attached.", Toast.LENGTH_SHORT).show()
            }
        }

        // --- EXISTING APPROVE/REJECT LOGIC ---
        findViewById<MaterialButton>(R.id.btnApprove).setOnClickListener {
            firestore.collection("Events").document(eventId!!).update("status", "Approved")
                .addOnSuccessListener {
                    Toast.makeText(this, "Event Approved!", Toast.LENGTH_SHORT).show()
                    finish()
                }
        }

        findViewById<MaterialButton>(R.id.btnReject).setOnClickListener {
            if (organizerId.isNotEmpty()) {
                // 1. Update Event Status to Rejected
                firestore.collection("Events").document(eventId!!).update("status", "Rejected")
                    .addOnSuccessListener {
                        // 2. Refund RM 50.00 to Organizer Wallet
                        firestore.collection("Users").document(organizerId)
                            .update("walletBalance", FieldValue.increment(50.0))
                            .addOnSuccessListener {
                                
                                // 3. Deduct RM 50.00 from Admin Wallet
                                firestore.collection("Users").whereEqualTo("role", "Admin").get()
                                    .addOnSuccessListener { adminDocs ->
                                        if (!adminDocs.isEmpty) {
                                            val adminId = adminDocs.documents[0].id
                                            firestore.collection("Users").document(adminId)
                                                .update("walletBalance", FieldValue.increment(-50.0))
                                                .addOnSuccessListener {
                                                    Toast.makeText(this, "Event Rejected. RM50 Refunded to Organizer.", Toast.LENGTH_LONG).show()
                                                    finish()
                                                }
                                        } else {
                                            // Fallback if admin wallet not found but refund given
                                            Toast.makeText(this, "Event Rejected and Refunded.", Toast.LENGTH_SHORT).show()
                                            finish()
                                        }
                                    }
                            }
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Failed to reject event.", Toast.LENGTH_SHORT).show()
                    }
            } else {
                Toast.makeText(this, "Error: Organizer ID not found.", Toast.LENGTH_SHORT).show()
            }
        }

        if (eventId != null) loadEventDetails()

        // Hide buttons if user is an Organizer (View Only Mode)
        checkUserRole()
    }

    private fun checkUserRole() {
        val uid = auth.currentUser?.uid ?: return
        firestore.collection("Users").document(uid).get()
            .addOnSuccessListener { document ->
                val role = document.getString("role")
                if (role == "Organizer") {
                    findViewById<MaterialButton>(R.id.btnApprove).visibility = android.view.View.GONE
                    findViewById<MaterialButton>(R.id.btnReject).visibility = android.view.View.GONE
                }
            }
    }

    private fun loadEventDetails() {
        firestore.collection("Events").document(eventId!!).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val status = document.getString("status") ?: "Pending"
                    
                    // If not pending, hide action buttons anyway
                    if (status != "Pending") {
                        findViewById<MaterialButton>(R.id.btnApprove).visibility = android.view.View.GONE
                        findViewById<MaterialButton>(R.id.btnReject).visibility = android.view.View.GONE
                    }

                    if (status == "Rejected") {
                        findViewById<TextView>(R.id.detailTitle).append(" (REJECTED)")
                        findViewById<TextView>(R.id.detailTitle).setTextColor(android.graphics.Color.RED)
                    }

                    organizerId = document.getString("organizerID") ?: ""
                    docUrl = document.getString("docUrl") ?: ""
                    posterUrl = document.getString("posterUrl") ?: "" // Fetch poster URL

                    // Load Image with Glide
                    if (posterUrl.isNotEmpty()) {
                        Glide.with(this).load(posterUrl).into(findViewById(R.id.detailPoster))
                    }

                    findViewById<TextView>(R.id.detailTitle).text = document.getString("title") ?: "N/A"
                    findViewById<TextView>(R.id.detailCategory).text = document.getString("category") ?: "N/A"

                    // Handle both separate fields (new) and combined field (old)
                    val date = document.getString("date")
                    val time = document.getString("time")
                    val dateTime = document.getString("dateTime")

                    findViewById<TextView>(R.id.detailDateTime).text = when {
                        !date.isNullOrEmpty() && !time.isNullOrEmpty() -> "$date | $time"
                        !dateTime.isNullOrEmpty() -> dateTime
                        else -> "N/A"
                    }

                    findViewById<TextView>(R.id.detailVenue).text = document.getString("venue") ?: "N/A"
                    findViewById<TextView>(R.id.detailDesc).text = document.getString("description") ?: "No description."
                    findViewById<TextView>(R.id.detailQuota).text = document.getString("quota") ?: "N/A"

                    val rawPrice = document.getString("price")
                    findViewById<TextView>(R.id.detailPrice).text = if (rawPrice.isNullOrEmpty()) "Free" else "RM $rawPrice"
                }
            }
    }
}