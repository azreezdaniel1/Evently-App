package com.uitm.evently

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        // Initialize Firebase Auth
        auth = FirebaseAuth.getInstance()

        val emailInput = findViewById<TextInputEditText>(R.id.resetEmailInput)

        // 1. THIS IS THE FIXED LINE:
        // Changed sendPinButton to sendLinkButton to match your XML
        val sendLinkButton = findViewById<Button>(R.id.sendLinkButton)

        val backButton = findViewById<Button>(R.id.backToLoginButton)

        // 2. AND THE CLICK LISTENER IS UPDATED HERE:
        sendLinkButton.setOnClickListener {
            val input = emailInput.text.toString().trim()

            if (input.isNotEmpty()) {
                // Format input: If it doesn't have an '@', assume it is a Student ID
                val resetEmail = if (!input.contains("@")) {
                    "$input@student.uitm.edu.my"
                } else {
                    input
                }

                // Send the real Firebase Reset Email
                auth.sendPasswordResetEmail(resetEmail)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            Toast.makeText(this, "Reset link sent! Please check your email.", Toast.LENGTH_LONG).show()
                            finish() // Close this activity and go back to Login
                        } else {
                            Toast.makeText(this, "Error: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                        }
                    }
            } else {
                Toast.makeText(this, "Please enter your Student ID or Email", Toast.LENGTH_SHORT).show()
            }
        }

        backButton.setOnClickListener { finish() }
    }
}