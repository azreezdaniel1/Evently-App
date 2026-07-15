package com.uitm.evently

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.CheckBox
import android.widget.RadioGroup
import android.content.SharedPreferences
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.android.material.bottomsheet.BottomSheetDialog
import android.view.LayoutInflater

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    // Helper function to load data based on role
    private fun loadDataForRole(isNonStudent: Boolean, emailInput: TextInputEditText, passwordInput: TextInputEditText, prefs: SharedPreferences) {
        if (isNonStudent) {
            emailInput.setText(prefs.getString("SAVED_NON_STUDENT_ID", ""))
            passwordInput.setText(prefs.getString("SAVED_NON_STUDENT_PASS", ""))
        } else {
            emailInput.setText(prefs.getString("SAVED_STUDENT_ID", ""))
            passwordInput.setText(prefs.getString("SAVED_STUDENT_PASS", ""))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()

        // UI Elements
        val roleRadioGroup = findViewById<RadioGroup>(R.id.roleRadioGroup)
        val loginInputLayout = findViewById<TextInputLayout>(R.id.loginInputLayout)
        val loginEmailInput = findViewById<TextInputEditText>(R.id.loginEmailInput)
        val loginPasswordInput = findViewById<TextInputEditText>(R.id.loginPasswordInput)
        val rememberMeCheckBox = findViewById<CheckBox>(R.id.rememberMeCheckBox)
        val loginButton = findViewById<MaterialButton>(R.id.loginButton)

        // Setup Encrypted Storage
        val masterKey = MasterKey.Builder(this)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        val sharedPrefs = EncryptedSharedPreferences.create(
            this,
            "secret_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

        // 1. Setup Student/Non-Student Switch Logic
        roleRadioGroup.setOnCheckedChangeListener { _, checkedId ->
            val isNonStudent = checkedId == R.id.radioNonStudent
            if (isNonStudent) {
                loginInputLayout.hint = "Email"
                loginEmailInput.inputType = InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            } else {
                loginInputLayout.hint = "Student ID"
                loginEmailInput.inputType = InputType.TYPE_CLASS_NUMBER
            }
            loadDataForRole(isNonStudent, loginEmailInput, loginPasswordInput, sharedPrefs)
        }

        // 2. FORCE INITIAL LOAD (Happens when app opens)
        val isInitiallyNonStudent = roleRadioGroup.checkedRadioButtonId == R.id.radioNonStudent
        loadDataForRole(isInitiallyNonStudent, loginEmailInput, loginPasswordInput, sharedPrefs)

        // 3. Normal Login Button
        loginButton.setOnClickListener {
            val input = loginEmailInput.text.toString().trim()
            val password = loginPasswordInput.text.toString().trim()
            val isNonStudent = roleRadioGroup.checkedRadioButtonId == R.id.radioNonStudent

            if (input.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter your ID/Email and Password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Save/Remove credentials based on role
            if (rememberMeCheckBox.isChecked) {
                if (isNonStudent) {
                    sharedPrefs.edit().putString("SAVED_NON_STUDENT_ID", input).putString("SAVED_NON_STUDENT_PASS", password).apply()
                } else {
                    sharedPrefs.edit().putString("SAVED_STUDENT_ID", input).putString("SAVED_STUDENT_PASS", password).apply()
                }
            } else {
                // Clear the specific bucket if unchecked
                if (isNonStudent) {
                    sharedPrefs.edit().remove("SAVED_NON_STUDENT_ID").remove("SAVED_NON_STUDENT_PASS").apply()
                } else {
                    sharedPrefs.edit().remove("SAVED_STUDENT_ID").remove("SAVED_STUDENT_PASS").apply()
                }
            }

            val loginEmail = if (!isNonStudent && !input.contains("@")) {
                "$input@student.uitm.edu.my"
            } else {
                input
            }

            auth.signInWithEmailAndPassword(loginEmail, password)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        sharedPrefs.edit().putBoolean("IS_NON_STUDENT", isNonStudent).apply()

                        getSharedPreferences("EventlyPrefs", Context.MODE_PRIVATE).edit()
                            .putBoolean("IS_ORGANIZER", false)
                            .putBoolean("IS_NON_STUDENT", isNonStudent)
                            .putBoolean("IS_GUEST", false)
                            .apply()

                        Toast.makeText(this, "Login Successful!", Toast.LENGTH_SHORT).show()
                        
                        // Navigate to Dashboard
                        val intent = Intent(this, DashboardActivity::class.java)
                        startActivity(intent)
                        finish()
                    } else {
                        val errorMsg = task.exception?.message ?: "Login failed"
                        Toast.makeText(this, "Login Failed: $errorMsg", Toast.LENGTH_LONG).show()
                    }
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Connection Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
        }

        // 4. Guest Login Button
        val guestButton = findViewById<MaterialButton>(R.id.guestButton)
        guestButton.setOnClickListener {
            // Update flags for guest login
            getSharedPreferences("EventlyPrefs", Context.MODE_PRIVATE).edit()
                .putBoolean("IS_GUEST", true)
                .putBoolean("IS_ORGANIZER", false)
                .putBoolean("IS_NON_STUDENT", false)
                .apply()

            val intent = Intent(this, DashboardActivity::class.java)
            startActivity(intent)
            finish()
        }

        // 5. Register Button
        val registerButton = findViewById<MaterialButton>(R.id.registerButton)
        registerButton.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }

        // 6. Organizer Login
        val organizerText = findViewById<TextView>(R.id.organizerLoginText)
        organizerText.setOnClickListener {
            val dialog = BottomSheetDialog(this)
            val view = LayoutInflater.from(this).inflate(R.layout.dialog_organizer_login, null)
            dialog.setContentView(view)

            val orgEmailInput = view.findViewById<TextInputEditText>(R.id.organizerEmailInput)
            val orgPasswordInput = view.findViewById<TextInputEditText>(R.id.organizerPasswordInput)
            val orgLoginBtn = view.findViewById<MaterialButton>(R.id.organizerLoginBtn)

            orgLoginBtn.setOnClickListener {
                val prefix = orgEmailInput.text.toString().trim()
                val password = orgPasswordInput.text.toString().trim()

                if (prefix.isEmpty() || password.isEmpty()) {
                    Toast.makeText(this, "Please enter Club Prefix and Password", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                // ---> THE NEW INTERCEPTOR <---
                val loginEmail = if (prefix == "admin1") {
                    "admin1@admin.uitm.edu.my" // Secretly use the full admin email
                } else if (!prefix.contains("@")) {
                    "$prefix@club.uitm.edu.my" // Standard club formatting
                } else {
                    prefix
                }

                auth.signInWithEmailAndPassword(loginEmail, password)
                    .addOnCompleteListener(this) { task ->
                        if (task.isSuccessful) {
                            val editor = getSharedPreferences("EventlyPrefs", Context.MODE_PRIVATE).edit()

                            // ---> THE HIDDEN ADMIN TRICK <---
                            if (loginEmail == "admin1@admin.uitm.edu.my") {
                                editor.putBoolean("IS_ADMIN", true)
                                    .putBoolean("IS_ORGANIZER", false)
                                    .putBoolean("IS_NON_STUDENT", false)
                                    .putBoolean("IS_GUEST", false)
                                    .apply()

                                Toast.makeText(this, "Admin Access Granted", Toast.LENGTH_SHORT).show()
                                val intent = Intent(this, AdminDashboardActivity::class.java)
                                startActivity(intent)
                                finish()
                            } else {
                                // ---> STANDARD ORGANIZER LOGIN <---
                                editor.putBoolean("IS_ORGANIZER", true)
                                    .putBoolean("IS_ADMIN", false)
                                    .putBoolean("IS_NON_STUDENT", false)
                                    .putBoolean("IS_GUEST", false)
                                    .apply()

                                Toast.makeText(this, "Login Successful!", Toast.LENGTH_SHORT).show()
                                val intent = Intent(this, DashboardActivity::class.java)
                                startActivity(intent)
                                finish()
                            }
                        } else {
                            Toast.makeText(this, "Login Failed: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                        }
                    }
            }
            dialog.show()
        }

        // 7. Forgot Password
        val forgotPasswordText = findViewById<TextView>(R.id.forgotPasswordText)
        forgotPasswordText.setOnClickListener {
            val intent = Intent(this, ForgotPasswordActivity::class.java)
            startActivity(intent)
        }
    }
}