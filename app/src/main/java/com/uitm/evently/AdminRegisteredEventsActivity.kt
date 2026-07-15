package com.uitm.evently

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import com.google.firebase.firestore.FirebaseFirestore

class AdminRegisteredEventsActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_registered_events)

        db = FirebaseFirestore.getInstance()

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        val container = findViewById<LinearLayout>(R.id.registeredEventsContainer)

        // Fetch ONLY Approved Events
        db.collection("Events")
            .whereEqualTo("status", "Approved")
            .addSnapshotListener { snapshots, error ->
                if (error != null) return@addSnapshotListener
                container.removeAllViews()

                if (snapshots != null && !snapshots.isEmpty) {
                    for (doc in snapshots) {
                        val title = doc.getString("title") ?: "Unknown Event"
                        val date = doc.getString("dateTime") ?: doc.getString("date") ?: "Date TBA"
                        addEventCard(container, title, date, doc.id)
                    }
                } else {
                    val noDataTv = TextView(this).apply {
                        text = "No active events registered."
                        setTextColor(Color.GRAY)
                        textSize = 16f
                        gravity = Gravity.CENTER
                        setPadding(0, 50, 0, 0)
                    }
                    container.addView(noDataTv)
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
            setColorFilter(Color.parseColor("#4CAF50"))
            setBackgroundColor(Color.parseColor("#1A4CAF50")) // Light green background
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

        // The Magic Touch: Pass VIEW_ONLY = true
        card.setOnClickListener {
            val intent = Intent(this, AdminEventDetailActivity::class.java)
            intent.putExtra("EVENT_ID", eventId)
            intent.putExtra("VIEW_ONLY", true)
            startActivity(intent)
        }

        container.addView(card)
    }
}