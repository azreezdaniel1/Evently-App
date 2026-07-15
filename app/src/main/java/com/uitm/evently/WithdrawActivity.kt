package com.uitm.evently

import android.os.Bundle
import android.text.InputType
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale // Added to strictly force 0.00 formatting

class WithdrawActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private var realBalance: Double = 0.0
    private var organizerName: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_withdraw)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        // 1. Setup UI Elements
        val btnBack = findViewById<ImageView>(R.id.btnBack)
        val tvAvailableBalance = findViewById<TextView>(R.id.tvAvailableBalance)
        val bankDropdown = findViewById<AutoCompleteTextView>(R.id.bankDropdown)
        val inputAccountNumber = findViewById<TextInputEditText>(R.id.inputAccountNumber)
        val inputAmount = findViewById<TextInputEditText>(R.id.inputAmount)
        val btnProceed = findViewById<MaterialButton>(R.id.btnProceed)

        btnBack.setOnClickListener { finish() }

        // 2. Load Passed Data
        val passedBalanceText = intent.getStringExtra("CURRENT_BALANCE") ?: "RM 0.00"
        organizerName = intent.getStringExtra("ORGANIZER_NAME") ?: "Organizer"
        tvAvailableBalance.text = passedBalanceText

        // Convert the "RM 150.00" string back into a raw Double for math calculations
        realBalance = passedBalanceText.replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0

        // 3. Setup Bank Drawer List
        val banks = arrayOf("Maybank", "Bank Simpanan Nasional", "Bank Islam")
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, banks)
        bankDropdown.setAdapter(adapter)

        // 4. Validation and Proceed Click
        btnProceed.setOnClickListener {
            val selectedBank = bankDropdown.text.toString()
            val accNumber = inputAccountNumber.text.toString().trim()
            val amountStr = inputAmount.text.toString().trim()
            val withdrawAmount = amountStr.toDoubleOrNull() ?: 0.0

            if (selectedBank.isEmpty() || accNumber.isEmpty() || amountStr.isEmpty()) {
                Toast.makeText(this, "Please fill in all details", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (withdrawAmount < 50.0) {
                inputAmount.error = "Minimum withdrawal is RM 50.00"
                return@setOnClickListener
            }

            if (withdrawAmount > realBalance) {
                inputAmount.error = "Insufficient balance!"
                Toast.makeText(this, "You cannot withdraw more than your current balance.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            // If passed all checks, show confirmation dialog
            showConfirmationDialog(selectedBank, accNumber, withdrawAmount)
        }
    }

    private fun showConfirmationDialog(bank: String, accNum: String, amount: Double) {

        // --- NEW: Dynamic Label Check ---
        val roleLabel = if (organizerName.contains("Admin", ignoreCase = true)) "Admin" else "Organizer"

        // --- NEW: Strict 0.00 Formatting ---
        val formattedAmount = String.format(Locale.US, "%.2f", amount)

        val message = "$roleLabel: $organizerName\n" +
                "Bank: $bank\n" +
                "Account: $accNum\n\n" +
                "Withdrawal Amount: RM $formattedAmount"

        AlertDialog.Builder(this)
            .setTitle("Confirm Withdrawal")
            .setMessage(message)
            .setPositiveButton("Confirm") { _, _ ->
                // Proceed to Password Verification
                showPasswordSecurityDialog(amount)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showPasswordSecurityDialog(amountToWithdraw: Double) {
        val input = EditText(this)
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        input.hint = "Enter account password"

        AlertDialog.Builder(this)
            .setTitle("Security Verification")
            .setMessage("Please enter your Evently password to authorize this withdrawal.")
            .setView(input)
            .setPositiveButton("Verify & Withdraw") { _, _ ->
                val enteredPassword = input.text.toString()
                verifyPasswordAndDeduct(enteredPassword, amountToWithdraw)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun verifyPasswordAndDeduct(password: String, amount: Double) {
        val user = auth.currentUser
        if (user != null && user.email != null) {

            // Re-authenticate user securely
            val credential = EmailAuthProvider.getCredential(user.email!!, password)
            user.reauthenticate(credential)
                .addOnSuccessListener {

                    // If Password is correct, deduct money from Firestore
                    firestore.collection("Users").document(user.uid)
                        // FieldValue.increment allows us to safely subtract from the database
                        .update("walletBalance", FieldValue.increment(-amount))
                        .addOnSuccessListener {
                            // Also forcefully format the success toast!
                            val formatSuccess = String.format(Locale.US, "%.2f", amount)
                            Toast.makeText(this, "RM $formatSuccess successfully withdrawn!", Toast.LENGTH_LONG).show()
                            finish() // Returns back to Profile page and auto-refreshes!
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Database error. Please try again.", Toast.LENGTH_SHORT).show()
                        }
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Incorrect Password! Verification failed.", Toast.LENGTH_LONG).show()
                }
        }
    }
}