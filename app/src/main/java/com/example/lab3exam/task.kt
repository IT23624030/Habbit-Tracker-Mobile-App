package com.example.lab3exam

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import androidx.lifecycle.lifecycleScope
import com.example.lab3exam.database.AppDatabase
import com.example.lab3exam.database.entities.WaterIntakeEntity
import kotlinx.coroutines.launch
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.*

data class TodayHabitReminder(
    val id: String,
    val name: String,
    val selectedDays: String,
    val selectedIcon: String,
    val isScheduledForToday: Boolean,
    val reminderTime: String = "9:00 AM"
)

class task : AppCompatActivity() {

    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var database: AppDatabase
    private lateinit var appSettingsPreferences: SharedPreferences

    // UI Elements
    private lateinit var progressBarWater: ProgressBar
    private lateinit var tvWaterProgress: TextView
    private lateinit var btnAddWater: MaterialButton
    private lateinit var btnNotificationSettings: ImageButton

    // Habit Reminders Container
    private lateinit var habitRemindersContainer: LinearLayout

    // Water glasses
    private lateinit var waterGlasses: List<ImageView>

    // Switches
    private lateinit var switchWater: Switch

    // Navigation
    private lateinit var navStatistics: LinearLayout
    private lateinit var navTasks: LinearLayout
    private lateinit var navFeeling: LinearLayout
    private lateinit var navHabits: LinearLayout
    private lateinit var navSettings: LinearLayout

    private val NOTIFICATION_PERMISSION_REQUEST_CODE = 1001
    private val CHANNEL_ID = "HABIT_REMINDERS"

    private var currentWaterCount = 0
    private val maxWaterGoal = 8

    override fun onCreate(savedInstanceState: Bundle?) {
        // Initialize app settings SharedPreferences and apply theme before calling super.onCreate()
        appSettingsPreferences = getSharedPreferences("AppSettings", MODE_PRIVATE)
        applyTheme()
        
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_task)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Initialize SharedPreferences and Room Database
        sharedPreferences = getSharedPreferences("HabitsData", MODE_PRIVATE)
        database = AppDatabase.getDatabase(this)

        // Initialize Views
        initializeViews()

        // Setup Click Listeners
        setupClickListeners()

        // Create Notification Channel
        createNotificationChannel()

        // Request notification permission for Android 13+
        requestNotificationPermission()

        // Load water progress
        loadWaterProgress()

        // Load notification settings
        loadNotificationSettings()

        // Load today's habit reminders
        loadTodaysHabitReminders()

        // Auto-schedule enabled habit reminders
        scheduleEnabledHabitReminders()
    }

    override fun onResume() {
        super.onResume()
        // Refresh today's habits when returning to the page
        loadTodaysHabitReminders()
        loadWaterProgress()
    }

    private fun initializeViews() {
        // Water tracking elements
        progressBarWater = findViewById(R.id.progressBarWater)
        tvWaterProgress = findViewById(R.id.tvWaterProgress)
        btnAddWater = findViewById(R.id.btnAddWater)

        // Action buttons
        btnNotificationSettings = findViewById(R.id.btnNotificationSettings)

        // Habit reminders container
        habitRemindersContainer = findViewById(R.id.habitRemindersContainer)

        // Water glasses
        waterGlasses = listOf(
            findViewById(R.id.glass1),
            findViewById(R.id.glass2),
            findViewById(R.id.glass3),
            findViewById(R.id.glass4),
            findViewById(R.id.glass5),
            findViewById(R.id.glass6),
            findViewById(R.id.glass7),
            findViewById(R.id.glass8)
        )

        // Notification settings switches
        switchWater = findViewById(R.id.switchWater)

        // Navigation
        navStatistics = findViewById(R.id.navStatistics)
        navTasks = findViewById(R.id.navTasks)
        navFeeling = findViewById(R.id.navFeeling)
        navHabits = findViewById(R.id.navHabits)
        navSettings = findViewById(R.id.navSettings)
    }

    private fun setupClickListeners() {
        // Add water button
        btnAddWater.setOnClickListener {
            addWaterGlass()
        }

        // Notification settings
        btnNotificationSettings.setOnClickListener {
            // Test gym alarm notification
            sendHabitReminderNotification(
                "🏋️ Gym Time!",
                "Time to hit the gym! Your workout awaits! 💪"
            )

            // Schedule a test alarm for 5 seconds from now
            scheduleImmediateTestAlarm()

            Toast.makeText(
                this,
                "🏋️ Testing gym alarm - check in 5 seconds!",
                Toast.LENGTH_SHORT
            ).show()
        }

        // Notification settings switches
        switchWater.setOnCheckedChangeListener { _, isChecked ->
            saveReminderSetting("water_reminder", isChecked)
            if (isChecked) {
                // Check permission before scheduling
                if (!checkAndRequestExactAlarmPermission()) {
                    Toast.makeText(
                        this,
                        "⚠️ Please allow exact alarms for reliable water reminders",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    // Schedule water reminders with sound
                    scheduleWaterReminders()
                }

                // Play demo sound notification for immediate feedback
                sendHabitReminderNotification(
                    "💧 Water Reminders",
                    "Hydration reminders enabled with sound every 2 hours! 🔊"
                )

                Toast.makeText(this, "💧 Water reminders enabled with sound! 🔊", Toast.LENGTH_SHORT)
                    .show()
            } else {
                Toast.makeText(this, "💧 Water reminders disabled", Toast.LENGTH_SHORT).show()
            }
        }

        // Navigation
        navStatistics.setOnClickListener {
            val intent = Intent(this, Statistics::class.java)
            intent.putExtra("refresh_statistics", true)
            startActivity(intent)
        }

        navTasks.setOnClickListener {
            // Already on tasks/reminders page
        }

        navFeeling.setOnClickListener {
            val intent = Intent(this, FeelingActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(intent)
            finish()
        }

        navHabits.setOnClickListener {
            val intent = Intent(this, habbit::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(intent)
            finish()
        }

        navSettings.setOnClickListener {
            val intent = Intent(this, settings::class.java)
            startActivity(intent)
        }
    }

    private fun addWaterGlass() {
        if (currentWaterCount < maxWaterGoal) {
            currentWaterCount++
            updateWaterDisplay()
            saveWaterProgress()

            // Show encouraging message
            val messages = arrayOf(
                "💧 Great! Keep hydrating!",
                "🌊 You're doing awesome!",
                "💪 Stay hydrated, stay healthy!",
                "✨ Excellent hydration habits!",
                "🎉 Water goal progress!"
            )
            Toast.makeText(this, messages.random(), Toast.LENGTH_SHORT).show()

            // Check if goal reached
            if (currentWaterCount >= maxWaterGoal) {
                Toast.makeText(
                    this,
                    "🏆 Congratulations! Hydration goal completed! 🎉",
                    Toast.LENGTH_LONG
                ).show()
                sendGoalCompletedNotification()
            }
        } else {
            Toast.makeText(
                this,
                "💧 Daily hydration goal already completed! Great job! 🎉",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun updateWaterDisplay() {
        // Update progress bar
        val progress = (currentWaterCount.toFloat() / maxWaterGoal * 100).toInt()
        progressBarWater.progress = progress

        // Update progress text
        tvWaterProgress.text = "$currentWaterCount/$maxWaterGoal glasses"

        // Update glass visuals
        waterGlasses.forEachIndexed { index, glass ->
            if (index < currentWaterCount) {
                glass.alpha = 1.0f
                glass.setColorFilter(ContextCompat.getColor(this, android.R.color.holo_blue_light))
            } else {
                glass.alpha = 0.3f
                glass.setColorFilter(ContextCompat.getColor(this, android.R.color.white))
            }
        }
    }

    private fun saveWaterProgress() {
        lifecycleScope.launch {
            try {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                val goalAchieved = currentWaterCount >= maxWaterGoal

                val waterIntake = WaterIntakeEntity(
                    date = today,
                    glassCount = currentWaterCount,
                    goalAchieved = goalAchieved
                )

                database.waterIntakeDao().insertWaterIntake(waterIntake)
                android.util.Log.d(
                    "WaterIntake",
                    "Saved water progress: $currentWaterCount glasses for $today"
                )
            } catch (e: Exception) {
                android.util.Log.e("WaterIntake", "Error saving water progress: ${e.message}")
            }
        }
    }

    private fun loadWaterProgress() {
        lifecycleScope.launch {
            try {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                val waterIntake = database.waterIntakeDao().getWaterIntakeByDate(today)

                runOnUiThread {
                    currentWaterCount = waterIntake?.glassCount ?: 0
                    updateWaterDisplay()
                    android.util.Log.d(
                        "WaterIntake",
                        "Loaded water progress: $currentWaterCount glasses for $today"
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("WaterIntake", "Error loading water progress: ${e.message}")
                runOnUiThread {
                    currentWaterCount = 0
                    updateWaterDisplay()
                }
            }
        }
    }

    private fun saveReminderSetting(key: String, enabled: Boolean) {
        sharedPreferences.edit()
            .putBoolean(key, enabled)
            .apply()
    }

    private fun loadNotificationSettings() {
        switchWater.isChecked = sharedPreferences.getBoolean("water_reminder", true)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Habit Reminders"
            val descriptionText = "Notifications for daily habit reminders and hydration tracking"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val soundUri: Uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .build()

            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
                setSound(soundUri, audioAttributes)
            }

            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    NOTIFICATION_PERMISSION_REQUEST_CODE
                )
            }
        }
    }

    private fun sendTestNotification() {
        if (hasNotificationPermission()) {
            val motivationalMessages = arrayOf(
                "🌟 You're doing great! Keep up the good habits!",
                "💪 Small steps lead to big changes!",
                "✨ Today is a new opportunity to grow!",
                "🎯 Focus on progress, not perfection!",
                "🌱 Your future self will thank you!"
            )

            val intent = Intent(this, task::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val pendingIntent: PendingIntent =
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)

            val builder = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("🔔 Test Reminder")
                .setContentText(motivationalMessages.random())
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)

            if (ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                with(NotificationManagerCompat.from(this)) {
                    notify(System.currentTimeMillis().toInt(), builder.build())
                }
            }

            Toast.makeText(this, "🔔 Test notification sent!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "❌ Notification permission required", Toast.LENGTH_SHORT).show()
        }
    }

    private fun scheduleHabitReminder(title: String, message: String, hour: Int, minute: Int) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Check if we can schedule exact alarms on Android 12+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            Toast.makeText(
                this,
                "⚠️ Please allow exact alarms in settings for reliable reminders",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val intent = Intent(this, HabitAlarmReceiver::class.java).apply {
            putExtra("title", title)
            putExtra("message", message)
        }
        val requestCode = (title + hour + minute).hashCode()
        val pendingIntent =
            PendingIntent.getBroadcast(
                this,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

        val calendar = Calendar.getInstance().apply {
            timeInMillis = System.currentTimeMillis()
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // If the time has already passed today, schedule for tomorrow
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_MONTH, 1)
        }

        // For testing purposes, if it's currently 2:32 AM and we're setting a gym alarm for 2:32 AM,
        // trigger it immediately
        val currentTime = Calendar.getInstance()
        val currentHour = currentTime.get(Calendar.HOUR_OF_DAY)
        val currentMinute = currentTime.get(Calendar.MINUTE)

        android.util.Log.d(
            "AlarmScheduler",
            "Current time: $currentHour:$currentMinute, Target time: $hour:$minute"
        )

        if (hour == currentHour && minute == currentMinute && title.lowercase().contains("gym")) {
            android.util.Log.d("AlarmScheduler", "Triggering gym alarm immediately - times match!")
            // Trigger the alarm immediately
            sendHabitReminderNotification(title, message)
        }

        try {
            // Use exact alarm for better reliability
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            }

            android.util.Log.d("AlarmScheduler", "Alarm scheduled for $title at ${calendar.time}")

            val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
            Toast.makeText(
                this,
                "⏰ $title reminder scheduled for ${timeFormat.format(calendar.time)}",
                Toast.LENGTH_SHORT
            ).show()
        } catch (e: SecurityException) {
            android.util.Log.e("AlarmScheduler", "Failed to schedule exact alarm: ${e.message}")
            Toast.makeText(
                this,
                "⚠️ Please allow exact alarms in settings for reliable reminders",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // New function: sends a habit reminder notification with sound
    private fun sendHabitReminderNotification(title: String, message: String) {
        if (hasNotificationPermission()) {
            val intent = Intent(this, task::class.java)
            val pendingIntent: PendingIntent =
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)

            val soundUri: Uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val builder = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(message)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setSound(soundUri)

            if (ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                with(NotificationManagerCompat.from(this)) {
                    notify(System.currentTimeMillis().toInt(), builder.build())
                }
            }
        }
    }

    private fun scheduleWaterReminders() {
        // Schedule water reminders every 2 hours from 8 AM to 8 PM
        val reminderTimes = arrayOf(8, 10, 12, 14, 16, 18, 20)
        reminderTimes.forEach { hour ->
            scheduleHabitReminder("Water Reminder", "💧 Time to drink a glass of water!", hour, 0)
        }
        Toast.makeText(this, "💧 Water reminders scheduled every 2 hours!", Toast.LENGTH_LONG).show()
    }

    private fun sendGoalCompletedNotification() {
        if (hasNotificationPermission()) {
            val intent = Intent(this, task::class.java)
            val pendingIntent: PendingIntent =
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)

            val soundUri: Uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val builder = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.star_on)
                .setContentTitle("🏆 Hydration Goal Completed!")
                .setContentText("🎉 Congratulations! You've reached your daily water intake goal!")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setSound(soundUri)

            if (ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                with(NotificationManagerCompat.from(this)) {
                    notify(999, builder.build())
                }
            }
        }
    }

    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun loadTodaysHabitReminders() {
        // Load habits from Room Database
        lifecycleScope.launch {
            try {
                val todaysHabits = getTodaysHabitsFromDatabase()

                runOnUiThread {
                    // The static reminder (Drink Water) is already in the XML layout
                    // We'll just add dynamic habits from the habit page below it

                    // Find any existing dynamic habit views and remove them
                    // Keep only the first 1 static reminder from the XML (Drink Water)
                    val staticRemindersCount = 1
                    while (habitRemindersContainer.childCount > staticRemindersCount) {
                        habitRemindersContainer.removeViewAt(staticRemindersCount)
                    }

                    // Add habits that are scheduled for today
                    todaysHabits.forEach { habit ->
                        addHabitReminderView(habit)
                    }

                    // If no custom habits for today, show a small message
                    if (todaysHabits.isEmpty()) {
                        val messageView = TextView(this@task).apply {
                            text = "💡 Add custom habits from the Habits tab to see them here"
                            textSize = 14f
                            setTextColor(android.graphics.Color.parseColor("#9CA3AF"))
                            gravity = android.view.Gravity.CENTER
                            setPadding(dpToPx(16), dpToPx(20), dpToPx(16), dpToPx(8))
                        }
                        habitRemindersContainer.addView(messageView)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e(
                    "TaskActivity",
                    "Error loading today's habits from database: ${e.message}"
                )
            }
        }
    }

    private suspend fun getTodaysHabitsFromDatabase(): List<TodayHabitReminder> {
        val todaysHabits = mutableListOf<TodayHabitReminder>()
        val today = SimpleDateFormat("EEEE", Locale.getDefault()).format(Date())

        try {
            val allHabits = database.habitDao().getHabitsForDay(today)
            android.util.Log.d(
                "TaskActivity",
                "Loading habits for today: $today, found: ${allHabits.size}"
            )

            allHabits.forEach { habitEntity ->
                // Check if habit is scheduled for today
                val isScheduledForToday = isHabitScheduledForToday(habitEntity.selectedDays, today)

                if (isScheduledForToday) {
                    val reminderTime =
                        getSpecificReminderTime(habitEntity.name, habitEntity.id.hashCode())
                    todaysHabits.add(
                        TodayHabitReminder(
                            id = habitEntity.id,
                            name = habitEntity.name,
                            selectedDays = habitEntity.selectedDays,
                            selectedIcon = habitEntity.selectedIcon,
                            isScheduledForToday = true,
                            reminderTime = reminderTime
                        )
                    )
                    android.util.Log.d("TaskActivity", "Added habit for today: ${habitEntity.name}")
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("TaskActivity", "Error getting today's habits: ${e.message}")
        }

        return todaysHabits
    }

    private fun isHabitScheduledForToday(selectedDays: String, today: String): Boolean {
        if (selectedDays.isEmpty()) return true // Default to daily

        val daysList = selectedDays.split(",").map { it.trim() }
        return daysList.contains(today) || selectedDays.contains("Daily") || selectedDays.contains("Every day")
    }

    private fun generateReminderTime(index: Int): String {
        val baseTimes = arrayOf("9:00 AM", "11:00 AM", "2:00 PM", "4:00 PM", "6:00 PM", "8:00 PM")
        return baseTimes[index % baseTimes.size]
    }

    private fun getSpecificReminderTime(habitName: String, defaultIndex: Int): String {
        // Check if it's a gym-related habit and set specific time
        if (habitName.lowercase().contains("gym") ||
            habitName.lowercase().contains("exercise") ||
            habitName.lowercase().contains("workout")
        ) {
            return "2:39 AM"
        }

        // For other habits, use the generated time
        return generateReminderTime(defaultIndex)
    }

    private fun addHabitReminderView(habit: TodayHabitReminder) {
        val habitView = createReminderView(
            habit.name,
            "⏰ Reminder at ${habit.reminderTime}",
            getIconResource(habit.selectedIcon),
            getHabitBackgroundColor(habit.id.hashCode()),
            true
        ) { isChecked ->
            saveReminderSetting("habit_${habit.id}_reminder", isChecked)
            if (isChecked) {
                // Schedule the reminder with sound at the correct time
                val reminderTimeParts = habit.reminderTime.split(":")
                val ampm = if (habit.reminderTime.contains("AM")) "AM" else "PM"
                var hour = reminderTimeParts[0].trim().toInt()
                val minute = reminderTimeParts[1].split(" ")[0].trim().toInt()
                if (ampm == "PM" && hour < 12) {
                    hour += 12
                }
                if (ampm == "AM" && hour == 12) {
                    hour = 0
                }

                // Check permission before scheduling
                if (!checkAndRequestExactAlarmPermission()) {
                    // If permission denied, still allow the toggle but show warning
                    Toast.makeText(
                        this,
                        "⚠️ Please allow exact alarms for reliable reminders",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    scheduleRepeatingHabitReminder(
                        habit.name,
                        "Time for ${habit.name}! 🎯",
                        hour,
                        minute
                    )
                }

                // Play a demo notification sound immediately for feedback
                sendHabitReminderNotification(
                    "🔔 Reminder Set",
                    "${habit.name} notification enabled with sound! 🔊"
                )

                Toast.makeText(
                    this,
                    "🔔 ${habit.name} reminder enabled with sound! 🔊",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(this, "🔔 ${habit.name} reminder disabled", Toast.LENGTH_SHORT).show()
            }
        }
        habitRemindersContainer.addView(habitView)
    }

    private fun createReminderView(
        title: String,
        subtitle: String,
        iconRes: Int,
        backgroundColor: Int,
        isEnabled: Boolean,
        onToggle: (Boolean) -> Unit
    ): LinearLayout {
        val reminderView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dpToPx(16), dpToPx(16), dpToPx(16), dpToPx(16))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dpToPx(12).toFloat()
                setColor(backgroundColor)
            }

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dpToPx(12)
            }
        }

        // Icon
        val icon = ImageView(this).apply {
            setImageResource(iconRes)
            setColorFilter(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(dpToPx(40), dpToPx(40)).apply {
                marginEnd = dpToPx(16)
            }
        }

        // Text container
        val textContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            )
        }

        val titleText = TextView(this).apply {
            text = title
            setTextColor(Color.WHITE)
            textSize = 16f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }

        val subtitleText = TextView(this).apply {
            text = subtitle
            setTextColor(Color.WHITE)
            textSize = 12f
            alpha = 0.8f
        }

        textContainer.addView(titleText)
        textContainer.addView(subtitleText)

        // Switch
        val toggle = Switch(this).apply {
            isChecked = isEnabled
            thumbTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
            trackTintList =
                android.content.res.ColorStateList.valueOf(Color.parseColor("#FFFFFF66"))
            setOnCheckedChangeListener { _, isChecked -> onToggle(isChecked) }
        }

        reminderView.addView(icon)
        reminderView.addView(textContainer)
        reminderView.addView(toggle)

        return reminderView
    }

    private fun getHabitBackgroundColor(seed: Int): Int {
        val colors = arrayOf(
            "#FF6B95", "#4ECDC4", "#45B7D1", "#96CEB4", "#FFEAA7", "#DDA0DD", "#98D8C8"
        )
        return Color.parseColor(colors[Math.abs(seed) % colors.size])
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

    private fun scheduleEnabledHabitReminders() {
        lifecycleScope.launch {
            try {
                val todaysHabits = getTodaysHabitsFromDatabase()
                for (habit in todaysHabits) {
                    val isEnabled =
                        sharedPreferences.getBoolean("habit_${habit.id}_reminder", false)
                    if (isEnabled) {
                        val reminderTimeParts = habit.reminderTime.split(":")
                        val ampm = if (habit.reminderTime.contains("AM")) "AM" else "PM"
                        var hour = reminderTimeParts[0].trim().toInt()
                        val minute = reminderTimeParts[1].split(" ")[0].trim().toInt()
                        if (ampm == "PM" && hour < 12) {
                            hour += 12
                        }
                        if (ampm == "AM" && hour == 12) {
                            hour = 0
                        }
                        scheduleRepeatingHabitReminder(
                            habit.name,
                            "Time for ${habit.name}! 🎯",
                            hour,
                            minute
                        )
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e(
                    "TaskActivity",
                    "Error scheduling enabled habit reminders: ${e.message}"
                )
            }
        }
    }

    private fun scheduleRepeatingHabitReminder(
        title: String,
        message: String,
        hour: Int,
        minute: Int
    ) {
        // Schedule the first alarm
        scheduleHabitReminder(title, message, hour, minute)

        // Also schedule for the next 7 days to ensure it repeats
        for (dayOffset in 1..7) {
            val calendar = Calendar.getInstance().apply {
                timeInMillis = System.currentTimeMillis()
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_MONTH, dayOffset)
            }

            val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(this, HabitAlarmReceiver::class.java).apply {
                putExtra("title", title)
                putExtra("message", message)
            }
            val requestCode = (title + hour + minute + dayOffset).hashCode()
            val pendingIntent = PendingIntent.getBroadcast(
                this,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        pendingIntent
                    )
                }
                android.util.Log.d(
                    "AlarmScheduler",
                    "Repeating alarm scheduled for $title on ${calendar.time}"
                )
            } catch (e: SecurityException) {
                android.util.Log.e(
                    "AlarmScheduler",
                    "Failed to schedule repeating alarm: ${e.message}"
                )
            }
        }
    }

    private fun scheduleImmediateTestAlarm() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Check permission first
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            Toast.makeText(this, "⚠️ Need exact alarm permission for testing", Toast.LENGTH_LONG)
                .show()
            return
        }

        val intent = Intent(this, HabitAlarmReceiver::class.java).apply {
            putExtra("title", "🧪 Test Alarm")
            putExtra("message", "Test alarm working! Your reminders will ring on time! 🔔")
        }
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            12345,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerTime = System.currentTimeMillis() + 5000 // 5 seconds from now

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            }
            android.util.Log.d("TestAlarm", "Immediate test alarm scheduled for 5 seconds")
        } catch (e: SecurityException) {
            android.util.Log.e("TestAlarm", "Failed to schedule immediate test alarm: ${e.message}")
            Toast.makeText(this, "❌ Failed to schedule test alarm", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            NOTIFICATION_PERMISSION_REQUEST_CODE -> {
                if ((grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED)) {
                    Toast.makeText(this, "✅ Notification permission granted!", Toast.LENGTH_SHORT)
                        .show()
                } else {
                    Toast.makeText(
                        this,
                        "❌ Notification permission denied. Reminders won't work.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun checkAndRequestExactAlarmPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                // Show a dialog to redirect user to settings
                AlertDialog.Builder(this)
                    .setTitle("Exact Alarms Permission Required")
                    .setMessage("This app needs permission to schedule exact alarms for reliable reminders. Please enable 'Alarms & reminders' in the next screen.")
                    .setPositiveButton("Open Settings") { _, _ ->
                        try {
                            val intent =
                                Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                            startActivity(intent)
                        } catch (e: Exception) {
                            // Fallback to general app settings
                            val intent =
                                Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                            val uri = Uri.fromParts("package", packageName, null)
                            intent.data = uri
                            startActivity(intent)
                        }
                    }
                    .setNegativeButton("Later") { dialog, _ ->
                        dialog.dismiss()
                        Toast.makeText(
                            this,
                            "⚠️ Reminders may not work reliably without exact alarm permission",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    .show()
                return false
            }
        }
        return true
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

class HabitAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        android.util.Log.d("HabitAlarmReceiver", "Alarm received!")

        val title = intent.getStringExtra("title") ?: "Habit Reminder"
        val message = intent.getStringExtra("message") ?: "Time for your habit!"

        android.util.Log.d("HabitAlarmReceiver", "Title: $title, Message: $message")

        // Ensure notification channel exists
        createNotificationChannel(context)

        val notificationIntent = Intent(context, task::class.java)
        val pendingIntent: PendingIntent =
            PendingIntent.getActivity(context, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE)

        val soundUri: Uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

        val notificationBuilder = NotificationCompat.Builder(context, "HABIT_REMINDERS")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 1000, 500, 1000))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(
                pendingIntent,
                true
            ) // This helps show the notification even when screen is off

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notificationId = System.currentTimeMillis().toInt()

        android.util.Log.d("HabitAlarmReceiver", "Showing notification with ID: $notificationId")
        notificationManager.notify(notificationId, notificationBuilder.build())
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Habit Reminders"
            val descriptionText = "Notifications for daily habit reminders and hydration tracking"
            val importance = NotificationManager.IMPORTANCE_HIGH // Changed to HIGH for alarms
            val soundUri: Uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_ALARM) // Changed to ALARM
                .build()

            val channel = NotificationChannel("HABIT_REMINDERS", name, importance).apply {
                description = descriptionText
                setSound(soundUri, audioAttributes)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 1000, 500, 1000)
            }

            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}