package com.uitm.evently

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView // <-- NEW
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide // <-- NEW
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class OrganizerProfileFragment : Fragment(R.layout.fragment_organizer_profile) {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val tvName = view.findViewById<TextView>(R.id.organizerName)
        val tvEmail = view.findViewById<TextView>(R.id.organizerEmail)
        val tvDescription = view.findViewById<TextView>(R.id.organizerDescription)
        val tvActiveEvents = view.findViewById<TextView>(R.id.activeEventsCount)
        val tvWalletBalance = view.findViewById<TextView>(R.id.walletBalanceText)

        val ivProfileImage = view.findViewById<ImageView>(R.id.profileImage)

        val btnEditProfile = view.findViewById<Button>(R.id.btnEditProfile)
        val btnLogout = view.findViewById<Button>(R.id.btnLogout)
        val menuWithdraw = view.findViewById<LinearLayout>(R.id.menuWithdraw)
        val menuChangePassword = view.findViewById<LinearLayout>(R.id.menuChangePassword)

        tvActiveEvents?.text = "0"
        tvWalletBalance?.text = "RM 0.00"
        tvName.text = "Loading..."
        tvEmail.text = "Loading..."
        tvDescription.text = "Fetching details..."

        val currentUser = auth.currentUser
        if (currentUser != null) {
            val uid = currentUser.uid

            // Real-time Profile & Wallet Snapshot
            firestore.collection("Users").document(uid)
                .addSnapshotListener { document, error ->
                    if (error != null || !isAdded) return@addSnapshotListener

                    if (document != null && document.exists()) {
                        val name = document.getString("name") ?: "Unknown Club"
                        val email = document.getString("email") ?: currentUser.email
                        val description = document.getString("description") ?: "No description added yet."
                        val walletBalance = document.getDouble("walletBalance") ?: 0.0

                        // <-- NEW: Load the image using Glide
                        val imageUrl = document.getString("profileImageUrl")
                        if (!imageUrl.isNullOrEmpty() && ivProfileImage != null) {
                            Glide.with(this).load(imageUrl).into(ivProfileImage)
                        }

                        tvName.text = name
                        tvEmail.text = email
                        tvDescription.text = description
                        tvWalletBalance?.text = String.format("RM %.2f", walletBalance)
                    }
                }

            // Real-time Active Events Counter Snapshot
            firestore.collection("Events")
                .whereEqualTo("organizerID", uid)
                .whereEqualTo("status", "Approved")
                .addSnapshotListener { snapshots, error ->
                    if (error != null || !isAdded) return@addSnapshotListener

                    val activeCount = snapshots?.size() ?: 0
                    tvActiveEvents?.text = activeCount.toString()
                }
        }

        menuWithdraw.setOnClickListener {
            val intent = Intent(requireContext(), WithdrawActivity::class.java)
            intent.putExtra("CURRENT_BALANCE", tvWalletBalance?.text.toString())
            intent.putExtra("ORGANIZER_NAME", tvName.text.toString())
            startActivity(intent)
        }

        menuChangePassword.setOnClickListener {
            val intent = Intent(requireContext(), ChangeOrganizerPasswordActivity::class.java)
            startActivity(intent)
        }

        btnEditProfile.setOnClickListener {
            val intent = Intent(requireContext(), EditOrganizerProfileActivity::class.java)
            startActivity(intent)
        }

        btnLogout.setOnClickListener {
            auth.signOut()
            val sharedPrefs = requireActivity().getSharedPreferences("EventlyPrefs", Context.MODE_PRIVATE)
            sharedPrefs.edit().clear().apply()

            val intent = Intent(requireContext(), MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)

            Toast.makeText(context, "Logged out successfully", Toast.LENGTH_SHORT).show()
        }
    }
}