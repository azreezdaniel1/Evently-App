package com.uitm.evently

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class BannerAdapter(private val events: List<Event>) : RecyclerView.Adapter<BannerAdapter.BannerViewHolder>() {

    class BannerViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imageView: ImageView = view.findViewById(R.id.bannerImage)
        val nameText: TextView = view.findViewById(R.id.bannerEventName)
        val organizerText: TextView = view.findViewById(R.id.bannerOrganizer)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BannerViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_banner, parent, false)
        return BannerViewHolder(view)
    }

    override fun onBindViewHolder(holder: BannerViewHolder, position: Int) {
        if (events.isEmpty()) return

        val realPosition = position % events.size
        val currentEvent = events[realPosition]

        holder.nameText.text = currentEvent.title
        holder.organizerText.text = currentEvent.organizer

        if (!currentEvent.posterUrl.isNullOrEmpty()) {
            Glide.with(holder.itemView.context).load(currentEvent.posterUrl).into(holder.imageView)
        } else {
            holder.imageView.setImageResource(R.drawable.ic_launcher_background)
        }

        // --- NEW: Make the banner clickable using the exact same logic as EventAdapter ---
        holder.itemView.setOnClickListener { view ->
            val bundle = Bundle()
            bundle.putString("EVENT_TITLE", currentEvent.title)
            bundle.putString("EVENT_ORGANIZER", currentEvent.organizer)
            bundle.putString("EVENT_PRICE", currentEvent.price)
            bundle.putString("EVENT_MERIT", currentEvent.merit)
            bundle.putInt("EVENT_IMAGE", currentEvent.imageResId)
            bundle.putString("POSTER_URL", currentEvent.posterUrl)
            bundle.putString("EVENT_ID", currentEvent.id)
            bundle.putString("EVENT_DATE", currentEvent.date)
            bundle.putString("EVENT_VENUE", currentEvent.venue)
            bundle.putString("EVENT_DESC", currentEvent.description)

            val detailFragment = EventDetailFragment()
            detailFragment.arguments = bundle

            // Swap the screen to show the detail page
            val activity = view.context as AppCompatActivity
            activity.supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, detailFragment)
                .addToBackStack(null)
                .commit()
        }
    }

    override fun getItemCount() = if (events.isEmpty()) 0 else Int.MAX_VALUE
}