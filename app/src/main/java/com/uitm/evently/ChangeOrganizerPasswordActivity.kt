package com.uitm.evently

import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth

class ChangeOrganizerPasswordActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_change_organizer_password) // Safely pointing to the Organizer XML

        auth = FirebaseAuth.getInstance()

        val btnBack = findViewById<ImageView>(R.id.btnBack)
        val inputCurrentPassword = findViewById<TextInputEditText>(R.id.inputCurrentPassword)
        val inputNewPassword = findViewById<TextInputEditText>(R.id.inputNewPassword)
        val inputConfirmPassword = findViewById<TextInputEditText>(R.id.inputConfirmPassword)
        val btnUpdatePassword = findViewById<MaterialButton>(R.id.btnUpdatePassword)

        btnBack.setOnClickListener { finish() }

        btnUpdatePassword.setOnClickListener {
            val currentPass = inputCurrentPassword.text.toString().trim()
            val newPass = inputNewPassword.text.toString().trim()
            val confirmPass = inputConfirmPassword.text.toString().trim()

            // 1. Basic Validation
            if (currentPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (newPass.length < 6) {
                inputNewPassword.error = "Password must be at least 6 characters"
                return@setOnClickListener
            }

            if (newPass != confirmPass) {
                inputConfirmPassword.error = "Passwords do not match"
                return@setOnClickListener
            }

            // 2. Firebase Security Authentication
            val user = auth.currentUser
            if (user != null && user.email != null) {

                btnUpdatePassword.isEnabled = false
                btnUpdatePassword.text = "UPDATING..."

                val credential = EmailAuthProvider.getCredential(user.email!!, currentPass)

                user.reauthenticate(credential).addOnSuccessListener {
                    user.updatePassword(newPass).addOnSuccessListener {
                        Toast.makeText(this, "Password updated successfully!", Toast.LENGTH_LONG).show()
                        finish()
                    }.addOnFailureListener { e ->
                        Toast.makeText(this, "Failed to update: ${e.message}", Toast.LENGTH_LONG).show()
                        resetButton(btnUpdatePassword)
                    }
                }.addOnFailureListener {
                    inputCurrentPassword.error = "Incorrect current password"
                    Toast.makeText(this, "Authentication failed. Check current password.", Toast.LENGTH_SHORT).show()
                    resetButton(btnUpdatePassword)
                }
            } else {
                Toast.makeText(this, "No user logged in.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun resetButton(btn: MaterialButton) {
        btn.isEnabled = true
        btn.text = "UPDATE PASSWORD"
    }
}