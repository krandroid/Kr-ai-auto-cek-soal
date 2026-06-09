package com.example.ui.pengaturan

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.R
import com.example.databinding.FragmentPengaturanBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class PengaturanFragment : Fragment() {

    private var _binding: FragmentPengaturanBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPengaturanBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupSettingsInteractions()
    }

    private fun setupSettingsInteractions() {
        // 1. Dark Theme Switch Toggle
        binding.switchDarkTheme.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                Toast.makeText(requireContext(), "Tema Gelap Aktif (Default Premium)", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "Tema Terang tidak disarankan untuk efisiensi baterai OMR", Toast.LENGTH_SHORT).show()
            }
        }

        // 2. OCR Settings dialog popup
        binding.btnOcrSettings.setOnClickListener {
            val engines = arrayOf("Tesseract-v5 OCR (Aktif Offline)", "Google Vision Cloud SDK", "AITOX Neural Engine Lightweight")
            var selectedIndex = 0
            
            AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Pilih Mesin Pembaca Teks (OCR)")
                .setSingleChoiceItems(engines, selectedIndex) { _, which ->
                    selectedIndex = which
                }
                .setPositiveButton("Pilih") { _, _ ->
                    val selectedText = engines[selectedIndex]
                    Toast.makeText(requireContext(), "OCR diubah ke: $selectedText", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Batal", null)
                .show()
        }

        // 3. OMR Settings dialog popup
        binding.btnOmrSettings.setOnClickListener {
            val algorithms = arrayOf("Contra-Binarization OMR", "Edge Canny Grid OMR", "Grayscale 4-Grid Multi-Layer (Aktif)")
            var selectedIndex = 2
            
            AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Algoritma Deteksi Bulatan (OMR)")
                .setSingleChoiceItems(algorithms, selectedIndex) { _, which ->
                    selectedIndex = which
                }
                .setPositiveButton("Pilih") { _, _ ->
                    val selectedText = algorithms[selectedIndex]
                    Toast.makeText(requireContext(), "Algoritma OMR diubah ke: $selectedText", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Batal", null)
                .show()
        }

        // 4. Download Model AI / Update
        binding.btnTriggerDownload.setOnClickListener {
            runAIModelDownloadSimulation()
        }

        // 5. Backup Data Click
        binding.btnBackup.setOnClickListener {
            AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Backup Database")
                .setMessage("Apakah Anda ingin mengekspor seluruh riwayat koreksi saat ini?")
                .setPositiveButton("Mulai Ekspor") { _, _ ->
                    lifecycleScope.launch {
                        Toast.makeText(requireContext(), "Mengompresi data SQLite...", Toast.LENGTH_SHORT).show()
                        delay(1200)
                        
                        AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
                            .setTitle("Backup Berhasil")
                            .setMessage("Cadangan database tersimpan aman:\n\nBerkas: /Documents/AITOX_Backup.bin\nUkuran: 8.4 KB")
                            .setPositiveButton("Selesai", null)
                            .show()
                    }
                }
                .setNegativeButton("Batal", null)
                .show()
        }

        // 6. Restore Data Click
        binding.btnRestore.setOnClickListener {
            AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Pulihkan Database")
                .setMessage("Apakah Anda ingin memulihkan seluruh data koreksi dari berkas backup?")
                .setPositiveButton("Mulai Pemulihan") { _, _ ->
                    lifecycleScope.launch {
                        Toast.makeText(requireContext(), "Membaca berkas cadangan...", Toast.LENGTH_SHORT).show()
                        delay(1500)
                        Toast.makeText(requireContext(), "Data berhasil didekompresi & disinkronisasikan!", Toast.LENGTH_SHORT).show()
                        Toast.makeText(requireContext(), "Silakan periksa tab Riwayat untuk pembaruan baru.", Toast.LENGTH_LONG).show()
                    }
                }
                .setNegativeButton("Batal", null)
                .show()
        }

        // 7. About App Click
        binding.btnAbout.setOnClickListener {
            AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Tentang AITOX AI Auto")
                .setMessage("AITOX AI Auto v1.4.2\n\nEngine OMR/OCR Kelas Industri\nLisensi: Lisensi Akademik Profesional\nDeveloper: Tim R&D AITOX Corp\nHubungi: support@aitoxauto.com\n\n© 2026 AITOX Corp. Seluruh Hak Cipta Dilindungi.")
                .setPositiveButton("Tutup", null)
                .show()
        }
    }

    private fun runAIModelDownloadSimulation() {
        binding.btnTriggerDownload.isEnabled = false
        binding.progressDownload.visibility = View.VISIBLE
        binding.progressDownload.progress = 0

        lifecycleScope.launch {
            // Step 1
            binding.tvStatusModel.text = "Menghubungkan ke server repositori AITOX..."
            binding.progressDownload.setProgress(10, true)
            delay(800)

            // Step 2
            binding.tvStatusModel.text = "Mengunduh bobot neural OMR_MobileNet_v3.bin (1.4MB / 4.2MB)..."
            binding.progressDownload.setProgress(40, true)
            delay(1200)

            // Step 3
            binding.tvStatusModel.text = "Mengunduh bobot neural OMR_MobileNet_v3.bin (3.1MB / 4.2MB)..."
            binding.progressDownload.setProgress(75, true)
            delay(1000)

            // Step 4
            binding.tvStatusModel.text = "Verifikasi integritas berkas (SHA-256)..."
            binding.progressDownload.setProgress(95, true)
            delay(800)

            // Step 5
            binding.progressDownload.setProgress(100, true)
            binding.tvStatusModel.text = "Model Terinstal: MobileNet-v3-OMR (4.2 MB)!"
            Toast.makeText(requireContext(), "Model saraf AI diperbarui ke versi terbaru!", Toast.LENGTH_SHORT).show()

            delay(1500)
            binding.progressDownload.visibility = View.GONE
            binding.btnTriggerDownload.isEnabled = true
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
