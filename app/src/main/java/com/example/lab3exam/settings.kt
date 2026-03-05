package com.example.lab3exam

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class settings : AppCompatActivity() {

    // Navigation elements
    private lateinit var btnBack: ImageButton
    private lateinit var navStatistics: LinearLayout
    private lateinit var navTasks: LinearLayout
    private lateinit var navFeeling: LinearLayout
    private lateinit var navHabits: LinearLayout
    private lateinit var navSettings: LinearLayout

    // Settings elements
    private lateinit var switchNotifications: Switch
    private lateinit var switchDarkMode: Switch
    private lateinit var settingLanguage: LinearLayout
    private lateinit var settingBackup: LinearLayout
    private lateinit var settingClearData: LinearLayout
    
    // SharedPreferences for storing settings
    private lateinit var sharedPreferences: SharedPreferences

    // Database debug helper
    private lateinit var databaseDebugHelper: DatabaseDebugHelper
    private lateinit var createTableViewer: CreateTableViewer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_settings)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Initialize SharedPreferences and Database Debug Helper
        sharedPreferences = getSharedPreferences("AppSettings", MODE_PRIVATE)
        databaseDebugHelper = DatabaseDebugHelper(this)
        createTableViewer = CreateTableViewer(this)

        initializeViews()
        setupNavigation()
        setupSettings()
        loadSettings()
    }

    private fun initializeViews() {
        // Navigation elements
        btnBack = findViewById(R.id.btnBack)
        navStatistics = findViewById(R.id.navStatistics)
        navTasks = findViewById(R.id.navTasks)
        navFeeling = findViewById(R.id.navFeeling)
        navHabits = findViewById(R.id.navHabits)
        navSettings = findViewById(R.id.navSettings)

        // Settings elements
        switchNotifications = findViewById(R.id.switchNotifications)
        switchDarkMode = findViewById(R.id.switchDarkMode)
        settingLanguage = findViewById(R.id.settingLanguage)
        settingBackup = findViewById(R.id.settingBackup)
        settingClearData = findViewById(R.id.settingClearData)
    }

    private fun setupNavigation() {
        // Back button
        btnBack.setOnClickListener {
            finish()
        }

        // Bottom navigation
        navStatistics.setOnClickListener {
            val intent = Intent(this, Statistics::class.java)
            startActivity(intent)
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
            // Already on settings page - do nothing or refresh
            Toast.makeText(this, "You're already on Settings", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupSettings() {
        // Notifications switch
        switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            sharedPreferences.edit().putBoolean("notifications_enabled", isChecked).apply()
            if (isChecked) {
                Toast.makeText(this, "Notifications enabled", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Notifications disabled", Toast.LENGTH_SHORT).show()
            }
        }

        // Dark mode switch
        switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            sharedPreferences.edit().putBoolean("dark_mode_enabled", isChecked).apply()
            applyTheme(isChecked)
            if (isChecked) {
                Toast.makeText(this, "Dark mode enabled", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Dark mode disabled", Toast.LENGTH_SHORT).show()
            }
        }

        // Language setting
        settingLanguage.setOnClickListener {
            Toast.makeText(this, "Language selection coming soon!", Toast.LENGTH_SHORT).show()
        }

        // Backup setting (repurposed as Database Viewer)
        settingBackup.setOnClickListener {
            lifecycleScope.launch {
                Toast.makeText(
                    this@settings,
                    "🗄️ Showing CREATE TABLE statements...",
                    Toast.LENGTH_LONG
                ).show()

                Log.d("SETTINGS", "User requested database contents view")

                try {
                    // Show CREATE TABLE statements that Room generates
                    createTableViewer.showCreateTableStatements()
                    createTableViewer.showEntityToSQLMapping()

                    Toast.makeText(
                        this@settings,
                        "✅ CREATE TABLE statements logged to Logcat! Filter: 'CREATE_TABLE'",
                        Toast.LENGTH_LONG
                    ).show()
                } catch (e: Exception) {
                    Toast.makeText(
                        this@settings,
                        "❌ Error viewing database: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                    Log.e("SETTINGS", "Error viewing database: ${e.message}")
                }
            }
        }

        // Clear data setting
        settingClearData.setOnClickListener {
            Toast.makeText(this, "Clear data feature coming soon!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadSettings() {
        // Load and apply saved settings
        val darkModeEnabled = sharedPreferences.getBoolean("dark_mode_enabled", false)
        val notificationsEnabled = sharedPreferences.getBoolean("notifications_enabled", true)

        // Set switch states without triggering listeners
        switchDarkMode.setOnCheckedChangeListener(null)
        switchNotifications.setOnCheckedChangeListener(null)

        switchDarkMode.isChecked = darkModeEnabled
        switchNotifications.isChecked = notificationsEnabled

        // Re-attach listeners
        setupSettings()
    }

    private fun applyTheme(isDarkMode: Boolean) {
        if (isDarkMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }
    }
}