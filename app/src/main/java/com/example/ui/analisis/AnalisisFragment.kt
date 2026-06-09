package com.example.ui.analisis

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.R
import com.example.data.AppDatabase
import com.example.data.GradingRecord
import com.example.databinding.FragmentAnalisisBinding
import com.example.databinding.ItemSubjectStatRowBinding
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AnalisisFragment : Fragment() {

    private var _binding: FragmentAnalisisBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAnalisisBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        loadStatisticsFlow()
    }

    private fun loadStatisticsFlow() {
        val database = AppDatabase.getDatabase(requireContext())
        lifecycleScope.launch {
            database.gradingDao().getAllRecords().collectLatest { list ->
                if (list.isEmpty()) {
                    showEmptyStatistics()
                } else {
                    renderStatistics(list)
                }
            }
        }
    }

    private fun showEmptyStatistics() {
        binding.tvAverageScore.text = "0.0"
        binding.tvPassPercentage.text = "0.0%"
        binding.tvMaxScore.text = "0"
        binding.tvMinScore.text = "0"
        binding.layoutSubjectsContainer.removeAllViews()
        
        // Setup empty/transparent charts
        binding.barChartScores.clear()
        binding.pieChartPass.clear()
    }

    private fun renderStatistics(records: List<GradingRecord>) {
        // 1. Calculate General Aggregates
        val avg = records.map { it.score }.average()
        val max = records.maxOf { it.score }
        val min = records.minOf { it.score }

        val passCount = records.count { it.score >= 75 }
        val passPercentage = (passCount.toFloat() / records.size) * 100f

        binding.tvAverageScore.text = String.format("%.1f", avg)
        binding.tvPassPercentage.text = String.format("%.1f%%", passPercentage)
        binding.tvMaxScore.text = max.toString()
        binding.tvMinScore.text = min.toString()

        // 2. Render Subject Statistics (Horizontal Bars)
        binding.layoutSubjectsContainer.removeAllViews()
        val subjects = records.map { it.subjectName }.distinct()
        for (subjName in subjects) {
            val subjAvg = records.filter { it.subjectName == subjName }.map { it.score }.average()
            
            // Inflate subject row using ViewBinding
            val rowBinding = ItemSubjectStatRowBinding.inflate(
                layoutInflater,
                binding.layoutSubjectsContainer,
                false
            )
            rowBinding.tvSubjectName.text = subjName
            rowBinding.progressSubjectAvg.progress = subjAvg.toInt()
            rowBinding.tvSubjectAvgText.text = String.format("%.1f", subjAvg)
            
            // Color according to performance
            if (subjAvg >= 75) {
                rowBinding.progressSubjectAvg.setIndicatorColor(resources.getColor(R.color.secondary, null))
            } else {
                rowBinding.progressSubjectAvg.setIndicatorColor(resources.getColor(R.color.primary, null))
            }

            binding.layoutSubjectsContainer.addView(rowBinding.root)
        }

        // 3. Render BarChart : Score Ranges sebaran
        setupBarChart(records)

        // 4. Render PieChart : Rasio Kelulusan
        setupPieChart(passCount, records.size - passCount)
    }

    private fun setupBarChart(records: List<GradingRecord>) {
        val barChart = binding.barChartScores
        barChart.setTouchEnabled(false) // Smooth parent scrolling
        barChart.description.isEnabled = false
        barChart.legend.textColor = Color.WHITE

        // Buckets
        // Group scores: 0-60 (Low), 61-75 (Average), 76-85 (Good), 86-100 (Excellent)
        val bucket1 = records.count { it.score <= 60 }
        val bucket2 = records.count { it.score in 61..75 }
        val bucket3 = records.count { it.score in 76..85 }
        val bucket4 = records.count { it.score in 86..100 }

        val entries = ArrayList<BarEntry>()
        entries.add(BarEntry(0f, bucket1.toFloat()))
        entries.add(BarEntry(1f, bucket2.toFloat()))
        entries.add(BarEntry(2f, bucket3.toFloat()))
        entries.add(BarEntry(3f, bucket4.toFloat()))

        val dataSet = BarDataSet(entries, "Jumlah Lembar Siswa")
        dataSet.colors = listOf(
            resources.getColor(R.color.accent_red, null),
            resources.getColor(R.color.primary, null),
            resources.getColor(R.color.primary_variant, null),
            resources.getColor(R.color.secondary, null)
        )
        dataSet.valueTextColor = Color.WHITE
        dataSet.valueTextSize = 12f

        val barData = BarData(dataSet)
        barChart.data = barData

        // Customize X Axis
        val xAxis = barChart.xAxis
        xAxis.textColor = Color.WHITE
        xAxis.setDrawGridLines(false)
        xAxis.position = com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM
        xAxis.valueFormatter = IndexAxisValueFormatter(listOf("0-60", "61-75", "76-85", "86-100"))
        xAxis.granularity = 1f

        // Customize Y Axis
        val yAxisLeft = barChart.axisLeft
        yAxisLeft.textColor = Color.WHITE
        yAxisLeft.setDrawGridLines(true)
        yAxisLeft.gridColor = Color.parseColor("#1E2849")
        yAxisLeft.granularity = 1f
        yAxisLeft.axisMinimum = 0f

        val yAxisRight = barChart.axisRight
        yAxisRight.isEnabled = false // Hide right axis

        barChart.animateY(1200)
        barChart.invalidate()
    }

    private fun setupPieChart(passCount: Int, failCount: Int) {
        val pieChart = binding.pieChartPass
        pieChart.setTouchEnabled(false) // Smooth parent scrolling
        pieChart.description.isEnabled = false
        pieChart.legend.textColor = Color.WHITE

        val entries = ArrayList<PieEntry>()
        if (passCount > 0) entries.add(PieEntry(passCount.toFloat(), "Lulus"))
        if (failCount > 0) entries.add(PieEntry(failCount.toFloat(), "Tidak Lulus"))

        val dataSet = PieDataSet(entries, "Status Kelulusan")
        dataSet.colors = listOf(
            resources.getColor(R.color.secondary, null),
            resources.getColor(R.color.accent_red, null)
        )
        dataSet.sliceSpace = 3f
        dataSet.valueTextColor = Color.BLACK
        dataSet.valueTextSize = 14f

        val pieData = PieData(dataSet)
        pieChart.data = pieData

        // Center hole styling (donut theme)
        pieChart.isDrawHoleEnabled = true
        pieChart.setHoleColor(resources.getColor(R.color.card_dark, null))
        pieChart.setTransparentCircleColor(Color.TRANSPARENT)
        pieChart.holeRadius = 60f
        pieChart.setDrawCenterText(true)
        pieChart.centerText = "KKM: 75"
        pieChart.setCenterTextColor(Color.WHITE)
        pieChart.setCenterTextSize(15f)

        pieChart.animateXY(1200, 1200)
        pieChart.invalidate()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
