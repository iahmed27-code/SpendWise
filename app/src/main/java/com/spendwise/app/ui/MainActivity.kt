package com.spendwise.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.spendwise.app.R
import com.spendwise.app.SpendWiseApp
import com.spendwise.app.data.entity.Transaction
import com.spendwise.app.ui.theme.AcidLime
import com.spendwise.app.ui.theme.HeroBlack
import com.spendwise.app.ui.theme.SpendWiseTheme
import com.spendwise.app.ui.theme.StatusExceededColor
import com.spendwise.app.ui.theme.StatusOkColor
import com.spendwise.app.ui.theme.budgetStatusColor
import com.spendwise.app.ui.theme.fadeSlideIn
import com.spendwise.app.ui.theme.pressScale
import com.spendwise.app.ui.viewmodel.BudgetProgressItem
import com.spendwise.app.ui.viewmodel.DashboardUiState
import com.spendwise.app.ui.viewmodel.DashboardViewModel
import com.spendwise.app.ui.viewmodel.TransactionWithCategory
import com.spendwise.app.ui.viewmodel.ViewModelFactory
import com.spendwise.app.util.BudgetStatus
import com.spendwise.app.util.DateUtils
import com.spendwise.app.util.PreferenceManager

class MainActivity : AppCompatActivity() {

    private val viewModel: DashboardViewModel by viewModels {
        ViewModelFactory(application as SpendWiseApp)
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()

        setContent {
            SpendWiseTheme {
                val state by viewModel.uiState.collectAsState()
                val currencyCode by PreferenceManager.currencyFlow.collectAsState()
                val currencySymbol = PreferenceManager.currencySymbol(currencyCode)
                val isDark by PreferenceManager.darkModeFlow.collectAsState()

                DashboardScreen(
                    state = state,
                    currency = currencySymbol,
                    isDark = isDark,
                    onAddClick = {
                        startActivity(Intent(this, AddTransactionActivity::class.java))
                    },
                    onEditTransaction = { tx ->
                        val intent = Intent(this, AddTransactionActivity::class.java).apply {
                            putExtra(AddTransactionActivity.EXTRA_TRANSACTION_ID, tx.id)
                        }
                        startActivity(intent)
                    },
                    onDeleteTransaction = { tx ->
                        viewModel.deleteTransaction(tx)
                    },
                    onOpenBudgets = {
                        startActivity(Intent(this, BudgetActivity::class.java))
                    },
                    onOpenReports = {
                        startActivity(Intent(this, ReportActivity::class.java))
                    },
                    onOpenScan = {
                        startActivity(Intent(this, ScanReceiptActivity::class.java))
                    },
                    onOpenSettings = {
                        startActivity(Intent(this, SettingsActivity::class.java))
                    }
                )
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    currency: String,
    isDark: Boolean,
    onAddClick: () -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onDeleteTransaction: (Transaction) -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenScan: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            ReferenceFloatingNavBar(
                activeIndex = 0,
                onHome = { },
                onBudgets = onOpenBudgets,
                onReports = onOpenReports
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                TopGreetingHeader(
                    isDark = isDark,
                    onOpenSettings = onOpenSettings
                )
            }

            item {
                ReferenceBlackBalanceCard(
                    state = state,
                    currency = currency,
                    isDark = isDark,
                    onAddClick = onAddClick,
                    onScanClick = onOpenScan
                )
            }

            if (state.budgetItems.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fadeSlideIn(60),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.budgets_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.edit),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable(onClick = onOpenBudgets)
                        )
                    }
                }

                val gridItems = state.budgetItems.take(4).chunked(2)
                itemsIndexed(gridItems) { rowIndex, pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fadeSlideIn(80 + rowIndex * 40),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { item ->
                            BudgetPocketCard(
                                modifier = Modifier.weight(1f),
                                item = item,
                                currency = currency,
                                onClick = onOpenBudgets
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fadeSlideIn(100),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.recent_transactions),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.reports_title),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable(onClick = onOpenReports)
                    )
                }
            }

            if (state.recentTransactions.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.no_transactions),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                itemsIndexed(state.recentTransactions, key = { _, it -> it.transaction.id }) { index, item ->
                    ReferenceTransactionRow(
                        item = item,
                        currency = currency,
                        delayMillis = (index * 35).coerceAtMost(210),
                        onEdit = { onEditTransaction(item.transaction) },
                        onDelete = { onDeleteTransaction(item.transaction) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(78.dp))
            }
        }
    }
}

@Composable
private fun TopGreetingHeader(
    isDark: Boolean,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF23262E) else HeroBlack),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SW",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.monthly_summary),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .size(42.dp)
                .clickable(onClick = onOpenSettings)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Settings,
                    contentDescription = stringResource(R.string.settings_title),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ReferenceBlackBalanceCard(
    state: DashboardUiState,
    currency: String,
    isDark: Boolean,
    onAddClick: () -> Unit,
    onScanClick: () -> Unit
) {
    val animatedBalance by animateFloatAsState(
        targetValue = state.balance.toFloat(),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "balance_anim"
    )
    val formatted = String.format("%.2f", animatedBalance)
    val parts = formatted.split(".")
    val wholePart = parts.getOrElse(0) { "0" }
    val decimalPart = parts.getOrElse(1) { "00" }

    val cardColor = if (isDark) Color(0xFF1C1F26) else HeroBlack
    val addInteraction = remember { MutableInteractionSource() }
    val scanInteraction = remember { MutableInteractionSource() }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .fadeSlideIn(0),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = if (isDark) BorderStroke(1.dp, Color(0xFF2B303B)) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.monthly_balance),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.72f)
                )
                Surface(
                    color = AcidLime,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "+$currency ${String.format("%.0f", state.totalIncome)}  •  -$currency ${String.format("%.0f", state.totalExpense)}",
                        color = HeroBlack,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)) {
                        append("$currency $wholePart")
                    }
                    withStyle(SpanStyle(color = Color.White.copy(alpha = 0.55f), fontSize = 22.sp, fontWeight = FontWeight.SemiBold)) {
                        append(".$decimalPart")
                    }
                }
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .pressScale(addInteraction)
                        .clickable(
                            interactionSource = addInteraction,
                            indication = null,
                            onClick = onAddClick
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            tint = HeroBlack,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.add_transaction),
                            color = HeroBlack,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Surface(
                    color = Color.White.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .pressScale(scanInteraction)
                        .clickable(
                            interactionSource = scanInteraction,
                            indication = null,
                            onClick = onScanClick
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Default.CameraAlt,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.scan_receipt),
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BudgetPocketCard(
    modifier: Modifier = Modifier,
    item: BudgetProgressItem,
    currency: String,
    onClick: () -> Unit
) {
    val label = if (item.isOverall) stringResource(R.string.overall_label) else item.title
    val percent = if (item.limit > 0) ((item.spent / item.limit) * 100).toInt() else 0
    val barColor = budgetStatusColor(item.status)
    val animatedProgress by animateFloatAsState(
        targetValue = item.progress,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "pocket_progress"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Card(
        modifier = modifier
            .pressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label.take(1).uppercase(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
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
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = "$currency ${String.format("%.2f", item.spent)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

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
        }
    }
}

@Composable
private fun ReferenceTransactionRow(
    item: TransactionWithCategory,
    currency: String,
    delayMillis: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val tx = item.transaction
    val isIncome = tx.type == Transaction.TYPE_INCOME
    val amountColor = if (isIncome) StatusOkColor else MaterialTheme.colorScheme.onSurface
    val sign = if (isIncome) "+" else "-"
    val initials = item.categoryName.split(" ")
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .take(2)
        .joinToString("")
        .ifEmpty { "TX" }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .fadeSlideIn(delayMillis),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.categoryName,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val subtitle = buildString {
                    append(DateUtils.formatDate(tx.date))
                    if (!tx.note.isNullOrBlank()) {
                        append(" • ")
                        append(tx.note)
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "$sign$currency ${String.format("%.2f", tx.amount)}",
                color = amountColor,
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = stringResource(R.string.edit),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = stringResource(R.string.delete),
                    tint = StatusExceededColor.copy(alpha = 0.75f),
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
fun ReferenceFloatingNavBar(
    activeIndex: Int,
    onHome: () -> Unit,
    onBudgets: () -> Unit,
    onReports: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(34.dp),
            color = HeroBlack,
            shadowElevation = 12.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FloatingPillTab(
                    selected = activeIndex == 0,
                    icon = Icons.Default.Home,
                    label = stringResource(R.string.dashboard_title),
                    onClick = onHome
                )
                FloatingPillTab(
                    selected = activeIndex == 1,
                    icon = Icons.Default.AccountBalanceWallet,
                    label = stringResource(R.string.budgets_title),
                    onClick = onBudgets
                )
                FloatingPillTab(
                    selected = activeIndex == 2,
                    icon = Icons.Default.BarChart,
                    label = stringResource(R.string.reports_title),
                    onClick = onReports
                )
            }
        }
    }
}

@Composable
private fun FloatingPillTab(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor = if (selected) Color.White else Color.Transparent
    val contentColor = if (selected) HeroBlack else Color.White.copy(alpha = 0.75f)

    Row(
        modifier = Modifier
            .pressScale(interactionSource)
            .clip(RoundedCornerShape(26.dp))
            .background(bgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(20.dp))
        if (selected) {
            Text(
                text = label,
                color = contentColor,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
