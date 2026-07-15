package com.uitm.evently

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import com.google.firebase.firestore.FirebaseFirestore

class AdminEventReviewActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_event_review)

        db = FirebaseFirestore.getInstance()

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        val container = findViewById<LinearLayout>(R.id.eventsContainer)
        val tvEmptyState = findViewById<TextView>(R.id.tvEmptyState)

        // Fetch ONLY Pending Events for review
        db.collection("Events")
            .whereEqualTo("status", "Pending")
            .addSnapshotListener { snapshots, error ->
                if (error != null) return@addSnapshotListener
                container.removeAllViews()

                if (snapshots != null && !snapshots.isEmpty) {
                    tvEmptyState.visibility = View.GONE
                    for (doc in snapshots) {
                        val title = doc.getString("title") ?: "Unknown Event"
                        val date = doc.getString("dateTime") ?: doc.getString("date") ?: "Date TBA"
                        addEventCard(container, title, date, doc.id)
                    }
                } else {
                    tvEmptyState.visibility = View.VISIBLE
                }
            }
    }

    private fun addEventCard(container: LinearLayout, title: String, date: String, eventId: String) {
        val card = MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, (16 * resources.displayMetrics.density).toInt()) }
            radius = 16 * resources.displayMetrics.density
            cardElevation = 2 * resources.displayMetrics.density
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(
                (16 * resources.displayMetrics.density).toInt(),
                (16 * resources.displayMetrics.density).toInt(),
                (16 * resources.displayMetrics.density).toInt(),
                (16 * resources.displayMetrics.density).toInt()
            )
            gravity = Gravity.CENTER_VERTICAL
        }

        val icon = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                (45 * resources.displayMetrics.density).toInt(),
                (45 * resources.displayMetrics.density).toInt()
            )
            setImageResource(android.R.drawable.ic_menu_agenda)
            setColorFilter(Color.parseColor("#FF9800")) // Orange for pending
            setBackgroundColor(Color.parseColor("#1AFF9800")) 
            setPadding(20, 20, 20, 20)
        }

        val textLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = (16 * resources.displayMetrics.density).toInt()
            }
        }

        val titleTv = TextView(this).apply {
            text = title
            setTextColor(Color.parseColor("#212121"))
            textSize = 16f
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        val dateTv = TextView(this).apply {
            text = date
            setTextColor(Color.GRAY)
            textSize = 14f
        }

        textLayout.addView(titleTv)
        textLayout.addView(dateTv)
        layout.addView(icon)
        layout.addView(textLayout)
        card.addView(layout)

        card.setOnClickListener {
            val intent = Intent(this, AdminEventDetailActivity::class.java)
            intent.putExtra("EVENT_ID", eventId)
            intent.putExtra("VIEW_ONLY", false) // Admin can approve/reject here
            startActivity(intent)
        }

        container.addView(card)
    }
}
