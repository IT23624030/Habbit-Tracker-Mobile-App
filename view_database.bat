@echo off
echo ====================================
echo   Wellness App Database Viewer
echo ====================================
echo.

echo Step 1: Make sure your app is running on device/emulator
echo Step 2: Make sure USB debugging is enabled
echo.
pause

echo Connecting to device...
adb shell "cd /data/data/com.example.lab3exam/databases/ && ls -la"

echo.
echo Found database files above. Now opening SQLite...
echo.

echo Type these commands to explore your database:
echo   .tables                    (list all tables)
echo   .schema habits            (show habits table structure)
echo   SELECT * FROM habits;     (show all habits)
echo   SELECT * FROM mood_entries; (show all moods)
echo   SELECT * FROM habit_completions; (show completions)
echo   SELECT * FROM water_intake; (show water data)
echo   .exit                     (exit SQLite)
echo.

adb shell "cd /data/data/com.example.lab3exam/databases/ && sqlite3 wellness_database"

pause