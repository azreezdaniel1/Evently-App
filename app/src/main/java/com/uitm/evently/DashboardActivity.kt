package com.uitm.evently

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.badge.BadgeDrawable
import com.google.android.material.badge.BadgeUtils

class DashboardActivity : AppCompatActivity() {

    private var isOrganizer = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        val sharedPrefs = getSharedPreferences("EventlyPrefs", Context.MODE_PRIVATE)
        isOrganizer = sharedPrefs.getBoolean("IS_ORGANIZER", false)

        val tabHome = findViewById<LinearLayout>(R.id.tabHome)
        val tabSearch = findViewById<LinearLayout>(R.id.tabSearch)
        val tabTicket = findViewById<LinearLayout>(R.id.tabTicket)
        val tabProfile = findViewById<LinearLayout>(R.id.tabProfile)

        if (isOrganizer) {
            findViewById<ImageView>(R.id.iconSearch).setImageResource(android.R.drawable.ic_menu_camera)
            findViewById<TextView>(R.id.textSearch).text = "Scanner"

            findViewById<ImageView>(R.id.iconTicket).setImageResource(android.R.drawable.ic_menu_sort_by_size)
            findViewById<TextView>(R.id.textTicket).text = "Analytics"
        }

        if (savedInstanceState == null) {
            val openTab = intent.getStringExtra("OPEN_TAB")
            val openEventDetail = intent.getBooleanExtra("OPEN_EVENT_DETAIL", false)

            if (openEventDetail) {
                switchToTab("EVENT_DETAIL")
            } else if (openTab != null) {
                switchToTab(openTab)
            } else {
                loadFragment(getHomeFragment())
                updateTabUI("HOME")
            }
        }

        tabHome.setOnClickListener {
            loadFragment(getHomeFragment())
            updateTabUI("HOME")
        }

        tabSearch.setOnClickListener {
            if (isOrganizer) {
                loadFragment(ScannerFragment())
            } else {
                loadFragment(SearchFragment())
            }
            updateTabUI("SEARCH")
        }

        tabTicket.setOnClickListener {
            if (isOrganizer) {
                loadFragment(AnalyticsFragment())
            } else {
                loadFragment(TicketFragment())
            }
            updateTabUI("TICKET")
        }

        tabProfile.setOnClickListener {
            if (isOrganizer) {
                loadFragment(OrganizerProfileFragment())
            } else {
                loadFragment(ProfileFragment())
            }
            updateTabUI("PROFILE")
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val openTab = intent.getStringExtra("OPEN_TAB")
        val openEventDetail = intent.getBooleanExtra("OPEN_EVENT_DETAIL", false)

        if (openEventDetail) {
            switchToTab("EVENT_DETAIL")
        } else if (openTab != null) {
            switchToTab(openTab)
        }
    }

    fun switchToTab(tabName: String) {
        when (tabName.uppercase()) {
            "HOME" -> {
                loadFragment(getHomeFragment())
                updateTabUI("HOME")
            }
            "SEARCH" -> {
                if (isOrganizer) loadFragment(ScannerFragment()) else loadFragment(SearchFragment())
                updateTabUI("SEARCH")
            }
            "TICKET" -> {
                if (isOrganizer) loadFragment(AnalyticsFragment()) else loadFragment(TicketFragment())
                updateTabUI("TICKET")
            }
            "PROFILE" -> {
                if (isOrganizer) {
                    loadFragment(OrganizerProfileFragment())
                } else {
                    loadFragment(ProfileFragment())
                }
            }
            "NOTIFICATION" -> {
                loadFragment(NotificationFragment())
                updateTabUI("NONE")
            }
            "CLUB_PROFILE" -> {
                val fragment = ClubProfileFragment()
                val bundle = Bundle()
                bundle.putString("CLUB_NAME", intent.getStringExtra("CLUB_NAME"))
                fragment.arguments = bundle
                loadFragment(fragment)
                updateTabUI("NONE")
            }
            "EVENT_DETAIL" -> {
                val fragment = EventDetailFragment()
                val bundle = Bundle()

                bundle.putString("EVENT_ID", intent.getStringExtra("EVENT_ID"))
                bundle.putString("EVENT_TITLE", intent.getStringExtra("EVENT_TITLE"))
                bundle.putString("EVENT_DATE", intent.getStringExtra("EVENT_DATE"))
                bundle.putString("EVENT_VENUE", intent.getStringExtra("EVENT_VENUE"))
                bundle.putString("EVENT_PRICE", intent.getStringExtra("EVENT_PRICE"))
                bundle.putString("EVENT_DESC", intent.getStringExtra("EVENT_DESC"))
                bundle.putString("EVENT_MERIT", intent.getStringExtra("EVENT_MERIT"))
                bundle.putString("EVENT_ORGANIZER", intent.getStringExtra("EVENT_ORGANIZER"))
                bundle.putString("POSTER_URL", intent.getStringExtra("POSTER_URL"))

                bundle.putBoolean("IS_OWNED", intent.getBooleanExtra("IS_OWNED", false))
                bundle.putString("TICKET_STATUS", intent.getStringExtra("TICKET_STATUS"))

                fragment.arguments = bundle
                loadFragment(fragment)
                updateTabUI("NONE")
            }
        }
    }

    private fun getHomeFragment(): Fragment {
        return if (isOrganizer) {
            OrganizerHomeFragment()
        } else {
            HomeFragment()
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    private fun updateTabUI(selectedTab: String) {
        val activeColor = Color.parseColor("#FFFFFF")
        val inactiveColor = Color.parseColor("#80FFFFFF")

        val icons = listOf(R.id.iconHome, R.id.iconSearch, R.id.iconTicket, R.id.iconProfile)
        val texts = listOf(R.id.textHome, R.id.textSearch, R.id.textTicket, R.id.textProfile)

        for (iconId in icons) {
            findViewById<ImageView>(iconId).setColorFilter(inactiveColor)
        }
        for (textId in texts) {
            findViewById<TextView>(textId).visibility = View.GONE
        }

        when (selectedTab) {
            "HOME" -> {
                findViewById<ImageView>(R.id.iconHome).setColorFilter(activeColor)
                findViewById<TextView>(R.id.textHome).visibility = View.VISIBLE
            }
            "SEARCH" -> {
                findViewById<ImageView>(R.id.iconSearch).setColorFilter(activeColor)
                findViewById<TextView>(R.id.textSearch).visibility = View.VISIBLE
            }
            "TICKET" -> {
                findViewById<ImageView>(R.id.iconTicket).setColorFilter(activeColor)
                findViewById<TextView>(R.id.textTicket).visibility = View.VISIBLE
            }
            "PROFILE" -> {
                findViewById<ImageView>(R.id.iconProfile).setColorFilter(activeColor)
                findViewById<TextView>(R.id.textProfile).visibility = View.VISIBLE
            }
        }
    }

    fun setBottomNavVisibility(isVisible: Boolean) {
        val bottomNav = findViewById<View>(R.id.bottomNavMenu)
        bottomNav.visibility = if (isVisible) View.VISIBLE else View.GONE
    }
}