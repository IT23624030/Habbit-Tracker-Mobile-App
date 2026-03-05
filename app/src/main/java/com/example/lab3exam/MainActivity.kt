package com.example.lab3exam

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.lab3exam.database.DataMigrationHelper
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    lateinit var button5: Button
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var migrationHelper: DataMigrationHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        // Initialize SharedPreferences and apply theme before calling super.onCreate()
        sharedPreferences = getSharedPreferences("AppSettings", MODE_PRIVATE)
        applyTheme()

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Initialize migration helper
        migrationHelper = DataMigrationHelper(this)

        // Check if data migration is needed and perform it
        checkAndPerformMigration()

        //Resource binding-create account
        button5=findViewById(R.id.button5)
        button5.setOnClickListener {
            val intent = Intent(this,task::class.java)
            startActivity(intent)
        }
    }

    private fun checkAndPerformMigration() {
        lifecycleScope.launch {
            try {
                if (migrationHelper.isMigrationNeeded()) {
                    android.util.Log.d(
                        "MainActivity",
                        "Data migration needed - starting migration..."
                    )
                    migrationHelper.migrateAllDataToRoom()
                    android.util.Log.d("MainActivity", "Data migration completed")
                } else {
                    android.util.Log.d("MainActivity", "Data migration not needed")
                }
            } catch (e: Exception) {
                android.util.Log.e("MainActivity", "Error during migration check: ${e.message}")
            }
        }
    }

    private fun applyTheme() {
        val isDarkMode = sharedPreferences.getBoolean("dark_mode_enabled", false)
        if (isDarkMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }
    }
}