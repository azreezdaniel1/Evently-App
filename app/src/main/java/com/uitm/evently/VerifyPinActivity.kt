package com.uitm.evently

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class VerifyPinActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_verify_pin)

        auth = FirebaseAuth.getInstance()
        val emailPassed = intent.getStringExtra("RESET_EMAIL") ?: "your email"

        val subtitle = findViewById<TextView>(R.id.verifySubtitleText)
        subtitle.text = "We've sent a link to $emailPassed.\n\n1. Check your email.\n2. Click the link to verify.\n3. Return here and tap the button."

        val verifyButton = findViewById<Button>(R.id.verifyButton)
        val resendEmailText = findViewById<TextView>(R.id.resendEmailText)

        verifyButton.setOnClickListener {
            // Reload the user to check if the 'isEmailVerified' status updated
            auth.currentUser?.reload()?.addOnCompleteListener {
                if (auth.currentUser?.isEmailVerified == true) {
                    Toast.makeText(this, "Success! Please login.", Toast.LENGTH_SHORT).show()
                    val intent = Intent(this, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(this, "Still not verified. Check your inbox!", Toast.LENGTH_LONG).show()
                }
            }
        }

        resendEmailText.setOnClickListener {
            auth.currentUser?.sendEmailVerification()?.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Toast.makeText(this, "Link resent!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Failed to resend.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}