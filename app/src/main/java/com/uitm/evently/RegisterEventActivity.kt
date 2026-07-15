package com.uitm.evently

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import java.util.Calendar
import java.util.Locale

class RegisterEventActivity : AppCompatActivity() {

    // Storage variables
    private var posterUrl: String = ""
    private var docUrl: String = ""
    private val storage = FirebaseStorage.getInstance()

    // 1. Setup the Image Picker (Gallery) for the Poster
    private val pickPosterLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            Toast.makeText(this, "Uploading Poster...", Toast.LENGTH_SHORT).show()
            val ref = storage.reference.child("posters/${System.currentTimeMillis()}.jpg")
            ref.putFile(uri).addOnSuccessListener {
                ref.downloadUrl.addOnSuccessListener { downloadUri ->
                    posterUrl = downloadUri.toString()
                    Toast.makeText(this, "Poster Uploaded!", Toast.LENGTH_SHORT).show()
                    findViewById<TextView>(R.id.posterText).text = "Selected!"
                    findViewById<TextView>(R.id.posterText).setTextColor(android.graphics.Color.parseColor("#4CAF50"))
                }
            }
        }
    }

    // 2. Setup the Document Picker (PDF/Docs) for the Supporting Document
    private val pickDocLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            Toast.makeText(this, "Uploading Document...", Toast.LENGTH_SHORT).show()
            val ref = storage.reference.child("docs/${System.currentTimeMillis()}.pdf")

            ref.putFile(uri).addOnSuccessListener {
                ref.downloadUrl.addOnSuccessListener { downloadUri ->
                    docUrl = downloadUri.toString()
                    Toast.makeText(this, "Document Attached!", Toast.LENGTH_SHORT).show()

                    // --- ADD THIS VISUAL FEEDBACK ---
                    val uploadDocIcon = findViewById<ImageView>(R.id.uploadDocIcon)
                    uploadDocIcon.setColorFilter(android.graphics.Color.parseColor("#4CAF50")) // Green Icon
                    uploadDocIcon.setBackgroundColor(android.graphics.Color.parseColor("#E8F5E9")) // Light Green Background
                }
            }.addOnFailureListener {
                Toast.makeText(this, "Upload failed. Try again.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register_event)

        val backButton = findViewById<ImageView>(R.id.backButton)
        val btnSaveDraft = findViewById<MaterialButton>(R.id.btnSaveDraft)
        val btnPayDeposit = findViewById<MaterialButton>(R.id.btnPayDeposit)

        val uploadPosterCard = findViewById<MaterialCardView>(R.id.uploadPosterCard)
        val uploadDocIcon = findViewById<ImageView>(R.id.uploadDocIcon)

        val inputCategory = findViewById<AutoCompleteTextView>(R.id.inputEventCategory)
        val inputTitle = findViewById<TextInputEditText>(R.id.inputEventTitle)
        val inputDate = findViewById<TextInputEditText>(R.id.inputEventDate)
        val inputTime = findViewById<TextInputEditText>(R.id.inputEventTime)
        val inputVenue = findViewById<TextInputEditText>(R.id.inputEventVenue)
        val inputDesc = findViewById<TextInputEditText>(R.id.inputEventDesc)
        val inputQuota = findViewById<TextInputEditText>(R.id.inputTicketQuota)
        val inputPrice = findViewById<TextInputEditText>(R.id.inputTicketPrice)

        // Draft Loading Logic
        val draftPrefs = getSharedPreferences("EventDraft", Context.MODE_PRIVATE)
        inputCategory.setText(draftPrefs.getString("DRAFT_CATEGORY", ""), false)
        inputTitle.setText(draftPrefs.getString("DRAFT_TITLE", ""))
        inputDate.setText(draftPrefs.getString("DRAFT_DATE", ""))
        inputTime.setText(draftPrefs.getString("DRAFT_TIME", ""))
        inputVenue.setText(draftPrefs.getString("DRAFT_VENUE", ""))
        inputDesc.setText(draftPrefs.getString("DRAFT_DESC", ""))
        inputQuota.setText(draftPrefs.getString("DRAFT_QUOTA", ""))
        inputPrice.setText(draftPrefs.getString("DRAFT_PRICE", ""))

        // UI Setup
        val categories = arrayOf("Academic", "Sports", "Arts & Culture")
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, categories)
        inputCategory.setAdapter(adapter)

        inputDate.setOnClickListener {
            val c = Calendar.getInstance()
            DatePickerDialog(this, { _, year, month, day ->
                inputDate.setText(String.format("%02d/%02d/%d", day, month + 1, year))
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
        }

        inputTime.setOnClickListener {
            val c = Calendar.getInstance()
            TimePickerDialog(this, { _, hour, minute ->
                val amPm = if (hour < 12) "AM" else "PM"
                val displayHour = if (hour % 12 == 0) 12 else hour % 12
                inputTime.setText(String.format("%02d:%02d %s", displayHour, minute, amPm))
            }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false).show()
        }

        inputPrice.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (s.isNullOrEmpty()) return
                inputPrice.removeTextChangedListener(this)
                try {
                    var cleanString = s.toString().replace("[^\\d]".toRegex(), "")
                    if (cleanString.isEmpty()) cleanString = "0"
                    val parsed = cleanString.toDouble()
                    val formatted = String.format(Locale.US, "%.2f", parsed / 100)
                    inputPrice.setText(formatted)
                    inputPrice.setSelection(formatted.length)
                } catch (e: Exception) {}
                inputPrice.addTextChangedListener(this)
            }
        })

        uploadPosterCard.setOnClickListener { pickPosterLauncher.launch("image/*") }
        uploadDocIcon.setOnClickListener { pickDocLauncher.launch("application/pdf") }
        backButton.setOnClickListener { finish() }

        btnSaveDraft.setOnClickListener {
            getSharedPreferences("EventDraft", Context.MODE_PRIVATE).edit {
                putString("DRAFT_CATEGORY", inputCategory.text.toString())
                putString("DRAFT_TITLE", inputTitle.text.toString())
                putString("DRAFT_DATE", inputDate.text.toString())
                putString("DRAFT_TIME", inputTime.text.toString())
                putString("DRAFT_VENUE", inputVenue.text.toString())
                putString("DRAFT_DESC", inputDesc.text.toString())
                putString("DRAFT_QUOTA", inputQuota.text.toString())
                putString("DRAFT_PRICE", inputPrice.text.toString())
            }
            Toast.makeText(this, "Draft saved.", Toast.LENGTH_SHORT).show()
            finish()
        }

        btnPayDeposit.setOnClickListener {
            val category = inputCategory.text.toString().trim()
            val title = inputTitle.text.toString().trim()
            val date = inputDate.text.toString().trim()
            val time = inputTime.text.toString().trim()
            val venue = inputVenue.text.toString().trim()
            val quota = inputQuota.text.toString().trim()
            val price = inputPrice.text.toString().trim()

            if (category.isEmpty() || title.isEmpty() || date.isEmpty() || time.isEmpty() || venue.isEmpty() || quota.isEmpty() || price.isEmpty()) {
                Toast.makeText(this, "Please fill in all details.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            if (posterUrl.isEmpty() || docUrl.isEmpty()) {
                Toast.makeText(this, "Please wait for your files to finish uploading...", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            getSharedPreferences("EventDraft", Context.MODE_PRIVATE).edit { clear() }

            val intent = Intent(this, CheckoutActivity::class.java)
            intent.putExtra("TRANSACTION_TYPE", "DEPOSIT")
            intent.putExtra("EVENT_TITLE", title)
            intent.putExtra("EVENT_CATEGORY", category)
            intent.putExtra("EVENT_DATE_ONLY", date)
            intent.putExtra("EVENT_TIME_ONLY", time)
            intent.putExtra("EVENT_DATE", "$date • $time")
            intent.putExtra("EVENT_VENUE", venue)
            intent.putExtra("EVENT_PRICE", price)

            // Pass the new data
            intent.putExtra("EVENT_DESC", inputDesc.text.toString().trim())
            intent.putExtra("EVENT_QUOTA", quota)

            // Pass the URLS so CheckoutActivity can save them to Firestore
            intent.putExtra("POSTER_URL", posterUrl)
            intent.putExtra("DOC_URL", docUrl)

            startActivity(intent)
        }
    }
}