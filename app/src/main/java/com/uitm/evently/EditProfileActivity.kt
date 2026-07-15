package com.uitm.evently

import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage

class EditProfileActivity : AppCompatActivity() {

    private lateinit var editProfileImage: ImageView
    private var selectedImageUri: Uri? = null
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    // 1. Launcher to open gallery
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            editProfileImage.setImageURI(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        editProfileImage = findViewById(R.id.editProfileImage)
        val editNameInput = findViewById<EditText>(R.id.editNameInput)
        val saveButton = findViewById<Button>(R.id.saveProfileButton)
        val backButton = findViewById<ImageView>(R.id.backButton)
        val changePhotoText = findViewById<TextView>(R.id.changePhotoText)

        // Load current data
        loadUserData(editNameInput)

        backButton.setOnClickListener { finish() }
        editProfileImage.setOnClickListener { pickImageLauncher.launch("image/*") }
        changePhotoText.setOnClickListener { pickImageLauncher.launch("image/*") }

        saveButton.setOnClickListener {
            val newName = editNameInput.text.toString()
            saveProfileChanges(newName)
        }
    }

    private fun loadUserData(nameInput: EditText) {
        val uid = auth.currentUser?.uid ?: return
        db.collection("Users").document(uid).get().addOnSuccessListener { doc ->
            nameInput.setText(doc.getString("name") ?: "")
            val photoUrl = doc.getString("profileImageUrl")
            if (!photoUrl.isNullOrEmpty()) {
                Glide.with(this).load(photoUrl).into(editProfileImage)
            }
        }
    }

    private fun saveProfileChanges(newName: String) {
        val uid = auth.currentUser?.uid ?: return

        // If user picked a new image, upload it first
        if (selectedImageUri != null) {
            val storageRef = storage.reference.child("profile_images/$uid.jpg")
            storageRef.putFile(selectedImageUri!!).addOnSuccessListener {
                storageRef.downloadUrl.addOnSuccessListener { uri ->
                    updateDatabase(uid, newName, uri.toString())
                }
            }
        } else {
            // Just update name if no new photo
            updateDatabase(uid, newName, null)
        }
    }

    private fun updateDatabase(uid: String, name: String, photoUrl: String?) {
        val updates = mutableMapOf<String, Any>("name" to name)
        if (photoUrl != null) updates["profileImageUrl"] = photoUrl

        db.collection("Users").document(uid).update(updates)
            .addOnSuccessListener {
                Toast.makeText(this, "Profile Updated!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Update failed.", Toast.LENGTH_SHORT).show()
            }
    }
}