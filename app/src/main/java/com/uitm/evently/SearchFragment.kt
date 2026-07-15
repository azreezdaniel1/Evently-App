package com.uitm.evently

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class SearchFragment : Fragment() {

    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var adapter: EventAdapter
    private val allEvents = mutableListOf<Event>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_search, container, false)
        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        val searchResultsRecyclerView = view.findViewById<RecyclerView>(R.id.recyclerSearchEvents)
        searchResultsRecyclerView.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.VERTICAL, false)

        adapter = EventAdapter(allEvents, isListFormat = true)
        searchResultsRecyclerView.adapter = adapter

        val searchInput = view.findViewById<EditText>(R.id.searchInput)
        val chipGroup = view.findViewById<com.google.android.material.chip.ChipGroup>(R.id.searchCategoryChipGroup)
        
        val categoryFilter = (requireActivity() as? DashboardActivity)?.intent?.getStringExtra("CATEGORY_FILTER")
        (requireActivity() as? DashboardActivity)?.intent?.removeExtra("CATEGORY_FILTER")

        if (categoryFilter != null) {
            val chipId = when (categoryFilter) {
                "Arts & Culture" -> R.id.searchChipArts
                "Sports" -> R.id.searchChipSports
                "Academic" -> R.id.searchChipAcademic
                "Leadership" -> R.id.searchChipLeadership
                else -> R.id.chipAll
            }
            chipGroup.check(chipId)
        } else {
            chipGroup.check(R.id.chipAll)
        }

        chipGroup.setOnCheckedChangeListener { _, checkedId ->
            val selectedCategory = when (checkedId) {
                R.id.searchChipArts -> "Arts & Culture"
                R.id.searchChipSports -> "Sports"
                R.id.searchChipAcademic -> "Academic"
                R.id.searchChipLeadership -> "Leadership"
                else -> null
            }
            filterEvents(searchInput.text.toString(), selectedCategory)
        }

        val userId = auth.currentUser?.uid
        db.collection("Events")
            .whereEqualTo("status", "Approved")
            .addSnapshotListener { snapshots, _ ->
                if (snapshots != null) {
                    if (userId != null) {
                        db.collection("Tickets").whereEqualTo("userID", userId).get()
                            .addOnSuccessListener { ticketSnaps ->
                                val ownedEventIds = ticketSnaps.documents.map { it.getString("eventID") }.toSet()
                                fetchOrganizersAndPopulate(snapshots, ownedEventIds, searchInput, chipGroup)
                            }
                    } else {
                        fetchOrganizersAndPopulate(snapshots, emptySet(), searchInput, chipGroup)
                    }
                }
            }

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val checkedChipId = chipGroup.checkedChipId
                val currentCategory = when (checkedChipId) {
                    R.id.searchChipArts -> "Arts & Culture"
                    R.id.searchChipSports -> "Sports"
                    R.id.searchChipAcademic -> "Academic"
                    R.id.searchChipLeadership -> "Leadership"
                    else -> null
                }
                filterEvents(s.toString(), currentCategory)
            }
        })

        return view
    }

    private fun fetchOrganizersAndPopulate(snapshots: com.google.firebase.firestore.QuerySnapshot, ownedEventIds: Set<String?>, searchInput: EditText, chipGroup: com.google.android.material.chip.ChipGroup) {
        allEvents.clear()
        if (snapshots.isEmpty) {
            filterEvents(searchInput.text.toString(), null)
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
                    val date = doc.getString("date") ?: ""
                    val time = doc.getString("time") ?: ""
                    val dateTime = doc.getString("dateTime") ?: "$date | $time"
                    val category = doc.getString("category") ?: ""
                    
                    val meritValue = if (orgName.contains("JPKTR", ignoreCase = true)) "0.75" else "0.25"

                    allEvents.add(Event(
                        title = title,
                        organizer = orgName,
                        price = if (price.contains("RM") || price.equals("Free", true)) price else "RM $price",
                        merit = "Merit: $meritValue",
                        posterUrl = posterUrl,
                        id = id,
                        venue = venue,
                        description = desc,
                        date = dateTime,
                        category = category,
                        isOwned = ownedEventIds.contains(id)
                    ))

                    processedCount++
                    if (processedCount == snapshots.size()) {
                        val checkedChipId = chipGroup.checkedChipId
                        val initialCategory = when (checkedChipId) {
                            R.id.searchChipArts -> "Arts & Culture"
                            R.id.searchChipSports -> "Sports"
                            R.id.searchChipAcademic -> "Academic"
                            R.id.searchChipLeadership -> "Leadership"
                            else -> null
                        }
                        filterEvents(searchInput.text.toString(), initialCategory)
                    }
                }
        }
    }

    private fun filterEvents(query: String, category: String?) {
        val filtered = allEvents.filter {
            val matchesQuery = it.title.contains(query, ignoreCase = true)
            val matchesCategory = category == null || it.category.equals(category, ignoreCase = true)
            matchesQuery && matchesCategory
        }
        
        adapter = EventAdapter(filtered, isListFormat = true)
        view?.findViewById<RecyclerView>(R.id.recyclerSearchEvents)?.adapter = adapter
    }
}