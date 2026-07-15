package com.uitm.evently

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_dashboard)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val tvPendingCount = findViewById<TextView>(R.id.tvPendingCount)
        val tvActiveCount = findViewById<TextView>(R.id.tvActiveCount)
        val tvAdminWallet = findViewById<TextView>(R.id.tvAdminWallet)
        val btnRegisteredEvents = findViewById<MaterialButton>(R.id.btnRegisteredEvents)
        val btnEventReview = findViewById<MaterialButton>(R.id.btnEventReview)
        val btnAdminLogout = findViewById<ImageView>(R.id.btnAdminLogout)

        // New Withdraw Button
        val btnWithdrawAdmin = findViewById<MaterialButton>(R.id.btnWithdrawAdmin)

        firestore.collection("Events").whereEqualTo("status", "Pending")
            .addSnapshotListener { snapshots, e ->
                if (e != null) return@addSnapshotListener
                tvPendingCount.text = (snapshots?.size() ?: 0).toString()
            }

        firestore.collection("Events").whereEqualTo("status", "Approved")
            .addSnapshotListener { snapshots, e ->
                if (e != null) return@addSnapshotListener
                tvActiveCount.text = (snapshots?.size() ?: 0).toString()
            }

        val currentUser = auth.currentUser
        if (currentUser != null) {
            firestore.collection("Users").document(currentUser.uid)
                .addSnapshotListener { document, e ->
                    if (e != null) return@addSnapshotListener
                    if (document != null && document.exists()) {
                        val adminBalance = document.getDouble("walletBalance") ?: 0.0
                        tvAdminWallet.text = String.format("RM %.2f", adminBalance)

                        // Disable withdraw button if balance is less than RM50
                        btnWithdrawAdmin.isEnabled = adminBalance >= 50.0
                    }
                }
        }

        // Open Withdraw Page Action
        btnWithdrawAdmin.setOnClickListener {
            val intent = Intent(this, WithdrawActivity::class.java)
            intent.putExtra("CURRENT_BALANCE", tvAdminWallet.text.toString())
            intent.putExtra("ORGANIZER_NAME", "System Admin") // Sets the dialog name to "Admin"
            startActivity(intent)
        }

        btnRegisteredEvents.setOnClickListener {
            startActivity(Intent(this, AdminRegisteredEventsActivity::class.java))
        }

        btnEventReview.setOnClickListener {
            startActivity(Intent(this, AdminEventReviewActivity::class.java))
        }

        btnAdminLogout.setOnClickListener {
            auth.signOut()
            getSharedPreferences("EventlyPrefs", Context.MODE_PRIVATE).edit().clear().apply()
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}