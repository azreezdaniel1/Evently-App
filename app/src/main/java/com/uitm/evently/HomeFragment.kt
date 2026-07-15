package com.uitm.evently

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Timer
import java.util.TimerTask
import java.text.SimpleDateFormat
import java.util.*

class HomeFragment : Fragment(R.layout.fragment_home) {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val sharedPrefs = requireActivity().getSharedPreferences("EventlyPrefs", android.content.Context.MODE_PRIVATE)
        val isGuest = sharedPrefs.getBoolean("IS_GUEST", false)

        val textGreeting = view.findViewById<TextView>(R.id.textGreeting)
        val homeMeritText = view.findViewById<TextView>(R.id.homeMeritText)
        val homeActivityText = view.findViewById<TextView>(R.id.homeActivityText) // <-- 1. ADD THIS

        if (isGuest) {
            textGreeting.text = "Hi! Guest"
            homeMeritText.text = "Merit is not applicable for Guest users"
            homeMeritText.setTextColor(android.graphics.Color.parseColor("#FFB74D"))
            homeActivityText?.visibility = View.GONE // <-- Hide for guests
        } else {
            val userId = auth.currentUser?.uid
            if (userId != null) {
                db.collection("Users").document(userId).get()
                    .addOnSuccessListener { document ->
                        if (document != null && document.exists()) {
                            val fullName = document.getString("name") ?: "User"
                            val firstName = fullName.split(" ").firstOrNull() ?: fullName
                            val merit = document.getDouble("meritBalance") ?: 0.0
                            val activityCount = document.getLong("totalActivity") ?: 0L // <-- 2. FETCH ACTIVITY

                            val role = document.getString("role") ?: "Student"

                            textGreeting.text = "Hi! $firstName"

                            if (role == "Non-Student") {
                                homeMeritText.text = "Merit is not applicable for Non-Student users"
                                homeMeritText.setTextColor(android.graphics.Color.parseColor("#FFB74D"))

                                homeActivityText?.visibility = View.VISIBLE
                                homeActivityText?.text = "Total Activity Joined: $activityCount"
                            } else {
                                homeMeritText.text = "Merit Total: $merit"
                                homeMeritText.setTextColor(android.graphics.Color.WHITE)

                                homeActivityText?.visibility = View.VISIBLE
                                homeActivityText?.text = "Total Activity Joined: $activityCount"
                            }
                        }
                    }
            }
        }

        view.findViewById<View>(R.id.btnSettings).setOnClickListener {
            (requireActivity() as? DashboardActivity)?.switchToTab("PROFILE")
        }

        view.findViewById<View>(R.id.btnNotifications).setOnClickListener {
            (requireActivity() as? DashboardActivity)?.switchToTab("NOTIFICATION")
        }

        // --- BANNER SETUP ---
        val viewPager = view.findViewById<ViewPager2>(R.id.bannerViewPager)

        val userId = auth.currentUser?.uid
        db.collection("Events")
            .whereEqualTo("status", "Approved")
            .addSnapshotListener { snapshots, _ ->
                if (snapshots != null) {
                    if (userId != null) {
                        db.collection("Tickets").whereEqualTo("userID", userId).get()
                            .addOnSuccessListener { ticketSnaps ->
                                val ownedEventIds = ticketSnaps.documents.map { it.getString("eventID") }.toSet()
                                fetchOrganizersAndPopulate(snapshots, ownedEventIds)
                            }
                    } else {
                        fetchOrganizersAndPopulate(snapshots, emptySet())
                    }
                }
            }

        // --- EXPLORE CLUBS (LIVE) ---
        val clubsRecycler = view.findViewById<RecyclerView>(R.id.recyclerExploreClubs)
        clubsRecycler.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)

        db.collection("Users").whereEqualTo("role", "Organizer").get()
            .addOnSuccessListener { snapshots ->
                val clubList = mutableListOf<Club>()
                for (doc in snapshots) {
                    val name = doc.getString("clubName") ?: "Club"
                    val imageUrl = doc.getString("profileImageUrl") // <-- NEW: Fetch the image URL

                    // <-- NEW: Pass the URL into the Club class
                    clubList.add(Club(name, R.drawable.ic_launcher_background, imageUrl))
                }
                clubsRecycler.adapter = ClubAdapter(clubList) { clickedClub ->
                    val dashboard = requireActivity() as? DashboardActivity
                    dashboard?.intent?.putExtra("CLUB_NAME", clickedClub.name)
                    dashboard?.switchToTab("CLUB_PROFILE")
                }
            }

        // --- CATEGORY CLICKS ---
        val onCategoryClick = View.OnClickListener { v ->
            val category = when (v.id) {
                R.id.chipArts -> "Arts & Culture"
                R.id.chipSports -> "Sports"
                R.id.chipAcademic -> "Academic"
                R.id.chipLeadership -> "Leadership"
                else -> ""
            }
            if (category.isNotEmpty()) {
                val dashboard = requireActivity() as? DashboardActivity
                dashboard?.intent?.putExtra("CATEGORY_FILTER", category)
                dashboard?.switchToTab("SEARCH")
            }
        }
        view.findViewById<View>(R.id.chipArts)?.setOnClickListener(onCategoryClick)
        view.findViewById<View>(R.id.chipSports)?.setOnClickListener(onCategoryClick)
        view.findViewById<View>(R.id.chipAcademic)?.setOnClickListener(onCategoryClick)
        view.findViewById<View>(R.id.chipLeadership)?.setOnClickListener(onCategoryClick)
    }

    private fun fetchOrganizersAndPopulate(snapshots: com.google.firebase.firestore.QuerySnapshot, ownedEventIds: Set<String?>) {
        val events = mutableListOf<Event>()
        if (snapshots.isEmpty) {
            updateRecyclers(events)
            return
        }

        var processedCount = 0
        for (doc in snapshots) {
            val organizerId = doc.getString("organizerID") ?: ""
            db.collection("Users").document(organizerId).get()
                .addOnSuccessListener { orgDoc ->
                    val orgName = orgDoc.getString("clubName") ?: "UiTM Organizer"
                    val title = doc.getString("title") ?: "Event"
                    val price = doc.getString("price") ?: "Free"
                    val posterUrl = doc.getString("posterUrl")
                    val id = doc.id
                    val venue = doc.getString("venue") ?: "TBA"
                    val desc = doc.getString("description") ?: "No description"
                    val dateStr = doc.getString("date") ?: ""
                    val timeStr = doc.getString("time") ?: ""
                    val dateTime = doc.getString("dateTime") ?: "$dateStr | $timeStr"

                    val meritValue = if (orgName.contains("JPKTR", ignoreCase = true)) "0.75" else "0.25"

                    events.add(Event(
                        title = title,
                        organizer = orgName,
                        price = if (price.contains("RM") || price.equals("Free", true)) price else "RM $price",
                        merit = "Merit: $meritValue",
                        posterUrl = posterUrl,
                        id = id,
                        venue = venue,
                        description = desc,
                        date = dateTime,
                        isOwned = ownedEventIds.contains(id)
                    ))

                    processedCount++
                    if (processedCount == snapshots.size()) {
                        updateRecyclers(events, dateStrMap = snapshots.associate { it.id to (it.getString("date") ?: "") })
                        updateBanner(events)
                    }
                }
        }
    }

    private fun updateRecyclers(allEvents: List<Event>, dateStrMap: Map<String, String> = emptyMap()) {
        val upcomingRecycler = view?.findViewById<RecyclerView>(R.id.recyclerUpcomingEvents)
        val closingRecycler = view?.findViewById<RecyclerView>(R.id.recyclerClosingSoon)

        upcomingRecycler?.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
        upcomingRecycler?.adapter = EventAdapter(allEvents, isListFormat = false)

        // --- NEW: Directly use event.date which handles both 'date' and 'dateTime' fields! ---
        val closingSoonEvents = allEvents.filter { event ->
            isClosingSoon(event.date)
        }

        closingRecycler?.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
        closingRecycler?.adapter = EventAdapter(closingSoonEvents, isListFormat = false)
    }

    private fun isClosingSoon(dateStr: String): Boolean {
        if (dateStr.isEmpty()) return false

        return try {
            // 1. Clean up the string (removes times and brackets)
            var cleanDate = dateStr.replace(Regex("\\(.*?\\)"), "").trim()
            cleanDate = cleanDate.split("•", "|", ",").first().trim()

            // 2. Explicitly add formats for single-digit months and days (d/M/yyyy)
            val patterns = arrayOf(
                "d/M/yyyy",      // Matches "19/7/2026"
                "dd/MM/yyyy",    // Matches "19/07/2026"
                "d-M-yyyy",
                "dd-MM-yyyy",
                "d MMM yyyy",
                "dd MMM yyyy",
                "d MMMM yyyy",
                "dd MMMM yyyy"
            )

            val locales = arrayOf(Locale("ms", "MY"), Locale.ENGLISH)
            var eventDate: Date? = null

            // Loop through both languages and all formats until it successfully reads the date
            for (locale in locales) {
                for (pattern in patterns) {
                    try {
                        val sdf = SimpleDateFormat(pattern, locale)
                        eventDate = sdf.parse(cleanDate)
                        if (eventDate != null) break
                    } catch (e: Exception) {
                        // Ignore and try the next pattern
                    }
                }
                if (eventDate != null) break
            }

            // Get exactly "today" at midnight for accurate math
            val now = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.time

            if (eventDate != null) {
                val diff = eventDate.time - now.time
                val days = (diff / (24 * 60 * 60 * 1000)).toInt()

                // TRUE if the event is happening between today (0) and 5 days from now
                days in 0..5
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun updateBanner(allEvents: List<Event>) {
        val viewPager = view?.findViewById<ViewPager2>(R.id.bannerViewPager)
        val bannerEvents = allEvents.takeLast(3).reversed()
        viewPager?.adapter = BannerAdapter(bannerEvents)

        val handler = Handler(Looper.getMainLooper())
        val update = Runnable {
            if (viewPager != null && bannerEvents.isNotEmpty()) {
                val nextItem = (viewPager.currentItem + 1) % bannerEvents.size
                viewPager.setCurrentItem(nextItem, true)
            }
        }
        Timer().schedule(object : TimerTask() {
            override fun run() { handler.post(update) }
        }, 4000, 4000)
    }
}