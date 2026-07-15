package com.uitm.evently

import android.app.ProgressDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide // Used to securely fetch and load image URLs
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage // Added for image cloud storage

class EditOrganizerProfileActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var storage: FirebaseStorage // Reference declaration

    private lateinit var editProfileImage: ImageView
    private var imageUri: Uri? = null

    // This handles the result of picking an image from the gallery
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            imageUri = uri
            editProfileImage.setImageURI(uri) // Preview selected image locally
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_organizer_profile)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance() // Initialized Firebase Storage

        // Find Views
        val btnBack = findViewById<ImageView>(R.id.btnBack)
        val btnChangeImage = findViewById<RelativeLayout>(R.id.btnChangeImage)
        editProfileImage = findViewById(R.id.editProfileImage)

        val editNameInput = findViewById<TextInputEditText>(R.id.editNameInput)
        val editEmailInput = findViewById<TextInputEditText>(R.id.editEmailInput)
        val editDescriptionInput = findViewById<TextInputEditText>(R.id.editDescriptionInput)
        val btnSaveProfile = findViewById<MaterialButton>(R.id.btnSaveProfile)

        btnBack.setOnClickListener { finish() }

        // Fetch current data to pre-fill the form
        val currentUser = auth.currentUser
        if (currentUser != null) {
            firestore.collection("Users").document(currentUser.uid).get()
                .addOnSuccessListener { document ->
                    if (document != null && document.exists()) {
                        editNameInput.setText(document.getString("name"))
                        editEmailInput.setText(document.getString("email"))
                        editDescriptionInput.setText(document.getString("description"))

                        // NEW: Load existing profile image link from Firestore if it exists
                        val existingImageUrl = document.getString("profileImageUrl")
                        if (!existingImageUrl.isNullOrEmpty()) {
                            Glide.with(this)
                                .load(existingImageUrl)
                                .into(editProfileImage)
                        }
                    }
                }
        }

        // Open gallery to pick image
        btnChangeImage.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        // Save data to Firestore & Storage
        btnSaveProfile.setOnClickListener {
            val newDescription = editDescriptionInput.text.toString().trim()

            if (currentUser != null) {
                // Show a clean loading message to protect background processing
                val progressDialog = ProgressDialog(this)
                progressDialog.setMessage("Updating profile details...")
                progressDialog.setCancelable(false)
                progressDialog.show()

                // Check if a new image was chosen from gallery
                if (imageUri != null) {
                    // Create folder reference inside Firebase Storage
                    val storageRef = storage.reference.child("profile_images/${currentUser.uid}.jpg")

                    // Push image file to Firebase Storage
                    storageRef.putFile(imageUri!!)
                        .addOnSuccessListener {
                            // Extract storage live download link
                            storageRef.downloadUrl.addOnSuccessListener { downloadUrl ->
                                val updateData = mapOf(
                                    "description" to newDescription,
                                    "profileImageUrl" to downloadUrl.toString()
                                )

                                // Sync data inside Firestore
                                firestore.collection("Users").document(currentUser.uid)
                                    .update(updateData)
                                    .addOnSuccessListener {
                                        progressDialog.dismiss()
                                        Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                                        finish()
                                    }
                                    .addOnFailureListener { e ->
                                        progressDialog.dismiss()
                                        Toast.makeText(this, "Failed to update text: ${e.message}", Toast.LENGTH_SHORT).show()
                                    }
                            }
                        }
                        .addOnFailureListener { e ->
                            progressDialog.dismiss()
                            Toast.makeText(this, "Failed to upload image: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                } else {
                    // If no new image was selected, just update the description text alone
                    firestore.collection("Users").document(currentUser.uid)
                        .update("description", newDescription)
                        .addOnSuccessListener {
                            progressDialog.dismiss()
                            Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                        .addOnFailureListener { e ->
                            progressDialog.dismiss()
                            Toast.makeText(this, "Failed to update: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                }
            }
        }
    }
}