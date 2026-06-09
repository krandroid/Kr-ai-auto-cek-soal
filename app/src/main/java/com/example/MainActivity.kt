package com.example

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.databinding.ActivityMainBinding
import com.example.data.AppDatabase
import com.example.data.GradingRecord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Setup Navigation Component with Bottom Navigation
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        binding.navView.setupWithNavController(navController)

        // Prepopulate helper
        prepopulateDatabaseIfEmpty()
    }

    private fun prepopulateDatabaseIfEmpty() {
        val database = AppDatabase.getDatabase(this)
        val gradingDao = database.gradingDao()
        
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val list = gradingDao.getAllRecords().first()
                if (list.isEmpty()) {
                    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                    val sampleRecords = listOf(
                        GradingRecord(
                            studentName = "Rian Hidayat",
                            score = 92,
                            maxScore = 100,
                            grade = "A",
                            date = sdf.format(Date(System.currentTimeMillis() - 12 * 3600 * 1000)), // 12 jam yang lalu
                            subjectName = "Matematika"
                        ),
                        GradingRecord(
                            studentName = "Siti Nurhaliza",
                            score = 88,
                            maxScore = 100,
                            grade = "A",
                            date = sdf.format(Date(System.currentTimeMillis() - 24 * 3600 * 1000)), // 24 jam yang lalu
                            subjectName = "Fisika"
                        ),
                        GradingRecord(
                            studentName = "Ahmad Pratama",
                            score = 78,
                            maxScore = 100,
                            grade = "B",
                            date = sdf.format(Date(System.currentTimeMillis() - 48 * 3600 * 1000)), // 48 jam yang lalu
                            subjectName = "Biologi"
                        ),
                        GradingRecord(
                            studentName = "Dewi Lestari",
                            score = 80,
                            maxScore = 100,
                            grade = "B",
                            date = sdf.format(Date(System.currentTimeMillis() - 72 * 3600 * 1000)), // 3 hari yang lalu
                            subjectName = "Kimia"
                        ),
                        GradingRecord(
                            studentName = "Budi Hermawan",
                            score = 45,
                            maxScore = 100,
                            grade = "D",
                            date = sdf.format(Date(System.currentTimeMillis() - 96 * 3600 * 1000)), // 4 hari yang lalu
                            subjectName = "Matematika"
                        )
                    )
                    for (record in sampleRecords) {
                        gradingDao.insertRecord(record)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
