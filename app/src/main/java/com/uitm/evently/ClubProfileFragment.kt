package com.uitm.evently

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide // Ensure Glide is imported!
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ClubProfileFragment : Fragment() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_club_profile, container, false)
        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        val backButton = view.findViewById<LinearLayout>(R.id.clubBackButton)
        val nameText = view.findViewById<TextView>(R.id.clubProfileName)
        val bioText = view.findViewById<TextView>(R.id.clubBioText)
        val programsCount = view.findViewById<TextView>(R.id.clubProgramsCount)
        val membersCount = view.findViewById<TextView>(R.id.clubMembersCount)
        val eventsRecycler = view.findViewById<RecyclerView>(R.id.clubEventsRecyclerView)

        // ---> NEW: Find the Profile Image View <---
        val profileImage = view.findViewById<ImageView>(R.id.clubProfileImage)

        val clubName = arguments?.getString("CLUB_NAME") ?: "Unknown Club"
        nameText.text = clubName

        membersCount.text = "0.75"

        db.collection("Users")
            .whereEqualTo("role", "Organizer")
            .whereEqualTo("clubName", clubName)
            .get()
            .addOnSuccessListener { snapshots ->
                if (!snapshots.isEmpty) {
                    val doc = snapshots.documents[0]
                    bioText.text = doc.getString("description") ?: "No description provided."

                    // ---> NEW: Load Profile Image with Glide <---
                    val imageUrl = doc.getString("profileImageUrl") // Change this if your database key is different!
                    if (!imageUrl.isNullOrEmpty() && isAdded) {
                        Glide.with(requireContext())
                            .load(imageUrl)
                            .into(profileImage)
                    }

                    val orgId = doc.id
                    loadOrganizerEvents(orgId, clubName, eventsRecycler, programsCount)
                }
            }

        backButton.setOnClickListener {
            (requireActivity() as? DashboardActivity)?.switchToTab("HOME")
        }

        eventsRecycler.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)

        return view
    }

    private fun loadOrganizerEvents(orgId: String, clubName: String, recycler: RecyclerView, activeEventsCountTv: TextView) {
        val userId = auth.currentUser?.uid

        val ownedIds = mutableSetOf<String>()
        if (userId != null) {
            db.collection("Tickets").whereEqualTo("userID", userId).get()
                .addOnSuccessListener { ticketSnaps ->
                    ownedIds.addAll(ticketSnaps.documents.mapNotNull { it.getString("eventID") })
                    fetchAndDisplayEvents(orgId, clubName, ownedIds, recycler, activeEventsCountTv)
                }
        } else {
            fetchAndDisplayEvents(orgId, clubName, ownedIds, recycler, activeEventsCountTv)
        }
    }

    private fun fetchAndDisplayEvents(orgId: String, clubName: String, ownedIds: Set<String>, recycler: RecyclerView, activeEventsCountTv: TextView) {
        db.collection("Events")
            .whereEqualTo("organizerID", orgId)
            .whereEqualTo("status", "Approved")
            .addSnapshotListener { snapshots, error ->
                if (error != null || !isAdded) return@addSnapshotListener

                if (snapshots != null) {
                    activeEventsCountTv.text = snapshots.size().toString()

                    val filteredEvents = mutableListOf<Event>()
                    for (doc in snapshots) {
                        val title = doc.getString("title") ?: "Event"
                        val price = doc.getString("price") ?: "Free"
                        val posterUrl = doc.getString("posterUrl")
                        val id = doc.id
                        val venue = doc.getString("venue") ?: "TBA"
                        val desc = doc.getString("description") ?: "No description"
                        val dateStr = doc.getString("date") ?: ""
                        val timeStr = doc.getString("time") ?: ""
                        val dateTime = doc.getString("dateTime") ?: "$dateStr | $timeStr"

                        val meritValue = if (clubName.contains("JPKTR", ignoreCase = true)) "0.75" else "0.25"

                        filteredEvents.add(Event(
                            title = title,
                            organizer = clubName,
                            price = if (price.contains("RM") || price.equals("Free", true)) price else "RM $price",
                            merit = "Merit: $meritValue",
                            posterUrl = posterUrl,
                            id = id,
                            venue = venue,
                            description = desc,
                            date = dateTime,
                            isOwned = ownedIds.contains(id)
                        ))
                    }

                    recycler.adapter = EventAdapter(filteredEvents, isListFormat = false)
                }
            }
    }

    override fun onResume() {
        super.onResume()
        (activity as? DashboardActivity)?.setBottomNavVisibility(false)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        (activity as? DashboardActivity)?.setBottomNavVisibility(true)
    }
}