package com.uitm.evently

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage

class ProfileFragment : Fragment() {

    private lateinit var profileImage: ImageView
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var storage: FirebaseStorage

    // 1. THIS LAUNCHER GETS THE IMAGE FROM THE PHONE
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            Glide.with(requireContext())
                .load(uri)
                .circleCrop()
                .into(profileImage)

            profileImage.background = null
            profileImage.setPadding(0, 0, 0, 0)
            profileImage.imageTintList = null

            // Trigger the upload to Firebase
            uploadImageToFirebase(uri)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_profile, container, false)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance() // Initialize Storage

        val sharedPrefs = requireActivity().getSharedPreferences("EventlyPrefs", Context.MODE_PRIVATE)
        val isGuest = sharedPrefs.getBoolean("IS_GUEST", false)

        val normalProfileLayout = view.findViewById<LinearLayout>(R.id.normalProfileLayout)
        val guestProfileLayout = view.findViewById<LinearLayout>(R.id.guestProfileLayout)
        val guestLoginButton = view.findViewById<Button>(R.id.guestLoginButton)

        if (isGuest) {
            normalProfileLayout.visibility = View.GONE
            guestProfileLayout.visibility = View.VISIBLE

            guestLoginButton.setOnClickListener {
                val intent = Intent(requireContext(), MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            }
        } else {
            normalProfileLayout.visibility = View.VISIBLE
            guestProfileLayout.visibility = View.GONE

            profileImage = view.findViewById(R.id.profileImageView)
            val topUpButton = view.findViewById<Button>(R.id.topUpButton)
            val logoutButton = view.findViewById<Button>(R.id.logoutButton)
            val editProfileButton = view.findViewById<LinearLayout>(R.id.editProfileButton)
            val recentActivityButton = view.findViewById<LinearLayout>(R.id.recentActivityButton)

            // ---> FIREBASE DATA FETCH <---
            val userId = auth.currentUser?.uid
            if (userId != null) {
                db.collection("Users").document(userId).get()
                    .addOnSuccessListener { document ->
                        if (document != null && document.exists()) {

                            val name = document.getString("name") ?: "User"
                            val email = document.getString("email") ?: "No email"
                            val studentId = document.getString("studentId") ?: "N/A"
                            val wallet = document.getDouble("walletBalance") ?: 0.0
                            val merit = document.getDouble("meritBalance") ?: 0.0
                            val role = document.getString("role") ?: "Student"
                            val imageUrl = document.getString("profileImageUrl") // Fetch the saved image URL

                            val profileName = view.findViewById<TextView>(R.id.profileNameText)
                            val profileId = view.findViewById<TextView>(R.id.profileStudentIdText)
                            val profileEmail = view.findViewById<TextView>(R.id.profileEmailText)
                            val walletBalance = view.findViewById<TextView>(R.id.walletBalanceText)
                            val totalMerit = view.findViewById<TextView>(R.id.totalMeritText)
                            val meritTitle = view.findViewById<TextView>(R.id.profileMeritTitle)
                            val meritCard = view.findViewById<View>(R.id.profileMeritCard)

                            profileName.text = name
                            profileId.text = "Student ID: $studentId"
                            profileEmail.text = email
                            walletBalance.text = String.format("RM %.2f", wallet)
                            totalMerit.text = merit.toString()

                            // 2. LOAD THE SAVED IMAGE FROM FIREBASE
                            if (!imageUrl.isNullOrEmpty()) {
                                Glide.with(requireContext())
                                    .load(imageUrl)
                                    .circleCrop()
                                    .into(profileImage)

                                profileImage.background = null
                                profileImage.setPadding(0, 0, 0, 0)
                                profileImage.imageTintList = null
                            }

                            if (role == "Non-Student") {
                                meritTitle.visibility = View.GONE
                                meritCard.visibility = View.GONE
                            } else {
                                meritTitle.visibility = View.VISIBLE
                                meritCard.visibility = View.VISIBLE
                            }
                        }
                    }
            }

            profileImage.setOnClickListener {
                pickImageLauncher.launch("image/*")
            }

            editProfileButton.setOnClickListener {
                val intent = Intent(requireContext(), EditProfileActivity::class.java)
                startActivity(intent)
            }

            recentActivityButton.setOnClickListener {
                (requireActivity() as? DashboardActivity)?.switchToTab("TICKET")
            }

            topUpButton.setOnClickListener {
                startActivity(Intent(requireContext(), TopUpActivity::class.java))
            }

            logoutButton.setOnClickListener {
                auth.signOut()
                sharedPrefs.edit()
                    .putBoolean("IS_GUEST", false)
                    .putBoolean("IS_NON_STUDENT", false)
                    .apply()

                val intent = Intent(requireContext(), MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            }
        }
        return view
    }

    // 3. THIS FUNCTION UPLOADS THE IMAGE AND SAVES THE URL
    private fun uploadImageToFirebase(imageUri: Uri) {
        val userId = auth.currentUser?.uid ?: return

        // Create a reference in Firebase Storage: ProfileImages/userId.jpg
        val fileRef = storage.reference.child("ProfileImages/$userId.jpg")

        Toast.makeText(requireContext(), "Uploading profile picture...", Toast.LENGTH_SHORT).show()

        // Upload the file
        fileRef.putFile(imageUri).addOnSuccessListener {
            // If upload is successful, get the download URL
            fileRef.downloadUrl.addOnSuccessListener { uri ->
                val downloadUrl = uri.toString()

                // Save the URL to the User's Firestore document
                db.collection("Users").document(userId)
                    .update("profileImageUrl", downloadUrl)
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "Profile picture updated successfully!", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(requireContext(), "Failed to save image URL.", Toast.LENGTH_SHORT).show()
                    }
            }
        }.addOnFailureListener {
            Toast.makeText(requireContext(), "Failed to upload image.", Toast.LENGTH_SHORT).show()
        }
    }
}