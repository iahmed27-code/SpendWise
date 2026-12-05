package com.spendwise.app.ui

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.spendwise.app.R
import com.spendwise.app.SpendWiseApp
import com.spendwise.app.data.entity.Category
import com.spendwise.app.data.entity.Transaction
import com.spendwise.app.ui.theme.SpendWiseTheme
import com.spendwise.app.ui.theme.StatusExceededColor
import com.spendwise.app.ui.theme.StatusOkColor
import com.spendwise.app.ui.theme.fadeSlideIn
import com.spendwise.app.ui.theme.pressScale
import com.spendwise.app.ui.viewmodel.AddTransactionViewModel
import com.spendwise.app.ui.viewmodel.ViewModelFactory
import com.spendwise.app.util.DateUtils
import java.util.Calendar

class AddTransactionActivity : AppCompatActivity() {

    private val viewModel: AddTransactionViewModel by viewModels {
        ViewModelFactory(application as SpendWiseApp)
    }

    private var scannedAmountState by mutableStateOf<String?>(null)
    private var scannedDateState by mutableStateOf<Long?>(null)
    private var scannedImagePathState by mutableStateOf<String?>(null)

    private val scanLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val data = result.data!!
            val amt = data.getDoubleExtra(ScanReceiptActivity.EXTRA_AMOUNT, -1.0)
            if (amt > 0.0) {
                scannedAmountState = String.format("%.2f", amt)
            }
            val dt = data.getLongExtra(ScanReceiptActivity.EXTRA_DATE_MILLIS, -1L)
            if (dt > 0L) {
                scannedDateState = dt
            }
            scannedImagePathState = data.getStringExtra(ScanReceiptActivity.EXTRA_IMAGE_PATH)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val transactionId = intent.getLongExtra(EXTRA_TRANSACTION_ID, -1L)
        if (transactionId > 0L) {
            viewModel.loadTransaction(transactionId)
        }
        val initialAmount = intent.getDoubleExtra(ScanReceiptActivity.EXTRA_AMOUNT, -1.0)
        if (initialAmount > 0.0) {
            scannedAmountState = String.format("%.2f", initialAmount)
        }
        val initialDate = intent.getLongExtra(ScanReceiptActivity.EXTRA_DATE_MILLIS, -1L)
        if (initialDate > 0L) {
            scannedDateState = initialDate
        }
        scannedImagePathState = intent.getStringExtra(ScanReceiptActivity.EXTRA_IMAGE_PATH)

        setContent {
            SpendWiseTheme {
                val categories by viewModel.categories.collectAsState()
                val loadedTx by viewModel.loadedTransaction.collectAsState()

                AddTransactionScreen(
                    isEdit = transactionId > 0L,
                    loadedTransaction = loadedTx,
                    categories = categories,
                    scannedAmount = scannedAmountState,
                    scannedDate = scannedDateState,
                    onBack = { finish() },
                    onScanReceipt = {
                        scanLauncher.launch(Intent(this, ScanReceiptActivity::class.java))
                    },
                    onSave = { type, amount, dateMillis, categoryId, note ->
                        viewModel.saveTransaction(
                            existingId = transactionId,
                            type = type,
                            amount = amount,
                            dateMillis = dateMillis,
                            categoryId = categoryId,
                            note = note,
                            receiptImagePath = scannedImagePathState ?: loadedTx?.receiptImagePath,
                            onSaved = { finish() }
                        )
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_TRANSACTION_ID = "extra_transaction_id"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    isEdit: Boolean,
    loadedTransaction: Transaction?,
    categories: List<Category>,
    scannedAmount: String?,
    scannedDate: Long?,
    onBack: () -> Unit,
    onScanReceipt: () -> Unit,
    onSave: (String, Double, Long, Long, String) -> Unit
) {
    val context = LocalContext.current
    var amountText by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(Transaction.TYPE_EXPENSE) }
    var dateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedCategoryId by remember { mutableLongStateOf(0L) }
    var noteText by remember { mutableStateOf("") }
    var categoryExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(loadedTransaction) {
        loadedTransaction?.let { tx ->
            amountText = String.format("%.2f", tx.amount)
            type = tx.type
            dateMillis = tx.date
            selectedCategoryId = tx.categoryId
            noteText = tx.note ?: ""
        }
    }

    LaunchedEffect(categories) {
        if (selectedCategoryId == 0L && categories.isNotEmpty()) {
            selectedCategoryId = categories.first().id
        }
    }

    LaunchedEffect(scannedAmount) {
        if (!scannedAmount.isNullOrBlank()) {
            amountText = scannedAmount
        }
    }

    LaunchedEffect(scannedDate) {
        if (scannedDate != null && scannedDate > 0L) {
            dateMillis = scannedDate
        }
    }

    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }
    val selectedCategoryName = selectedCategory?.name ?: stringResource(R.string.select_category)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (isEdit) R.string.edit_transaction else R.string.add_transaction
                        ),
                        fontWeight = FontWeight.SemiBold
                    )
                },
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .fadeSlideIn(0),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text(stringResource(R.string.amount)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TypeSelectorCard(
                            modifier = Modifier.weight(1f),
                            selected = type == Transaction.TYPE_EXPENSE,
                            label = stringResource(R.string.expense),
                            accentColor = StatusExceededColor,
                            onClick = { type = Transaction.TYPE_EXPENSE }
                        )
                        TypeSelectorCard(
                            modifier = Modifier.weight(1f),
                            selected = type == Transaction.TYPE_INCOME,
                            label = stringResource(R.string.income),
                            accentColor = StatusOkColor,
                            onClick = { type = Transaction.TYPE_INCOME }
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    cal.set(year, month, day)
                                    dateMillis = cal.timeInMillis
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
                        Text("${stringResource(R.string.date)}: ${DateUtils.formatDate(dateMillis)}")
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { categoryExpanded = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = "${stringResource(R.string.category)}: $selectedCategoryName",
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = categoryExpanded,
                            onDismissRequest = { categoryExpanded = false }
                        ) {
                            categories.forEach { category ->
                                val dotColor = try {
                                    Color(android.graphics.Color.parseColor(category.colorHex))
                                } catch (_: Exception) {
                                    MaterialTheme.colorScheme.primary
                                }
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(category.name)
                                        }
                                    },
                                    onClick = {
                                        selectedCategoryId = category.id
                                        categoryExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text(stringResource(R.string.note)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        maxLines = 3
                    )
                }
            }

            val scanInteraction = remember { MutableInteractionSource() }
            OutlinedButton(
                onClick = onScanReceipt,
                interactionSource = scanInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .pressScale(scanInteraction)
                    .fadeSlideIn(80),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.scan_receipt))
            }

            val saveInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    val amount = amountText.replace(",", ".").toDoubleOrNull()
                    if (amount == null || amount <= 0.0) {
                        Toast.makeText(context, R.string.invalid_amount, Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (selectedCategoryId <= 0L) {
                        Toast.makeText(context, R.string.select_category, Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    onSave(type, amount, dateMillis, selectedCategoryId, noteText)
                },
                interactionSource = saveInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .pressScale(saveInteraction)
                    .fadeSlideIn(120),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(stringResource(R.string.save), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TypeSelectorCard(
    modifier: Modifier = Modifier,
    selected: Boolean,
    label: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val animatedBg by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        animationSpec = tween(220),
        label = "type_bg"
    )
    Card(
        modifier = modifier
            .pressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = animatedBg),
        border = if (selected) BorderStroke(1.2.dp, accentColor) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
