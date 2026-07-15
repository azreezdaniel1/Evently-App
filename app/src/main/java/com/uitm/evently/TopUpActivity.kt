package com.uitm.evently

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale

class TopUpActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_top_up)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val btnBack = findViewById<ImageView>(R.id.btnBack)
        val amountInput = findViewById<EditText>(R.id.topUpAmountInput)
        val btnPay = findViewById<Button>(R.id.btnConfirmTopUp)

        btnBack.setOnClickListener { finish() }

        // Formatting input to 0.00
        amountInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (s.isNullOrEmpty()) return
                amountInput.removeTextChangedListener(this)
                try {
                    var cleanString = s.toString().replace("[^\\d]".toRegex(), "")
                    if (cleanString.isEmpty()) cleanString = "0"
                    val parsed = cleanString.toDouble()
                    val formatted = String.format(Locale.US, "%.2f", parsed / 100)
                    amountInput.setText(formatted)
                    amountInput.setSelection(formatted.length)
                } catch (e: Exception) {}
                amountInput.addTextChangedListener(this)
            }
        })

        btnPay.setOnClickListener {
            val amountStr = amountInput.text.toString()
            val amount = amountStr.toDoubleOrNull() ?: 0.0

            if (amount <= 0) {
                Toast.makeText(this, "Please enter a valid amount.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val uid = auth.currentUser?.uid ?: return@setOnClickListener
            
            btnPay.isEnabled = false
            btnPay.text = "PROCESSING..."

            firestore.collection("Users").document(uid)
                .update("walletBalance", FieldValue.increment(amount))
                .addOnSuccessListener {
                    Toast.makeText(this, "Top Up Successful! RM ${String.format("%.2f", amount)} added.", Toast.LENGTH_LONG).show()
                    finish()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Top Up Failed. Try again.", Toast.LENGTH_SHORT).show()
                    btnPay.isEnabled = true
                    btnPay.text = "SIMULATE PAYMENT SCAN (PAY)"
                }

            val notification = hashMapOf(
                "userID" to auth.currentUser?.uid,
                "title" to "Wallet Top-up Successful",
                "message" to "Your wallet has been successfully credited with RM 10.00.",
                "type" to "INCOME",
                "timestamp" to FieldValue.serverTimestamp()
            )
            FirebaseFirestore.getInstance().collection("Notifications").add(notification)
        }
    }
}