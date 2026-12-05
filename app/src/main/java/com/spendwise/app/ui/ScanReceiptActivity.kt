package com.spendwise.app.ui

import android.Manifest
import android.app.DatePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.spendwise.app.R
import com.spendwise.app.SpendWiseApp
import com.spendwise.app.ui.theme.SpendWiseTheme
import com.spendwise.app.ui.theme.fadeSlideIn
import com.spendwise.app.ui.theme.pressScale
import com.spendwise.app.ui.viewmodel.ScanReceiptUiState
import com.spendwise.app.ui.viewmodel.ScanReceiptViewModel
import com.spendwise.app.ui.viewmodel.ViewModelFactory
import java.io.File
import java.util.Calendar

class ScanReceiptActivity : AppCompatActivity() {

    private val viewModel: ScanReceiptViewModel by viewModels {
        ViewModelFactory(application as SpendWiseApp)
    }

    private var pendingPhotoUri: Uri? = null
    private var pendingPhotoPath: String? = null

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingPhotoUri
        if (success && uri != null) {
            viewModel.processImage(uri)
        }
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera()
        } else {
            Toast.makeText(this, R.string.camera_permission_required, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SpendWiseTheme {
                val state by viewModel.uiState.collectAsState()
                ScanReceiptScreen(
                    state = state,
                    onBack = { finish() },
                    onTakePhoto = { checkPermissionAndLaunchCamera() },
                    onAmountChange = { viewModel.updateAmount(it) },
                    onDateSelected = { viewModel.updateDate(it) },
                    onConfirm = {
                        val amount = state.extractedAmount.replace(",", ".").toDoubleOrNull() ?: 0.0
                        if (callingActivity != null) {
                            val resultIntent = Intent().apply {
                                putExtra(EXTRA_AMOUNT, amount)
                                putExtra(EXTRA_DATE_MILLIS, state.extractedDateMillis)
                                putExtra(EXTRA_IMAGE_PATH, pendingPhotoPath)
                            }
                            setResult(RESULT_OK, resultIntent)
                            finish()
                        } else {
                            val intent = Intent(this, AddTransactionActivity::class.java).apply {
                                putExtra(EXTRA_AMOUNT, amount)
                                putExtra(EXTRA_DATE_MILLIS, state.extractedDateMillis)
                                putExtra(EXTRA_IMAGE_PATH, pendingPhotoPath)
                            }
                            startActivity(intent)
                            finish()
                        }
                    }
                )
            }
        }
    }

    private fun checkPermissionAndLaunchCamera() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCamera() {
        val dir = File(cacheDir, "receipts").apply { mkdirs() }
        val file = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
        pendingPhotoPath = file.absolutePath
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        pendingPhotoUri = uri
        takePictureLauncher.launch(uri)
    }

    companion object {
        const val EXTRA_AMOUNT = "extra_amount"
        const val EXTRA_DATE_MILLIS = "extra_date_millis"
        const val EXTRA_IMAGE_PATH = "extra_image_path"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanReceiptScreen(
    state: ScanReceiptUiState,
    onBack: () -> Unit,
    onTakePhoto: () -> Unit,
    onAmountChange: (String) -> Unit,
    onDateSelected: (Long) -> Unit,
    onConfirm: () -> Unit
) {
    val context = LocalContext.current
    val previewBitmap = remember(state.imageUri) {
        state.imageUri?.let { uri ->
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.scan_receipt_title), fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val photoInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = onTakePhoto,
                interactionSource = photoInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .pressScale(photoInteraction)
                    .fadeSlideIn(0),
                shape = RoundedCornerShape(50)
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.take_photo), fontWeight = FontWeight.Bold)
            }

            AnimatedVisibility(
                visible = previewBitmap != null,
                enter = fadeIn() + scaleIn(initialScale = 0.92f)
            ) {
                previewBitmap?.let {
                    Image(
                        bitmap = it,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                }
            }

            if (state.isScanning) {
                CircularProgressIndicator()
                Text(stringResource(R.string.scanning))
            }

            if (state.scanFailed) {
                Text(stringResource(R.string.ocr_no_result), color = MaterialTheme.colorScheme.error)
            }

            if (state.rawText.isNotBlank()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Text(
                        text = state.rawText.take(320),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .fadeSlideIn(80),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = state.extractedAmount,
                        onValueChange = onAmountChange,
                        label = { Text(stringResource(R.string.extracted_amount)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )

                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = state.extractedDateMillis }
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    cal.set(year, month, day)
                                    onDateSelected(cal.timeInMillis)
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Icon(Icons.Default.DateRange, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("${stringResource(R.string.extracted_date)}: ${state.extractedDateText}")
                    }
                }
            }

            val confirmInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = onConfirm,
                interactionSource = confirmInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .pressScale(confirmInteraction)
                    .fadeSlideIn(120),
                shape = RoundedCornerShape(50)
            ) {
                Text(stringResource(R.string.confirm_and_use), fontWeight = FontWeight.Bold)
            }
        }
    }
}
