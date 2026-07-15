package com.uitm.evently

import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText

class ChangePasswordActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_change_password)

        // Find UI Elements
        val backButton = findViewById<ImageView>(R.id.backButton)
        val currentPassword = findViewById<TextInputEditText>(R.id.currentPasswordInput)
        val newPassword = findViewById<TextInputEditText>(R.id.newPasswordInput)
        val confirmPassword = findViewById<TextInputEditText>(R.id.confirmPasswordInput)
        val updateButton = findViewById<MaterialButton>(R.id.updatePasswordButton)

        // Handle Back Button
        backButton?.setOnClickListener {
            finish()
        }

        // Handle Update Button with UX Validation
        updateButton?.setOnClickListener {
            val current = currentPassword?.text.toString()
            val newPass = newPassword?.text.toString()
            val confirmPass = confirmPassword?.text.toString()

            // 1. Check if any fields are empty
            if (current.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 2. Check password length
            if (newPass.length < 8) {
                Toast.makeText(this, "New password must be at least 8 characters", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 3. Check if new passwords match
            if (newPass != confirmPass) {
                Toast.makeText(this, "New passwords do not match!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // If all checks pass, show success and close screen
            Toast.makeText(this, "Password updated successfully!", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}