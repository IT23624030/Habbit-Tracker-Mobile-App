package com.example.lab3exam

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.lab3exam.database.AppDatabase
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class habitview : AppCompatActivity() {
    private lateinit var imageButton6: ImageButton // Back button
    private lateinit var editButton: ImageButton // Edit button
    private lateinit var deleteButton: ImageButton // Delete button

    // UI elements to display habit data
    private lateinit var habitNameText: TextView
    private lateinit var habitRepeatText: TextView
    private lateinit var habitPriorityText: TextView
    private lateinit var habitIcon: ImageView

    // Statistics UI elements
    private lateinit var createdDateText: TextView
    private lateinit var totalRepeatText: TextView
    private lateinit var totalCompletedText: TextView

    // Week progress UI elements
    private lateinit var weekDays: List<TextView>
    private lateinit var weekIcons: List<ImageView>

    private lateinit var database: AppDatabase
    private var habitId: String? = null
    private var habitDays: String = ""
    private var habitIconName: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_habitview)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Initialize Room Database
        database = AppDatabase.getDatabase(this)

        // Initialize UI elements
        initializeViews()

        // Get habit data from intent
        getHabitDataFromIntent()

        // Setup week progress
        setupWeekProgress()

        // Update statistics
        updateStatistics()

        // Setup click listeners
        setupClickListeners()
    }

    private fun initializeViews() {
        imageButton6 = findViewById(R.id.imageButton6)
        editButton = findViewById(R.id.imageButton)
        deleteButton = findViewById(R.id.imageButton2)

        habitNameText = findViewById(R.id.habitNameDisplay)
        habitRepeatText = findViewById(R.id.textView23)
        habitPriorityText = findViewById(R.id.textView22)
        habitIcon = findViewById(R.id.imageView4)

        // Statistics elements
        createdDateText = findViewById(R.id.textView27)
        totalRepeatText = findViewById(R.id.textView_total)
        totalCompletedText = findViewById(R.id.textView28)

        // Week progress elements
        weekDays = listOf(
            findViewById(R.id.textView100), // Thu
            findViewById(R.id.textView99),  // Fri
            findViewById(R.id.textView98),  // Sat
            findViewById(R.id.textView97),  // Sun
            findViewById(R.id.textView96),  // Mon
            findViewById(R.id.textView95),  // Tue
            findViewById(R.id.textView94)   // Wed
        )

        weekIcons = listOf(
            findViewById(R.id.imageView10), // Thu
            findViewById(R.id.imageView9),  // Fri
            findViewById(R.id.imageView11), // Sat
            findViewById(R.id.imageView12), // Sun
            findViewById(R.id.imageView13), // Mon
            findViewById(R.id.imageView14), // Tue
            findViewById(R.id.imageView15)  // Wed
        )
    }

    private fun getHabitDataFromIntent() {
        habitId = intent.getStringExtra("habit_id")
        val habitName = intent.getStringExtra("habit_name")
        habitDays = intent.getStringExtra("habit_days") ?: ""
        val habitPriority = intent.getStringExtra("habit_priority")
        habitIconName = intent.getStringExtra("habit_icon") ?: ""

        // Update UI with habit data
        habitName?.let { habitNameText.text = it }
        habitDays.let {
            val formattedDays = formatDaysText(it)
            habitRepeatText.text = "Repeat: $formattedDays"
        }
        habitPriority?.let { habitPriorityText.text = "Priority: $it" }

        // Set icon
        habitIcon.setImageResource(getIconResource(habitIconName))

        // Set created date from database
        setCreatedDate()
    }

    private fun setCreatedDate() {
        habitId?.let { id ->
            lifecycleScope.launch {
                try {
                    val habit = database.habitDao().getHabitById(id)
                    habit?.let {
                        val dateFormat = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault())
                        val createdDate = dateFormat.format(Date(it.createdDate))
                        runOnUiThread {
                            createdDateText.text = createdDate
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("HabitView", "Error loading created date: ${e.message}")
                    runOnUiThread {
                        createdDateText.text = "Unknown"
                    }
                }
            }
        }
    }

    private fun updateStatistics() {
        habitId?.let { id ->
            lifecycleScope.launch {
                try {
                    val habit = database.habitDao().getHabitById(id)
                    habit?.let {
                        val habitDaysList =
                            habitDays.split(",").map { it.trim() }.filter { it.isNotEmpty() }

                        // Get start date from habit creation
                        val displayStartCalendar = Calendar.getInstance()
                        displayStartCalendar.timeInMillis = it.createdDate

                        var totalIcons = 0
                        var totalBrightIcons = 0

                        for (i in 0 until 7) {
                            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                            val fullDayFormat = SimpleDateFormat("EEEE", Locale.getDefault())

                            val dayName = fullDayFormat.format(displayStartCalendar.time)
                            val isRepeatDay =
                                habitDaysList.isEmpty() || habitDaysList.contains(dayName)

                            if (isRepeatDay) {
                                totalIcons++
                                val checkDate = dateFormat.format(displayStartCalendar.time)
                                val completion =
                                    database.habitCompletionDao().getHabitCompletion(id, checkDate)
                                if (completion?.isCompleted == true) {
                                    totalBrightIcons++
                                }
                            }
                            displayStartCalendar.add(Calendar.DAY_OF_MONTH, 1)
                        }

                        runOnUiThread {
                            totalRepeatText.text = totalIcons.toString()
                            totalCompletedText.text = totalBrightIcons.toString()
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("HabitView", "Error updating statistics: ${e.message}")
                    runOnUiThread {
                        totalRepeatText.text = "0"
                        totalCompletedText.text = "0"
                    }
                }
            }
        }
    }

    private fun setupWeekProgress() {
        habitId?.let { id ->
            lifecycleScope.launch {
                try {
                    val habit = database.habitDao().getHabitById(id)
                    habit?.let {
                        val calendar = Calendar.getInstance()
                        calendar.timeInMillis = it.createdDate
                        val habitDaysList = habitDays.split(",").map { it.trim() }

                        runOnUiThread {
                            for (i in 0 until 7) {
                                val dateFormat = SimpleDateFormat("M/dd", Locale.getDefault())
                                val shortDayFormat = SimpleDateFormat("EEE", Locale.getDefault())
                                val fullDayFormat = SimpleDateFormat("EEEE", Locale.getDefault())

                                val dayText = "${shortDayFormat.format(calendar.time)}\n${
                                    dateFormat.format(calendar.time)
                                }"
                                weekDays[i].text = dayText

                                val dayName = fullDayFormat.format(calendar.time)
                                val isRepeatDay =
                                    habitDaysList.contains(dayName) || habitDays.isEmpty()

                                if (isRepeatDay) {
                                    weekIcons[i].visibility = View.VISIBLE
                                    weekIcons[i].setImageResource(getIconResource(habitIconName))

                                    val currentDate =
                                        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(
                                            calendar.time
                                        )
                                    setupDayIconClickListener(weekIcons[i], currentDate, i)

                                    // Check completion status from database
                                    lifecycleScope.launch {
                                        try {
                                            val completion = database.habitCompletionDao()
                                                .getHabitCompletion(id, currentDate)
                                            val isCompleted = completion?.isCompleted ?: false
                                            runOnUiThread {
                                                if (isCompleted) {
                                                    weekIcons[i].alpha = 1.0f
                                                    weekIcons[i].setBackgroundResource(R.drawable.habit_icon_bg)
                                                    weekIcons[i].setColorFilter(
                                                        resources.getColor(
                                                            android.R.color.white,
                                                            null
                                                        )
                                                    )
                                                } else {
                                                    weekIcons[i].alpha = 0.2f
                                                    weekIcons[i].setBackgroundResource(android.R.color.transparent)
                                                    weekIcons[i].setColorFilter(
                                                        resources.getColor(
                                                            android.R.color.darker_gray,
                                                            null
                                                        )
                                                    )
                                                }
                                            }
                                        } catch (e: Exception) {
                                            android.util.Log.e(
                                                "HabitView",
                                                "Error checking completion: ${e.message}"
                                            )
                                        }
                                    }
                                } else {
                                    weekIcons[i].visibility = View.INVISIBLE
                                }

                                calendar.add(Calendar.DAY_OF_MONTH, 1)
                            }
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("HabitView", "Error setting up week progress: ${e.message}")
                }
            }
        }
    }

    private fun setupDayIconClickListener(icon: ImageView, date: String, dayIndex: Int) {
        icon.setOnClickListener {
            habitId?.let { id ->
                lifecycleScope.launch {
                    try {
                        val existingCompletion =
                            database.habitCompletionDao().getHabitCompletion(id, date)
                        val isCompleted = existingCompletion?.isCompleted ?: false
                        val newStatus = !isCompleted

                        val completion =
                            com.example.lab3exam.database.entities.HabitCompletionEntity(
                                habitId = id,
                                date = date,
                                isCompleted = newStatus
                            )

                        database.habitCompletionDao().insertHabitCompletion(completion)

                        runOnUiThread {
                            if (newStatus) {
                                icon.animate()
                                    .alpha(1.0f)
                                    .setDuration(220)
                                    .withStartAction {
                                        icon.setBackgroundResource(R.drawable.habit_icon_bg)
                                        icon.setColorFilter(
                                            resources.getColor(
                                                android.R.color.white,
                                                null
                                            )
                                        )
                                    }
                                    .start()
                                Toast.makeText(
                                    this@habitview,
                                    "Great job! Day completed! ",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                icon.animate()
                                    .alpha(0.2f)
                                    .setDuration(220)
                                    .withStartAction {
                                        icon.setBackgroundResource(android.R.color.transparent)
                                        icon.setColorFilter(
                                            resources.getColor(
                                                android.R.color.darker_gray,
                                                null
                                            )
                                        )
                                    }
                                    .start()
                                Toast.makeText(
                                    this@habitview,
                                    "Day marked as incomplete",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }

                            // Update statistics immediately
                            updateStatistics()
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("HabitView", "Error toggling completion: ${e.message}")
                        runOnUiThread {
                            Toast.makeText(
                                this@habitview,
                                "Error updating completion",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
        }
    }

    private fun setupClickListeners() {
        // Back button
        imageButton6.setOnClickListener {
            val intent = Intent(this, habbit::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(intent)
            finish()
        }

        // Edit button
        editButton.setOnClickListener {
            editHabit()
        }

        // Delete button
        deleteButton.setOnClickListener {
            showDeleteConfirmation()
        }
    }

    private fun editHabit() {
        // Navigate to habit form with existing data for editing
        val intent = Intent(this, habitform::class.java)
        intent.putExtra("habit_id", habitId)
        startActivity(intent)
        finish()
    }

    private fun showDeleteConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("Delete Habit")
            .setMessage("Are you sure you want to delete this habit? This will also delete all progress data.")
            .setPositiveButton("Delete") { _, _ ->
                deleteHabit()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteHabit() {
        habitId?.let { id ->
            lifecycleScope.launch {
                try {
                    // Delete from Room database
                    val habit = database.habitDao().getHabitById(id)
                    habit?.let {
                        // Delete the habit and all its completion records
                        database.habitDao().deleteHabit(it)
                        database.habitCompletionDao().deleteCompletionsForHabit(id)

                        runOnUiThread {
                            Toast.makeText(
                                this@habitview,
                                "Habit deleted successfully",
                                Toast.LENGTH_SHORT
                            ).show()

                            // Return to habits page
                            val intent = Intent(this@habitview, habbit::class.java)
                            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            startActivity(intent)
                            finish()
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("HabitView", "Error deleting habit: ${e.message}")
                    runOnUiThread {
                        Toast.makeText(this@habitview, "Error deleting habit", Toast.LENGTH_SHORT)
                            .show()
                    }
                }
            }
        }
    }

    private fun formatDaysText(days: String): String {
        if (days.isEmpty()) return "Daily"

        val daysList = days.split(",").map { it.trim() }
        val shortDays = daysList.map { day ->
            when (day) {
                "Monday" -> "Mon"
                "Tuesday" -> "Tue"
                "Wednesday" -> "Wed"
                "Thursday" -> "Thu"
                "Friday" -> "Fri"
                "Saturday" -> "Sat"
                "Sunday" -> "Sun"
                else -> day
            }
        }

        return when {
            shortDays.size == 7 -> "Daily"
            shortDays.size == 1 -> shortDays[0]
            shortDays.size <= 3 -> shortDays.joinToString(", ")
            else -> "${shortDays.size} days/week"
        }
    }

    private fun getIconResource(iconName: String): Int {
        return when (iconName) {
            "iconHeart" -> R.drawable.download__11_
            "iconStar" -> R.drawable.download__3_
            "iconThumbUp" -> R.drawable.download__1_
            "iconBook" -> R.drawable.download__4_
            "iconPerson" -> R.drawable.download__10_
            "iconFace" -> R.drawable.download__10_
            "iconFood" -> R.drawable.download__7_
            "iconClock" -> R.drawable.download__8_
            "iconSun" -> R.drawable.download__2_
            "iconSettings" -> R.drawable.download__6_
            "iconTrending" -> R.drawable.download__3_
            "iconSpa" -> R.drawable.download__4_
            "iconFlag" -> R.drawable.download__11_
            else -> R.drawable.download__3_ // default icon
        }
    }
}