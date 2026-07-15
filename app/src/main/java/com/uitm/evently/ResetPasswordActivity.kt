package com.uitm.evently

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class ResetPasswordActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reset_password)

        val confirmResetButton = findViewById<Button>(R.id.confirmResetButton)

        confirmResetButton.setOnClickListener {
            // Simulate saving the new password
            Toast.makeText(this, "Password reset successfully!", Toast.LENGTH_LONG).show()

            // Route back to Login page and clear the history so they can't hit "back"
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
    }
}