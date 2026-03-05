package com.example.lab3exam

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.lab3exam.database.AppDatabase
import com.example.lab3exam.database.entities.MoodEntryEntity
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class MoodEntry(
    val date: String,
    val mood: String,
    val moodValue: Int,
    val notes: String,
    val timestamp: Long
)

class FeelingActivity : AppCompatActivity() {
    private lateinit var btnBack: ImageButton
    private lateinit var tvCurrentDate: TextView
    private lateinit var tvStreakCount: TextView
    private lateinit var tvAverageMood: TextView
    private lateinit var etNotes: EditText
    private lateinit var btnSaveMood: MaterialButton

    // Mood selection views
    private lateinit var moodExcellent: LinearLayout
    private lateinit var moodGood: LinearLayout
    private lateinit var moodOkay: LinearLayout
    private lateinit var moodBad: LinearLayout
    private lateinit var moodTerrible: LinearLayout

    // Navigation views
    private lateinit var navStatistics: LinearLayout
    private lateinit var navTasks: LinearLayout
    private lateinit var navFeeling: LinearLayout
    private lateinit var navHabits: LinearLayout
    private lateinit var navSettings: LinearLayout

    private lateinit var database: AppDatabase
    private lateinit var appSettingsPreferences: SharedPreferences
    private var selectedMood: String = ""
    private var selectedMoodValue: Int = 0

    // Mood mapping
    private val moodMap = mapOf(
        "excellent" to Pair("😍", 5),
        "good" to Pair("😊", 4),
        "okay" to Pair("😐", 3),
        "bad" to Pair("😞", 2),
        "terrible" to Pair("😢", 1)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        // Initialize app settings SharedPreferences and apply theme before calling super.onCreate()
        appSettingsPreferences = getSharedPreferences("AppSettings", MODE_PRIVATE)
        applyTheme()

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_feeling)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Initialize Room Database
        database = AppDatabase.getDatabase(this)

        initializeViews()
        setCurrentDate() // Set date first
        setupClickListeners()
        loadTodaysMood()
        updateStats()
    }

    override fun onResume() {
        super.onResume()
        // Refresh the date when user returns to the page
        setCurrentDate()
        android.util.Log.d("FeelingActivity", "onResume: Date refreshed")
    }

    private fun initializeViews() {
        btnBack = findViewById(R.id.btnBack)
        tvCurrentDate = findViewById(R.id.tvCurrentDate)
        tvStreakCount = findViewById(R.id.tvStreakCount)
        tvAverageMood = findViewById(R.id.tvAverageMood)
        etNotes = findViewById(R.id.etNotes)
        btnSaveMood = findViewById(R.id.btnSaveMood)

        // Mood selection views
        moodExcellent = findViewById(R.id.moodExcellent)
        moodGood = findViewById(R.id.moodGood)
        moodOkay = findViewById(R.id.moodOkay)
        moodBad = findViewById(R.id.moodBad)
        moodTerrible = findViewById(R.id.moodTerrible)

        // Navigation views
        navStatistics = findViewById(R.id.navStatistics)
        navTasks = findViewById(R.id.navTasks)
        navFeeling = findViewById(R.id.navFeeling)
        navHabits = findViewById(R.id.navHabits)
        navSettings = findViewById(R.id.navSettings)
    }

    private fun setupClickListeners() {
        // Back button
        btnBack.setOnClickListener {
            finish()
        }

        // Mood selection
        moodExcellent.setOnClickListener { selectMood("excellent") }
        moodGood.setOnClickListener { selectMood("good") }
        moodOkay.setOnClickListener { selectMood("okay") }
        moodBad.setOnClickListener { selectMood("bad") }
        moodTerrible.setOnClickListener { selectMood("terrible") }

        // Save button
        btnSaveMood.setOnClickListener { saveMood() }

        // Navigation
        navStatistics.setOnClickListener {
            android.util.Log.d(
                "FeelingActivity",
                "Statistics button clicked - navigating to Statistics"
            )
            Toast.makeText(this, "🚀 Opening Statistics page...", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, Statistics::class.java)
            startActivity(intent)
        }

        navTasks.setOnClickListener {
            val intent = Intent(this, task::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            finish()
        }

        navFeeling.setOnClickListener {
            // Already on feeling page
        }

        navHabits.setOnClickListener {
            val intent = Intent(this, habbit::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            finish()
        }

        navSettings.setOnClickListener {
            val intent = Intent(this, settings::class.java)
            startActivity(intent)
        }
    }

    private fun selectMood(mood: String) {
        // Clear previous selection
        clearMoodSelection()

        selectedMood = mood
        selectedMoodValue = moodMap[mood]?.second ?: 0

        // Highlight selected mood
        when (mood) {
            "excellent" -> moodExcellent.isSelected = true
            "good" -> moodGood.isSelected = true
            "okay" -> moodOkay.isSelected = true
            "bad" -> moodBad.isSelected = true
            "terrible" -> moodTerrible.isSelected = true
        }

        android.util.Log.d("FeelingActivity", "Selected mood: $mood (value: $selectedMoodValue)")
    }

    private fun clearMoodSelection() {
        moodExcellent.isSelected = false
        moodGood.isSelected = false
        moodOkay.isSelected = false
        moodBad.isSelected = false
        moodTerrible.isSelected = false
    }

    private fun saveMood() {
        if (selectedMood.isEmpty()) {
            Toast.makeText(this, "Please select your mood first", Toast.LENGTH_SHORT).show()
            return
        }

        val today = getCurrentDateString()
        val notes = etNotes.text.toString().trim()
        val timestamp = System.currentTimeMillis()

        val moodEntry = MoodEntry(today, selectedMood, selectedMoodValue, notes, timestamp)

        // Save to Room Database
        saveMoodEntry(moodEntry)
    }

    private fun saveMoodEntry(moodEntry: MoodEntry) {
        lifecycleScope.launch {
            try {
                val moodEntryEntity = MoodEntryEntity(
                    id = System.currentTimeMillis().toString(),
                    date = moodEntry.date,
                    mood = moodEntry.mood,
                    moodValue = moodEntry.moodValue,
                    notes = moodEntry.notes,
                    timestamp = moodEntry.timestamp
                )

                database.moodEntryDao().insertMoodEntry(moodEntryEntity)

                runOnUiThread {
                    Toast.makeText(
                        this@FeelingActivity,
                        "Your mood has been saved! 💝",
                        Toast.LENGTH_SHORT
                    ).show()

                    // Update stats after saving
                    updateStats()

                    // Navigate to Statistics page to show mood chart
                    val intent = Intent(this@FeelingActivity, Statistics::class.java)
                    intent.putExtra("show_mood_chart", true)
                    intent.putExtra("latest_mood", selectedMood)
                    intent.putExtra("latest_mood_date", getCurrentDateString())
                    startActivity(intent)
                }

                android.util.Log.d("FeelingActivity", "Saved mood entry to database: $moodEntry")
            } catch (e: Exception) {
                android.util.Log.e("FeelingActivity", "Error saving mood entry: ${e.message}")
                runOnUiThread {
                    Toast.makeText(this@FeelingActivity, "Error saving mood", Toast.LENGTH_SHORT)
                        .show()
                }
            }
        }
    }

    private fun loadTodaysMood() {
        lifecycleScope.launch {
            try {
                val today = getCurrentDateString()
                val existingMood = database.moodEntryDao().getMoodEntryByDate(today)

                runOnUiThread {
                    if (existingMood != null) {
                        selectMood(existingMood.mood)
                        etNotes.setText(existingMood.notes)
                        btnSaveMood.text = "Update Today's Mood"
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("FeelingActivity", "Error loading today's mood: ${e.message}")
            }
        }
    }

    private fun updateStats() {
        // Calculate streak
        lifecycleScope.launch {
            try {
                val streak = calculateMoodStreak()
                val averageMood = calculateWeeklyAverageMood()

                runOnUiThread {
                    tvStreakCount.text = streak.toString()
                    tvAverageMood.text = getEmojiForMoodValue(averageMood)
                }
            } catch (e: Exception) {
                android.util.Log.e("FeelingActivity", "Error updating stats: ${e.message}")
                runOnUiThread {
                    tvStreakCount.text = "0"
                    tvAverageMood.text = "😐"
                }
            }
        }
    }

    private suspend fun calculateMoodStreak(): Int {
        var streak = 0
        val calendar = Calendar.getInstance()

        // Check backwards from today
        for (i in 0 until 30) { // Check last 30 days
            val dateString =
                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.time)
            val moodEntry = database.moodEntryDao().getMoodEntryByDate(dateString)

            if (moodEntry != null) {
                streak++
            } else {
                break // Break streak if any day is missing
            }

            calendar.add(Calendar.DAY_OF_MONTH, -1)
        }

        return streak
    }

    private suspend fun calculateWeeklyAverageMood(): Int {
        val calendar = Calendar.getInstance()
        var totalMoodValue = 0
        var daysWithMood = 0

        // Check last 7 days
        for (i in 0 until 7) {
            val dateString =
                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.time)
            val moodEntry = database.moodEntryDao().getMoodEntryByDate(dateString)

            if (moodEntry != null && moodEntry.moodValue > 0) {
                totalMoodValue += moodEntry.moodValue
                daysWithMood++
            }

            calendar.add(Calendar.DAY_OF_MONTH, -1)
        }

        return if (daysWithMood > 0) totalMoodValue / daysWithMood else 3 // Default to neutral
    }

    private fun getEmojiForMoodValue(value: Int): String {
        return when (value) {
            5 -> "😍"
            4 -> "😊"
            3 -> "😐"
            2 -> "😞"
            1 -> "😢"
            else -> "😐"
        }
    }

    private fun setCurrentDate() {
        try {
            val calendar = Calendar.getInstance()
            val today = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault()).format(calendar.time)

            android.util.Log.d("FeelingActivity", "Setting current date: $today")
            tvCurrentDate.text = today

            // Verify the TextView was updated
            android.util.Log.d("FeelingActivity", "TextView now shows: ${tvCurrentDate.text}")

        } catch (e: Exception) {
            android.util.Log.e("FeelingActivity", "Error setting date: ${e.message}")
            // Fallback to simple date format
            val fallbackDate = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date())
            tvCurrentDate.text = fallbackDate
        }
    }

    private fun getCurrentDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }

    private fun applyTheme() {
        val isDarkMode = appSettingsPreferences.getBoolean("dark_mode_enabled", false)
        if (isDarkMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }
    }
}