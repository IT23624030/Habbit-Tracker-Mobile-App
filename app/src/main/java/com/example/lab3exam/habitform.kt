package com.example.lab3exam

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.lab3exam.database.AppDatabase
import com.example.lab3exam.database.entities.HabitEntity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

data class Habit(
    val id: String,
    val name: String,
    val selectedDays: String, // Changed to String for easier storage
    val priority: Int,
    val selectedIcon: String,
    val priorityText: String,
    val createdDate: String
)

class habitform : AppCompatActivity() {
    private lateinit var btnCreateHabit: MaterialButton
    private lateinit var btnBack: ImageButton
    private lateinit var etHabitName: TextInputEditText
    private lateinit var seekBarPriority: SeekBar
    private lateinit var tvPriorityLabel: TextView
    private lateinit var tvPriorityValue: TextView
    private lateinit var tvRepeatText: TextView

    // Day buttons
    private lateinit var btnMonday: TextView
    private lateinit var btnTuesday: TextView
    private lateinit var btnWednesday: TextView
    private lateinit var btnThursday: TextView
    private lateinit var btnFriday: TextView
    private lateinit var btnSaturday: TextView
    private lateinit var btnSunday: TextView

    // Icon views
    private val iconViews = mutableListOf<ImageView>()

    // Selected data
    private val selectedDays = mutableListOf<String>()
    private var selectedIconView: ImageView? = null
    private var selectedIconName = "" // No default icon selected

    private lateinit var database: AppDatabase

    // Edit mode variables
    private var isEditMode = false
    private var editHabitId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_habitform)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Initialize Room Database
        database = AppDatabase.getDatabase(this)

        // Check for edit mode
        if (intent != null && intent.hasExtra("habit_id")) {
            isEditMode = true
            editHabitId = intent.getStringExtra("habit_id")
        }

        initializeViews()
        setupClickListeners()
        if (isEditMode && editHabitId != null) {
            loadHabitForEdit(editHabitId!!)
        } else {
            setupDefaultSelections()
        }
    }

    private fun loadHabitForEdit(habitId: String) {
        lifecycleScope.launch {
            try {
                val habit = database.habitDao().getHabitById(habitId)
                if (habit != null) {
                    runOnUiThread {
                        // Fill UI
                        etHabitName.setText(habit.name)
                        seekBarPriority.progress = habit.priority
                        updatePriorityText(habit.priority)

                        // Set icon
                        selectedIconName = habit.selectedIcon
                        val iconIndex = getIconIndexByName(habit.selectedIcon)
                        if (iconIndex != -1) {
                            selectIcon(iconViews[iconIndex], habit.selectedIcon)
                        }

                        // Set days
                        selectedDays.clear()
                        val daysList = habit.selectedDays.split(",").filter { it.isNotBlank() }
                        val dayButtonsMap = mapOf(
                            "Monday" to btnMonday,
                            "Tuesday" to btnTuesday,
                            "Wednesday" to btnWednesday,
                            "Thursday" to btnThursday,
                            "Friday" to btnFriday,
                            "Saturday" to btnSaturday,
                            "Sunday" to btnSunday
                        )
                        daysList.forEach { day ->
                            val btn = dayButtonsMap[day]
                            if (btn != null) {
                                selectDay(btn, day)
                            }
                        }

                        updateRepeatText()

                        // Change button text to "Update Habit"
                        btnCreateHabit.text = "Update Habit"
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("HabitForm", "Error loading habit for edit: ${e.message}")
                runOnUiThread {
                    Toast.makeText(this@habitform, "Error loading habit", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun getIconIndexByName(iconName: String): Int {
        val iconNames = listOf(
            "iconHeart", "iconStar", "iconThumbUp", "iconBook", "iconPerson",
            "iconFace", "iconFood", "iconClock", "iconSun", "iconSettings",
            "iconTrending", "iconSpa", "iconFlag"
        )
        return iconNames.indexOf(iconName)
    }

    private fun updateHabit(habit: Habit) {
        lifecycleScope.launch {
            try {
                val habitEntity = HabitEntity(
                    id = habit.id,
                    name = habit.name,
                    selectedDays = habit.selectedDays,
                    priority = habit.priority,
                    selectedIcon = habit.selectedIcon,
                    priorityText = habit.priorityText,
                    createdDate = System.currentTimeMillis()
                )

                database.habitDao().updateHabit(habitEntity)

                runOnUiThread {
                    android.util.Log.d("HabitForm", "Updated habit: ${habit.name}")
                    Toast.makeText(
                        this@habitform,
                        "Habit '${habit.name}' updated successfully! ",
                        Toast.LENGTH_LONG
                    ).show()

                    // Add a small delay to show the toast, then navigate
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        // Return to habits page
                        val intent = Intent(this@habitform, habbit::class.java)
                        intent.flags =
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                        startActivity(intent)
                        finish()
                    }, 500) // 500ms delay
                }
            } catch (e: Exception) {
                android.util.Log.e("HabitForm", "Error updating habit: ${e.message}")
                runOnUiThread {
                    Toast.makeText(this@habitform, "Error updating habit", Toast.LENGTH_SHORT)
                        .show()
                }
            }
        }
    }

    private fun initializeViews() {
        btnCreateHabit = findViewById(R.id.btnCreateHabit)
        btnBack = findViewById(R.id.btnBack)
        etHabitName = findViewById(R.id.etHabitName)
        seekBarPriority = findViewById(R.id.seekBarPriority)
        tvPriorityLabel = findViewById(R.id.tvPriorityLabel)
        tvPriorityValue = findViewById(R.id.tvPriorityValue)
        tvRepeatText = findViewById(R.id.tvRepeatText)

        // Day buttons
        btnMonday = findViewById(R.id.btnMonday)
        btnTuesday = findViewById(R.id.btnTuesday)
        btnWednesday = findViewById(R.id.btnWednesday)
        btnThursday = findViewById(R.id.btnThursday)
        btnFriday = findViewById(R.id.btnFriday)
        btnSaturday = findViewById(R.id.btnSaturday)
        btnSunday = findViewById(R.id.btnSunday)

        // Icon views
        iconViews.add(findViewById(R.id.iconHeart))
        iconViews.add(findViewById(R.id.iconStar))
        iconViews.add(findViewById(R.id.iconThumbUp))
        iconViews.add(findViewById(R.id.iconBook))
        iconViews.add(findViewById(R.id.iconPerson))
        iconViews.add(findViewById(R.id.iconFace))
        iconViews.add(findViewById(R.id.iconFood))
        iconViews.add(findViewById(R.id.iconClock))
        iconViews.add(findViewById(R.id.iconSun))
        iconViews.add(findViewById(R.id.iconSettings))
        iconViews.add(findViewById(R.id.iconTrending))
        iconViews.add(findViewById(R.id.iconSpa))
        iconViews.add(findViewById(R.id.iconFlag))
    }

    private fun setupClickListeners() {
        // Back button
        btnBack.setOnClickListener {
            // Navigate back to habit page
            val intent = Intent(this, habbit::class.java)
            startActivity(intent)
            finish()
        }

        // Create habit button
        btnCreateHabit.setOnClickListener {
            createHabit()
        }

        // Day selection
        setupDayClickListener(btnMonday, "Monday")
        setupDayClickListener(btnTuesday, "Tuesday")
        setupDayClickListener(btnWednesday, "Wednesday")
        setupDayClickListener(btnThursday, "Thursday")
        setupDayClickListener(btnFriday, "Friday")
        setupDayClickListener(btnSaturday, "Saturday")
        setupDayClickListener(btnSunday, "Sunday")

        // Icon selection
        iconViews.forEachIndexed { index, imageView ->
            imageView.setOnClickListener {
                selectIcon(imageView, getIconName(index))
            }
        }

        // Priority seekbar
        seekBarPriority.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                updatePriorityText(progress)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    private fun setupDefaultSelections() {
        // Remove default selected days - let user select their own days
        // selectDay(btnMonday, "Monday")
        // selectDay(btnWednesday, "Wednesday")
        // selectDay(btnSaturday, "Saturday")

        // Remove default selected icon - let user select their own icon
        // selectIcon(findViewById(R.id.iconBook), "iconBook")

        // Set priority to 0 (minimum)
        seekBarPriority.progress = 0
        updatePriorityText(0)

        // Initialize repeat text
        updateRepeatText()
    }

    private fun setupDayClickListener(dayButton: TextView, dayName: String) {
        dayButton.setOnClickListener {
            if (selectedDays.contains(dayName)) {
                deselectDay(dayButton, dayName)
            } else {
                selectDay(dayButton, dayName)
            }
            updateRepeatText()
        }
    }

    private fun selectDay(dayButton: TextView, dayName: String) {
        selectedDays.add(dayName)
        dayButton.setBackgroundResource(android.R.drawable.radiobutton_off_background)
        dayButton.setTextColor(resources.getColor(android.R.color.white, null))
        dayButton.setTypeface(null, Typeface.BOLD)
        updateRepeatText()
    }

    private fun deselectDay(dayButton: TextView, dayName: String) {
        selectedDays.remove(dayName)
        dayButton.setBackgroundResource(R.drawable.download__9_)
        dayButton.setTextColor(resources.getColor(android.R.color.darker_gray, null))
        dayButton.setTypeface(null, Typeface.NORMAL)
        updateRepeatText()
    }

    private fun updateRepeatText() {
        if (selectedDays.isEmpty()) {
            tvRepeatText.text = "Repeat: Select days"
        } else {
            val shortDays = selectedDays.map { day ->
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
            tvRepeatText.text = "Repeat: " + shortDays.joinToString(", ")
        }
    }

    private fun selectIcon(iconView: ImageView, iconName: String) {
        // Deselect previous icon
        selectedIconView?.setBackgroundResource(R.drawable.download__9_)

        // Select new icon
        iconView.setBackgroundResource(android.R.drawable.radiobutton_off_background)
        selectedIconView = iconView
        selectedIconName = iconName
    }

    private fun getIconName(index: Int): String {
        val iconNames = listOf(
            "iconHeart", "iconStar", "iconThumbUp", "iconBook", "iconPerson",
            "iconFace", "iconFood", "iconClock", "iconSun", "iconSettings",
            "iconTrending", "iconSpa", "iconFlag"
        )
        return iconNames[index]
    }

    private fun updatePriorityText(progress: Int) {
        val priorityLevel = when {
            progress < 20 -> "Very Low"
            progress < 40 -> "Low"
            progress < 60 -> "Medium"
            progress < 80 -> "High"
            else -> "Very High"
        }
        tvPriorityValue.text = priorityLevel
    }

    private fun createHabit() {
        val habitName = etHabitName.text.toString().trim()

        if (habitName.isEmpty()) {
            Toast.makeText(this, "Please enter a habit name", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedDays.isEmpty()) {
            Toast.makeText(this, "Please select at least one day", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedIconName.isEmpty()) {
            Toast.makeText(this, "Please select an icon", Toast.LENGTH_SHORT).show()
            return
        }

        val priority = seekBarPriority.progress
        val priorityLevel = when {
            priority < 20 -> "Very Low"
            priority < 40 -> "Low"
            priority < 60 -> "Medium"
            priority < 80 -> "High"
            else -> "Very High"
        }

        val habitId = if (isEditMode && editHabitId != null) {
            editHabitId!!
        } else {
            System.currentTimeMillis().toString()
        }

        val habit = Habit(
            id = habitId,
            name = habitName,
            selectedDays = selectedDays.joinToString(","),
            priority = priority,
            selectedIcon = selectedIconName,
            priorityText = priorityLevel,
            createdDate = ""
        )

        if (isEditMode && editHabitId != null) {
            updateHabit(habit)
        } else {
            saveHabit(habit)
        }
    }

    private fun saveHabit(habit: Habit) {
        lifecycleScope.launch {
            try {
                val habitEntity = HabitEntity(
                    id = habit.id,
                    name = habit.name,
                    selectedDays = habit.selectedDays,
                    priority = habit.priority,
                    selectedIcon = habit.selectedIcon,
                    priorityText = habit.priorityText,
                    createdDate = System.currentTimeMillis()
                )

                database.habitDao().insertHabit(habitEntity)

                runOnUiThread {
                    // Debug logging
                    android.util.Log.d("HabitForm", "Saved habit: ${habit.name}")
                    android.util.Log.d("HabitForm", "Habit saved with icon: ${habit.selectedIcon}")

                    Toast.makeText(
                        this@habitform,
                        "Habit '${habit.name}' created successfully! ",
                        Toast.LENGTH_LONG
                    ).show()

                    // Add a small delay to show the toast, then navigate
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        // Return to habits page
                        val intent = Intent(this@habitform, habbit::class.java)
                        intent.flags =
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                        startActivity(intent)
                        finish()
                    }, 500) // 500ms delay
                }
            } catch (e: Exception) {
                android.util.Log.e("HabitForm", "Error saving habit: ${e.message}")
                runOnUiThread {
                    Toast.makeText(this@habitform, "Error creating habit", Toast.LENGTH_SHORT)
                        .show()
                }
            }
        }
    }
}