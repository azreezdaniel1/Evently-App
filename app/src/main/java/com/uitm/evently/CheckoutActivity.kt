package com.uitm.evently

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class CheckoutActivity : AppCompatActivity() {

    private var currentWalletBalance: Double = 0.0
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_checkout)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val transactionType = intent.getStringExtra("TRANSACTION_TYPE") ?: "PURCHASE"

        // Resale flags
        val isResale = intent.getBooleanExtra("IS_RESALE", false)
        val sellerUid = intent.getStringExtra("SELLER_UID")
        val oldTicketId = intent.getStringExtra("OLD_TICKET_ID")

        // UI Elements
        val backButton = findViewById<ImageView>(R.id.backButton)
        val headerText = findViewById<TextView>(R.id.checkoutHeaderText)
        val studentCheckoutContent = findViewById<LinearLayout>(R.id.studentCheckoutContent)
        val organizerDepositContent = findViewById<LinearLayout>(R.id.organizerDepositContent)

        val titleText = findViewById<TextView>(R.id.checkoutEventTitle)
        val organizerText = findViewById<TextView>(R.id.checkoutEventOrganizer)
        val dateText = findViewById<TextView>(R.id.checkoutEventDate)
        val venueText = findViewById<TextView>(R.id.checkoutEventVenue)
        val meritText = findViewById<TextView>(R.id.checkoutEventMerit)
        val priceText = findViewById<TextView>(R.id.checkoutEventPrice)
        val subtotalText = findViewById<TextView>(R.id.checkoutSubtotal)
        val walletBalanceText = findViewById<TextView>(R.id.checkoutWalletBalance)
        val remainingBalanceText = findViewById<TextView>(R.id.checkoutRemainingBalance)
        val payButton = findViewById<Button>(R.id.confirmPaymentButton)

        val buyerNameText = findViewById<TextView>(R.id.checkoutBuyerName)
        val buyerIdText = findViewById<TextView>(R.id.checkoutBuyerId)
        val ticketAdmissionText = findViewById<TextView>(R.id.checkoutTicketType)

        backButton.setOnClickListener {
            finish()
        }

        val eventTitle = intent.getStringExtra("EVENT_TITLE") ?: "Unknown Event"
        val eventCategory = intent.getStringExtra("EVENT_CATEGORY") ?: "Uncategorized"
        val eventOrganizer = intent.getStringExtra("EVENT_ORGANIZER") ?: "Unknown Organizer"
        val eventPriceString = intent.getStringExtra("EVENT_PRICE") ?: "Free"
        val eventDate = intent.getStringExtra("EVENT_DATE") ?: "Date TBA"
        val eventVenue = intent.getStringExtra("EVENT_VENUE") ?: "Venue TBA"
        val eventMerit = intent.getStringExtra("EVENT_MERIT") ?: "0.00"

        if (transactionType == "DEPOSIT") {
            headerText.text = "Deposit Payment"
            studentCheckoutContent.visibility = View.GONE
            organizerDepositContent.visibility = View.VISIBLE
            payButton.text = "SIMULATE PAYMENT SCAN"
            payButton.setBackgroundColor(Color.parseColor("#9C27B0"))

            payButton.setOnClickListener {
                processDeposit(eventTitle, eventCategory, eventDate, eventVenue, eventPriceString)
            }
            return
        }

        titleText.text = eventTitle
        organizerText.text = eventOrganizer
        dateText.text = eventDate
        venueText.text = eventVenue
        priceText.text = eventPriceString
        subtotalText.text = eventPriceString

        val userId = auth.currentUser?.uid
        if (userId != null) {
            firestore.collection("Users").document(userId).get().addOnSuccessListener { doc ->
                if (doc != null && doc.exists()) {
                    val name = doc.getString("name") ?: "User"
                    val role = doc.getString("role") ?: "Student"
                    val studentId = doc.getString("studentId") ?: ""
                    val email = doc.getString("email") ?: ""
                    currentWalletBalance = doc.getDouble("walletBalance") ?: 0.0

                    buyerNameText.text = name

                    if (role == "Non-Student") {
                        buyerIdText.text = email
                        meritText.text = "Merit: Not Applicable"
                        ticketAdmissionText.text = "Ticket: 1x General Admission"
                    } else {
                        buyerIdText.text = "Student ID: $studentId"
                        meritText.text = eventMerit
                        ticketAdmissionText.text = "Ticket: 1x UiTM Student Admission"
                    }

                    walletBalanceText.text = String.format("Current Balance: RM %.2f", currentWalletBalance)

                    val ticketPrice: Double = if (eventPriceString.equals("Free", ignoreCase = true)) 0.00
                    else eventPriceString.replace("RM", "").trim().toDoubleOrNull() ?: 0.00

                    val remainingBalance = currentWalletBalance - ticketPrice
                    remainingBalanceText.text = String.format("Balance After Payment: RM %.2f", remainingBalance)

                    if (remainingBalance < 0) {
                        remainingBalanceText.setTextColor(Color.RED)
                        remainingBalanceText.text = "Insufficient Balance. Please Top Up."
                        payButton.isEnabled = false
                        payButton.setBackgroundColor(Color.GRAY)
                    }

                    payButton.setOnClickListener {
                        if (remainingBalance >= 0) {
                            showConfirmPurchaseDialog(eventTitle, eventPriceString, ticketPrice, eventDate, eventVenue, eventMerit, role, isResale, sellerUid, oldTicketId)
                        }
                    }
                }
            }
        }
    }

    private fun showConfirmPurchaseDialog(title: String, priceStr: String, priceVal: Double, date: String, venue: String, merit: String, role: String, isResale: Boolean, sellerUid: String?, oldTicketId: String?) {
        val dialogLayout = LinearLayout(this)
        dialogLayout.orientation = LinearLayout.VERTICAL
        dialogLayout.setPadding(60, 40, 60, 0)

        val messageBox = TextView(this)
        messageBox.text = "Are you sure you want to buy a ticket for $title?\n\nNote: If you cannot attend, you can resell this ticket through the Evently app while registration is open. Please be aware that all resales will return 95% of the original ticket price to your wallet."
        messageBox.setTextColor(Color.DKGRAY)
        messageBox.textSize = 14f

        val termsCheckBox = CheckBox(this)
        termsCheckBox.text = "I hereby acknowledge and understand the terms and conditions."
        termsCheckBox.setTextColor(Color.BLACK)
        termsCheckBox.textSize = 14f
        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        params.topMargin = 32
        termsCheckBox.layoutParams = params

        dialogLayout.addView(messageBox)
        dialogLayout.addView(termsCheckBox)

        val builder = AlertDialog.Builder(this)
        builder.setTitle("Confirm Purchase")
        builder.setView(dialogLayout)

        builder.setPositiveButton("Confirm & Pay") { _, _ ->
            processTicketPurchase(title, priceStr, priceVal, date, venue, merit, role, isResale, sellerUid, oldTicketId)
        }
        builder.setNegativeButton("Cancel", null)

        val dialog = builder.create()
        dialog.show()

        val confirmBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        confirmBtn.isEnabled = false

        termsCheckBox.setOnCheckedChangeListener { _, isChecked ->
            confirmBtn.isEnabled = isChecked
        }
    }

    private fun processTicketPurchase(title: String, priceStr: String, priceVal: Double, date: String, venue: String, merit: String, role: String, isResale: Boolean, sellerUid: String?, oldTicketId: String?) {
        val buyerUid = auth.currentUser?.uid ?: return
        val eventId = intent.getStringExtra("EVENT_ID") ?: return
        val posterUrl = intent.getStringExtra("POSTER_URL") ?: ""

        val buyerRef = firestore.collection("Users").document(buyerUid)
        val eventRef = firestore.collection("Events").document(eventId)

        firestore.collection("Users").whereEqualTo("role", "Admin").get().addOnSuccessListener { admins ->
            val adminId = if (!admins.isEmpty) admins.documents[0].id else null

            firestore.runTransaction { transaction ->
                val buyerSnapshot = transaction.get(buyerRef)
                val buyerBalance = buyerSnapshot.getDouble("walletBalance") ?: 0.0

                if (buyerBalance < priceVal) {
                    throw Exception("Insufficient Balance.")
                }

                // Deduct Buyer
                transaction.update(buyerRef, "walletBalance", buyerBalance - priceVal)

                if (isResale && sellerUid != null && oldTicketId != null && adminId != null) {
                    // 1. Pay Seller 95%, Admin 5%
                    val sellerRef = firestore.collection("Users").document(sellerUid)
                    val adminRef = firestore.collection("Users").document(adminId)
                    val oldTicketRef = firestore.collection("Tickets").document(oldTicketId)

                    val sellerPayout = priceVal * 0.95
                    transaction.update(sellerRef, "walletBalance", FieldValue.increment(sellerPayout))
                    transaction.update(adminRef, "walletBalance", FieldValue.increment(priceVal * 0.05))

                    // 2. Mark User 1's Ticket as SOLD (Keeps it in their history)
                    transaction.update(oldTicketRef, "status", "SOLD")

                    // 3. Create a NEW ticket for User 2 (Buyer)
                    val newTicketRef = firestore.collection("Tickets").document()
                    val newTicket = hashMapOf<String, Any>()
                    newTicket["userID"] = buyerUid
                    newTicket["eventID"] = eventId
                    newTicket["eventTitle"] = title
                    newTicket["eventDate"] = date
                    newTicket["eventVenue"] = venue
                    newTicket["eventPrice"] = priceStr
                    newTicket["eventMerit"] = merit
                    newTicket["status"] = "ACTIVE"
                    newTicket["posterUrl"] = posterUrl
                    newTicket["timestamp"] = FieldValue.serverTimestamp()
                    transaction.set(newTicketRef, newTicket)

                    // 4. Restore Quota (Increase soldTickets back up, DO NOT increase totalSalesCount)
                    transaction.update(eventRef, "soldTickets", FieldValue.increment(1))

                    // 5. ---> ADDED: Send Income Notification to Seller <---
                    val notificationRef = firestore.collection("Notifications").document()
                    val notificationData = hashMapOf<String, Any>(
                        "userID" to sellerUid,
                        "title" to "Ticket Resold Successfully",
                        "message" to "Your ticket for '$title' was resold. RM ${String.format("%.2f", sellerPayout)} has been credited to your wallet.",
                        "type" to "INCOME",
                        "timestamp" to FieldValue.serverTimestamp()
                    )
                    transaction.set(notificationRef, notificationData)

                } else {
                    // NEW PURCHASE
                    val newTicketRef = firestore.collection("Tickets").document()

                    // Increase BOTH soldTickets and totalSalesCount
                    transaction.update(eventRef, "soldTickets", FieldValue.increment(1))
                    transaction.update(eventRef, "totalSalesCount", FieldValue.increment(1))

                    val newTicket = hashMapOf<String, Any>()
                    newTicket["userID"] = buyerUid
                    newTicket["eventID"] = eventId
                    newTicket["eventTitle"] = title
                    newTicket["eventDate"] = date
                    newTicket["eventVenue"] = venue
                    newTicket["eventPrice"] = priceStr
                    newTicket["eventMerit"] = merit
                    newTicket["status"] = "ACTIVE"
                    newTicket["posterUrl"] = posterUrl
                    newTicket["timestamp"] = FieldValue.serverTimestamp()

                    transaction.set(newTicketRef, newTicket)
                }
                null
            }.addOnSuccessListener {
                val successIntent = Intent(this, PaymentSuccessActivity::class.java)
                successIntent.putExtra("TRANSACTION_TYPE", "PURCHASE")
                successIntent.putExtra("EVENT_TITLE", title)
                startActivity(successIntent)
                finish()
            }.addOnFailureListener { e ->
                Toast.makeText(this, "Payment failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun processDeposit(title: String, category: String, date: String, venue: String, price: String) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "Session expired. Please log in again.", Toast.LENGTH_SHORT).show()
            return
        }

        val payButton = findViewById<Button>(R.id.confirmPaymentButton)
        payButton.isEnabled = false
        payButton.text = "PROCESSING PAYMENT..."
        payButton.setBackgroundColor(Color.GRAY)

        val newEvent = hashMapOf<String, Any>()
        newEvent["title"] = title
        newEvent["category"] = category
        newEvent["dateTime"] = date
        newEvent["venue"] = venue
        newEvent["price"] = price
        newEvent["posterUrl"] = intent.getStringExtra("POSTER_URL") ?: ""
        newEvent["docUrl"] = intent.getStringExtra("DOC_URL") ?: ""
        newEvent["description"] = intent.getStringExtra("EVENT_DESC") ?: ""
        newEvent["quota"] = intent.getStringExtra("EVENT_QUOTA") ?: "0"
        newEvent["organizerID"] = currentUser.uid
        newEvent["status"] = "Pending"
        newEvent["timestamp"] = FieldValue.serverTimestamp()

        firestore.collection("Events").add(newEvent).addOnSuccessListener {
            firestore.collection("Users").whereEqualTo("role", "Admin").get().addOnSuccessListener { admins ->
                if (!admins.isEmpty) {
                    firestore.collection("Users").document(admins.documents[0].id)
                        .update("walletBalance", FieldValue.increment(50.0))
                        .addOnSuccessListener {
                            val successIntent = Intent(this, PaymentSuccessActivity::class.java)
                            successIntent.putExtra("TRANSACTION_TYPE", "DEPOSIT")
                            successIntent.putExtra("EVENT_TITLE", title)
                            successIntent.putExtra("EVENT_DATE", date)
                            successIntent.putExtra("EVENT_VENUE", venue)
                            successIntent.putExtra("EVENT_PRICE", price)

                            startActivity(successIntent)
                            finish()
                        }
                } else {
                    Toast.makeText(this, "System Error: Admin account not found.", Toast.LENGTH_LONG).show()
                    payButton.isEnabled = true
                    payButton.text = "SIMULATE PAYMENT SCAN"
                    payButton.setBackgroundColor(Color.parseColor("#9C27B0"))
                }
            }.addOnFailureListener { e ->
                Toast.makeText(this, "Failed to connect to Admin: ${e.message}", Toast.LENGTH_SHORT).show()
                payButton.isEnabled = true
                payButton.text = "SIMULATE PAYMENT SCAN"
                payButton.setBackgroundColor(Color.parseColor("#9C27B0"))
            }
        }.addOnFailureListener { e ->
            Toast.makeText(this, "Failed to submit event: ${e.message}", Toast.LENGTH_SHORT).show()
            payButton.isEnabled = true
            payButton.text = "SIMULATE PAYMENT SCAN"
            payButton.setBackgroundColor(Color.parseColor("#9C27B0"))
        }
    }
}