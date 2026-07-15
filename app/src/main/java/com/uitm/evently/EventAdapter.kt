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

class EventAdapter(
    private val eventList: List<Event>,
    private val isListFormat: Boolean = false
) : RecyclerView.Adapter<EventAdapter.EventViewHolder>() {

    // 1. Find all the UI elements in your XML layouts
    class EventViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val titleText: TextView = itemView.findViewById(R.id.eventNameText)
        val organizerText: TextView = itemView.findViewById(R.id.eventOrganizerText)
        val priceText: TextView = itemView.findViewById(R.id.eventPriceText)
        val meritText: TextView = itemView.findViewById(R.id.eventMeritText)
        val posterImage: ImageView = itemView.findViewById(R.id.eventPosterImage)
    }

    // 2. Decide which XML blueprint to use (Square vs. Long Rectangle)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventViewHolder {
        val layoutRes = if (isListFormat) R.layout.item_event_list else R.layout.item_event
        val view = LayoutInflater.from(parent.context).inflate(layoutRes, parent, false)
        return EventViewHolder(view)
    }

    // 3. Stamp the data onto the blueprint and set up clicks
    override fun onBindViewHolder(holder: EventViewHolder, position: Int) {
        val currentEvent = eventList[position]

        // Bind text data
        holder.titleText.text = currentEvent.title
        holder.organizerText.text = currentEvent.organizer
        holder.priceText.text = currentEvent.price
        holder.meritText.text = currentEvent.merit

        if (!currentEvent.posterUrl.isNullOrEmpty()) {
            Glide.with(holder.itemView.context).load(currentEvent.posterUrl).into(holder.posterImage)
        } else if (currentEvent.imageResId != 0) {
            holder.posterImage.setImageResource(currentEvent.imageResId)
        }

        // Make the whole card clickable
        holder.itemView.setOnClickListener { view ->

            // Bundle the specific event's data into a "backpack"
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

            // Hand the backpack to the new EventDetailFragment
            val detailFragment = EventDetailFragment()
            detailFragment.arguments = bundle

            // Swap the screen to show the detail page
            val activity = view.context as AppCompatActivity
            activity.supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, detailFragment)
                .addToBackStack(null) // This makes the phone's 'Back' button work properly
                .commit()
        }
    }

    // 4. Tell the RecyclerView how many items are in the list
    override fun getItemCount(): Int {
        return eventList.size
    }
}