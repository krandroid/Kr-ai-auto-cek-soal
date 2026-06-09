package com.example.ui.riwayat

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.R
import com.example.data.AppDatabase
import com.example.data.GradingRecord
import com.example.databinding.FragmentRiwayatBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class RiwayatFragment : Fragment() {

    private var _binding: FragmentRiwayatBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: GradingListAdapter
    private var allRecordsList = listOf<GradingRecord>()
    private var currentFilterMode = "ALL" // ALL, MATH, PHYSICS, BIOLOGY, CHEMISTRY, HISTORY, PASS
    private var currentSearchQuery = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRiwayatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        loadDatabaseFlows()
        setupListeners()
    }

    private fun setupRecyclerView() {
        adapter = GradingListAdapter(
            onDeleteClicked = { recordToDelete ->
                showDeleteSingleConfirmation(recordToDelete)
            },
            onItemClicked = { recordDetail ->
                showRecordDetailDialog(recordDetail)
            }
        )
        binding.rvHistory.adapter = adapter
    }

    private fun loadDatabaseFlows() {
        val database = AppDatabase.getDatabase(requireContext())
        lifecycleScope.launch {
            database.gradingDao().getAllRecords().collectLatest { list ->
                allRecordsList = list
                updateAggregatedStatistics()
                applyFiltersAndSearch()
            }
        }
    }

    private fun updateAggregatedStatistics() {
        val total = allRecordsList.size
        binding.tvTotalCorrections.text = "$total LJK"

        if (allRecordsList.isEmpty()) {
            binding.tvHistoryAvg.text = "0.0"
            binding.tvHistoryPassRate.text = "0%"
        } else {
            val avg = allRecordsList.map { it.score }.average()
            val passCount = allRecordsList.count { it.score >= 75 }
            val passRate = (passCount.toFloat() / total) * 100f
            
            binding.tvHistoryAvg.text = String.format("%.1f", avg)
            binding.tvHistoryPassRate.text = String.format("%.0f%%", passRate)
        }
    }

    private fun setupListeners() {
        // Search text change listener
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentSearchQuery = s?.toString()?.trim() ?: ""
                applyFiltersAndSearch()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // Filter button click listeners
        binding.chipAll.setOnClickListener {
            updateFilterStyle("ALL")
            applyFiltersAndSearch()
        }
        binding.chipMath.setOnClickListener {
            updateFilterStyle("MATH")
            applyFiltersAndSearch()
        }
        binding.chipPhysics.setOnClickListener {
            updateFilterStyle("PHYSICS")
            applyFiltersAndSearch()
        }
        binding.chipBiology.setOnClickListener {
            updateFilterStyle("BIOLOGY")
            applyFiltersAndSearch()
        }
        binding.chipChemistry.setOnClickListener {
            updateFilterStyle("CHEMISTRY")
            applyFiltersAndSearch()
        }
        binding.chipHistory.setOnClickListener {
            updateFilterStyle("HISTORY")
            applyFiltersAndSearch()
        }
        binding.chipPass.setOnClickListener {
            updateFilterStyle("PASS")
            applyFiltersAndSearch()
        }

        // Master clear history click
        binding.btnClearHistory.setOnClickListener {
            showClearAllHistoryConfirmation()
        }
    }

    private fun updateFilterStyle(mode: String) {
        currentFilterMode = mode
        val activeBg = resources.getColor(R.color.secondary, null)
        val inactiveBg = resources.getColor(R.color.card_dark, null)
        
        val activeText = resources.getColor(R.color.black, null)
        val inactiveText = resources.getColor(R.color.text_secondary, null)

        // Reset all
        binding.chipAll.setBackgroundColor(inactiveBg)
        binding.chipAll.setTextColor(inactiveText)
        binding.chipMath.setBackgroundColor(inactiveBg)
        binding.chipMath.setTextColor(inactiveText)
        binding.chipPhysics.setBackgroundColor(inactiveBg)
        binding.chipPhysics.setTextColor(inactiveText)
        binding.chipBiology.setBackgroundColor(inactiveBg)
        binding.chipBiology.setTextColor(inactiveText)
        binding.chipChemistry.setBackgroundColor(inactiveBg)
        binding.chipChemistry.setTextColor(inactiveText)
        binding.chipHistory.setBackgroundColor(inactiveBg)
        binding.chipHistory.setTextColor(inactiveText)
        binding.chipPass.setBackgroundColor(inactiveBg)
        binding.chipPass.setTextColor(inactiveText)

        // Set active
        when (mode) {
            "ALL" -> {
                binding.chipAll.setBackgroundColor(activeBg)
                binding.chipAll.setTextColor(activeText)
            }
            "MATH" -> {
                binding.chipMath.setBackgroundColor(activeBg)
                binding.chipMath.setTextColor(activeText)
            }
            "PHYSICS" -> {
                binding.chipPhysics.setBackgroundColor(activeBg)
                binding.chipPhysics.setTextColor(activeText)
            }
            "BIOLOGY" -> {
                binding.chipBiology.setBackgroundColor(activeBg)
                binding.chipBiology.setTextColor(activeText)
            }
            "CHEMISTRY" -> {
                binding.chipChemistry.setBackgroundColor(activeBg)
                binding.chipChemistry.setTextColor(activeText)
            }
            "HISTORY" -> {
                binding.chipHistory.setBackgroundColor(activeBg)
                binding.chipHistory.setTextColor(activeText)
            }
            "PASS" -> {
                binding.chipPass.setBackgroundColor(activeBg)
                binding.chipPass.setTextColor(activeText)
            }
        }
    }

    private fun applyFiltersAndSearch() {
        var filteredList = allRecordsList

        // 1. Filter by keyword searching
        if (currentSearchQuery.isNotEmpty()) {
            filteredList = filteredList.filter {
                it.studentName.contains(currentSearchQuery, ignoreCase = true) ||
                it.subjectName.contains(currentSearchQuery, ignoreCase = true) ||
                it.grade.contains(currentSearchQuery, ignoreCase = true)
            }
        }

        // 2. Filter by category modes
        filteredList = when (currentFilterMode) {
            "MATH" -> filteredList.filter { it.subjectName.equals("Matematika", ignoreCase = true) }
            "PHYSICS" -> filteredList.filter { it.subjectName.equals("Fisika", ignoreCase = true) }
            "BIOLOGY" -> filteredList.filter { it.subjectName.equals("Biologi", ignoreCase = true) }
            "CHEMISTRY" -> filteredList.filter { it.subjectName.equals("Kimia", ignoreCase = true) }
            "HISTORY" -> filteredList.filter { it.subjectName.equals("Sejarah", ignoreCase = true) }
            "PASS" -> filteredList.filter { it.score >= 75 }
            else -> filteredList // ALL
        }

        // Submit to adapter
        adapter.submitList(filteredList)

        // Show/hide empty states
        if (filteredList.isEmpty()) {
            binding.rvHistory.visibility = View.GONE
            binding.layoutEmptyState.visibility = View.VISIBLE
        } else {
            binding.rvHistory.visibility = View.VISIBLE
            binding.layoutEmptyState.visibility = View.GONE
        }
    }

    private fun showRecordDetailDialog(record: GradingRecord) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_grading_detail, null)
        val dialog = AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_NoActionBar)
            .setView(dialogView)
            .create()

        val tvDetailScore = dialogView.findViewById<android.widget.TextView>(R.id.tv_detail_score)
        val tvDetailGrade = dialogView.findViewById<android.widget.TextView>(R.id.tv_detail_grade)
        val tvDetailStatusStamp = dialogView.findViewById<android.widget.TextView>(R.id.tv_detail_status_stamp)
        val tvDetailStudentName = dialogView.findViewById<android.widget.TextView>(R.id.tv_detail_student_name)
        val tvDetailSubject = dialogView.findViewById<android.widget.TextView>(R.id.tv_detail_subject)
        val tvDetailDate = dialogView.findViewById<android.widget.TextView>(R.id.tv_detail_date)
        val btnClose = dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_close_detail)
        val rowIncorrect = dialogView.findViewById<android.widget.LinearLayout>(R.id.detail_row_incorrect)
        val tvDetailIncorrectSubtext = dialogView.findViewById<android.widget.TextView>(R.id.tv_detail_incorrect_subtext)
        val cardScoreRadial = dialogView.findViewById<com.google.android.material.card.MaterialCardView>(R.id.card_score_radial)

        // Populate values
        tvDetailScore.text = record.score.toString()
        tvDetailGrade.text = "GRADE ${record.grade.uppercase()}"
        tvDetailStudentName.text = record.studentName
        tvDetailSubject.text = record.subjectName
        tvDetailDate.text = record.date

        val isPassed = record.score >= 75
        if (isPassed) {
            tvDetailStatusStamp.text = "LULUS KKM"
            tvDetailStatusStamp.setTextColor(resources.getColor(R.color.accent_green, null))
            tvDetailStatusStamp.setBackgroundColor(Color.parseColor("#1800E5C3"))
            cardScoreRadial.strokeColor = resources.getColor(R.color.accent_green, null)
            
            // Show single error if they got <100 but still passed
            if (record.score < 100) {
                rowIncorrect.visibility = View.VISIBLE
                tvDetailIncorrectSubtext.text = "Kunci: B  |  Siswa: D"
            } else {
                rowIncorrect.visibility = View.GONE
            }
        } else {
            tvDetailStatusStamp.text = "REMEDIAL / TIDAK LULUS"
            tvDetailStatusStamp.setTextColor(resources.getColor(R.color.accent_red, null))
            tvDetailStatusStamp.setBackgroundColor(Color.parseColor("#1EFF0055"))
            cardScoreRadial.strokeColor = resources.getColor(R.color.accent_red, null)

            rowIncorrect.visibility = View.VISIBLE
            tvDetailIncorrectSubtext.text = "Kunci: B  |  Siswa: D"
        }

        // Color grade text specifically based on score
        when (record.grade.uppercase()) {
            "A", "B" -> tvDetailScore.setTextColor(resources.getColor(R.color.accent_green, null))
            "C" -> tvDetailScore.setTextColor(resources.getColor(R.color.secondary, null))
            else -> tvDetailScore.setTextColor(resources.getColor(R.color.accent_red, null))
        }

        btnClose.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showDeleteSingleConfirmation(record: GradingRecord) {
        AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Hapus Riwayat")
            .setMessage("Apakah Anda yakin ingin menghapus hasil koreksi ${record.studentName}?")
            .setPositiveButton("Ya") { _, _ ->
                lifecycleScope.launch {
                    val database = AppDatabase.getDatabase(requireContext())
                    database.gradingDao().deleteRecord(record)
                    Toast.makeText(requireContext(), "Koreksi berhasil dihapus", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showClearAllHistoryConfirmation() {
        AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Bersihkan Semua Riwayat")
            .setMessage("Tindakan ini akan menghapus semua riwayat koreksi. Apakah Anda yakin?")
            .setPositiveButton("Hapus Semua") { _, _ ->
                lifecycleScope.launch {
                    val database = AppDatabase.getDatabase(requireContext())
                    database.gradingDao().clearAll()
                    Toast.makeText(requireContext(), "Semua riwayat dibersihkan", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
