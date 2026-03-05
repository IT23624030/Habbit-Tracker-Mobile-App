package com.example.lab3exam

import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.cardview.widget.CardView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.lab3exam.database.AppDatabase
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class MoodStatEntry(
    val date: String,
    val mood: String,
    val moodValue: Int,
    val notes: String,
    val emoji: String,
    val color: String
)

class Statistics : AppCompatActivity() {
    private lateinit var btnBack: ImageButton
    private lateinit var tvCurrentDate: TextView
    private lateinit var tvStreakCount: TextView
    private lateinit var tvAverageMood: TextView
    private lateinit var tvAverageMoodEmoji: TextView
    private lateinit var tvInspirationQuote: TextView
    private lateinit var tvNoMoodData: TextView
    
    private lateinit var recyclerRecentMoods: RecyclerView
    
    // Navigation views
    private lateinit var navStatistics: LinearLayout
    private lateinit var navTasks: LinearLayout
    private lateinit var navFeeling: LinearLayout
    private lateinit var navHabits: LinearLayout
    private lateinit var navSettings: LinearLayout
    
    private lateinit var database: AppDatabase
    private lateinit var moodAdapter: MoodHistoryAdapter
    private lateinit var appSettingsPreferences: SharedPreferences

    // Mood mapping
    private val moodMap = mapOf(
        "excellent" to Triple("😍", 5, "#FF6B6B"),
        "good" to Triple("😊", 4, "#4ECDC4"),
        "okay" to Triple("😐", 3, "#FFE66D"),
        "bad" to Triple("😞", 2, "#FF8B94"),
        "terrible" to Triple("😢", 1, "#A8E6CF")
    )
    
    private val inspirationalQuotes = listOf(
        "Every day is a new opportunity to feel amazing! ✨",
        "Your mood is like weather - it's always changing! 🌈",
        "Small steps every day lead to big feelings! 🌟",
        "You're doing great at tracking your emotions! 💪",
        "Remember: this too shall pass, both good and bad! 🌸",
        "Your emotional journey is unique and beautiful! 🦋",
        "Celebrate the small wins in your mood journey! 🎉"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        // Initialize app settings SharedPreferences and apply theme before calling super.onCreate()
        appSettingsPreferences = getSharedPreferences("AppSettings", MODE_PRIVATE)
        applyTheme()
        
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_statistics)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        
        // Initialize Room Database
        database = AppDatabase.getDatabase(this)

        initializeViews()
        setupClickListeners()
        loadMoodData()
        updateStats()
        showRandomQuote()
        createSimpleChartVisualization()
        
        // Handle intent data from FeelingActivity
        handleIntentData()
    }

    override fun onResume() {
        super.onResume()
        // Refresh all data when returning to statistics page
        refreshStatisticsPage()
    }
    
    private fun initializeViews() {
        btnBack = findViewById(R.id.btnBack)
        tvCurrentDate = findViewById(R.id.tvCurrentDate)
        tvStreakCount = findViewById(R.id.tvStreakCount)
        tvAverageMood = findViewById(R.id.tvAverageMood)
        tvAverageMoodEmoji = findViewById(R.id.tvAverageMoodEmoji)
        tvInspirationQuote = findViewById(R.id.tvInspirationQuote)
        tvNoMoodData = findViewById(R.id.tvNoMoodData)
        
        recyclerRecentMoods = findViewById(R.id.recyclerRecentMoods)
        
        // Navigation views
        navStatistics = findViewById(R.id.navStatistics)
        navTasks = findViewById(R.id.navTasks)
        navFeeling = findViewById(R.id.navFeeling)
        navHabits = findViewById(R.id.navHabits)
        navSettings = findViewById(R.id.navSettings)
        
        // Setup RecyclerView
        moodAdapter = MoodHistoryAdapter()
        recyclerRecentMoods.layoutManager = LinearLayoutManager(this)
        recyclerRecentMoods.adapter = moodAdapter
    }
    
    private fun setupClickListeners() {
        btnBack.setOnClickListener { finish() }
        
        // Navigation
        navStatistics.setOnClickListener {
            // Already on statistics page: trigger statistics refresh on click
            refreshStatisticsPage()
        }
        
        navTasks.setOnClickListener {
            val intent = Intent(this, task::class.java)
            startActivity(intent)
        }
        
        navFeeling.setOnClickListener {
            val intent = Intent(this, FeelingActivity::class.java)
            startActivity(intent)
        }
        
        navHabits.setOnClickListener {
            val intent = Intent(this, habbit::class.java)
            startActivity(intent)
        }
        
        navSettings.setOnClickListener {
            val intent = Intent(this, settings::class.java)
            startActivity(intent)
        }
    }
    
    private fun handleIntentData() {
        val showChart = intent.getBooleanExtra("show_mood_chart", false)
        val latestMood = intent.getStringExtra("latest_mood")
        val latestDate = intent.getStringExtra("latest_mood_date")
        val refreshStats = intent.getBooleanExtra("refresh_statistics", false)
        
        if (showChart && latestMood != null) {
            // Show a beautiful celebration message with animation
            showCelebrationMessage(latestMood)
            
            // Refresh data to show the latest entry
            refreshStatisticsPage()
        } else if (refreshStats) {
            // Just refresh the statistics page when coming from other activities
            refreshStatisticsPage()
        }
    }
    
    private fun showCelebrationMessage(mood: String) {
        val moodInfo = moodMap[mood]
        val emoji = moodInfo?.first ?: "😊"
        val moodName = mood.capitalize()

        // Create celebration overlay with beautiful gradient
        val celebrationView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            background = android.graphics.drawable.GradientDrawable().apply {
                colors = intArrayOf(
                    Color.parseColor("#80667eea"),
                    Color.parseColor("#80764ba2"),
                    Color.parseColor("#80FF6B6B")
                )
                orientation = android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM
            }
            layoutParams = android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT
            )
            elevation = 100f
            alpha = 0f
        }

        // Success emoji with multiple animations
        val successEmoji = TextView(this).apply {
            text = "🎉"
            textSize = 64f
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            scaleX = 0f
            scaleY = 0f
            elevation = 10f
        }

        // Add floating celebration emojis
        val celebrationEmojis = listOf("🎊", "✨", "🌟", "💫", "🎉")
        celebrationEmojis.forEachIndexed { index, celebEmoji ->
            val floatingEmoji = TextView(this).apply {
                text = celebEmoji
                textSize = 32f
                textAlignment = View.TEXT_ALIGNMENT_CENTER
                alpha = 0f
                elevation = 15f
            }
            celebrationView.addView(floatingEmoji)

            // Animate floating emojis
            floatingEmoji.animate()
                .alpha(1f)
                .translationY(-100f - (index * 20f))
                .translationX((Math.random() * 200 - 100).toFloat())
                .rotation(360f * (index + 1))
                .setStartDelay((index * 100 + 600).toLong())
                .setDuration(2000)
                .setInterpolator(android.view.animation.DecelerateInterpolator())
                .start()
        }

        // Success message with gradient text effect
        val successMessage = TextView(this).apply {
            text = "🌟 Mood Statistics Generated! 🌟"
            textSize = 24f
            setTextColor(Color.WHITE)
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(32, 16, 32, 8)
            alpha = 0f
            elevation = 10f

            // Add text shadow for depth
            setShadowLayer(8f, 0f, 4f, Color.parseColor("#40000000"))
        }

        // Mood feedback with emoji animation
        val moodFeedback = TextView(this).apply {
            text = "$emoji Your $moodName mood is now visualized beautifully!"
            textSize = 18f
            setTextColor(Color.parseColor("#E8E8E8"))
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            setPadding(32, 8, 32, 32)
            alpha = 0f
            elevation = 10f
        }

        // Progress bar animation
        val progressBar = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(200, 4)
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = 2f
                colors = intArrayOf(
                    Color.parseColor("#FF6B6B"),
                    Color.parseColor("#4ECDC4"),
                    Color.parseColor("#FFE66D")
                )
                orientation = android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT
            }
            scaleX = 0f
            elevation = 5f
        }

        celebrationView.addView(successEmoji)
        celebrationView.addView(successMessage)
        celebrationView.addView(moodFeedback)
        celebrationView.addView(progressBar)
        
        // Add to main container
        val mainContainer = findViewById<android.view.ViewGroup>(android.R.id.content)
        mainContainer.addView(celebrationView)

        // Animate celebration sequence
        celebrationView.animate()
            .alpha(1f)
            .setDuration(400)
            .start()

        // Progress bar animation
        progressBar.animate()
            .scaleX(1f)
            .setStartDelay(100)
            .setDuration(1500)
            .setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
            .start()

        successEmoji.animate()
            .scaleX(1.2f)
            .scaleY(1.2f)
            .setDuration(600)
            .setInterpolator(android.view.animation.BounceInterpolator())
            .withEndAction {
                successEmoji.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(300)
                    .start()
            }
            .start()
            
        successMessage.animate()
            .alpha(1f)
            .translationY(-20f)
            .setStartDelay(300)
            .setDuration(500)
            .start()
            
        moodFeedback.animate()
            .alpha(1f)
            .translationY(-10f)
            .setStartDelay(500)
            .setDuration(500)
            .start()

        // Auto dismiss after 3 seconds
        celebrationView.postDelayed({
            celebrationView.animate()
                .alpha(0f)
                .setDuration(500)
                .withEndAction {
                    mainContainer.removeView(celebrationView)
                }
                .start()
        }, 3000)
        
        // Allow tap to dismiss
        celebrationView.setOnClickListener {
            celebrationView.animate()
                .alpha(0f)
                .setDuration(300)
                .withEndAction {
                    mainContainer.removeView(celebrationView)
                }
                .start()
        }
    }
    
    private fun loadMoodData() {
        lifecycleScope.launch {
            try {
                val moodEntries = getMoodEntriesFromDatabase()
                
                runOnUiThread {
                    if (moodEntries.isEmpty()) {
                        tvNoMoodData.visibility = View.VISIBLE
                        recyclerRecentMoods.visibility = View.GONE
                    } else {
                        tvNoMoodData.visibility = View.GONE
                        recyclerRecentMoods.visibility = View.VISIBLE
                        moodAdapter.updateMoods(moodEntries.take(5)) // Show only recent 5 entries
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("Statistics", "Error loading mood data: ${e.message}")
                runOnUiThread {
                    tvNoMoodData.visibility = View.VISIBLE
                    recyclerRecentMoods.visibility = View.GONE
                }
            }
        }
    }

    private fun refreshStatisticsPage() {
        // Clear previous chart data
        clearPreviousVisualization()

        // Reload all data with animations
        loadMoodData()
        updateStats()
        showRandomQuote()
        createSimpleChartVisualization()

        // Show refresh feedback
        showRefreshFeedback()
    }

    private fun clearPreviousVisualization() {
        val moodChart = findViewById<LinearLayout>(R.id.moodChart)
        val moodPieChart = findViewById<LinearLayout>(R.id.moodPieChart)

        // Clear with fade out animation
        moodChart.animate()
            .alpha(0f)
            .setDuration(200)
            .withEndAction {
                moodChart.removeAllViews()
                moodChart.alpha = 1f
            }
            .start()

        moodPieChart.animate()
            .alpha(0f)
            .setDuration(200)
            .withEndAction {
                moodPieChart.removeAllViews()
                moodPieChart.alpha = 1f
            }
            .start()
    }

    private fun showRefreshFeedback() {
        // Create a subtle refresh indicator
        val refreshIndicator = TextView(this).apply {
            text = "📊 Statistics Updated!"
            textSize = 14f
            setTextColor(Color.WHITE)
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = 24f
                setColor(Color.parseColor("#4CAF50"))
            }
            setPadding(24, 12, 24, 12)
            alpha = 0f
            elevation = 8f
        }

        // Add to top of the page temporarily
        val mainContainer = findViewById<android.view.ViewGroup>(android.R.id.content)
        val layoutParams = android.widget.FrameLayout.LayoutParams(
            android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
            android.widget.FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = android.view.Gravity.TOP or android.view.Gravity.CENTER_HORIZONTAL
            topMargin = 100
        }

        refreshIndicator.layoutParams = layoutParams
        mainContainer.addView(refreshIndicator)

        // Animate in and out
        refreshIndicator.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(300)
            .withEndAction {
                refreshIndicator.postDelayed({
                    refreshIndicator.animate()
                        .alpha(0f)
                        .translationY(-50f)
                        .setDuration(300)
                        .withEndAction {
                            mainContainer.removeView(refreshIndicator)
                        }
                        .start()
                }, 1500)
            }
            .start()
    }
    
    private fun updateStats() {
        // Update current date
        val dateFormat = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault())
        tvCurrentDate.text = dateFormat.format(Date())
        
        // Calculate and update streak and average mood using Room database
        lifecycleScope.launch {
            try {
                val streak = calculateMoodStreak()
                val averageMoodValue = calculateWeeklyAverageMood()
                val averageMoodName = getMoodNameFromValue(averageMoodValue)
                val averageMoodEmoji = getMoodEmojiFromValue(averageMoodValue)
                
                runOnUiThread {
                    tvStreakCount.text = streak.toString()
                    tvAverageMood.text = averageMoodName
                    tvAverageMoodEmoji.text = averageMoodEmoji
                }
            } catch (e: Exception) {
                android.util.Log.e("Statistics", "Error updating stats: ${e.message}")
                runOnUiThread {
                    tvStreakCount.text = "0"
                    tvAverageMood.text = "Neutral"
                    tvAverageMoodEmoji.text = "😐"
                }
            }
        }
    }

    private fun createSimpleChartVisualization() {
        // Create simple visual representations of mood data using TextViews and progress indicators
        createMoodTrendVisualization()
        createMoodDistributionVisualization()
    }

    private fun createMoodTrendVisualization() {
        val moodChart = findViewById<LinearLayout>(R.id.moodChart)
        moodChart.removeAllViews()

        lifecycleScope.launch {
            try {
                val last7Days = getLast7DaysMoodData()
                val maxHeight = 200

                runOnUiThread {
                    last7Days.forEachIndexed { index, (date, moodValue) ->
                        val dayContainer = LinearLayout(this@Statistics).apply {
                            orientation = LinearLayout.VERTICAL
                            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                            gravity = android.view.Gravity.CENTER
                            setPadding(4, 8, 4, 8)

                            // Add smooth entry animation
                            alpha = 0f
                            animate()
                                .alpha(1f)
                                .setStartDelay((index * 100).toLong())
                                .setDuration(500)
                                .start()
                        }

                        // Mood bar with gradient effect
                        val moodBar = View(this@Statistics).apply {
                            val height = ((moodValue.toFloat() / 5f) * maxHeight).toInt()
                            layoutParams = LinearLayout.LayoutParams(32, maxOf(height, 20))
                            background = android.graphics.drawable.GradientDrawable().apply {
                                cornerRadius = 16f
                                val gradientColors = getMoodGradientColors(moodValue)
                                colors = gradientColors
                                orientation = android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM
                            }
                            elevation = 12f

                            // Animate bar growth with bounce effect
                            scaleY = 0f
                            animate()
                                .scaleY(1f)
                                .setStartDelay((index * 150).toLong())
                                .setDuration(800)
                                .setInterpolator(android.view.animation.BounceInterpolator())
                                .start()

                            setOnClickListener {
                                val moodName = getMoodNameFromValue(moodValue)
                                val formattedDate = SimpleDateFormat("MMM dd", Locale.getDefault()).format(
                                    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(date) ?: Date()
                                )
                                Toast.makeText(this@Statistics, "💫 $formattedDate: $moodName mood", Toast.LENGTH_SHORT).show()
                            }
                        }

                        // Date label
                        val dateLabel = TextView(this@Statistics).apply {
                            text = SimpleDateFormat("MMM\ndd", Locale.getDefault()).format(
                                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(date) ?: Date()
                            )
                            textSize = 11f
                            textAlignment = View.TEXT_ALIGNMENT_CENTER
                            setTextColor(Color.parseColor("#636E72"))
                            setPadding(0, 12, 0, 0)
                            typeface = android.graphics.Typeface.DEFAULT_BOLD
                        }

                        // Mood emoji
                        val moodEmoji = TextView(this@Statistics).apply {
                            text = getMoodEmojiFromValue(moodValue)
                            textSize = 20f
                            textAlignment = View.TEXT_ALIGNMENT_CENTER
                            setPadding(0, 8, 0, 0)
                        }

                        dayContainer.addView(moodBar)
                        dayContainer.addView(moodEmoji)
                        dayContainer.addView(dateLabel)
                        moodChart.addView(dayContainer)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("Statistics", "Error creating mood trend visualization: ${e.message}")
            }
        }
    }

    private fun createMoodDistributionVisualization() {
        val moodPieChart = findViewById<LinearLayout>(R.id.moodPieChart)
        moodPieChart.removeAllViews()

        lifecycleScope.launch {
            try {
                val moodCounts = getMoodDistribution()
                val totalEntries = moodCounts.values.sum()

                runOnUiThread {
                    if (totalEntries == 0) {
                        val noDataText = TextView(this@Statistics).apply {
                            text = "🌟 Start tracking your mood to see your distribution!"
                            textSize = 16f
                            textAlignment = View.TEXT_ALIGNMENT_CENTER
                            setTextColor(Color.parseColor("#74B9FF"))
                            setPadding(32, 32, 32, 32)
                        }
                        moodPieChart.addView(noDataText)
                        return@runOnUiThread
                    }

                    var animationDelay = 0L
                    moodCounts.forEach { (mood, count) ->
                        val percentage = (count.toFloat() / totalEntries * 100).toInt()
                        val moodInfo = moodMap[mood]

                        if (moodInfo != null && percentage > 0) {
                            val moodRow = createMoodDistributionRow(mood, count, percentage, moodInfo, animationDelay)
                            moodPieChart.addView(moodRow)
                            animationDelay += 150
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("Statistics", "Error creating mood distribution: ${e.message}")
            }
        }
    }

    private fun createMoodDistributionRow(mood: String, count: Int, percentage: Int, moodInfo: Triple<String, Int, String>, animationDelay: Long): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(16, 12, 16, 12)

            // Entry animation
            alpha = 0f
            translationX = -100f
            animate()
                .alpha(1f)
                .translationX(0f)
                .setStartDelay(animationDelay)
                .setDuration(500)
                .setInterpolator(android.view.animation.OvershootInterpolator())
                .start()

            // Mood indicator
            val moodIndicator = View(this@Statistics).apply {
                layoutParams = LinearLayout.LayoutParams(32, 32)
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.OVAL
                    setColor(Color.parseColor(moodInfo.third))
                }
                elevation = 4f
            }

            // Mood info
            val moodText = TextView(this@Statistics).apply {
                text = "${moodInfo.first} ${mood.capitalize()}"
                textSize = 17f
                setTextColor(Color.parseColor("#2D3436"))
                setPadding(20, 0, 0, 0)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }

            // Percentage text
            val percentageText = TextView(this@Statistics).apply {
                text = "$percentage%"
                textSize = 15f
                setTextColor(Color.parseColor("#636E72"))
                textAlignment = View.TEXT_ALIGNMENT_TEXT_END
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }

            addView(moodIndicator)
            addView(moodText)
            addView(percentageText)
        }
    }
    
    private suspend fun getMoodEntriesFromDatabase(): List<MoodStatEntry> {
        return try {
            val entries = database.moodEntryDao().getRecentMoodEntries(30)
            entries.map { entity ->
                val moodInfo = moodMap[entity.mood]
                MoodStatEntry(
                    date = entity.date,
                    mood = entity.mood,
                    moodValue = entity.moodValue,
                    notes = entity.notes,
                    emoji = moodInfo?.first ?: "😐",
                    color = moodInfo?.third ?: "#DDD"
                )
            }.sortedByDescending { it.date }
        } catch (e: Exception) {
            android.util.Log.e("Statistics", "Error getting mood entries from database: ${e.message}")
            emptyList()
        }
    }
    
    private suspend fun getLast7DaysMoodData(): List<Pair<String, Int>> {
        val moodData = mutableListOf<Pair<String, Int>>()
        val calendar = Calendar.getInstance()
        
        for (i in 6 downTo 0) {
            calendar.time = Date()
            calendar.add(Calendar.DAY_OF_MONTH, -i)
            val dateString = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.time)
            
            try {
                val moodEntry = database.moodEntryDao().getMoodEntryByDate(dateString)
                val moodValue = moodEntry?.moodValue ?: 3 // Default to neutral if no data
                moodData.add(Pair(dateString, moodValue))
            } catch (e: Exception) {
                moodData.add(Pair(dateString, 3)) // Default to neutral on error
            }
        }
        
        return moodData
    }
    
    private suspend fun getMoodDistribution(): Map<String, Int> {
        return try {
            val entries = database.moodEntryDao().getRecentMoodEntries(30)
            val moodCounts = mutableMapOf<String, Int>()
            
            entries.forEach { entry ->
                moodCounts[entry.mood] = moodCounts.getOrDefault(entry.mood, 0) + 1
            }
            
            moodCounts
        } catch (e: Exception) {
            android.util.Log.e("Statistics", "Error getting mood distribution: ${e.message}")
            emptyMap()
        }
    }
    
    private suspend fun calculateMoodStreak(): Int {
        var streak = 0
        val calendar = Calendar.getInstance()
        
        try {
            for (i in 0 until 30) {
                val dateString = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.time)
                val moodEntry = database.moodEntryDao().getMoodEntryByDate(dateString)
                
                if (moodEntry != null) {
                    streak++
                } else {
                    break
                }
                
                calendar.add(Calendar.DAY_OF_MONTH, -1)
            }
        } catch (e: Exception) {
            android.util.Log.e("Statistics", "Error calculating mood streak: ${e.message}")
        }
        
        return streak
    }
    
    private suspend fun calculateWeeklyAverageMood(): Int {
        val calendar = Calendar.getInstance()
        var totalMoodValue = 0
        var daysWithMood = 0
        
        try {
            for (i in 0 until 7) {
                val dateString = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.time)
                val moodEntry = database.moodEntryDao().getMoodEntryByDate(dateString)
                
                if (moodEntry != null && moodEntry.moodValue > 0) {
                    totalMoodValue += moodEntry.moodValue
                    daysWithMood++
                }
                
                calendar.add(Calendar.DAY_OF_MONTH, -1)
            }
        } catch (e: Exception) {
            android.util.Log.e("Statistics", "Error calculating weekly average: ${e.message}")
        }
        
        return if (daysWithMood > 0) totalMoodValue / daysWithMood else 3
    }
    
    private fun getMoodNameFromValue(value: Int): String {
        return when (value) {
            5 -> "Excellent"
            4 -> "Good"
            3 -> "Okay"
            2 -> "Bad"
            1 -> "Terrible"
            else -> "Neutral"
        }
    }
    
    private fun getMoodEmojiFromValue(value: Int): String {
        return when (value) {
            5 -> "😍"
            4 -> "😊"
            3 -> "😐"
            2 -> "😞"
            1 -> "😢"
            else -> "😐"
        }
    }

    private fun getMoodColorFromValue(value: Int): String {
        return when (value) {
            5 -> "#FF6B6B"
            4 -> "#4ECDC4"
            3 -> "#FFE66D"
            2 -> "#FF8B94"
            1 -> "#A8E6CF"
            else -> "#DDD"
        }
    }

    private fun getMoodGradientColors(moodValue: Int): IntArray {
        return when (moodValue) {
            5 -> intArrayOf(Color.parseColor("#FF6B6B"), Color.parseColor("#FF8E8E"), Color.parseColor("#FFB1B1"))
            4 -> intArrayOf(Color.parseColor("#4ECDC4"), Color.parseColor("#7EDDD8"), Color.parseColor("#A8E6E1"))
            3 -> intArrayOf(Color.parseColor("#FFE66D"), Color.parseColor("#FFEB85"), Color.parseColor("#FFF29D"))
            2 -> intArrayOf(Color.parseColor("#FF8B94"), Color.parseColor("#FFA5AD"), Color.parseColor("#FFBFC6"))
            1 -> intArrayOf(Color.parseColor("#A8E6CF"), Color.parseColor("#BEEBE1"), Color.parseColor("#D4F0F3"))
            else -> intArrayOf(Color.parseColor("#DDD"), Color.parseColor("#EEE"), Color.parseColor("#FFF"))
        }
    }
    
    private fun showRandomQuote() {
        val randomQuote = inspirationalQuotes.random()
        tvInspirationQuote.text = randomQuote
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

// RecyclerView Adapter for mood history
class MoodHistoryAdapter : RecyclerView.Adapter<MoodHistoryAdapter.MoodViewHolder>() {
    private var moods = listOf<MoodStatEntry>()
    
    fun updateMoods(newMoods: List<MoodStatEntry>) {
        moods = newMoods
        notifyDataSetChanged()
    }
    
    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): MoodViewHolder {
        val view = android.view.LayoutInflater.from(parent.context)
            .inflate(R.layout.item_mood_entry, parent, false)
        return MoodViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: MoodViewHolder, position: Int) {
        holder.bind(moods[position])
    }
    
    override fun getItemCount() = moods.size
    
    class MoodViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvMoodEmoji: TextView = itemView.findViewById(R.id.tvMoodEmoji)
        private val tvMoodName: TextView = itemView.findViewById(R.id.tvMoodName)
        private val tvMoodDate: TextView = itemView.findViewById(R.id.tvMoodDate)
        private val tvMoodNotes: TextView = itemView.findViewById(R.id.tvMoodNotes)
        private val moodEmojiContainer: LinearLayout = itemView.findViewById(R.id.moodEmojiContainer)
        
        fun bind(mood: MoodStatEntry) {
            tvMoodEmoji.text = mood.emoji
            tvMoodName.text = mood.mood.capitalize()
            
            // Format date
            val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val outputFormat = SimpleDateFormat("MMM dd", Locale.getDefault())
            val date = inputFormat.parse(mood.date)
            tvMoodDate.text = if (date != null) {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                if (mood.date == today) "Today" else outputFormat.format(date)
            } else mood.date
            
            // Show notes if available
            if (mood.notes.isNotEmpty()) {
                tvMoodNotes.text = mood.notes
                tvMoodNotes.visibility = View.VISIBLE
            } else {
                tvMoodNotes.visibility = View.GONE
            }
            
            // Set emoji container color
            moodEmojiContainer.backgroundTintList = 
                android.content.res.ColorStateList.valueOf(Color.parseColor(mood.color + "33")) // 20% opacity
        }
    }
}