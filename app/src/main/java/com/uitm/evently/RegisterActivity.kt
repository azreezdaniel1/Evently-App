package com.uitm.evently

import android.content.Intent // This is the crucial import that moves the page!
import android.os.Bundle
import android.util.Patterns
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val nameInput = findViewById<EditText>(R.id.registerNameInput)
        val emailInput = findViewById<EditText>(R.id.registerEmailInput)
        val passwordInput = findViewById<EditText>(R.id.registerPasswordInput)
        val confirmPasswordInput = findViewById<EditText>(R.id.registerConfirmPasswordInput)

        val btnSubmitRegister = findViewById<MaterialButton>(R.id.btnSubmitRegister)
        val textLoginHere = findViewById<TextView>(R.id.textLoginHere)

        textLoginHere.setOnClickListener {
            finish()
        }

        btnSubmitRegister.setOnClickListener {
            val name = nameInput.text.toString().trim()
            val rawEmailOrId = emailInput.text.toString().trim()
            val password = passwordInput.text.toString()
            val confirm = confirmPasswordInput.text.toString()

            val isStudent = !rawEmailOrId.contains("@")
            val finalEmail = if (isStudent) "$rawEmailOrId@student.uitm.edu.my" else rawEmailOrId

            // Validation Checks
            if (name.isEmpty() || rawEmailOrId.isEmpty() || password.isEmpty() || confirm.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(finalEmail).matches()) {
                Toast.makeText(this, "Please enter a valid email or Student ID", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password != confirm) {
                Toast.makeText(this, "Passwords do not match!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password.length < 6) {
                Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            Toast.makeText(this, "Creating account...", Toast.LENGTH_SHORT).show()

            // 1. Create Auth Account
            auth.createUserWithEmailAndPassword(finalEmail, password)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        val userId = auth.currentUser?.uid ?: ""

                        // 2. Save to Firestore
                        val userProfile = hashMapOf(
                            "name" to name,
                            "email" to finalEmail,
                            "role" to (if (isStudent) "Student" else "Non-Student"),
                            "walletBalance" to 0.0,
                            "meritBalance" to 0.0
                        )
                        if (isStudent) userProfile["studentId"] = rawEmailOrId

                        db.collection("Users").document(userId).set(userProfile)
                            .addOnSuccessListener {
                                // 3. SEND EMAIL (Non-blocking: we don't wait for success to navigate)
                                auth.currentUser?.sendEmailVerification()

                                // 4. IMMEDIATELY NAVIGATE
                                Toast.makeText(this, "Account created! Please verify your email.", Toast.LENGTH_LONG).show()
                                val intent = Intent(this, VerifyPinActivity::class.java)
                                intent.putExtra("RESET_EMAIL", finalEmail)
                                startActivity(intent)
                                finish()
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(this, "Firestore Error: ${e.message}", Toast.LENGTH_LONG).show()
                            }
                    } else {
                        Toast.makeText(this, "Registration Failed: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                    }
                }
        }
    }
}