package com.spendwise.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spendwise.app.R
import com.spendwise.app.SpendWiseApp
import com.spendwise.app.ui.theme.AcidLime
import com.spendwise.app.ui.theme.EmeraldAccent
import com.spendwise.app.ui.theme.HeroBlack
import com.spendwise.app.ui.theme.SpendWiseTheme
import com.spendwise.app.ui.theme.StatusExceededColor
import com.spendwise.app.ui.theme.budgetStatusColor
import com.spendwise.app.ui.theme.fadeSlideIn
import com.spendwise.app.ui.theme.pressScale
import com.spendwise.app.ui.viewmodel.BudgetUiState
import com.spendwise.app.ui.viewmodel.BudgetViewModel
import com.spendwise.app.ui.viewmodel.CategoryBudgetState
import com.spendwise.app.ui.viewmodel.ViewModelFactory
import com.spendwise.app.util.BudgetStatus
import com.spendwise.app.util.PreferenceManager

class BudgetActivity : AppCompatActivity() {

    private val viewModel: BudgetViewModel by viewModels {
        ViewModelFactory(application as SpendWiseApp)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SpendWiseTheme {
                val state by viewModel.uiState.collectAsState()
                val currencyCode by PreferenceManager.currencyFlow.collectAsState()
                val currencySymbol = PreferenceManager.currencySymbol(currencyCode)

                BudgetScreen(
                    state = state,
                    currency = currencySymbol,
                    onBack = { finish() },
                    onHome = {
                        startActivity(Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        })
                        finish()
                    },
                    onReports = {
                        startActivity(Intent(this, ReportActivity::class.java))
                        finish()
                    },
                    onSaveOverall = { limit -> viewModel.saveOverallBudget(limit) },
                    onSaveCategory = { catId, limit -> viewModel.saveCategoryBudget(catId, limit) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(
    state: BudgetUiState,
    currency: String,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onReports: () -> Unit,
    onSaveOverall: (Double) -> Unit,
    onSaveCategory: (Long, Double) -> Unit
) {
    var editingOverall by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryBudgetState?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.budgets_title), fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        },
        bottomBar = {
            ReferenceFloatingNavBar(
                activeIndex = 1,
                onHome = onHome,
                onBudgets = { },
                onReports = onReports
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                OverallBudgetRingCard(
                    state = state,
                    currency = currency,
                    onSetClick = { editingOverall = true }
                )
            }

            item {
                Text(
                    text = stringResource(R.string.category_budgets),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            itemsIndexed(state.categoryBudgets, key = { _, it -> it.category.id }) { index, item ->
                ReferenceCategoryBudgetCard(
                    item = item,
                    currency = currency,
                    delayMillis = (index * 45).coerceAtMost(220),
                    onSetClick = { editingCategory = item }
                )
            }

            item {
                Spacer(modifier = Modifier.height(78.dp))
            }
        }
    }

    if (editingOverall) {
        BudgetInputDialog(
            title = stringResource(R.string.overall_budget),
            initialValue = if (state.overallLimit > 0) state.overallLimit.toString() else "",
            onDismiss = { editingOverall = false },
            onConfirm = { amount ->
                onSaveOverall(amount)
                editingOverall = false
            }
        )
    }

    editingCategory?.let { catState ->
        BudgetInputDialog(
            title = catState.category.name,
            initialValue = if (catState.limit > 0) catState.limit.toString() else "",
            onDismiss = { editingCategory = null },
            onConfirm = { amount ->
                onSaveCategory(catState.category.id, amount)
                editingCategory = null
            }
        )
    }
}

@Composable
private fun OverallBudgetRingCard(
    state: BudgetUiState,
    currency: String,
    onSetClick: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = state.overallProgress,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "overall_progress"
    )
    val animatedSpent by animateFloatAsState(
        targetValue = state.overallSpent.toFloat(),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "overall_spent"
    )
    val percent = if (state.overallLimit > 0) ((state.overallSpent / state.overallLimit) * 100).toInt() else 0
    val remaining = (state.overallLimit - state.overallSpent).coerceAtLeast(0.0)
    val ringColor = budgetStatusColor(state.overallStatus)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val formatted = String.format("%.2f", animatedSpent)
    val parts = formatted.split(".")
    val whole = parts.getOrElse(0) { "0" }
    val dec = parts.getOrElse(1) { "00" }
    val btnInteraction = remember { MutableInteractionSource() }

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.overall_budget),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                }

                Box(
                    modifier = Modifier.size(68.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = ringColor,
                trackColor = trackColor,
                strokeCap = StrokeCap.Round
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${stringResource(R.string.limit_amount)}: $currency ${String.format("%.2f", state.overallLimit)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.remaining_amount, currency, remaining),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .pressScale(btnInteraction)
                    .clickable(
                        interactionSource = btnInteraction,
                        indication = null,
                        onClick = onSetClick
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.set_budget),
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ReferenceCategoryBudgetCard(
    item: CategoryBudgetState,
    currency: String,
    delayMillis: Int,
    onSetClick: () -> Unit
) {
    val barColor = budgetStatusColor(item.status)
    val animatedProgress by animateFloatAsState(
        targetValue = item.progress,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "cat_progress"
    )
    val percent = if (item.limit > 0) ((item.spent / item.limit) * 100).toInt() else 0
    val remaining = (item.limit - item.spent).coerceAtLeast(0.0)
    val btnInteraction = remember { MutableInteractionSource() }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .fadeSlideIn(delayMillis),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.category.name.take(1).uppercase(),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.category.name, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = stringResource(R.string.remaining_amount, currency, remaining),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (item.status == BudgetStatus.NEAR_LIMIT || item.status == BudgetStatus.EXCEEDED) {
                    Surface(
                        color = if (item.status == BudgetStatus.EXCEEDED) StatusExceededColor else AcidLime,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "$percent%",
                            color = if (item.status == BudgetStatus.EXCEEDED) Color.White else HeroBlack,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldAccent
                    )
                }
                IconButton(
                    onClick = onSetClick,
                    interactionSource = btnInteraction,
                    modifier = Modifier.pressScale(btnInteraction)
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = stringResource(R.string.set_budget),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$currency ${String.format("%.2f", item.spent)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$currency ${String.format("%.2f", item.limit)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BudgetInputDialog(
    title: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var input by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text(stringResource(R.string.limit_amount)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = {
                val value = input.replace(",", ".").toDoubleOrNull()
                if (value != null && value >= 0.0) {
                    onConfirm(value)
                }
            }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
