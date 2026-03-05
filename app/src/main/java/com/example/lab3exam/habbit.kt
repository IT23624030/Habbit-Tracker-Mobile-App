package com.example.lab3exam

import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import com.example.lab3exam.database.AppDatabase
import com.example.lab3exam.database.entities.HabitEntity
import com.example.lab3exam.database.entities.HabitCompletionEntity
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class HabitDisplay(
    val id: String,
    val name: String,
    val selectedDays: String,
    val priority: Int,
    val selectedIcon: String,
    val priorityText: String
)

class habbit : AppCompatActivity() {
    private lateinit var appSettingsPreferences: SharedPreferences
    private lateinit var database: AppDatabase
    private lateinit var fabAddHabit: FloatingActionButton

    // Stats views
    private lateinit var tvTotalHabits: TextView
    private lateinit var tvCompletedToday: TextView

    // Navigation views
    private lateinit var navStatistics: LinearLayout
    private lateinit var navTasks: LinearLayout
    private lateinit var navFeeling: LinearLayout
    private lateinit var navHabits: LinearLayout
    private lateinit var navSettings: LinearLayout

    private lateinit var emptyStateLayout: LinearLayout
    private lateinit var dynamicHabitsContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        // Initialize app settings SharedPreferences and apply theme before calling super.onCreate()
        appSettingsPreferences = getSharedPreferences("AppSettings", MODE_PRIVATE)
        applyTheme()

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_habbit)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Initialize Room Database
        database = AppDatabase.getDatabase(this)

        initializeViews()
        setupClickListeners()

        // Load and display habits using Room
        loadAndDisplayHabits()

        Log.d("HabitActivity", "=== ONCREATE COMPLETE ===")
    }

    override fun onResume() {
        super.onResume()
        Log.d("HabitActivity", "=== ON RESUME CALLED ===")

        // Reload habits when returning to this activity
        loadAndDisplayHabits()

        Log.d("HabitActivity", "=== ON RESUME COMPLETE ===")
    }

    private fun initializeViews() {
        // Stats views
        tvTotalHabits = findViewById(R.id.tvTotalHabits)
        tvCompletedToday = findViewById(R.id.tvCompletedToday)

        // Navigation views
        navStatistics = findViewById(R.id.navStatistics)
        navTasks = findViewById(R.id.navTasks)
        navFeeling = findViewById(R.id.navFeeling)
        navHabits = findViewById(R.id.navHabits)
        navSettings = findViewById(R.id.navSettings)

        emptyStateLayout = findViewById(R.id.emptyStateLayout)
        dynamicHabitsContainer = findViewById(R.id.dynamicHabitsContainer)
        fabAddHabit = findViewById(R.id.fabAddHabit)
    }

    private fun setupClickListeners() {
        // Navigation
        navStatistics.setOnClickListener {
            val intent = Intent(this, Statistics::class.java)
            intent.putExtra("refresh_statistics", true)
            startActivity(intent)
        }

        navTasks.setOnClickListener {
            val intent = Intent(this, task::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(intent)
            finish()
        }

        navFeeling.setOnClickListener {
            val intent = Intent(this, FeelingActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(intent)
            finish()
        }

        navHabits.setOnClickListener {
            // Already on habits page
        }

        navSettings.setOnClickListener {
            val intent = Intent(this, settings::class.java)
            startActivity(intent)
        }

        fabAddHabit.setOnClickListener {
            val intent = Intent(this, habitform::class.java)
            startActivity(intent)
        }

        // Long-press FAB button to clear all habits with confirmation
        fabAddHabit.setOnLongClickListener {
            android.app.AlertDialog.Builder(this)
                .setTitle("Clear All Habits")
                .setMessage("Are you sure you want to delete ALL your habits? This cannot be undone.")
                .setPositiveButton("Yes") { dialog, _ ->
                    clearAllHabitData()
                    Toast.makeText(this, "All habits cleared!", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                }
                .setNegativeButton("Cancel") { dialog, _ ->
                    dialog.dismiss()
                }
                .show()
            true
        }
    }

    private fun loadAndDisplayHabits() {
        lifecycleScope.launch {
            try {
                val habits = database.habitDao().getAllHabits()
                habits.collect { habitList ->
                    displayHabitsInCards(habitList)
                    updateStats(habitList)
                }
            } catch (e: Exception) {
                Log.e("HabitActivity", "Error loading habits: ${e.message}")
                showEmptyState()
            }
        }
    }

    private fun showEmptyState() {
        Log.d("HabitDisplay", "=== SHOWING EMPTY STATE ===")

        // Show empty state layout
        emptyStateLayout.visibility = View.VISIBLE

        // Clear and hide dynamic habits container
        clearDynamicCards()
        dynamicHabitsContainer.visibility = View.GONE

        Log.d("HabitDisplay", "Empty state configured properly - no habits exist")
    }

    private fun hideEmptyState() {
        Log.d("HabitDisplay", "Hiding empty state")

        // Hide empty state layout
        emptyStateLayout.visibility = View.GONE

        // Make sure dynamic habits container is visible
        dynamicHabitsContainer.visibility = View.VISIBLE

        // Ensure main habit card container is visible (the parent of all habit cards)
        val habitsContainer = findViewById<LinearLayout>(R.id.habitsContainer)
        habitsContainer.visibility = View.VISIBLE

        Log.d("HabitDisplay", "Empty state hidden, habit containers made visible")
    }

    private fun displayHabitsInCards(habitEntities: List<HabitEntity>) {
        Log.d("HabitDisplay", "=== DISPLAY HABITS IN CARDS ===")
        Log.d("HabitDisplay", "Total habits to display: ${habitEntities.size}")

        // Clear all dynamic cards first
        clearDynamicCards()

        if (habitEntities.isEmpty()) {
            Log.d("HabitDisplay", "No habits - showing empty state")
            showEmptyState()
            return
        }

        // Convert entities to display objects
        val validHabits = habitEntities.map { entity ->
            HabitDisplay(
                id = entity.id,
                name = entity.name,
                selectedDays = entity.selectedDays,
                priority = entity.priority,
                selectedIcon = entity.selectedIcon,
                priorityText = entity.priorityText
            )
        }

        Log.d("HabitDisplay", "Total valid habits to display: ${validHabits.size}")

        // Hide the empty state
        hideEmptyState()

        val habitsContainer = findViewById<LinearLayout>(R.id.habitsContainer)
        habitsContainer.visibility = View.VISIBLE

        // Show the dynamic habits container (for all habits)
        dynamicHabitsContainer.visibility = View.VISIBLE

        // Add all valid habits to dynamic container as cards
        for (i in validHabits.indices) {
            val habitObj = validHabits[i]
            val card = createHabitCard(habitObj, i)
            dynamicHabitsContainer.addView(card)
        }

        Log.d(
            "HabitDisplay",
            "Final status - Dynamic cards count: ${dynamicHabitsContainer.childCount}"
        )
        Log.d("HabitDisplay", "=== DISPLAY COMPLETE ===")
    }

    private fun createHabitCard(habit: HabitDisplay, index: Int): CardView {
        Log.d("HabitCard", "Creating card for habit: ${habit.name} at index $index")

        // Create the main CardView
        val cardView = CardView(this)
        cardView.id = View.generateViewId()
        cardView.radius = dpToPx(16).toFloat()
        cardView.cardElevation = dpToPx(6).toFloat()

        // Set proper layout parameters
        val cardLayoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        cardLayoutParams.bottomMargin = dpToPx(16)
        cardView.layoutParams = cardLayoutParams

        // Create the main horizontal container
        val linearLayout = LinearLayout(this)
        linearLayout.orientation = LinearLayout.HORIZONTAL
        linearLayout.setPadding(dpToPx(20), dpToPx(20), dpToPx(20), dpToPx(20))
        linearLayout.gravity = android.view.Gravity.CENTER_VERTICAL

        // Create icon container
        val iconContainer = LinearLayout(this)
        val iconContainerParams = LinearLayout.LayoutParams(dpToPx(60), dpToPx(60))
        iconContainerParams.marginEnd = dpToPx(16)
        iconContainer.layoutParams = iconContainerParams
        iconContainer.gravity = android.view.Gravity.CENTER

        // Set background for icon container
        try {
            iconContainer.background = resources.getDrawable(getHabitIconBg(index), null)
        } catch (e: Exception) {
            Log.w("HabitCard", "Using default background: ${e.message}")
            iconContainer.setBackgroundColor(Color.parseColor("#4F46E5"))
        }

        // Create icon ImageView
        val iconView = ImageView(this)
        iconView.layoutParams = LinearLayout.LayoutParams(dpToPx(32), dpToPx(32))
        iconView.setImageResource(getIconResource(habit.selectedIcon))
        iconView.setColorFilter(resources.getColor(android.R.color.white, null))
        iconContainer.addView(iconView)

        // Create details container
        val detailsContainer = LinearLayout(this)
        detailsContainer.orientation = LinearLayout.VERTICAL
        detailsContainer.layoutParams = LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        )

        // Create habit name TextView
        val nameText = TextView(this)
        nameText.text = habit.name
        nameText.textSize = 18f
        nameText.setTypeface(null, android.graphics.Typeface.BOLD)
        nameText.setTextColor(Color.parseColor("#1F2937"))

        // Create frequency TextView
        val frequencyText = TextView(this)
        frequencyText.text = formatDaysText(habit.selectedDays)
        frequencyText.textSize = 14f
        frequencyText.setTextColor(Color.parseColor("#6B7280"))
        val frequencyParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        frequencyParams.topMargin = dpToPx(4)
        frequencyText.layoutParams = frequencyParams

        // Add all text views to details container
        detailsContainer.addView(nameText)
        detailsContainer.addView(frequencyText)

        // Create completion button
        val completeButton = MaterialButton(this)
        completeButton.layoutParams = LinearLayout.LayoutParams(dpToPx(48), dpToPx(48))
        completeButton.text = "✓"
        completeButton.textSize = 20f
        completeButton.setTextColor(resources.getColor(android.R.color.white, null))
        completeButton.backgroundTintList = android.content.res.ColorStateList.valueOf(
            Color.parseColor("#10B981")
        )
        completeButton.cornerRadius = dpToPx(24)
        completeButton.insetTop = 0
        completeButton.insetBottom = 0
        completeButton.minWidth = 0
        completeButton.minHeight = 0
        completeButton.strokeWidth = 0

        // Load current completion status
        lifecycleScope.launch {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val completion = database.habitCompletionDao().getHabitCompletion(habit.id, today)
            val isCompleted = completion?.isCompleted ?: false

            runOnUiThread {
                if (isCompleted) {
                    completeButton.backgroundTintList = android.content.res.ColorStateList.valueOf(
                        Color.parseColor("#10B981")
                    )
                } else {
                    completeButton.backgroundTintList = android.content.res.ColorStateList.valueOf(
                        Color.parseColor("#6B7280")
                    )
                }
            }
        }

        // Set button click listener
        completeButton.setOnClickListener {
            toggleHabitCompletion(completeButton, habit.id)
        }

        // Assemble all components
        linearLayout.addView(iconContainer)
        linearLayout.addView(detailsContainer)
        linearLayout.addView(completeButton)

        cardView.addView(linearLayout)

        // Set card click listener
        cardView.setOnClickListener {
            val intent = Intent(this, habitview::class.java)
            intent.putExtra("habit_id", habit.id)
            intent.putExtra("habit_name", habit.name)
            intent.putExtra("habit_days", habit.selectedDays)
            intent.putExtra("habit_priority", habit.priorityText)
            intent.putExtra("habit_icon", habit.selectedIcon)
            startActivity(intent)
        }

        Log.d("HabitCard", "Successfully created card for: ${habit.name}")
        return cardView
    }

    private fun getHabitIconBg(index: Int): Int {
        return when (index % 3) {
            0 -> R.drawable.habit_icon_bg
            1 -> R.drawable.habit_icon_bg2
            2 -> R.drawable.habit_icon_bg3
            else -> R.drawable.habit_icon_bg
        }
    }

    private fun toggleHabitCompletion(button: MaterialButton, habitId: String) {
        lifecycleScope.launch {
            try {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                val existingCompletion =
                    database.habitCompletionDao().getHabitCompletion(habitId, today)

                val newCompletionStatus = !(existingCompletion?.isCompleted ?: false)

                val completion = HabitCompletionEntity(
                    habitId = habitId,
                    date = today,
                    isCompleted = newCompletionStatus
                )

                database.habitCompletionDao().insertHabitCompletion(completion)

                runOnUiThread {
                    val completedColor = android.content.res.ColorStateList.valueOf(
                        Color.parseColor("#10B981")
                    )
                    val incompleteColor = android.content.res.ColorStateList.valueOf(
                        Color.parseColor("#6B7280")
                    )

                    if (newCompletionStatus) {
                        button.backgroundTintList = completedColor
                        Toast.makeText(this@habbit, "Great job! ", Toast.LENGTH_SHORT).show()
                    } else {
                        button.backgroundTintList = incompleteColor
                        Toast.makeText(
                            this@habbit,
                            "Habit marked as incomplete",
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                    button.strokeWidth = 0
                    button.strokeColor =
                        android.content.res.ColorStateList.valueOf(Color.TRANSPARENT)

                    // Update stats after change
                    loadAndDisplayHabits()
                }

            } catch (e: Exception) {
                Log.e("HabitActivity", "Error toggling habit completion: ${e.message}")
                runOnUiThread {
                    Toast.makeText(this@habbit, "Error updating habit", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun clearDynamicCards() {
        Log.d("HabitDynamic", "Clearing dynamic cards...")
        Log.d(
            "HabitDynamic",
            "Current child count before clear: ${dynamicHabitsContainer.childCount}"
        )

        dynamicHabitsContainer.removeAllViews()

        Log.d("HabitDynamic", "Child count after clear: ${dynamicHabitsContainer.childCount}")
        Log.d("HabitDynamic", "Dynamic cards cleared successfully")
    }

    private fun updateStats(habitEntities: List<HabitEntity>) {
        Log.d("HabitStats", "=== UPDATING STATS ===")
        Log.d("HabitStats", "Total habits: ${habitEntities.size}")

        lifecycleScope.launch {
            try {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                val completedToday =
                    database.habitCompletionDao().getCompletedHabitsCountForDate(today)

                runOnUiThread {
                    if (habitEntities.isEmpty()) {
                        tvTotalHabits.text = "0"
                        tvCompletedToday.text = "0"
                        Log.d("HabitStats", "Set stats to 0 - no habits")
                    } else {
                        tvTotalHabits.text = habitEntities.size.toString()
                        tvCompletedToday.text = completedToday.toString()
                        Log.d("HabitStats", "Set total habits to: ${habitEntities.size}")
                        Log.d("HabitStats", "Set completed today to: $completedToday")
                    }
                }
            } catch (e: Exception) {
                Log.e("HabitStats", "Error updating stats: ${e.message}")
                runOnUiThread {
                    tvTotalHabits.text = habitEntities.size.toString()
                    tvCompletedToday.text = "0"
                }
            }
        }

        Log.d("HabitStats", "=== STATS UPDATE COMPLETE ===")
    }

    // Function to clear all habit data (for debugging purposes)
    private fun clearAllHabitData() {
        lifecycleScope.launch {
            try {
                database.habitDao().deleteAllHabits()
                database.habitCompletionDao().deleteAllHabitCompletions()

                runOnUiThread {
                    Log.w("HabitDebug", "All habit data cleared from database")

                    // Reset UI: hide habit cards and show empty state
                    clearDynamicCards()
                    dynamicHabitsContainer.visibility = View.GONE
                    emptyStateLayout.visibility = View.VISIBLE
                    tvTotalHabits.text = "0"
                    tvCompletedToday.text = "0"

                    val habitsContainer = findViewById<LinearLayout>(R.id.habitsContainer)
                    habitsContainer.visibility = View.GONE

                    Log.w("HabitDebug", "UI reset after clearing data")
                }
            } catch (e: Exception) {
                Log.e("HabitDebug", "Error clearing habit data: ${e.message}")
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

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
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