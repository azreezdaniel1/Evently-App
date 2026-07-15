package com.uitm.evently

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class PaymentSuccessActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_payment_success)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // UI Lookups (Using generic View for layouts to prevent ClassCastExceptions)
        val messageText = findViewById<TextView>(R.id.successMessageText)
        val titleText = findViewById<TextView>(R.id.successEventTitle)
        val dateVenueText = findViewById<TextView>(R.id.successEventDateVenue)
        val meritText = findViewById<TextView>(R.id.successEventMerit)
        val priceText = findViewById<TextView>(R.id.successEventPrice)
        val walletText = findViewById<TextView>(R.id.successWalletBalance)

        val labelBuyer = findViewById<TextView>(R.id.labelBuyer)
        val successBuyerName = findViewById<TextView>(R.id.successBuyerName)
        val labelIdOrEmail = findViewById<TextView>(R.id.labelIdOrEmail)
        val valueIdOrEmail = findViewById<TextView>(R.id.successIdOrEmailValue)
        val valuePaidVia = findViewById<TextView>(R.id.valuePaidVia)

        val rowStudentId = findViewById<View>(R.id.rowStudentId)
        val dividerBeforeMerit = findViewById<View>(R.id.dividerBeforeMerit)
        val rowMeritPoints = findViewById<View>(R.id.rowMeritPoints)
        val rowBalanceAfter = findViewById<View>(R.id.rowBalanceAfter)

        val viewTicketBtn = findViewById<Button>(R.id.viewTicketButton)
        val backHomeBtn = findViewById<Button>(R.id.backToHomeButton)
        val exploreMoreBtn = findViewById<View>(R.id.exploreMoreButton) // Used View to be safe

        // Get Intent Data
        val transactionType = intent.getStringExtra("TRANSACTION_TYPE") ?: "PURCHASE"
        val eventTitle = intent.getStringExtra("EVENT_TITLE") ?: "Evently Ticket"
        val eventDate = intent.getStringExtra("EVENT_DATE") ?: "Date TBD"
        val eventVenue = intent.getStringExtra("EVENT_VENUE") ?: "Venue TBD"
        val eventMerit = intent.getStringExtra("EVENT_MERIT") ?: "0.00"
        val eventPriceString = intent.getStringExtra("EVENT_PRICE") ?: "RM 0.00"

        val cleanMerit = eventMerit.replace("Merit:", "").replace("Points:", "").trim()

        titleText?.text = eventTitle
        dateVenueText?.text = "$eventDate | $eventVenue"

        val userId = auth.currentUser?.uid
        if (userId != null) {
            db.collection("Users").document(userId).get()
                .addOnSuccessListener { doc ->
                    if (doc != null && doc.exists()) {
                        val name = doc.getString("name") ?: "User"
                        val role = doc.getString("role") ?: "Student"
                        val studentId = doc.getString("studentId")
                        val email = doc.getString("email")
                        val walletBalance = doc.getDouble("walletBalance") ?: 0.0

                        successBuyerName?.text = name

                        if (role == "Non-Student") {
                            labelIdOrEmail?.text = "Email"
                            valueIdOrEmail?.text = email ?: "N/A"
                            rowMeritPoints?.visibility = View.GONE
                            dividerBeforeMerit?.visibility = View.GONE
                        } else {
                            labelIdOrEmail?.text = "Student ID"
                            valueIdOrEmail?.text = studentId ?: "N/A"
                        }

                        walletText?.text = String.format("RM %.2f", walletBalance)
                    }
                }
        }

        if (transactionType == "DEPOSIT") {
            messageText?.text = "Your RM50 deposit for '$eventTitle' was successful. The event is now Pending Approval."
            labelBuyer?.text = "Organizer"
            valuePaidVia?.text = "DuitNow (Simulated)"
            priceText?.text = "RM 50.00"

            rowStudentId?.visibility = View.GONE
            dividerBeforeMerit?.visibility = View.GONE
            rowMeritPoints?.visibility = View.GONE
            rowBalanceAfter?.visibility = View.GONE
            viewTicketBtn?.visibility = View.GONE
            exploreMoreBtn?.visibility = View.GONE

            backHomeBtn?.text = "BACK TO DASHBOARD"
        } else {
            meritText?.text = cleanMerit
            priceText?.text = eventPriceString
        }

        viewTicketBtn?.setOnClickListener { navigateToDashboard("TICKET") }
        backHomeBtn?.setOnClickListener { navigateToDashboard("HOME") }
        exploreMoreBtn?.setOnClickListener { navigateToDashboard("SEARCH") }
    }

    private fun navigateToDashboard(tabName: String) {
        val intent = Intent(this, DashboardActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        intent.putExtra("OPEN_TAB", tabName)
        startActivity(intent)
        finish()
    }
}