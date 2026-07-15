package com.uitm.evently

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class OrganizerHomeFragment : Fragment() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private var currentTotalRevenue: Double = 0.0
    private var currentTransferredRevenue: Double = 0.0
    private var adminUserId: String? = null

    private var btnTransferWallet: Button? = null
    private var tvRevenue: TextView? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_organizer_home, container, false)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val welcomeText = view.findViewById<TextView>(R.id.organizerWelcomeText)
        val registerEventFab = view.findViewById<ExtendedFloatingActionButton>(R.id.registerEventFab)
        val pendingContainer = view.findViewById<LinearLayout>(R.id.pendingEventsContainer)
        val activeContainer = view.findViewById<LinearLayout>(R.id.activeEventsContainer)

        tvRevenue = view.findViewById(R.id.revenueText)
        val ticketSoldText = view.findViewById<TextView>(R.id.ticketSoldText)
        val meritText = view.findViewById<TextView>(R.id.meritText)
        val ticketProgressBar = view.findViewById<ProgressBar>(R.id.ticketProgressBar)
        btnTransferWallet = view.findViewById(R.id.btnTransferWallet)

        val userId = auth.currentUser?.uid
        if (userId != null) {

            db.collection("Users").whereEqualTo("role", "Admin").get().addOnSuccessListener { admins ->
                if (!admins.isEmpty) {
                    adminUserId = admins.documents[0].id
                }
            }

            db.collection("Users").document(userId).addSnapshotListener { document, _ ->
                if (isAdded && document != null && document.exists()) {
                    val clubName = document.getString("clubName") ?: "Organizer"
                    welcomeText.text = "Welcome! $clubName"
                    currentTransferredRevenue = document.getDouble("transferredRevenue") ?: 0.0
                    updateTransferUI()
                }
            }

            // --- THE RESTORED PENDING EVENTS BLOCK ---
            db.collection("Events")
                .whereEqualTo("organizerID", userId)
                .whereEqualTo("status", "Pending")
                .addSnapshotListener { snapshots, _ ->
                    if (!isAdded || snapshots == null) return@addSnapshotListener
                    pendingContainer.removeAllViews()

                    for (doc in snapshots) {
                        addEventToContainer(pendingContainer, doc.getString("title") ?: "Event", "Status: Waiting for HEP", "#FF9800", doc.id)
                    }
                }

            // --- THE ACTIVE EVENTS BLOCK (With Revenue Fix) ---
            db.collection("Events")
                .whereEqualTo("organizerID", userId)
                .whereEqualTo("status", "Approved")
                .addSnapshotListener { snapshots, _ ->
                    if (!isAdded || snapshots == null) return@addSnapshotListener
                    activeContainer.removeAllViews()

                    var totalSold = 0
                    var totalQuota = 0
                    currentTotalRevenue = 0.0

                    for (doc in snapshots) {
                        addEventToContainer(activeContainer, doc.getString("title") ?: "Event", "Status: Active", "#4CAF50", doc.id)

                        val sold = doc.getLong("soldTickets") ?: 0L
                        // Keeps your revenue safe from dropping during resales
                        val totalSalesCount = doc.getLong("totalSalesCount") ?: sold
                        val quotaStr = doc.getString("quota") ?: "0"
                        val quota = quotaStr.toIntOrNull() ?: 0
                        val price = (doc.getString("price") ?: "0.0").toDoubleOrNull() ?: 0.0

                        totalSold += sold.toInt()
                        totalQuota += quota

                        currentTotalRevenue += (totalSalesCount * price)
                    }

                    ticketSoldText?.text = "$totalSold / $totalQuota"
                    meritText?.text = "0.75"
                    ticketProgressBar?.max = if (totalQuota > 0) totalQuota else 1
                    ticketProgressBar?.progress = totalSold
                    updateTransferUI()
                }
        }

        btnTransferWallet?.setOnClickListener {
            val available = currentTotalRevenue - currentTransferredRevenue
            if (available > 0) {
                showTransferDialog(available)
            }
        }

        registerEventFab.setOnClickListener {
            val intent = Intent(requireContext(), RegisterEventActivity::class.java)
            startActivity(intent)
        }

        return view
    }

    private fun updateTransferUI() {
        val available = currentTotalRevenue - currentTransferredRevenue
        val displayAmount = if (available > 0) available else 0.0
        tvRevenue?.text = String.format("RM %.2f", displayAmount)

        if (available > 0.009) {
            btnTransferWallet?.isEnabled = true
            btnTransferWallet?.alpha = 1.0f
        } else {
            btnTransferWallet?.isEnabled = false
            btnTransferWallet?.alpha = 0.5f
        }
    }

    private fun showTransferDialog(availableRevenue: Double) {
        val organizerCut = availableRevenue * 0.90
        val adminCut = availableRevenue * 0.10

        val dialogLayout = LinearLayout(requireContext())
        dialogLayout.orientation = LinearLayout.VERTICAL
        dialogLayout.setPadding(60, 40, 60, 0)

        val messageBox = TextView(requireContext())
        messageBox.text = String.format("Total Available: RM %.2f\nTo Your Wallet: RM %.2f\nPlatform Fee: RM %.2f", availableRevenue, organizerCut, adminCut)
        messageBox.textSize = 15f

        val termsCheckBox = CheckBox(requireContext())
        termsCheckBox.text = "I agree to the fee."
        termsCheckBox.textSize = 14f

        dialogLayout.addView(messageBox)
        dialogLayout.addView(termsCheckBox)

        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Confirm Transfer")
        builder.setView(dialogLayout)
        builder.setPositiveButton("Confirm", null)
        builder.setNegativeButton("Cancel", null)

        val dialog = builder.create()
        dialog.show()

        val confirmBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
        confirmBtn.isEnabled = false

        termsCheckBox.setOnCheckedChangeListener { _, isChecked ->
            confirmBtn.isEnabled = isChecked
        }

        confirmBtn.setOnClickListener {
            dialog.dismiss()
            processTransfer(availableRevenue, organizerCut, adminCut)
        }
    }

    private fun processTransfer(totalAvailable: Double, organizerCut: Double, adminCut: Double) {
        val batch = db.batch()
        val uid = auth.currentUser?.uid ?: return
        val userRef = db.collection("Users").document(uid)

        batch.update(userRef, "walletBalance", FieldValue.increment(organizerCut))
        batch.update(userRef, "transferredRevenue", FieldValue.increment(totalAvailable))

        if (adminUserId != null) {
            val adminRef = db.collection("Users").document(adminUserId!!)
            batch.update(adminRef, "walletBalance", FieldValue.increment(adminCut))
        }

        batch.commit().addOnSuccessListener {
            Toast.makeText(requireContext(), "Transfer Successful!", Toast.LENGTH_SHORT).show()
        }.addOnFailureListener {
            Toast.makeText(requireContext(), "Transfer Failed: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun addEventToContainer(container: LinearLayout, name: String, statusText: String, colorHex: String, eventId: String) {
        val card = com.google.android.material.card.MaterialCardView(requireContext())
        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        params.setMargins(0, 0, 0, 16.dpToPx())
        card.layoutParams = params
        card.radius = 16.dpToPx().toFloat()
        card.cardElevation = 2.dpToPx().toFloat()

        val innerLayout = LinearLayout(requireContext())
        innerLayout.orientation = LinearLayout.HORIZONTAL
        innerLayout.setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 16.dpToPx())
        innerLayout.gravity = android.view.Gravity.CENTER_VERTICAL

        val icon = ImageView(requireContext())
        icon.layoutParams = LinearLayout.LayoutParams(50.dpToPx(), 50.dpToPx())
        icon.setImageResource(android.R.drawable.ic_menu_agenda)
        icon.setColorFilter(Color.parseColor(colorHex))
        icon.setBackgroundColor(Color.parseColor("#1A" + colorHex.removePrefix("#")))
        icon.setPadding(12.dpToPx(), 12.dpToPx(), 12.dpToPx(), 12.dpToPx())

        val textLayout = LinearLayout(requireContext())
        textLayout.orientation = LinearLayout.VERTICAL
        val textParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        textParams.marginStart = 16.dpToPx()
        textLayout.layoutParams = textParams

        val nameTv = TextView(requireContext())
        nameTv.text = name
        nameTv.setTextColor(Color.parseColor("#212121"))
        nameTv.setTypeface(null, android.graphics.Typeface.BOLD)
        nameTv.textSize = 16f

        val statusTv = TextView(requireContext())
        statusTv.text = statusText
        statusTv.setTextColor(Color.parseColor(colorHex))
        statusTv.textSize = 14f

        textLayout.addView(nameTv)
        textLayout.addView(statusTv)
        innerLayout.addView(icon)
        innerLayout.addView(textLayout)
        card.addView(innerLayout)

        card.setOnClickListener {
            val intent = Intent(requireContext(), AdminEventDetailActivity::class.java)
            intent.putExtra("EVENT_ID", eventId)
            startActivity(intent)
        }

        container.addView(card)
    }

    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
}