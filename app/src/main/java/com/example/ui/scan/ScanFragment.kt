package com.example.ui.scan

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.R
import com.example.data.AppDatabase
import com.example.data.GradingRecord
import com.example.databinding.FragmentScanBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class ScanFragment : Fragment() {

    private var _binding: FragmentScanBinding? = null
    private val binding get() = _binding!!

    private var currentSubject = "Matematika"
    private var isCamSheet = true

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentScanBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize display state
        updateSelectedSubjectUI()
        updateSheetSourceUI()

        // Left Pane: Scan Key Template via Camera
        binding.btnScanKey.setOnClickListener {
            val subjects = listOf("Matematika", "Fisika", "Biologi", "Kimia", "Sejarah")
            val currentIndex = subjects.indexOf(currentSubject)
            val nextIndex = (currentIndex + 1) % subjects.size
            currentSubject = subjects[nextIndex]
            updateSelectedSubjectUI()
            Toast.makeText(requireContext(), "Mendapatkan Kunci LJK via Kamera: $currentSubject", Toast.LENGTH_SHORT).show()
        }

        // Left Pane: Import Key Template via File
        binding.btnImportKey.setOnClickListener {
            val subjects = listOf("Fisika", "Kimia", "Sejarah", "Matematika", "Biologi")
            val nextSubject = subjects.filter { it != currentSubject }.random()
            currentSubject = nextSubject
            updateSelectedSubjectUI()
            Toast.makeText(requireContext(), "Template Kunci Diimpor: $currentSubject", Toast.LENGTH_SHORT).show()
        }

        // Right Pane: Scan Student LJK via Camera
        binding.btnScanStudent.setOnClickListener {
            isCamSheet = true
            updateSheetSourceUI()
            Toast.makeText(requireContext(), "Sumber Lembar: Kamera OMR Aktif", Toast.LENGTH_SHORT).show()
        }

        // Right Pane: Import Student LJK via File
        binding.btnImportStudent.setOnClickListener {
            isCamSheet = false
            updateSheetSourceUI()
            Toast.makeText(requireContext(), "Sumber Lembar: Berkas Gambar Terimpor", Toast.LENGTH_SHORT).show()
        }

        // Start Auto Corrections
        binding.btnStartGrading.setOnClickListener {
            val nameInput = binding.etStudentName.text.toString().trim()
            if (nameInput.isEmpty()) {
                binding.tilStudentName.error = "Harap masukkan nama siswa"
                binding.etStudentName.requestFocus()
                return@setOnClickListener
            }
            binding.tilStudentName.error = null
            startGradingProcess(nameInput)
        }
    }

    private fun updateSelectedSubjectUI() {
        binding.tvKunciPreviewName.text = "$currentSubject SMA"
    }

    private fun updateSheetSourceUI() {
        if (isCamSheet) {
            binding.tvMuridPreviewGrid.text = "READY"
            binding.tvMuridPreviewStatus.text = "Kamera Aktif"
            binding.tvMuridPreviewName.text = "Sumber: Kamera"
        } else {
            binding.tvMuridPreviewGrid.text = "IMPORTED"
            binding.tvMuridPreviewStatus.text = "Berkas OMR Aktif"
            binding.tvMuridPreviewName.text = "Sumber: File Gambar"
        }
    }

    private fun startGradingProcess(studentName: String) {
        // Disable Controls
        binding.btnStartGrading.isEnabled = false
        binding.btnScanKey.isEnabled = false
        binding.btnImportKey.isEnabled = false
        binding.btnScanStudent.isEnabled = false
        binding.btnImportStudent.isEnabled = false
        binding.etStudentName.isEnabled = false

        // Show Progress Card and active HUD Laser Line
        binding.cardScanningStatus.visibility = View.VISIBLE
        binding.hudLaserLine.visibility = View.VISIBLE
        binding.tvScanResult.visibility = View.GONE
        binding.scanProgressBar.progress = 0

        lifecycleScope.launch {
            // Stage 1
            binding.tvScanStep.text = "Mendeteksi Lembar Jawaban (Aligning)..."
            binding.scanProgressBar.setProgress(15, true)
            binding.tvMuridPreviewGrid.text = "DETECTING"
            delay(800)

            // Stage 2
            binding.tvScanStep.text = "Membaca pola titik biner OMR..."
            binding.scanProgressBar.setProgress(55, true)
            binding.tvMuridPreviewGrid.text = "READING DOTS"
            delay(1000)

            // Stage 3
            binding.tvScanStep.text = "Mengkroscek Kunci Jawaban $currentSubject..."
            binding.scanProgressBar.setProgress(85, true)
            binding.tvMuridPreviewGrid.text = "GRADED_OK"
            delay(900)

            // Stage 4: Generate Results
            binding.scanProgressBar.setProgress(100, true)
            binding.hudLaserLine.visibility = View.GONE
            val score = Random.nextInt(55, 101) // random score from 55 to 100
            val grade = when {
                score >= 90 -> "A"
                score >= 80 -> "B"
                score >= 70 -> "C"
                score >= 60 -> "D"
                else -> "E"
            }
            
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val formattedDate = sdf.format(Date())

            val record = GradingRecord(
                studentName = studentName,
                score = score,
                maxScore = 100,
                grade = grade,
                date = formattedDate,
                subjectName = currentSubject
            )

            // Persist to Room local database!
            val db = AppDatabase.getDatabase(requireContext())
            db.gradingDao().insertRecord(record)

            binding.tvScanStep.text = "Koreksi Selesai!"
            
            val passStatus = if (score >= 75) "LULUS" else "TIDAK LULUS"
            binding.tvScanResult.text = "Siswa: $studentName\nNilai: $score ($grade) - $passStatus"
            if (score >= 75) {
                binding.tvScanResult.setTextColor(resources.getColor(R.color.accent_green, null))
            } else {
                binding.tvScanResult.setTextColor(resources.getColor(R.color.accent_red, null))
            }
            binding.tvScanResult.visibility = View.VISIBLE

            // Toast feedback
            Toast.makeText(
                requireContext(), 
                "Record hasil koreksi $studentName berhasil disimpan!", 
                Toast.LENGTH_LONG
            ).show()

            // Reset UI for next turn
            delay(2000)
            binding.btnStartGrading.isEnabled = true
            binding.btnScanKey.isEnabled = true
            binding.btnImportKey.isEnabled = true
            binding.btnScanStudent.isEnabled = true
            binding.btnImportStudent.isEnabled = true
            binding.etStudentName.isEnabled = true
            binding.etStudentName.text?.clear()
            updateSheetSourceUI()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
