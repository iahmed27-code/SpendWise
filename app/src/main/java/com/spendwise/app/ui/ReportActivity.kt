package com.spendwise.app.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.spendwise.app.R
import com.spendwise.app.SpendWiseApp
import com.spendwise.app.ui.theme.AcidLime
import com.spendwise.app.ui.theme.HeroBlack
import com.spendwise.app.ui.theme.SpendWiseTheme
import com.spendwise.app.ui.theme.fadeSlideIn
import com.spendwise.app.ui.theme.pressScale
import com.spendwise.app.ui.viewmodel.ReportUiState
import com.spendwise.app.ui.viewmodel.ReportViewModel
import com.spendwise.app.ui.viewmodel.ViewModelFactory
import com.spendwise.app.util.CategoryChartEntry
import com.spendwise.app.util.PeriodChartEntry
import com.spendwise.app.util.PreferenceManager
import com.spendwise.app.worker.ReportExportWorker

class ReportActivity : AppCompatActivity() {

    private val viewModel: ReportViewModel by viewModels {
        ViewModelFactory(application as SpendWiseApp)
    }

    private val createCsvLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportWithWorker(uri, ReportExportWorker.FORMAT_CSV)
            Toast.makeText(this, R.string.export_success, Toast.LENGTH_SHORT).show()
        }
    }

    private val createPdfLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            viewModel.exportWithWorker(uri, ReportExportWorker.FORMAT_PDF)
            Toast.makeText(this, R.string.export_success, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SpendWiseTheme {
                val state by viewModel.uiState.collectAsState()
                val currencyCode by PreferenceManager.currencyFlow.collectAsState()
                val currencySymbol = PreferenceManager.currencySymbol(currencyCode)

                ReportScreen(
                    state = state,
                    currency = currencySymbol,
                    onBack = { finish() },
                    onHome = {
                        startActivity(Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        })
                        finish()
                    },
                    onBudgets = {
                        startActivity(Intent(this, BudgetActivity::class.java))
                        finish()
                    },
                    onToggleTrend = { monthly -> viewModel.setTrendMode(monthly) },
                    onExportCsv = { createCsvLauncher.launch("spendwise_report.csv") },
                    onExportPdf = { createPdfLauncher.launch("spendwise_report.pdf") },
                    onShareReport = { shareReport() }
                )
            }
        }
    }

    private fun shareReport() {
        viewModel.createShareableCsvFile { file ->
            if (file == null) {
                Toast.makeText(this, R.string.export_failed, Toast.LENGTH_SHORT).show()
                return@createShareableCsvFile
            }
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, getString(R.string.share_report)))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    state: ReportUiState,
    currency: String,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onBudgets: () -> Unit,
    onToggleTrend: (Boolean) -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onShareReport: () -> Unit
) {
    val animatedExpense by animateFloatAsState(
        targetValue = state.totalExpense.toFloat(),
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "report_expense"
    )
    val formatted = String.format("%.2f", animatedExpense)
    val parts = formatted.split(".")
    val whole = parts.getOrElse(0) { "0" }
    val dec = parts.getOrElse(1) { "00" }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.reports_title), fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(onClick = onShareReport) {
                        Icon(Icons.Default.Share, contentDescription = stringResource(R.string.share_report))
                    }
                }
            )
        },
        bottomBar = {
            ReferenceFloatingNavBar(
                activeIndex = 2,
                onHome = onHome,
                onBudgets = onBudgets,
                onReports = { }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .fadeSlideIn(0),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.total_expense),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = AcidLime,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "${stringResource(R.string.total_income)}: $currency ${String.format("%.0f", state.totalIncome)}",
                                color = HeroBlack,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append("$currency $whole")
                            }
                            withStyle(
                                SpanStyle(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            ) {
                                append(".$dec")
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PeriodTogglePill(
                            selected = !state.showMonthlyTrend,
                            label = stringResource(R.string.weekly),
                            onClick = { onToggleTrend(false) }
                        )
                        PeriodTogglePill(
                            selected = state.showMonthlyTrend,
                            label = stringResource(R.string.monthly),
                            onClick = { onToggleTrend(true) }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    AnimatedContent(
                        targetState = state.showMonthlyTrend,
                        label = "trend_chart_anim"
                    ) { isMonthly ->
                        PeriodBarChart(
                            entries = if (isMonthly) state.monthlyEntries else state.weeklyEntries
                        )
                    }
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .fadeSlideIn(70),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.expenses_by_category),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (state.categoryEntries.isNotEmpty()) {
                        SegmentedCategoryBar(entries = state.categoryEntries)
                        Spacer(modifier = Modifier.height(16.dp))
                        val total = state.categoryEntries.sumOf { it.totalAmount }.coerceAtLeast(1.0)
                        state.categoryEntries.forEach { entry ->
                            val pct = ((entry.totalAmount / total) * 100).toInt()
                            val dotColor = try {
                                ComposeColor(Color.parseColor(entry.colorHex))
                            } catch (_: Exception) {
                                MaterialTheme.colorScheme.primary
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = entry.categoryName,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(42.dp)
                                )
                                Text(
                                    text = "$currency ${String.format("%.2f", entry.totalAmount)}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    CategoryPieChart(entries = state.categoryEntries)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fadeSlideIn(120),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val csvInteraction = remember { MutableInteractionSource() }
                val pdfInteraction = remember { MutableInteractionSource() }
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .pressScale(csvInteraction)
                        .clickable(
                            interactionSource = csvInteraction,
                            indication = null,
                            onClick = onExportCsv
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.export_csv),
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .pressScale(pdfInteraction)
                        .clickable(
                            interactionSource = pdfInteraction,
                            indication = null,
                            onClick = onExportPdf
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.export_pdf),
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(78.dp))
        }
    }
}

@Composable
private fun PeriodTogglePill(
    selected: Boolean,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) HeroBlack else ComposeColor.Transparent,
        shape = RoundedCornerShape(50),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) ComposeColor.White else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun SegmentedCategoryBar(entries: List<CategoryChartEntry>) {
    val total = entries.sumOf { it.totalAmount }.toFloat().coerceAtLeast(1f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(50)),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        entries.forEach { entry ->
            val fraction = (entry.totalAmount.toFloat() / total).coerceAtLeast(0.04f)
            val color = try {
                ComposeColor(Color.parseColor(entry.colorHex))
            } catch (_: Exception) {
                MaterialTheme.colorScheme.primary
            }
            Box(
                modifier = Modifier
                    .weight(fraction)
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

@Composable
private fun CategoryPieChart(entries: List<CategoryChartEntry>) {
    AndroidView(
        factory = { context ->
            PieChart(context).apply {
                description.isEnabled = false
                isDrawHoleEnabled = true
                holeRadius = 56f
                setUsePercentValues(false)
                animateY(650)
            }
        },
        update = { chart ->
            val pieEntries = entries.map { PieEntry(it.totalAmount.toFloat(), it.categoryName) }
            val colors = entries.map {
                try {
                    Color.parseColor(it.colorHex)
                } catch (_: Exception) {
                    Color.GRAY
                }
            }
            val dataSet = PieDataSet(pieEntries, "").apply {
                this.colors = colors.ifEmpty { listOf(Color.GRAY) }
                valueTextColor = Color.WHITE
                valueTextSize = 11f
            }
            chart.data = PieData(dataSet)
            chart.invalidate()
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
    )
}

@Composable
private fun PeriodBarChart(entries: List<PeriodChartEntry>) {
    AndroidView(
        factory = { context ->
            BarChart(context).apply {
                description.isEnabled = false
                xAxis.position = XAxis.XAxisPosition.BOTTOM
                xAxis.granularity = 1f
                xAxis.setDrawGridLines(false)
                axisLeft.setDrawGridLines(false)
                axisRight.isEnabled = false
                legend.isEnabled = false
                animateY(650)
            }
        },
        update = { chart ->
            val expenseEntries = entries.mapIndexed { index, item ->
                BarEntry(index.toFloat(), item.expense.toFloat())
            }
            val maxIdx = entries.indices.maxByOrNull { entries[it].expense } ?: -1
            val barColors = entries.indices.map { idx ->
                if (idx == maxIdx) Color.rgb(124, 111, 246) else Color.rgb(228, 225, 253)
            }
            val dataSet = BarDataSet(expenseEntries, "Expenses").apply {
                colors = barColors.ifEmpty { listOf(Color.rgb(124, 111, 246)) }
                setDrawValues(false)
            }
            chart.xAxis.valueFormatter = IndexAxisValueFormatter(entries.map { it.label })
            chart.data = BarData(dataSet).apply { barWidth = 0.62f }
            chart.invalidate()
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
    )
}
