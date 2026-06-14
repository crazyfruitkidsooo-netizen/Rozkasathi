package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.launch
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.*
import com.example.ui.LedgerViewModel
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MainLedgerApp(viewModel: LedgerViewModel) {
    val isLocked by viewModel.isAppLockedNow.collectAsState()
    val activeTab by viewModel.activeTab.collectAsState()
    val isTutorialCompleted by viewModel.tutorialCompleted.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (isLocked) {
            PinLockScreen(viewModel)
        } else {
            if (!isTutorialCompleted) {
                AppTutorialDialog(
                    viewModel = viewModel,
                    onDismiss = { viewModel.completeTutorial() }
                )
            }
            Scaffold(
                bottomBar = {
                    NavigationBar(
                        modifier = Modifier.navigationBarsPadding(),
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 8.dp
                    ) {
                        val tabs = listOf(
                            Triple("DASHBOARD", Icons.Default.Dashboard, "Dashboard"),
                            Triple("TRANSACTIONS", Icons.Default.ReceiptLong, "Transactions"),
                            Triple("CREDIT", Icons.Default.Groups, "Credit (Udhari)"),
                            Triple("BUDGETS", Icons.Default.PieChart, "Budgets"),
                            Triple("SAVINGS", Icons.Default.TrendingUp, "Savings Goals"),
                            Triple("SETTINGS", Icons.Default.Settings, "Settings")
                        )
                        tabs.forEach { (tabId, icon, label) ->
                            NavigationBarItem(
                                selected = activeTab == tabId,
                                onClick = { viewModel.activeTab.value = tabId },
                                icon = { Icon(icon, contentDescription = label) },
                                label = {
                                    Text(
                                        viewModel.translate(label),
                                        fontSize = 11.sp,
                                        fontWeight = if (activeTab == tabId) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                        },
                        label = "tab_transition"
                    ) { targetTab ->
                        when (targetTab) {
                            "DASHBOARD" -> DashboardScreen(viewModel)
                            "TRANSACTIONS" -> TransactionsScreen(viewModel)
                            "CREDIT" -> CreditScreen(viewModel)
                            "BUDGETS" -> BudgetsScreen(viewModel)
                            "SAVINGS" -> SavingsGoalsScreen(viewModel)
                            "SETTINGS" -> SettingsScreen(viewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PinLockScreen(viewModel: LedgerViewModel) {
    var pinValue by remember { mutableStateOf("") }
    var hasError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            )
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = "App Locked",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(72.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = viewModel.translate("LedgerPro Offline"),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "100% Offline Financial Security",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = viewModel.translate("Enter PIN"),
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Visual Dots Indicator
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(4) { idx ->
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(
                            if (idx < pinValue.length) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                        )
                )
            }
        }

        if (hasError) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Invalid PIN, please try again (गलत पिन)",
                color = MaterialTheme.colorScheme.error,
                fontSize = 14.sp
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        // Custom Numeric Grid Keypad (100% reliable for touch targets)
        val buttons = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("clear", "0", "submit")
        )

        buttons.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(0.85f),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row.forEach { char ->
                    Box(
                        modifier = Modifier
                            .padding(8.dp)
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                when (char) {
                                    "submit" -> MaterialTheme.colorScheme.primary
                                    "clear" -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                            .clickable(onClick = {
                                hasError = false
                                when (char) {
                                    "clear" -> {
                                        if (pinValue.isNotEmpty()) pinValue = pinValue.dropLast(1)
                                    }
                                    "submit" -> {
                                        if (viewModel.unlockApp(pinValue)) {
                                            // success
                                        } else {
                                            hasError = true
                                            pinValue = ""
                                        }
                                    }
                                    else -> {
                                        if (pinValue.length < 4) {
                                            pinValue += char
                                        }
                                        if (pinValue.length == 4) {
                                            if (viewModel.unlockApp(pinValue)) {
                                                // auto success
                                            } else {
                                                hasError = true
                                                pinValue = ""
                                            }
                                        }
                                    }
                                }
                            })
                            .testTag("pin_btn_$char"),
                        contentAlignment = Alignment.Center
                    ) {
                        when (char) {
                            "clear" -> Icon(Icons.Default.Backspace, contentDescription = "Clear", tint = MaterialTheme.colorScheme.error)
                            "submit" -> Icon(Icons.Default.Check, contentDescription = "Submit", tint = MaterialTheme.colorScheme.onPrimary)
                            else -> Text(
                                text = char,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (char == "submit") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        }
    }
}

// Data structures and helper models for Visual Analytics
data class MonthCashFlow(val monthName: String, val income: Double, val expense: Double)
data class CategorySpending(val category: String, val amount: Double, val percent: Float, val color: Color)

fun getMonthlyCashFlow(transactions: List<Transaction>): List<MonthCashFlow> {
    val sdf = SimpleDateFormat("MMM yyyy", java.util.Locale.getDefault())
    val grouped = transactions.groupBy { sdf.format(java.util.Date(it.date)) }
    val result = grouped.map { (month, txList) ->
        val inc = txList.filter { it.type == "INCOME" }.sumOf { it.amount }
        val exp = txList.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        MonthCashFlow(month, inc, exp)
    }.take(6)
    return result.reversed()
}

fun getCategorySpending(transactions: List<Transaction>): List<CategorySpending> {
    val expenses = transactions.filter { it.type == "EXPENSE" }
    val totalExpense = expenses.sumOf { it.amount }
    if (totalExpense == 0.0) return emptyList()

    val colors = listOf(
        Color(0xFF6750A4), // Primary violet
        Color(0xFFFBBF24), // Gold/Yellow
        Color(0xFF00D2FF), // Neon cyan
        Color(0xFFFF5252), // Red
        Color(0xFF4CAF50), // Green
        Color(0xFF9C27B0), // Purple
        Color(0xFFFF9800), // Orange
        Color(0xFF795548)  // Brown
    )

    val grouped = expenses.groupBy { it.category }
    var colorIndex = 0
    return grouped.map { (cat, txList) ->
        val sum = txList.sumOf { it.amount }
        val pct = (sum / totalExpense).toFloat()
        val col = colors[colorIndex % colors.size]
        colorIndex++
        CategorySpending(cat, sum, pct, col)
    }.sortedByDescending { it.amount }
}

@Composable
fun IncomeExpenseBarChart(data: List<MonthCashFlow>, viewModel: LedgerViewModel) {
    if (data.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().height(160.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(viewModel.translate("No cash flow data available yet."), color = Color.Gray, fontSize = 13.sp)
            }
        }
        return
    }

    val maxAmount = data.maxOf { maxOf(it.income, it.expense) }.coerceAtLeast(1000.0)
    
    Card(
        modifier = Modifier.fillMaxWidth().testTag("income_expense_bar_chart"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Monthly Financial Breakdown" + " (" + viewModel.translate("Income vs Expenses") + ")",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
            ) {
                val width = size.width
                val height = size.height
                val paddingLeft = 100f
                val paddingBottom = 40f
                val chartWidth = width - paddingLeft
                val chartHeight = height - paddingBottom
                
                // Draw horizontal line grids
                val gridLines = 4
                for (i in 0..gridLines) {
                    val y = chartHeight * (1f - i.toFloat() / gridLines)
                    drawLine(
                        color = Color.Gray.copy(alpha = 0.2f),
                        start = androidx.compose.ui.geometry.Offset(paddingLeft, y),
                        end = androidx.compose.ui.geometry.Offset(width, y),
                        strokeWidth = 2f
                    )
                }

                // Draw Bars
                val numMonths = data.size
                val spacePerMonth = chartWidth / numMonths
                val barWidth = spacePerMonth * 0.25f
                val gap = spacePerMonth * 0.1f
                
                data.forEachIndexed { index, flow ->
                    val xGroupStart = paddingLeft + (index * spacePerMonth) + (spacePerMonth * 0.15f)
                    
                    // Income Bar (Green)
                    val incomeHeight = (flow.income / maxAmount) * chartHeight
                    val incomeTop = (chartHeight - incomeHeight).toFloat()
                    if (incomeHeight > 0) {
                        drawRoundRect(
                            color = NaturalGreen,
                            topLeft = androidx.compose.ui.geometry.Offset(xGroupStart, incomeTop),
                            size = androidx.compose.ui.geometry.Size(barWidth, incomeHeight.toFloat()),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                        )
                    }
                    
                    // Expense Bar (Red)
                    val expenseHeight = (flow.expense / maxAmount) * chartHeight
                    val expenseTop = (chartHeight - expenseHeight).toFloat()
                    if (expenseHeight > 0) {
                        drawRoundRect(
                            color = NaturalRed,
                            topLeft = androidx.compose.ui.geometry.Offset(xGroupStart + barWidth + gap, expenseTop),
                            size = androidx.compose.ui.geometry.Size(barWidth, expenseHeight.toFloat()),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // X labels (Months)
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 34.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                data.forEach {
                    Text(
                        text = it.monthName.split(" ").firstOrNull() ?: "",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.Gray,
                        modifier = Modifier.width(42.dp),
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Legends
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(NaturalGreen))
                Spacer(modifier = Modifier.width(6.dp))
                Text(viewModel.translate("Income"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.width(20.dp))
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(NaturalRed))
                Spacer(modifier = Modifier.width(6.dp))
                Text(viewModel.translate("Expenses"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
fun CategoryDonutChart(data: List<CategorySpending>, viewModel: LedgerViewModel) {
    if (data.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().height(160.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(viewModel.translate("No expenses tracked for breakdown."), color = Color.Gray, fontSize = 13.sp)
            }
        }
        return
    }

    var selectedIndex by remember { mutableStateOf(-1) }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("spending_breakdown_donut_chart"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = viewModel.translate("Spending Breakdown by Category"),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Interactive Donut Chart Canvas
                Box(
                    modifier = Modifier
                        .size(126.dp)
                        .weight(1.2f),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        var startAngle = -90f
                        data.forEachIndexed { index, spending ->
                            val sweepAngle = spending.percent * 360f
                            val isSelected = index == selectedIndex
                            val strokeWidthVal = if (isSelected) 36f else 22f
                            
                            drawArc(
                                color = spending.color,
                                startAngle = startAngle,
                                sweepAngle = sweepAngle,
                                useCenter = false,
                                style = Stroke(width = strokeWidthVal, cap = StrokeCap.Round)
                            )
                            startAngle += sweepAngle
                        }
                    }
                    
                    // Inside labels
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(12.dp)) {
                        if (selectedIndex != -1 && selectedIndex < data.size) {
                            val active = data[selectedIndex]
                            Text(
                                text = active.category,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "₹${"%,.0f".format(active.amount)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${"%.1f".format(active.percent * 100)}%",
                                fontSize = 9.sp,
                                color = Color.Gray
                            )
                        } else {
                            val totalSum = data.sumOf { it.amount }
                            Text(
                                text = viewModel.translate("Total"),
                                fontSize = 10.sp,
                                color = Color.Gray
                            )
                            Text(
                                text = "₹${"%,.0f".format(totalSum)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                // Color Legend details
                Column(
                    modifier = Modifier.weight(1.8f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    data.take(5).forEachIndexed { index, spending ->
                        val isSelected = index == selectedIndex
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent)
                                .clickable {
                                    selectedIndex = if (isSelected) -1 else index
                                }
                                .padding(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(spending.color)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = spending.category,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "₹${"%.0f".format(spending.amount)}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "${"%.1f".format(spending.percent * 100)}%",
                                    fontSize = 9.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                    if (data.size > 5) {
                        val otherSum = data.drop(5).sumOf { it.amount }
                        Text(
                            text = "+ ${data.size - 5} more categories (₹${"%.0f".format(otherSum)})",
                            fontSize = 9.sp,
                            color = Color.Gray,
                            modifier = Modifier.padding(start = 12.dp, top = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InteractiveCategoryAnalysisCard(
    categoryData: List<CategorySpending>,
    monthlyData: List<MonthCashFlow>,
    viewModel: LedgerViewModel
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("interactive_category_analysis_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Analytics,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = viewModel.translate("LedgerPro Smart Financial Analysis"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            
            val totalSpent = categoryData.sumOf { it.amount }
            val highestCategory = categoryData.firstOrNull()?.category ?: viewModel.translate("None")
            val highestAmount = categoryData.firstOrNull()?.amount ?: 0.0
            
            Text(
                text = if (totalSpent > 0.0) {
                    "Your highest spending category is $highestCategory, which accounts for ${"%.1f".format((highestAmount / totalSpent) * 100)}% of your total expenses (₹${"%,.0f".format(highestAmount)})."
                } else {
                    "No expense patterns tracked yet. Begin logging details to receive automated high-contrast financial insights."
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 16.sp
            )
            
            if (monthlyData.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                val latestMonth = monthlyData.last()
                val netSavings = latestMonth.income - latestMonth.expense
                Text(
                    text = if (netSavings >= 0.0) {
                        "For the current month, you have a positive net balance of ₹${"%,.0f".format(netSavings)} which indicates stable cash flow."
                    } else {
                        "For the current month, expenses exceed income by ₹${"%,.0f".format(java.lang.Math.abs(netSavings))}. Consider setting strict limits."
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
fun DashboardScreen(viewModel: LedgerViewModel) {
    val accounts by viewModel.accounts.collectAsState()
    val txs by viewModel.transactions.collectAsState()
    val contacts by viewModel.contacts.collectAsState()
    val budgets by viewModel.budgets.collectAsState()
    val businessMode by viewModel.isBusinessMode.collectAsState()

    var selectedSubTab by remember { mutableStateOf("OVERVIEW") } // "OVERVIEW" or "ANALYTICS"
    var showAddDialog by remember { mutableStateOf(false) }
    var showVoiceDialog by remember { mutableStateOf(false) }

    val formattedDate = SimpleDateFormat("dd MMM, yyyy", Locale.getDefault()).format(Date())

    // Calculations
    val totalIncome = txs.filter { it.type == "INCOME" }.sumOf { it.amount }
    val totalExpense = txs.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val netPL = totalIncome - totalExpense
    val totalAccountBalance = accounts.sumOf { it.initialBalance }

    // Udhari status
    val totalLent = contacts.filter { it.balance > 0 }.sumOf { it.balance }
    val totalBorrowed = contacts.filter { it.balance < 0 }.sumOf { Math.abs(it.balance) }

    val healthScore = viewModel.getFinancialHealthScore(txs, budgets)
    
    val monthlyData = remember(txs) { getMonthlyCashFlow(txs) }
    val categoryData = remember(txs) { getCategorySpending(txs) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("dashboard_scroller"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header Row with Switch Mode
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = viewModel.translate("LedgerPro Offline"),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = formattedDate,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }

                // Switch Business Mode Pill
                ElevatedFilterChip(
                    selected = businessMode,
                    onClick = { viewModel.toggleBusinessMode() },
                    label = {
                        Text(
                            text = if (businessMode) viewModel.translate("Business Mode")
                                   else viewModel.translate("Personal Mode"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (businessMode) Icons.Default.Storefront else Icons.Default.Person,
                            contentDescription = "mode",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
        }

        // Sub-Tab Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ElevatedFilterChip(
                    selected = selectedSubTab == "OVERVIEW",
                    onClick = { selectedSubTab = "OVERVIEW" },
                    label = { Text(viewModel.translate("Overview"), fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    leadingIcon = { Icon(Icons.Default.Dashboard, contentDescription = "overview", modifier = Modifier.size(14.dp)) }
                )
                ElevatedFilterChip(
                    selected = selectedSubTab == "ANALYTICS",
                    onClick = { selectedSubTab = "ANALYTICS" },
                    label = { Text(viewModel.translate("Visual Analytics"), fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    leadingIcon = { Icon(Icons.Default.TrendingUp, contentDescription = "analytics", modifier = Modifier.size(14.dp)) }
                )
            }
        }

        // Conditional Layout Items
        if (selectedSubTab == "OVERVIEW") {
            // Cash Flow Insights Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = viewModel.translate("Net Balance"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "₹${"%,.2f".format(totalAccountBalance)}",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(NaturalGreen)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = viewModel.translate("Total Income"),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                )
                            }
                            Text(
                                text = "₹${"%,.2f".format(totalIncome)}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(NaturalRed)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = viewModel.translate("Total Expenses"),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                )
                            }
                            Text(
                                text = "₹${"%,.2f".format(totalExpense)}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Udhari (Lent vs Borrowed) Brief Grid Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.ArrowOutward, contentDescription = "Lent", tint = NaturalGreen)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(viewModel.translate("Owes You"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        Text("₹${"%,.0f".format(totalLent)}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = NaturalGreen)
                    }
                    Divider(modifier = Modifier.height(40.dp).width(1.dp).align(Alignment.CenterVertically))
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.CallReceived, contentDescription = "Borrowed", tint = NaturalRed)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(viewModel.translate("You Owe"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        Text("₹${"%,.0f".format(totalBorrowed)}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = NaturalRed)
                    }
                }
            }
        }

        // Financial Canvas Gauge & Health coaching tip
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = viewModel.translate("Financial Health Score"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(100.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = Color.LightGray.copy(alpha = 0.3f),
                                startAngle = 140f,
                                sweepAngle = 260f,
                                useCenter = false,
                                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                            )
                            val sweepGradient = (healthScore / 100.0) * 260f
                            val color = when {
                                healthScore >= 80 -> NaturalGreen
                                healthScore >= 50 -> NaturalYellow
                                else -> NaturalRed
                            }
                            drawArc(
                                color = color,
                                startAngle = 140f,
                                sweepAngle = sweepGradient.toFloat(),
                                useCenter = false,
                                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${healthScore.toInt()}%", fontSize = 24.sp, fontWeight = FontWeight.Black)
                            Text(
                                text = when {
                                    healthScore >= 80 -> "EXCELLENT"
                                    healthScore >= 50 -> "STABLE"
                                    else -> "CRITICAL"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    healthScore >= 80 -> NaturalGreen
                                    healthScore >= 50 -> NaturalYellow
                                    else -> NaturalRed
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = when {
                            healthScore >= 80 -> "Superb! Spending is under strict control. Keep business records clean."
                            healthScore >= 50 -> "Good control, but check budget threshold limits closely to grow savings."
                            else -> "Alert! Expense exceeds income. Set strict budget limits in the app's budget tab!"
                        },
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Overall Budget Summary Card integration on the Dashboard
        item {
            val totalBudgetLimit = budgets.sumOf { it.limitAmount }
            if (budgets.isNotEmpty()) {
                val totalSpentOnBudgets = budgets.sumOf { b ->
                    txs.filter {
                        it.type == "EXPENSE" && it.category.equals(b.category, ignoreCase = true)
                    }.sumOf { it.amount }
                }
                val overBudgetCategoriesCount = budgets.count { b ->
                    val spentCat = txs.filter {
                        it.type == "EXPENSE" && it.category.equals(b.category, ignoreCase = true)
                    }.sumOf { it.amount }
                    spentCat > b.limitAmount
                }
                val nearingBudgetCategoriesCount = budgets.count { b ->
                    val spentCat = txs.filter {
                        it.type == "EXPENSE" && it.category.equals(b.category, ignoreCase = true)
                    }.sumOf { it.amount }
                    spentCat >= b.limitAmount * 0.8 && spentCat <= b.limitAmount
                }

                val overallRatio = if (totalBudgetLimit > 0) (totalSpentOnBudgets / totalBudgetLimit).toFloat().coerceIn(0f, 1f) else 0f

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.activeTab.value = "BUDGETS" },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.PieChart,
                                    contentDescription = "Budgets",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = viewModel.translate("Budgets Summary"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = viewModel.translate("Save"), // We translate this for Hindi dynamic support if language changes, or we can use "Reset Filters" placeholder
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = viewModel.translate("Spent from Budget"),
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                                Text(
                                    text = "₹${"%,.0f".format(totalSpentOnBudgets)}",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (totalSpentOnBudgets > totalBudgetLimit) NaturalRed else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = viewModel.translate("Total Budget"),
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                                Text(
                                    text = "₹${"%,.0f".format(totalBudgetLimit)}",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        LinearProgressIndicator(
                            progress = overallRatio,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (totalSpentOnBudgets > totalBudgetLimit) NaturalRed
                                    else if (totalSpentOnBudgets > totalBudgetLimit * 0.8) NaturalYellow
                                    else NaturalGreen
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Status Alerts integration
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (overBudgetCategoriesCount > 0) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(NaturalRed))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "$overBudgetCategoriesCount " + viewModel.translate("Over budget"),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NaturalRed
                                    )
                                }
                            }
                            if (nearingBudgetCategoriesCount > 0) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(NaturalYellow))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "$nearingBudgetCategoriesCount " + viewModel.translate("Nearing limit"),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NaturalYellow
                                    )
                                }
                            }
                            if (overBudgetCategoriesCount == 0 && nearingBudgetCategoriesCount == 0) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(NaturalGreen))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = viewModel.translate("All systems safe!"),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NaturalGreen
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.activeTab.value = "BUDGETS" },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = viewModel.translate("Budgets Summary"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Keep overhead under control! Set custom category limits in the budgets tab.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Setup",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        // Accounts list
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = viewModel.translate("Accounts"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(accounts) { acc ->
                        Card(
                            modifier = Modifier
                                .width(136.dp)
                                .height(95.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = when (acc.id) {
                                    "CASH" -> MaterialTheme.colorScheme.surfaceVariant
                                    "BANK" -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                    "UPI" -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                                    else -> MaterialTheme.colorScheme.surface
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Icon(
                                    imageVector = when (acc.type) {
                                        "CASH" -> Icons.Default.Payments
                                        "BANK" -> Icons.Default.AccountBalance
                                        "UPI" -> Icons.Default.QrCode
                                        else -> Icons.Default.AccountBalanceWallet
                                    },
                                    contentDescription = acc.name,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(acc.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text("₹${"%,.0f".format(acc.initialBalance)}", fontSize = 15.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
            item {
                IncomeExpenseBarChart(monthlyData, viewModel)
            }
            item {
                CategoryDonutChart(categoryData, viewModel)
            }
            item {
                InteractiveCategoryAnalysisCard(categoryData, monthlyData, viewModel)
            }
        }

        // Interactive Add Floating Button trigger Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("add_transaction_btn"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(viewModel.translate("Add Transaction"), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { showVoiceDialog = true },
                    modifier = Modifier
                        .weight(1.1f)
                        .height(56.dp)
                        .testTag("add_voice_transaction_btn"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF673AB7))
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "AI Voice Input", tint = Color.White)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(viewModel.translate("AI Voice"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }

        // Recent Transaction Logs Title
        item {
            Text(
                text = viewModel.translate("Recent Transactions"),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (txs.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Receipt, contentDescription = "None", tint = Color.Gray, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No transactions logged yet", fontWeight = FontWeight.Medium, color = Color.Gray)
                        Text("Tap 'Add Transaction' below to record income/expense", fontSize = 12.sp, color = Color.Gray)
                    }
                }
            }
        } else {
            items(txs.take(5)) { tx ->
                TransactionRow(tx, viewModel) {
                    viewModel.deleteTransaction(tx)
                }
            }
        }
    }

    if (showAddDialog) {
        AddTransactionDialog(viewModel = viewModel, onDismiss = { showAddDialog = false })
    }
    if (showVoiceDialog) {
        VoiceTransactionDialog(viewModel = viewModel, onDismiss = { showVoiceDialog = false })
    }
}

@Composable
fun TransactionRow(tx: Transaction, viewModel: LedgerViewModel, onDelete: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tx_row_${tx.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (tx.type == "INCOME") NaturalGreen.copy(alpha = 0.15f)
                            else NaturalRed.copy(alpha = 0.15f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (tx.type == "INCOME") Icons.Default.VerticalAlignBottom else Icons.Default.VerticalAlignTop,
                        contentDescription = "direction",
                        tint = if (tx.type == "INCOME") NaturalGreen else NaturalRed
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = viewModel.translate(tx.category),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (!tx.subcategory.isNullOrBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = tx.subcategory,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Text(
                        text = if (tx.notes.isNotEmpty()) tx.notes else tx.accountId,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${if (tx.type == "INCOME") "+" else "-"} ₹${"%,.0f".format(tx.amount)}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = if (tx.type == "INCOME") NaturalGreen else NaturalRed
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color.Gray, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
fun AddTransactionDialog(viewModel: LedgerViewModel, onDismiss: () -> Unit) {
    var type by remember { mutableStateOf("EXPENSE") }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Food") }
    var subcategory by remember { mutableStateOf("") }
    var accountId by remember { mutableStateOf("CASH") }
    var notes by remember { mutableStateOf("") }

    val categories = if (type == "INCOME") listOf("Salary", "Business", "Sale", "Investments", "Other")
                     else listOf("Food", "Groceries", "Rent", "Utilities", "Transport", "Farming", "Household", "Other")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .testTag("add_tx_dialog"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = viewModel.translate("Add Transaction"),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Income / Expense Row Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (type == "EXPENSE") MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { type = "EXPENSE"; category = "Food" },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = viewModel.translate("Expense"),
                            color = if (type == "EXPENSE") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (type == "INCOME") MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { type = "INCOME"; category = "Salary" },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = viewModel.translate("Income"),
                            color = if (type == "INCOME") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount (राशि ₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("add_tx_amount"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Account Selection
                Text("Select Account (माध्यम)", fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.align(Alignment.Start))
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val accs = listOf("CASH", "BANK", "WALLET", "UPI")
                    accs.forEach { acc ->
                        val selected = accountId == acc
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { accountId = acc },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                acc,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Category selection dropdown-like list
                Text("Select Category (श्रेणी)", fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.align(Alignment.Start))
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(categories) { cat ->
                        val isSel = category == cat
                        FilterChip(
                            selected = isSel,
                            onClick = { category = cat },
                            label = { Text(viewModel.translate(cat), fontSize = 12.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = subcategory,
                    onValueChange = { subcategory = it },
                    label = { Text(viewModel.translate("Subcategory") + " (" + viewModel.translate("Other") + ")") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth().testTag("add_tx_subcat"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Details / Notes (नोट / टिप्पणी)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth().testTag("add_tx_notes"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text(viewModel.translate("Cancel"))
                    }
                    Button(
                        onClick = {
                            val amtDouble = amount.toDoubleOrNull() ?: 0.0
                            if (amtDouble > 0) {
                                viewModel.addTransaction(
                                    type = type,
                                    amount = amtDouble,
                                    category = category,
                                    subcategory = subcategory,
                                    accountId = accountId,
                                    notes = notes
                                )
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1.5f).height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(viewModel.translate("Save"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun TransactionsScreen(viewModel: LedgerViewModel) {
    val txs by viewModel.transactions.collectAsState()
    val searchQuery by viewModel.transactionSearchQuery.collectAsState()
    val typeFilter by viewModel.transactionTypeFilter.collectAsState()
    val searchAccountFilter by viewModel.transactionAccountFilter.collectAsState()
    val duration by viewModel.durationFilter.collectAsState()
    val catCategory by viewModel.transactionCategoryFilter.collectAsState()
    val catSubcategory by viewModel.transactionSubcategoryFilter.collectAsState()
    val catMinAmount by viewModel.transactionMinAmountFilter.collectAsState()
    val catMaxAmount by viewModel.transactionMaxAmountFilter.collectAsState()
    val catStartDate by viewModel.transactionStartDateFilter.collectAsState()
    val catEndDate by viewModel.transactionEndDateFilter.collectAsState()

    val context = LocalContext.current
    val calendar = Calendar.getInstance()

    fun showDatePicker(onDateSelected: (Long) -> Unit) {
        val datePicker = android.app.DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val cal = Calendar.getInstance()
                cal.set(Calendar.YEAR, year)
                cal.set(Calendar.MONTH, month)
                cal.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                onDateSelected(cal.timeInMillis)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        datePicker.show()
    }

    var showAdvancedFilters by remember { mutableStateOf(false) }

    // Filter Logic
    val filteredList = txs.filter { tx ->
        // Keyword text search matching notes, category, or subcategory
        val matchSearch = searchQuery.isBlank() ||
                         tx.category.contains(searchQuery, ignoreCase = true) ||
                         tx.notes.contains(searchQuery, ignoreCase = true) ||
                         tx.subcategory.contains(searchQuery, ignoreCase = true)

        val matchType = typeFilter == "ALL" || tx.type == typeFilter
        val matchAcc = searchAccountFilter == "ALL" || tx.accountId == searchAccountFilter

        val matchDuration = when (duration) {
            "DAILY" -> (System.currentTimeMillis() - tx.date) <= (24 * 60 * 60 * 1000L)
            "WEEKLY" -> (System.currentTimeMillis() - tx.date) <= (7 * 24 * 60 * 60 * 1000L)
            "MONTHLY" -> (System.currentTimeMillis() - tx.date) <= (30 * 24 * 60 * 60 * 1000L)
            "YEARLY" -> (System.currentTimeMillis() - tx.date) <= (365 * 24 * 60 * 60 * 1000L)
            else -> true
        }

        // Advanced filter parameters
        val matchCategory = catCategory == "ALL" || tx.category.equals(catCategory, ignoreCase = true)
        val matchSubcategory = catSubcategory.isBlank() || tx.subcategory.contains(catSubcategory, ignoreCase = true)

        val minAmtVal = catMinAmount.toDoubleOrNull()
        val matchMinAmt = minAmtVal == null || tx.amount >= minAmtVal

        val maxAmtVal = catMaxAmount.toDoubleOrNull()
        val matchMaxAmt = maxAmtVal == null || tx.amount <= maxAmtVal

        val sDate = catStartDate
        val eDate = catEndDate
        val matchStartDate = sDate == null || tx.date >= sDate
        val matchEndDate = eDate == null || tx.date <= (eDate + 86399999L)

        matchSearch && matchType && matchAcc && matchDuration && matchCategory && matchSubcategory && matchMinAmt && matchMaxAmt && matchStartDate && matchEndDate
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = viewModel.translate("Transactions"),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                var showExportDialog by remember { mutableStateOf(false) }

                IconButton(
                    onClick = { showExportDialog = true },
                    modifier = Modifier
                        .size(40.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Export Transactions",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (showExportDialog) {
                    ExportTransactionsDialog(
                        onDismiss = { showExportDialog = false },
                        filteredList = filteredList,
                        viewModel = viewModel
                    )
                }

                if (filteredList.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "${filteredList.size} log(s)",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        // Search Bar + Expand Advanced Filters trigger Icon
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.transactionSearchQuery.value = it },
                label = { Text(viewModel.translate("Search Transactions") + "...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = { showAdvancedFilters = !showAdvancedFilters },
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        if (showAdvancedFilters) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "Advanced Filters",
                    tint = if (showAdvancedFilters) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Advanced filter section (Collapsible)
        AnimatedVisibility(
            visible = showAdvancedFilters,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.FilterAlt, contentDescription = "", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = viewModel.translate("Advanced Filters"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        TextButton(
                            onClick = { viewModel.clearAllFilters() }
                        ) {
                            Text(viewModel.translate("Reset Filters"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        }
                    }

                    // Category Filter Selection
                    Text(viewModel.translate("Category"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    val categories = listOf("ALL", "Food", "Groceries", "Rent", "Utilities", "Transport", "Farming", "Household", "Salary", "Business", "Sale", "Investments", "Other")
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(categories) { cat ->
                            FilterChip(
                                selected = catCategory == cat,
                                onClick = { viewModel.transactionCategoryFilter.value = cat },
                                label = { Text(if (cat == "ALL") viewModel.translate("All Period") else viewModel.translate(cat), fontSize = 11.sp) }
                            )
                        }
                    }

                    // Subcategory Filter Input
                    OutlinedTextField(
                        value = catSubcategory,
                        onValueChange = { viewModel.transactionSubcategoryFilter.value = it },
                        label = { Text(viewModel.translate("Subcategory") + " (जैसे: Dinner, Tea)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )

                    // Amount Limit Ranges
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = catMinAmount,
                            onValueChange = { viewModel.transactionMinAmountFilter.value = it },
                            label = { Text(viewModel.translate("Min Amount") + " (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = catMaxAmount,
                            onValueChange = { viewModel.transactionMaxAmountFilter.value = it },
                            label = { Text(viewModel.translate("Max Amount") + " (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true
                        )
                    }

                    // Account selections inline
                    Text(viewModel.translate("Account"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val accountsOptions = listOf("ALL", "CASH", "BANK", "WALLET", "UPI")
                        accountsOptions.forEach { acc ->
                            val isSel = searchAccountFilter == acc
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { viewModel.transactionAccountFilter.value = acc },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = acc,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Date Range Pickers
                    Text(viewModel.translate("Filter by Date Range"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    val sDate = catStartDate
                    val eDate = catEndDate
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                showDatePicker { dateLong -> viewModel.transactionStartDateFilter.value = dateLong }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (sDate != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (sDate != null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Text(
                                text = if (sDate != null) dateFormat.format(Date(sDate)) else viewModel.translate("Start Date"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Button(
                            onClick = {
                                showDatePicker { dateLong -> viewModel.transactionEndDateFilter.value = dateLong }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (eDate != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (eDate != null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Text(
                                text = if (eDate != null) dateFormat.format(Date(eDate)) else viewModel.translate("End Date"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Time durations filters
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val durations = listOf("ALL", "DAILY", "WEEKLY", "MONTHLY", "YEARLY")
            durations.forEach { dur ->
                val active = duration == dur
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { viewModel.durationFilter.value = dur },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (dur) {
                            "ALL" -> viewModel.translate("All Period")
                            "DAILY" -> viewModel.translate("Daily")
                            "WEEKLY" -> viewModel.translate("Weekly")
                            "MONTHLY" -> viewModel.translate("Monthly")
                            "YEARLY" -> viewModel.translate("Yearly")
                            else -> dur
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Type filter chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL", "INCOME", "EXPENSE").forEach { item ->
                FilterChip(
                    selected = typeFilter == item,
                    onClick = { viewModel.transactionTypeFilter.value = item },
                    label = { Text(viewModel.translate(item)) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filteredList) { tx ->
                TransactionRow(tx = tx, viewModel = viewModel) {
                    viewModel.deleteTransaction(tx)
                }
            }
        }
    }
}

@Composable
fun CreditScreen(viewModel: LedgerViewModel) {
    val contacts by viewModel.contacts.collectAsState()
    val creditTxs by viewModel.creditTransactions.collectAsState()
    val activeContactId by viewModel.selectedContactId.collectAsState()

    var showContactDialog by remember { mutableStateOf(false) }

    if (activeContactId != null) {
        // Individual ledger view
        val currentContact = contacts.find { it.id == activeContactId }
        if (currentContact != null) {
            ContactLedgerView(contact = currentContact, viewModel = viewModel)
        } else {
            viewModel.selectedContactId.value = null
        }
    } else {
        // Main ledger list
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = viewModel.translate("Credit (Udhari)"),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Button(
                    onClick = { showContactDialog = true },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(viewModel.translate("Add Udhari Customer"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (contacts.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.PeopleOutline, contentDescription = "None", tint = Color.Gray, modifier = Modifier.size(52.dp))
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("No loan ledger items added yet", fontWeight = FontWeight.SemiBold)
                                Text("Record loan, udhari and dues offline here", fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                    }
                } else {
                    items(contacts) { contact ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.selectedContactId.value = contact.id },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = contact.name.take(1).uppercase(),
                                            fontWeight = FontWeight.Black,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = 18.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(contact.name, fontWeight = FontWeight.Bold)
                                        if (contact.phone.isNotEmpty()) {
                                            Text(contact.phone, fontSize = 12.sp, color = Color.Gray)
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    val amt = contact.balance
                                    Text(
                                        text = if (amt > 0) "Owes You (देंगे)" else if (amt < 0) "You Owe (लेंगे)" else "Settled (चुक्ता)",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (amt > 0) NaturalGreen else if (amt < 0) NaturalRed else Color.Gray
                                    )
                                    Text(
                                        text = "₹${"%,.0f".format(Math.abs(amt))}",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (amt > 0) NaturalGreen else if (amt < 0) NaturalRed else Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showContactDialog) {
        Dialog(onDismissRequest = { showContactDialog = false }) {
            var name by remember { mutableStateOf("") }
            var phone by remember { mutableStateOf("") }
            var notes by remember { mutableStateOf("") }
            var creditLimitStr by remember { mutableStateOf("") }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text("Add Udhari Cust / Client", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Customer Name (ग्राहक का नाम)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number optional (फ़ोन नंबर)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = creditLimitStr,
                        onValueChange = { creditLimitStr = it },
                        label = { Text("Credit Limit optional (क्रेडिट सीमा)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Description / Address") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { showContactDialog = false }) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (name.isNotBlank()) {
                                    val limitVal = creditLimitStr.toDoubleOrNull() ?: 0.0
                                    viewModel.addContact(name, phone, notes, limitVal)
                                    showContactDialog = false
                                }
                            }
                        ) {
                            Text("Save Client Code")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContactLedgerView(contact: CreditContact, viewModel: LedgerViewModel) {
    val txs: List<CreditTransaction> by viewModel.getTransactionsForContact(contact.id).collectAsState(initial = emptyList())
    var showRecordDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Contact details card back button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.selectedContactId.value = null }) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Text(contact.name, fontSize = 20.sp, fontWeight = FontWeight.Black)
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (contact.balance > 0) NaturalGreen.copy(alpha = 0.12f)
                                 else if (contact.balance < 0) NaturalRed.copy(alpha = 0.12f)
                                 else MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = if (contact.balance > 0) viewModel.translate("Owes You")
                           else if (contact.balance < 0) viewModel.translate("You Owe")
                           else "Settle Completed (पूर्ण चुक्ता)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = if (contact.balance > 0) NaturalGreen else if (contact.balance < 0) NaturalRed else Color.Gray
                )
                Text(
                    text = "₹${"%,.2f".format(Math.abs(contact.balance))}",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    color = if (contact.balance > 0) NaturalGreen else if (contact.balance < 0) NaturalRed else Color.Gray
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Breakdown flows
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val totalLent = txs.filter { it.type == "LENT" }.sumOf { it.amount }
                    val totalReceived = txs.filter { it.type == "REPAYMENT_RECEIVED" }.sumOf { it.amount }
                    val totalBorrowed = txs.filter { it.type == "BORROWED" }.sumOf { it.amount }
                    val totalPaid = txs.filter { it.type == "REPAYMENT_PAID" }.sumOf { it.amount }

                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Lent: ₹${"%,.0f".format(totalLent)}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NaturalGreen)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("Recv'd: ₹${"%,.0f".format(totalReceived)}", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Borrowed: ₹${"%,.0f".format(totalBorrowed)}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NaturalRed)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("Paid: ₹${"%,.0f".format(totalPaid)}", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }

                // Credit Limit section
                var showDefineLimitDialog by remember { mutableStateOf(false) }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Shield, contentDescription = "Limit", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Credit Limit: ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (contact.creditLimit > 0) "₹${"%,.0f".format(contact.creditLimit)}" else "Not Configured",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (contact.creditLimit > 0) MaterialTheme.colorScheme.primary else Color.Gray
                                )
                            }

                            TextButton(
                                onClick = { showDefineLimitDialog = true },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(if (contact.creditLimit > 0) "Change (बदलें)" else "Set Limit (सीमा तय करें)", fontSize = 10.sp)
                            }
                        }

                        if (contact.creditLimit > 0) {
                            Spacer(modifier = Modifier.height(6.dp))
                            val utilizationFraction = (contact.balance / contact.creditLimit).coerceIn(0.0, 1.0).toFloat()
                            val utilizationPercentage = (utilizationFraction * 100).toInt()
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Utilization: $utilizationPercentage%", fontSize = 10.sp, color = Color.Gray)
                                val remaining = (contact.creditLimit - contact.balance).coerceAtLeast(0.0)
                                Text("Remaining: ₹${"%,.0f".format(remaining)}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (remaining < contact.creditLimit * 0.2) Color.Red else Color.Gray)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { utilizationFraction },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                color = if (utilizationFraction >= 1.0f) Color.Red else if (utilizationFraction >= 0.8f) Color(0xFFFBBF24) else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }

                if (showDefineLimitDialog) {
                    var newLimitStr by remember { mutableStateOf(if (contact.creditLimit > 0) contact.creditLimit.toInt().toString() else "") }
                    AlertDialog(
                        onDismissRequest = { showDefineLimitDialog = false },
                        title = { Text("Define Credit Limit (क्रेडिट सीमा तय करें)") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Specify the maximum credit limit for ${contact.name}.", fontSize = 12.sp, color = Color.Gray)
                                OutlinedTextField(
                                    value = newLimitStr,
                                    onValueChange = { newLimitStr = it },
                                    label = { Text("Credit Limit Amount (₹)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    val limitVal = newLimitStr.toDoubleOrNull() ?: 0.0
                                    viewModel.updateContactLimit(contact.id, limitVal)
                                    showDefineLimitDialog = false
                                    Toast.makeText(context, "Credit Limit updated successfully!", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Text("Save")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDefineLimitDialog = false }) {
                                Text("Cancel")
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.settleCredit(contact) },
                        modifier = Modifier.weight(1.5f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Paid, contentDescription = "Settle", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(viewModel.translate("Settle Account"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    // Export / Share Statement Button
                    IconButton(
                        onClick = {
                            val report = buildString {
                                append("------------ LEDGER STATEMENT ------------\n")
                                append("Customer / client: ${contact.name}\n")
                                append("Phone: ${contact.phone}\n")
                                append("Outstanding Balance: ₹${contact.balance}\n")
                                append("Logs Summary:\n")
                                txs.forEach { t ->
                                    val dateStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(t.date))
                                    append("- $dateStr: [${t.type}] Amount: ₹${t.amount} Notes: ${t.notes}\n")
                                }
                                append("\nGenerated by LedgerPro Offline App (100% Secure)")
                            }

                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "LedgerPro Offline Statement for ${contact.name}")
                                putExtra(Intent.EXTRA_TEXT, report)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Ledger statement via"))
                        },
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                            .size(40.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    }

                    IconButton(
                        onClick = { viewModel.deleteContactAndData(contact, txs) },
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.errorContainer, CircleShape)
                            .size(40.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Customer", tint = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                viewModel.translate("Udhari Ledger Log"),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Button(
                onClick = { showRecordDialog = true },
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.AddCard, contentDescription = "Add Log")
                Spacer(modifier = Modifier.width(4.dp))
                Text(viewModel.translate("Add Lending Log"))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (txs.isEmpty()) {
                item {
                    Text(
                        text = viewModel.translate("No recent logs"),
                        textAlign = TextAlign.Center,
                        color = Color.Gray,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    )
                }
            } else {
                items(txs) { entry ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (entry.type == "LENT" || entry.type == "REPAYMENT_PAID") NaturalGreen.copy(alpha = 0.15f)
                                            else NaturalRed.copy(alpha = 0.15f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (entry.type == "LENT" || entry.type == "REPAYMENT_PAID") Icons.Default.AddCircleOutline else Icons.Default.RemoveCircleOutline,
                                        contentDescription = "direction",
                                        tint = if (entry.type == "LENT" || entry.type == "REPAYMENT_PAID") NaturalGreen else NaturalRed
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = when(entry.type) {
                                            "LENT" -> viewModel.translate("Lent")
                                            "BORROWED" -> viewModel.translate("Borrowed")
                                            "REPAYMENT_RECEIVED" -> "Repayment Recv'd"
                                            "REPAYMENT_PAID" -> "Repayment Paid"
                                            else -> entry.type
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    if (entry.notes.isNotEmpty()) {
                                        Text(entry.notes, fontSize = 11.sp, color = Color.Gray)
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "₹${"%,.0f".format(entry.amount)}",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 15.sp,
                                    color = if (entry.type == "LENT" || entry.type == "REPAYMENT_PAID") NaturalGreen else NaturalRed
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(onClick = { viewModel.deleteCreditTransaction(entry) }) {
                                    Icon(Icons.Default.Close, contentDescription = "Delete", tint = Color.Gray, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRecordDialog) {
        Dialog(onDismissRequest = { showRecordDialog = false }) {
            var selectedType by remember { mutableStateOf("LENT") }
            var amountText by remember { mutableStateOf("") }
            var notesText by remember { mutableStateOf("") }
            var dueDateText by remember { mutableStateOf("") }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("Add Ledger entry", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(16.dp))

                    // Type Options LENT, REPAYMENT_RECEIVED, BORROWED, REPAYMENT_PAID
                    Text(
                        text = "Transaction Type",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(
                                Pair("LENT", "Lent (दिया)"),
                                Pair("REPAYMENT_RECEIVED", "Received (मिला)")
                            ).forEach { pair ->
                                val isSelected = selectedType == pair.first
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isSelected) NaturalGreen
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .clickable { selectedType = pair.first },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = pair.second,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf(
                                Pair("BORROWED", "Borrowed (लिया)"),
                                Pair("REPAYMENT_PAID", "Paid (चुकाया)")
                            ).forEach { pair ->
                                val isSelected = selectedType == pair.first
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isSelected) NaturalRed
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .clickable { selectedType = pair.first },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = pair.second,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount (राशि ₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("What for? optional (विवरण)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = dueDateText,
                        onValueChange = { dueDateText = it },
                        label = { Text("Days until due (भुगतान दिन - empty for none)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { showRecordDialog = false }) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                val dAmt = amountText.toDoubleOrNull() ?: 0.0
                                val dueOffset = dueDateText.toLongOrNull() ?: 0L
                                val computedDue = if (dueOffset > 0) System.currentTimeMillis() + (dueOffset * 24 * 60 * 60 * 1000L) else null
                                if (dAmt > 0) {
                                    viewModel.addCreditTransaction(
                                        contactId = contact.id,
                                        type = selectedType,
                                        amount = dAmt,
                                        notes = notesText,
                                        dueDate = computedDue
                                    )
                                    showRecordDialog = false
                                }
                            }
                        ) {
                            Text("Add to ledger")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BudgetsScreen(viewModel: LedgerViewModel) {
    val budgets by viewModel.budgets.collectAsState()
    val transactions by viewModel.transactions.collectAsState()

    var showAddBudgetDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = viewModel.translate("Budgets"),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                var showExportDialog by remember { mutableStateOf(false) }

                IconButton(
                    onClick = { showExportDialog = true },
                    modifier = Modifier
                        .size(40.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Export Budgets",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (showExportDialog) {
                    ExportBudgetsDialog(
                        onDismiss = { showExportDialog = false },
                        budgets = budgets,
                        transactions = transactions,
                        viewModel = viewModel
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(onClick = { showAddBudgetDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(viewModel.translate("Add Budget Limit"), fontSize = 11.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (budgets.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Info, contentDescription = "None", tint = Color.Gray, modifier = Modifier.size(52.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("No monthly budgets set yet", fontWeight = FontWeight.SemiBold)
                            Text("Set monthly bounds to control expenses completely", fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                }
            } else {
                items(budgets) { b ->
                    // Calculate relative spent for current category
                    val spentCat = transactions.filter {
                        it.type == "EXPENSE" && it.category.equals(b.category, ignoreCase = true)
                    }.sumOf { it.amount }

                    val ratio = (spentCat / b.limitAmount).toFloat().coerceIn(0f, 1f)
                    val percent = (spentCat / b.limitAmount) * 100.0

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = viewModel.translate(b.category),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 16.sp
                                )
                                IconButton(onClick = { viewModel.deleteBudget(b) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color.Gray)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Spent : ₹${"%,.0f".format(spentCat)}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (spentCat > b.limitAmount) NaturalRed else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Limit : ₹${"%,.0f".format(b.limitAmount)}",
                                    fontSize = 13.sp,
                                    color = Color.Gray
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = ratio,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (spentCat > b.limitAmount) NaturalRed
                                        else if (spentCat > b.limitAmount * 0.8) NaturalYellow
                                        else NaturalGreen
                            )
                            if (spentCat > b.limitAmount) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Warning, contentDescription = "Warning", tint = NaturalRed, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(viewModel.translate("Over Budget Alert!"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NaturalRed)
                                }
                            } else if (spentCat >= b.limitAmount * 0.8) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Warning, contentDescription = "Warning", tint = NaturalYellow, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(viewModel.translate("Category Nearing Limit!"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NaturalYellow)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddBudgetDialog) {
        Dialog(onDismissRequest = { showAddBudgetDialog = false }) {
            var catSelected by remember { mutableStateOf("Food") }
            var limitText by remember { mutableStateOf("") }

            val categories = listOf("Food", "Groceries", "Rent", "Utilities", "Transport", "Farming", "Household", "Other")

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text("Add Budget limit", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { limitText = it },
                        label = { Text("Limit Threshold (मासिक सीमा ₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Under Category", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(categories) { cat ->
                            FilterChip(
                                selected = catSelected == cat,
                                onClick = { catSelected = cat },
                                label = { Text(viewModel.translate(cat)) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { showAddBudgetDialog = false }) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                val limitVal = limitText.toDoubleOrNull() ?: 0.0
                                if (limitVal > 0) {
                                    viewModel.addBudget(
                                        category = catSelected,
                                        limit = limitVal,
                                        monthYear = "06-2026"
                                    )
                                    showAddBudgetDialog = false
                                }
                            }
                        ) {
                            Text("Create Limit")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SavingsGoalsScreen(viewModel: LedgerViewModel) {
    val goals by viewModel.savingsGoals.collectAsState()
    var showAddGoalDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = viewModel.translate("Savings Goals"),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Button(onClick = { showAddGoalDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add")
                Spacer(modifier = Modifier.width(4.dp))
                Text(viewModel.translate("Add Goal"), fontSize = 11.sp)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (goals.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Flag, contentDescription = "None", tint = Color.Gray, modifier = Modifier.size(52.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("No Savings targets set", fontWeight = FontWeight.SemiBold)
                            Text("Set goals like farming seeds, store expansion, etc.", fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                }
            } else {
                items(goals) { goal ->
                    val ratio = (goal.currentAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f)
                    var depositAmt by remember { mutableStateOf("") }
                    var showContributeInput by remember { mutableStateOf(false) }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(goal.name, fontWeight = FontWeight.Black, fontSize = 16.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Saved: ₹${"%,.0f".format(goal.currentAmount)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NaturalGreen)
                                Text("Target: ₹${"%,.0f".format(goal.targetAmount)}", fontSize = 13.sp, color = Color.Gray)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = ratio,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = NaturalGreen
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            if (showContributeInput) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = depositAmt,
                                        onValueChange = { depositAmt = it },
                                        label = { Text("Contribute ₹") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = {
                                            val amt = depositAmt.toDoubleOrNull() ?: 0.0
                                            if (amt > 0) {
                                                viewModel.depositToSavings(goal, amt)
                                                showContributeInput = false
                                                depositAmt = ""
                                            }
                                        }
                                    ) {
                                        Text("Add")
                                    }
                                }
                            } else {
                                Button(
                                    onClick = { showContributeInput = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), contentColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(Icons.Default.Publish, contentDescription = "Deposit", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add Contribution (जमा करें)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddGoalDialog) {
        Dialog(onDismissRequest = { showAddGoalDialog = false }) {
            var goalName by remember { mutableStateOf("") }
            var targetAmtText by remember { mutableStateOf("") }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text("Add Savings Goal Target", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = goalName,
                        onValueChange = { goalName = it },
                        label = { Text("Goal Name (e.g. New Shop, Seeds)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = targetAmtText,
                        onValueChange = { targetAmtText = it },
                        label = { Text("Target Amount (लक्ष्य राशि ₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { showAddGoalDialog = false }) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                val dAmt = targetAmtText.toDoubleOrNull() ?: 0.0
                                if (goalName.isNotBlank() && dAmt > 0) {
                                    viewModel.addSavingsGoal(goalName, dAmt, System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000, "")
                                    showAddGoalDialog = false
                                }
                            }
                        ) {
                            Text("Create Goal")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(viewModel: LedgerViewModel) {
    val currentLang by viewModel.appLanguage.collectAsState()
    val currentPin by viewModel.pinSetupState.collectAsState()

    var pinText by remember { mutableStateOf("") }
    var showPinDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = viewModel.translate("Settings"),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        // Select Language Panel
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = viewModel.translate("Select Language"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { viewModel.changeLanguage("EN") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (currentLang == "EN") MaterialTheme.colorScheme.primary
                                             else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (currentLang == "EN") MaterialTheme.colorScheme.onPrimary
                                           else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text("English")
                    }
                    Button(
                        onClick = { viewModel.changeLanguage("HI") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (currentLang == "HI") MaterialTheme.colorScheme.primary
                                             else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (currentLang == "HI") MaterialTheme.colorScheme.onPrimary
                                           else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text("हिन्दी")
                    }
                }
            }
        }

        // Security Lock Custom Setup
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "App Privacy & Security (सुरक्षा पिन बही)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (!currentPin.isNullOrBlank()) viewModel.translate("PIN protection enabled")
                           else viewModel.translate("PIN protection disabled"),
                    color = if (!currentPin.isNullOrBlank()) NaturalGreen else Color.Gray,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (!currentPin.isNullOrBlank()) {
                    Button(
                        onClick = { viewModel.setPinCode(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.LockOpen, contentDescription = "Remove")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(viewModel.translate("Remove PIN"))
                    }
                } else {
                    Button(
                        onClick = { showPinDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = "Lock")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(viewModel.translate("Set PIN"))
                    }
                }
            }
        }

        // Real backup and restore mechanism
        val currentTheme by viewModel.appTheme.collectAsState()
        val context = LocalContext.current
        val coroutineScope = rememberCoroutineScope()
        
        // JSON file chooser launcher
        val filePickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.GetContent()
        ) { uri ->
            if (uri != null) {
                coroutineScope.launch {
                    try {
                        context.contentResolver.openInputStream(uri)?.use { inputStream ->
                            val jsonText = inputStream.bufferedReader().use { it.readText() }
                            val success = viewModel.importDatabaseFromJson(jsonText)
                            if (success) {
                                Toast.makeText(context, viewModel.translate("Ledger database restored successfully!"), Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(context, viewModel.translate("Invalid backup JSON file or data parsing failed."), Toast.LENGTH_LONG).show()
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        Toast.makeText(context, viewModel.translate("Failed to read backup file."), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        // Appearance Theme Switcher Panel
        Card(modifier = Modifier.fillMaxWidth().testTag("theme_switcher_card"), shape = RoundedCornerShape(14.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = viewModel.translate("App Appearance Theme"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = viewModel.translate("Switch themes to optimize visibility under low-light office or home environments."),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    lineHeight = 14.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.changeTheme("LIGHT") },
                        modifier = Modifier.weight(1.3f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (currentTheme == "LIGHT") MaterialTheme.colorScheme.primary
                                             else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (currentTheme == "LIGHT") MaterialTheme.colorScheme.onPrimary
                                           else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(viewModel.translate("Light"), fontSize = 11.sp, maxLines = 1)
                    }

                    Button(
                        onClick = { viewModel.changeTheme("DARK") },
                        modifier = Modifier.weight(1.3f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (currentTheme == "DARK") MaterialTheme.colorScheme.primary
                                             else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (currentTheme == "DARK") MaterialTheme.colorScheme.onPrimary
                                           else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(viewModel.translate("Dark"), fontSize = 11.sp, maxLines = 1)
                    }

                    Button(
                        onClick = { viewModel.changeTheme("HIGH_CONTRAST") },
                        modifier = Modifier.weight(1.5f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (currentTheme == "HIGH_CONTRAST") Color(0xFFFBBF24)
                                             else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (currentTheme == "HIGH_CONTRAST") Color.Black
                                           else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(viewModel.translate("High-Contrast"), fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }

        // Backup and offline JSON sync mechanism card
        Card(modifier = Modifier.fillMaxWidth().testTag("backup_restore_card"), shape = RoundedCornerShape(14.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = viewModel.translate("Backup & Restore Offline"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = viewModel.translate("Instantly export your complete ledger data to a secure local JSON file, or restore existing transactions with a single click at any time."),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    lineHeight = 14.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                val jsonString = viewModel.exportDatabaseToJson()
                                if (jsonString.isNotBlank()) {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        action = Intent.ACTION_SEND
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_SUBJECT, "LedgerPro_Backup.json")
                                        putExtra(Intent.EXTRA_TEXT, jsonString)
                                    }
                                    val shareIntent = Intent.createChooser(sendIntent, "Export Ledger JSON backup via")
                                    context.startActivity(shareIntent)
                                } else {
                                    Toast.makeText(context, viewModel.translate("Database is empty or could not be serialized."), Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = "Export Backup", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(viewModel.translate("Export JSON"), fontSize = 11.sp)
                    }

                    Button(
                        onClick = {
                            filePickerLauncher.launch("*/*")
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = "Import Backup", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(viewModel.translate("Restore JSON"), fontSize = 11.sp)
                    }
                }
            }
        }

        // App Tutorial Entry Guide
        Card(modifier = Modifier.fillMaxWidth().testTag("replay_tutorial_card"), shape = RoundedCornerShape(14.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = Color(0xFF673AB7),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = viewModel.translate("LedgerPro Guide") + " (ट्यूटोरियल गाइड)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color(0xFF673AB7)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = viewModel.translate("Replay the step-by-step onboarding tutorial to learn all core and smart accounting features."),
                    fontSize = 12.sp,
                    color = Color.Gray,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(14.dp))

                var showManualVoiceReplay by remember { mutableStateOf(false) }
                Button(
                    onClick = { showManualVoiceReplay = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF673AB7))
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Start Tour", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(viewModel.translate("Replay Onboarding Guide"), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                if (showManualVoiceReplay) {
                    AppTutorialDialog(
                        viewModel = viewModel,
                        onDismiss = { showManualVoiceReplay = false }
                    )
                }
            }
        }
    }

    if (showPinDialog) {
        Dialog(onDismissRequest = { showPinDialog = false }) {
            Card(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text("Setup 4-Digit Security PIN", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = pinText,
                        onValueChange = { if (it.length <= 4) pinText = it },
                        label = { Text("Enter 4 digits (पिन संख्या)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { showPinDialog = false; pinText = "" }) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                if (pinText.length == 4) {
                                    viewModel.setPinCode(pinText)
                                    showPinDialog = false
                                    pinText = ""
                                }
                            }
                        ) {
                            Text("Confirm PIN")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExportTransactionsDialog(
    onDismiss: () -> Unit,
    filteredList: List<Transaction>,
    viewModel: LedgerViewModel
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = viewModel.translate("Export Report"),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Download or share your accounting records. Select your preferred file format below.",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        val headers = listOf("ID", "Date", "Type", "Amount", "Category", "Subcategory", "Account", "Details")
                        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                        val rows = filteredList.map { tx ->
                            listOf(
                                tx.id.toString(),
                                dateFormat.format(Date(tx.date)),
                                tx.type,
                                "₹${tx.amount}",
                                tx.category,
                                tx.subcategory,
                                tx.accountId,
                                tx.notes
                            )
                        }
                        com.example.ui.utils.ReportExporter.shareCsvReport(
                            context = context,
                            filename = "ledgerpro_transactions_${System.currentTimeMillis()}.csv",
                            headers = headers,
                            rows = rows,
                            subject = "LedgerPro Transaction Accounting Statement"
                        )
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.ListAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export as Excel / CSV", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        val headers = listOf("Date", "Type", "Category", "Subcategory", "Account", "Amount")
                        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                        val rows = filteredList.map { tx ->
                            listOf(
                                dateFormat.format(Date(tx.date)),
                                tx.type,
                                tx.category,
                                tx.subcategory,
                                tx.accountId,
                                "₹${tx.amount}"
                            )
                        }
                        com.example.ui.utils.ReportExporter.sharePdfReport(
                            context = context,
                            filename = "ledgerpro_transactions_${System.currentTimeMillis()}.pdf",
                            title = "LedgerPro Transactions Report (${filteredList.size} items)",
                            headers = headers,
                            rows = rows,
                            subject = "LedgerPro Transaction Statement PDF"
                        )
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export as PDF Invoice/Table", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(onClick = onDismiss) {
                    Text(viewModel.translate("Cancel"))
                }
            }
        }
    }
}

@Composable
fun ExportBudgetsDialog(
    onDismiss: () -> Unit,
    budgets: List<Budget>,
    transactions: List<Transaction>,
    viewModel: LedgerViewModel
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.PieChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = viewModel.translate("Budgets Summary"),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Download or share your corporate/personal budget efficiency reports in Excel or PDF format.",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        val headers = listOf("Category", "Month/Year", "Limit Amount", "Spent Amount", "Percentage Spent", "Status")
                        val rows = budgets.map { b ->
                            val spentCat = transactions.filter {
                                it.type == "EXPENSE" && it.category.equals(b.category, ignoreCase = true)
                            }.sumOf { it.amount }
                            val percentage = if (b.limitAmount > 0) (spentCat / b.limitAmount) * 100.0 else 0.0
                            val status = if (spentCat > b.limitAmount) "OVER BUDGET" else if (spentCat >= b.limitAmount * 0.8) "NEARING LIMIT" else "SAFE"
                            listOf(
                                b.category,
                                b.monthYear,
                                "₹${b.limitAmount}",
                                "₹$spentCat",
                                "${"%.1f".format(percentage)}%",
                                status
                            )
                        }
                        com.example.ui.utils.ReportExporter.shareCsvReport(
                            context = context,
                            filename = "ledgerpro_budgets_${System.currentTimeMillis()}.csv",
                            headers = headers,
                            rows = rows,
                            subject = "LedgerPro Monthly Budget Report"
                        )
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.ListAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export as Excel / CSV", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        val headers = listOf("Category", "Period", "Limit", "Spent", "% Dev", "Status")
                        val rows = budgets.map { b ->
                            val spentCat = transactions.filter {
                                it.type == "EXPENSE" && it.category.equals(b.category, ignoreCase = true)
                            }.sumOf { it.amount }
                            val percentage = if (b.limitAmount > 0) (spentCat / b.limitAmount) * 100.0 else 0.0
                            val status = if (spentCat > b.limitAmount) "OVER" else if (spentCat >= b.limitAmount * 0.8) "WARN" else "SAFE"
                            listOf(
                                b.category,
                                b.monthYear,
                                "₹${"%.0f".format(b.limitAmount)}",
                                "₹${"%.0f".format(spentCat)}",
                                "${"%.0f".format(percentage)}%",
                                status
                            )
                        }
                        com.example.ui.utils.ReportExporter.sharePdfReport(
                            context = context,
                            filename = "ledgerpro_budgets_${System.currentTimeMillis()}.pdf",
                            title = "LedgerPro Budget Health Statement",
                            headers = headers,
                            rows = rows,
                            subject = "LedgerPro Monthly Budget Report PDF"
                        )
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export as PDF Report Card", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(onClick = onDismiss) {
                    Text(viewModel.translate("Cancel"))
                }
            }
        }
    }
}
