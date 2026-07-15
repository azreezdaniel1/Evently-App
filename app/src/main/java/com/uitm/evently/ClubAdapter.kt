package com.uitm.evently

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide // <-- NEW: Import Glide

class ClubAdapter(
    private val clubList: List<Club>,
    private val onClubClick: (Club) -> Unit
) : RecyclerView.Adapter<ClubAdapter.ClubViewHolder>() {

    class ClubViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val clubNameText: TextView = itemView.findViewById(R.id.clubNameText)
        val clubImage: ImageView = itemView.findViewById(R.id.clubLogoImage)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ClubViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_club, parent, false)
        return ClubViewHolder(view)
    }

    override fun onBindViewHolder(holder: ClubViewHolder, position: Int) {
        val currentClub = clubList[position]

        holder.clubNameText.text = currentClub.name

        // <-- NEW: Check for URL and load with Glide
        if (!currentClub.imageUrl.isNullOrEmpty()) {
            Glide.with(holder.itemView.context)
                .load(currentClub.imageUrl)
                .into(holder.clubImage)
        } else {
            // Fallback to default placeholder if no image exists yet
            holder.clubImage.setImageResource(currentClub.imageResId)
        }

        holder.itemView.setOnClickListener {
            onClubClick(currentClub)
        }
    }

    override fun getItemCount(): Int {
        return clubList.size
    }
}