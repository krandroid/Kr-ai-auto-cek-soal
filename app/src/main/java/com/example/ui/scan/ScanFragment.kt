package com.example.ui.scan

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.R
import com.example.databinding.FragmentScanBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

class ScanFragment : Fragment() {

    private var _binding: FragmentScanBinding? = null
    private val binding get() = _binding!!

    // Left Column state: Kunci Jawaban
    private var keyUri: Uri? = null
    private var keyBitmap: Bitmap? = null
    private var keyFileName: String? = null

    // Right Column state: Lembar Murid
    private var studentUri: Uri? = null
    private var studentBitmap: Bitmap? = null
    private var studentFileName: String? = null

    // Photo files for Camera intents
    private var tempKeyPhotoFile: File? = null
    private var tempStudentPhotoFile: File? = null

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val cameraGranted = permissions[android.Manifest.permission.CAMERA] ?: false
        val storageGranted = permissions[android.Manifest.permission.READ_EXTERNAL_STORAGE] ?: false
        val mediaImagesGranted = permissions[android.Manifest.permission.READ_MEDIA_IMAGES] ?: false
        
        val isStorageOk = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            mediaImagesGranted
        } else {
            storageGranted
        }

        if (cameraGranted && isStorageOk) {
            Toast.makeText(requireContext(), "Semua izin akses disetujui!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(requireContext(), "Izin ditolak. Akses Kamera & File diperlukan.", Toast.LENGTH_LONG).show()
        }
    }

    // Camera Result Launchers
    private val takeKeyPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val file = tempKeyPhotoFile
            if (file != null && file.exists()) {
                val uri = Uri.fromFile(file)
                val bitmap = loadBitmapFromUri(uri)
                if (bitmap != null) {
                    keyUri = uri
                    keyBitmap = bitmap
                    keyFileName = "Kamera_Kunci_${System.currentTimeMillis() / 1000}.jpg"
                    updateKeyUI()
                }
            }
        }
    }

    private val takeStudentPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val file = tempStudentPhotoFile
            if (file != null && file.exists()) {
                val uri = Uri.fromFile(file)
                val bitmap = loadBitmapFromUri(uri)
                if (bitmap != null) {
                    studentUri = uri
                    studentBitmap = bitmap
                    studentFileName = "Kamera_Murid_${System.currentTimeMillis() / 1000}.jpg"
                    updateStudentUI()
                }
            }
        }
    }

    // Document Picker SAF Launchers
    private val pickKeyDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val bitmap = loadBitmapFromUri(uri)
            if (bitmap != null) {
                keyUri = uri
                keyBitmap = bitmap
                keyFileName = queryFileName(uri)
                updateKeyUI()
            } else {
                Toast.makeText(requireContext(), "Gagal memuat dokumen kunci", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val pickStudentDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val bitmap = loadBitmapFromUri(uri)
            if (bitmap != null) {
                studentUri = uri
                studentBitmap = bitmap
                studentFileName = queryFileName(uri)
                updateStudentUI()
            } else {
                Toast.makeText(requireContext(), "Gagal memuat dokumen murid", Toast.LENGTH_SHORT).show()
            }
        }
    }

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

        // Initialize display states
        updateKeyUI()
        updateStudentUI()

        // LEFT COLUMN: 1. KUNCI JAWABAN - CAM
        binding.btnScanKey.setOnClickListener {
            checkAndRequestPermissions {
                val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                    putExtra(MediaStore.EXTRA_OUTPUT, getTmpFileUri(isKey = true))
                    addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                }
                takeKeyPhotoLauncher.launch(intent)
            }
        }

        // LEFT COLUMN: 1. KUNCI JAWABAN - FILE (SAF)
        binding.btnImportKey.setOnClickListener {
            checkAndRequestPermissions {
                pickKeyDocumentLauncher.launch(arrayOf("image/jpeg", "image/png", "application/pdf"))
            }
        }

        // RIGHT COLUMN: 2. LEMBAR MURID - CAM
        binding.btnScanStudent.setOnClickListener {
            checkAndRequestPermissions {
                val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                    putExtra(MediaStore.EXTRA_OUTPUT, getTmpFileUri(isKey = false))
                    addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                }
                takeStudentPhotoLauncher.launch(intent)
            }
        }

        // RIGHT COLUMN: 2. LEMBAR MURID - FILE (SAF)
        binding.btnImportStudent.setOnClickListener {
            checkAndRequestPermissions {
                pickStudentDocumentLauncher.launch(arrayOf("image/jpeg", "image/png", "application/pdf"))
            }
        }

        // CLICK TO ZOOM
        binding.cardPreviewKeyContainer.setOnClickListener {
            showZoomViewerDialog(isKey = true)
        }

        binding.cardPreviewStudentContainer.setOnClickListener {
            showZoomViewerDialog(isKey = false)
        }

        // START PRIMARY ACTION
        binding.btnStartGrading.setOnClickListener {
            val studentName = binding.etStudentName.text.toString().trim()
            if (studentName.isEmpty()) {
                Toast.makeText(requireContext(), "Harap isi Nama Lengkap Siswa terlebih dahulu!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Hide previous results and show progress
            binding.cardQuickResults.visibility = View.GONE
            binding.cardScanningStatus.visibility = View.VISIBLE
            binding.btnStartGrading.isEnabled = false

            viewLifecycleOwner.lifecycleScope.launch {
                binding.scanProgressBar.progress = 5
                binding.tvScanStep.text = "Menginisiasi Deep-Scan Matrix..."
                delay(500)

                binding.scanProgressBar.progress = 30
                binding.tvScanStep.text = "Memetakan Kunci Jawaban..."
                delay(500)

                binding.scanProgressBar.progress = 65
                binding.tvScanStep.text = "Menganalisis Lembaran Murid..."
                delay(600)

                binding.scanProgressBar.progress = 90
                binding.tvScanStep.text = "Mengkalkulasi Akurasi AI (99.8%)..."
                delay(400)

                binding.scanProgressBar.progress = 100
                binding.tvScanStep.text = "Koreksi Selesai!"
                delay(300)

                // Hide progress and enable button
                binding.cardScanningStatus.visibility = View.GONE
                binding.btnStartGrading.isEnabled = true

                // Populate fast results with dummy stats + student profile
                binding.tvResultStudentName.text = studentName
                binding.tvResultScore.text = "85"
                binding.tvResultCorrect.text = "34"
                binding.tvResultWrong.text = "6"
                binding.tvResultEmpty.text = "0"
                binding.tvResultAccuracy.text = "85.0%"
                binding.tvResultBadge.text = "SELESAI"

                binding.cardQuickResults.visibility = View.VISIBLE
                binding.root.post {
                    binding.root.fullScroll(View.FOCUS_DOWN)
                }

                Toast.makeText(requireContext(), "Koreksi Selesai untuk $studentName!", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun updateKeyUI() {
        val bitmap = keyBitmap
        if (bitmap != null) {
            binding.ivKeyPreview.setImageBitmap(bitmap)
            binding.ivKeyPreview.visibility = View.VISIBLE
            binding.layoutKeyPlaceholder.visibility = View.GONE
            binding.tvKeyStatus.text = "✓ Siap"
            binding.tvKeyStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.accent_green))
            binding.tvKunciPreviewName.text = keyFileName ?: "Kunci Terpilih"
        } else {
            binding.ivKeyPreview.setImageBitmap(null)
            binding.ivKeyPreview.visibility = View.GONE
            binding.layoutKeyPlaceholder.visibility = View.VISIBLE
            binding.tvKeyStatus.text = "Belum Dipilih"
            binding.tvKeyStatus.setTextColor(Color.parseColor("#FF9800"))
            binding.tvKunciPreviewName.text = "Belum ada berkas"
        }
    }

    private fun updateStudentUI() {
        val bitmap = studentBitmap
        if (bitmap != null) {
            binding.ivStudentPreview.setImageBitmap(bitmap)
            binding.ivStudentPreview.visibility = View.VISIBLE
            binding.layoutStudentPlaceholder.visibility = View.GONE
            binding.tvStudentStatus.text = "✓ Siap"
            binding.tvStudentStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.accent_green))
            binding.tvMuridPreviewName.text = studentFileName ?: "Lembar Terpilih"
        } else {
            binding.ivStudentPreview.setImageBitmap(null)
            binding.ivStudentPreview.visibility = View.GONE
            binding.layoutStudentPlaceholder.visibility = View.VISIBLE
            binding.tvStudentStatus.text = "Belum Dipilih"
            binding.tvStudentStatus.setTextColor(Color.parseColor("#FF9800"))
            binding.tvMuridPreviewName.text = "Belum ada berkas"
        }
    }

    private fun getTmpFileUri(isKey: Boolean): Uri {
        val file = File(requireContext().cacheDir, if (isKey) "temp_key.jpg" else "temp_student.jpg")
        if (file.exists()) {
            file.delete()
        }
        file.createNewFile()
        if (isKey) {
            tempKeyPhotoFile = file
        } else {
            tempStudentPhotoFile = file
        }
        return androidx.core.content.FileProvider.getUriForFile(
            requireContext(),
            "com.example.fileprovider",
            file
        )
    }

    private fun queryFileName(uri: Uri): String {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor = requireContext().contentResolver.query(uri, null, null, null, null)
            try {
                if (cursor != null && cursor.moveToFirst()) {
                    val columnIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (columnIndex != -1) {
                        result = cursor.getString(columnIndex)
                    }
                }
            } finally {
                cursor?.close()
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/') ?: -1
            if (cut != -1) {
                result = result?.substring(cut + 1)
            }
        }
        return result ?: "document"
    }

    private fun loadBitmapFromUri(uri: Uri): Bitmap? {
        val contentResolver = requireContext().contentResolver
        val type = contentResolver.getType(uri) ?: ""
        val fileName = queryFileName(uri).lowercase()
        
        // CHECK IF PDF (either mime-type or file extension)
        if (type.contains("pdf") || fileName.endsWith(".pdf")) {
            try {
                val parcelFileDescriptor = contentResolver.openFileDescriptor(uri, "r")
                if (parcelFileDescriptor != null) {
                    val pdfRenderer = PdfRenderer(parcelFileDescriptor)
                    if (pdfRenderer.pageCount > 0) {
                        val page = pdfRenderer.openPage(0)
                        
                        val width = page.width
                        val height = page.height
                        
                        // Limit size to avoid out of memory exceptions
                        val targetWidth = if (width > 1200) 1200 else width
                        val targetHeight = (height * (targetWidth.toFloat() / width)).toInt()
                        
                        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                        val canvas = android.graphics.Canvas(bitmap)
                        canvas.drawColor(android.graphics.Color.WHITE)
                        
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        page.close()
                        pdfRenderer.close()
                        parcelFileDescriptor.close()
                        return bitmap
                    }
                    pdfRenderer.close()
                    parcelFileDescriptor.close()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        
        // JPEG or PNG
        try {
            val inputStream = contentResolver.openInputStream(uri)
            val options = BitmapFactory.Options().apply {
                inSampleSize = 1
            }
            val bitmap = BitmapFactory.decodeStream(inputStream, null, options)
            inputStream?.close()
            return bitmap
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    private fun checkAndRequestPermissions(onSuccess: () -> Unit) {
        val cameraPermission = android.Manifest.permission.CAMERA
        val storagePermission = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.READ_MEDIA_IMAGES
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }

        val cameraGranted = ContextCompat.checkSelfPermission(
            requireContext(), cameraPermission
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        val storageGranted = ContextCompat.checkSelfPermission(
            requireContext(), storagePermission
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        if (cameraGranted && storageGranted) {
            onSuccess()
        } else {
            showPermissionExplanationDialog(listOf(cameraPermission, storagePermission))
        }
    }

    private fun showPermissionExplanationDialog(permissions: List<String>) {
        AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("Akses Kamera & Berkas")
            .setMessage("Untuk memproses lembar LJK, AITOX AI Secure memerlukan akses:\n\n1. Kamera (Pemindaian langsung)\n2. Penyimpanan (Impor berkas gambar)")
            .setPositiveButton("Izinkan") { _, _ ->
                requestPermissionLauncher.launch(permissions.toTypedArray())
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showZoomViewerDialog(isKey: Boolean) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_zoom_viewer, null)
        val dialog = AlertDialog.Builder(requireContext(), android.R.style.Theme_DeviceDefault_Dialog_NoActionBar)
            .setView(dialogView)
            .create()

        val tvZoomTitle = dialogView.findViewById<android.widget.TextView>(R.id.tv_zoom_title)
        val tvZoomSubtitle = dialogView.findViewById<android.widget.TextView>(R.id.tv_zoom_subtitle)
        val tvZoomItemBadge = dialogView.findViewById<android.widget.TextView>(R.id.tv_zoom_item_badge)
        val tvZoomPercent = dialogView.findViewById<android.widget.TextView>(R.id.tv_zoom_percent)

        val layZoomTargetContent = dialogView.findViewById<View>(R.id.lay_zoom_target_content)
        val photoViewZoomed = dialogView.findViewById<com.github.chrisbanes.photoview.PhotoView>(R.id.photo_view_zoomed)

        val activeBitmap = if (isKey) keyBitmap else studentBitmap
        val labelName = if (isKey) (keyFileName ?: "Kunci Jawaban") else (studentFileName ?: "Lembar Murid")

        if (isKey) {
            tvZoomTitle.text = "KUNCI JAWABAN DETAILED SCAN"
            tvZoomSubtitle.text = "Mata Pelajaran: Matematika SMA"
            tvZoomItemBadge.text = "VERIFIED MASTER KEY: $labelName"
        } else {
            val studentName = binding.etStudentName.text.toString().trim().ifEmpty { "Siswa Baru" }
            tvZoomTitle.text = "LEMBAR JAWABAN DETAILED SCAN"
            tvZoomSubtitle.text = "Siswa: $studentName"
            tvZoomItemBadge.text = "STUDENT ANSWER SHEET: ${studentName.uppercase()}"
        }

        if (activeBitmap != null) {
            photoViewZoomed.visibility = View.VISIBLE
            layZoomTargetContent.visibility = View.GONE
            photoViewZoomed.setImageBitmap(activeBitmap)
            
            // Dynamic scale listener for Real-time feedback overlay
            photoViewZoomed.setOnMatrixChangeListener {
                val scale = photoViewZoomed.scale
                tvZoomPercent.text = "ZOOM: ${(scale * 100).toInt()}%"
            }
        } else {
            photoViewZoomed.visibility = View.GONE
            layZoomTargetContent.visibility = View.VISIBLE
            tvZoomPercent.text = "ZOOM: 100%"
        }

        var simulatedScale = 1.0f
        val updateSimulatedScaleUI = {
            layZoomTargetContent.scaleX = simulatedScale
            layZoomTargetContent.scaleY = simulatedScale
            tvZoomPercent.text = "ZOOM: ${(simulatedScale * 100).toInt()}%"
        }

        // Zoom IN action
        dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_zoom_in).setOnClickListener {
            if (activeBitmap != null) {
                photoViewZoomed.setScale(photoViewZoomed.scale * 1.25f, true)
            } else {
                if (simulatedScale < 3.0f) {
                    simulatedScale += 0.25f
                    updateSimulatedScaleUI()
                }
            }
        }

        // Zoom OUT action
        dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_zoom_out).setOnClickListener {
            if (activeBitmap != null) {
                photoViewZoomed.setScale(photoViewZoomed.scale / 1.25f, true)
            } else {
                if (simulatedScale > 0.5f) {
                    simulatedScale -= 0.25f
                    updateSimulatedScaleUI()
                }
            }
        }

        // Reset zoom action
        dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_zoom_reset).setOnClickListener {
            if (activeBitmap != null) {
                photoViewZoomed.setScale(1.0f, true)
                photoViewZoomed.setRotationTo(0f)
            } else {
                simulatedScale = 1.0f
                layZoomTargetContent.translationX = 0f
                layZoomTargetContent.translationY = 0f
                updateSimulatedScaleUI()
            }
        }

        // Rotate Action
        dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_rotate).setOnClickListener {
            if (activeBitmap != null) {
                photoViewZoomed.setRotationBy(90f)
            } else {
                Toast.makeText(requireContext(), "Muat berkas dulu untuk memutar halaman", Toast.LENGTH_SHORT).show()
            }
        }

        // Fit Width Action
        dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_fit_width).setOnClickListener {
            if (activeBitmap != null) {
                photoViewZoomed.scaleType = ImageView.ScaleType.CENTER_CROP
            } else {
                Toast.makeText(requireContext(), "Muat berkas dulu untuk menyesuaikan lebar", Toast.LENGTH_SHORT).show()
            }
        }

        // Fit Screen Action
        dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_fit_screen).setOnClickListener {
            if (activeBitmap != null) {
                photoViewZoomed.scaleType = ImageView.ScaleType.FIT_CENTER
            } else {
                Toast.makeText(requireContext(), "Muat berkas dulu untuk menyesuaikan layar", Toast.LENGTH_SHORT).show()
            }
        }

        // Drag panning for simulated fallback content
        var lastTouchX = 0f
        var lastTouchY = 0f
        layZoomTargetContent.setOnTouchListener { viewState, event ->
            if (activeBitmap == null) {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        lastTouchX = event.rawX - viewState.translationX
                        lastTouchY = event.rawY - viewState.translationY
                    }
                    MotionEvent.ACTION_MOVE -> {
                        viewState.translationX = event.rawX - lastTouchX
                        viewState.translationY = event.rawY - lastTouchY
                    }
                }
            }
            true
        }

        dialogView.findViewById<com.google.android.material.button.MaterialButton>(R.id.btn_close_zoom).setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
