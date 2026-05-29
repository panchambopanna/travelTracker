package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Expense
import com.example.data.Friend
import com.example.data.ExchangeRate
import com.example.data.TripConfig
import com.example.data.Trip
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

enum class TripTab(val label: String) {
    EXPENSES("Expenses"),
    FRIENDS("Friends"),
    BALANCES("Balances"),
    ANALYTICS("Analytics"),
    RATES("Currencies")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: TripViewModel,
    isDarkTheme: Boolean,
    onToggleDark: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTripId by viewModel.activeTripId.collectAsStateWithLifecycle()

    if (activeTripId == null) {
        TripsSelectionScreen(
            viewModel = viewModel,
            isDarkTheme = isDarkTheme,
            onToggleDark = onToggleDark,
            modifier = modifier
        )
    } else {
        var activeTab by remember { mutableStateOf(TripTab.EXPENSES) }
        var showAddExpenseDialog by remember { mutableStateOf(false) }
        var showConfigDialog by remember { mutableStateOf(false) }

        val friends by viewModel.friends.collectAsStateWithLifecycle()
        val expenses by viewModel.expenses.collectAsStateWithLifecycle()
        val exchangeRates by viewModel.exchangeRates.collectAsStateWithLifecycle()
        val tripConfig by viewModel.tripConfig.collectAsStateWithLifecycle()
        val ratesMap by viewModel.ratesMap.collectAsStateWithLifecycle()

        val totalCost by viewModel.grandTotalCost.collectAsStateWithLifecycle()
        val uselessTotal by viewModel.uselessExpenditureTotal.collectAsStateWithLifecycle()
        val categorySummaries by viewModel.categorySummaries.collectAsStateWithLifecycle()
        val tripBalances by viewModel.tripBalances.collectAsStateWithLifecycle()
        val settlements by viewModel.debtSettlements.collectAsStateWithLifecycle()

        Scaffold(
            modifier = modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(
                            onClick = { viewModel.activeTripId.value = null },
                            modifier = Modifier.testTag("back_to_trips_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back to Trips Listing",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FlightTakeoff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = tripConfig.tripName,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 16.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (isSystemInDarkTheme()) Color(0xFFC4E7CB) else Color(0xFF1B5E20))
                                    )
                                    Text(
                                        text = "OFFLINE MODE ACTIVE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 0.5.sp
                                        ),
                                        color = if (isSystemInDarkTheme()) Color(0xFFC4E7CB) else Color(0xFF1B5E20)
                                    )
                                }
                            }
                        }
                    },
                actions = {
                    IconButton(
                        onClick = { showConfigDialog = true },
                        modifier = Modifier.testTag("config_trip_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Trip Settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onToggleDark(!isDarkTheme) },
                        modifier = Modifier.testTag("dark_mode_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle Theme",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                containerColor = MaterialTheme.colorScheme.background,
                tonalElevation = 1.dp
            ) {
                NavigationBarItem(
                    selected = activeTab == TripTab.EXPENSES,
                    onClick = { activeTab = TripTab.EXPENSES },
                    label = { Text(TripTab.EXPENSES.label, style = MaterialTheme.typography.labelSmall) },
                    icon = {
                        Icon(
                            imageVector = if (activeTab == TripTab.EXPENSES) Icons.Default.ReceiptLong else Icons.Outlined.ReceiptLong,
                            contentDescription = "Expenses"
                        )
                    },
                    modifier = Modifier.testTag("nav_tab_expenses"),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary
                    )
                )
                NavigationBarItem(
                    selected = activeTab == TripTab.FRIENDS,
                    onClick = { activeTab = TripTab.FRIENDS },
                    label = { Text(TripTab.FRIENDS.label, style = MaterialTheme.typography.labelSmall) },
                    icon = {
                        Icon(
                            imageVector = if (activeTab == TripTab.FRIENDS) Icons.Default.Group else Icons.Outlined.Group,
                            contentDescription = "Friends"
                        )
                    },
                    modifier = Modifier.testTag("nav_tab_friends"),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary
                    )
                )
                NavigationBarItem(
                    selected = activeTab == TripTab.BALANCES,
                    onClick = { activeTab = TripTab.BALANCES },
                    label = { Text(TripTab.BALANCES.label, style = MaterialTheme.typography.labelSmall) },
                    icon = {
                        Icon(
                            imageVector = if (activeTab == TripTab.BALANCES) Icons.Default.CompareArrows else Icons.Outlined.CompareArrows,
                            contentDescription = "Balances"
                        )
                    },
                    modifier = Modifier.testTag("nav_tab_balances"),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary
                    )
                )
                NavigationBarItem(
                    selected = activeTab == TripTab.ANALYTICS,
                    onClick = { activeTab = TripTab.ANALYTICS },
                    label = { Text(TripTab.ANALYTICS.label, style = MaterialTheme.typography.labelSmall) },
                    icon = {
                        Icon(
                            imageVector = if (activeTab == TripTab.ANALYTICS) Icons.Default.PieChart else Icons.Outlined.PieChart,
                            contentDescription = "Analytics"
                        )
                    },
                    modifier = Modifier.testTag("nav_tab_analytics"),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary
                    )
                )
                NavigationBarItem(
                    selected = activeTab == TripTab.RATES,
                    onClick = { activeTab = TripTab.RATES },
                    label = { Text(TripTab.RATES.label, style = MaterialTheme.typography.labelSmall) },
                    icon = {
                        Icon(
                            imageVector = if (activeTab == TripTab.RATES) Icons.Default.Payments else Icons.Outlined.Payments,
                            contentDescription = "Currencies"
                        )
                    },
                    modifier = Modifier.testTag("nav_tab_currencies"),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        },
        floatingActionButton = {
            if (activeTab == TripTab.EXPENSES) {
                FloatingActionButton(
                    onClick = { showAddExpenseDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .testTag("add_expense_fab")
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add Expense")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Log Expense", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                },
                label = "TabContent"
            ) { targetTab ->
                when (targetTab) {
                    TripTab.EXPENSES -> {
                        ExpensesTab(
                            expenses = expenses,
                            friends = friends,
                            baseCurrency = tripConfig.baseCurrency,
                            totalCost = totalCost,
                            uselessTotal = uselessTotal,
                            onDeleteExpense = { viewModel.removeExpense(it) },
                            onAddExpenseClick = { showAddExpenseDialog = true }
                        )
                    }
                    TripTab.FRIENDS -> {
                        FriendsTab(
                            friends = friends,
                            onAddFriend = { name -> viewModel.addFriend(name) },
                            onDeleteFriend = { friend -> viewModel.removeFriend(friend) }
                        )
                    }
                    TripTab.BALANCES -> {
                        BalancesTab(
                            friends = friends,
                            balances = tripBalances,
                            settlements = settlements,
                            baseCurrency = tripConfig.baseCurrency,
                            onRecordSettlePayment = { fromId, toId, amount ->
                                val fromFriendName = friends.find { it.id == fromId }?.name ?: "Someone"
                                val toFriendName = friends.find { it.id == toId }?.name ?: "Someone"
                                viewModel.addExpense(
                                    title = "Settle: $fromFriendName to $toFriendName",
                                    amount = amount,
                                    currency = tripConfig.baseCurrency,
                                    paidById = fromId,
                                    category = "Others",
                                    isUseless = false,
                                    participants = listOf(toId)
                                )
                            }
                        )
                    }
                    TripTab.ANALYTICS -> {
                        AnalyticsTab(
                            categorySummaries = categorySummaries,
                            totalCost = totalCost,
                            uselessTotal = uselessTotal,
                            baseCurrency = tripConfig.baseCurrency,
                            expensesList = expenses
                        )
                    }
                    TripTab.RATES -> {
                        RatesTab(
                            baseCurrency = tripConfig.baseCurrency,
                            ratesList = exchangeRates,
                            onUpdateRate = { code, rate -> viewModel.updateRate(code, rate) }
                        )
                    }
                }
            }
        }
    }

    // Modal - Add Expense Dialog
    if (showAddExpenseDialog) {
        AddExpenseDialog(
            friends = friends,
            baseCurrency = tripConfig.baseCurrency,
            ratesMap = ratesMap,
            onDismiss = { showAddExpenseDialog = false },
            onConfirm = { title, amount, currency, paidBy, cat, useless, participants ->
                viewModel.addExpense(
                    title = title,
                    amount = amount,
                    currency = currency,
                    paidById = paidBy,
                    category = cat,
                    isUseless = useless,
                    participants = participants
                )
                showAddExpenseDialog = false
            }
        )
    }

    // Modal - Config Trip Settings Dialog
    if (showConfigDialog) {
        TripConfigDialog(
            currentName = tripConfig.tripName,
            currentBaseCurrency = tripConfig.baseCurrency,
            onDismiss = { showConfigDialog = false },
            onConfirm = { name, base ->
                viewModel.setTripBaseCurrency(base, name)
                showConfigDialog = false
            }
        )
    }
  }
}

// -----------------------------------------------------------------
// 1. EXPENSES TAB COMPOSE
// -----------------------------------------------------------------
@Composable
fun ExpensesTab(
    expenses: List<Expense>,
    friends: List<Friend>,
    baseCurrency: String,
    totalCost: Double,
    uselessTotal: Double,
    onDeleteExpense: (Expense) -> Unit,
    onAddExpenseClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("expenses_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            // Dashboard total spending card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(28.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "TOTAL GROUP SPENDING",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            ),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
                        )
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CurrencyExchange,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "AUTO-CONVERTED",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    val formattedTotal = String.format("%.2f", totalCost)
                    Text(
                        text = "$formattedTotal $baseCurrency",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 34.sp,
                            letterSpacing = (-0.5).sp
                        ),
                        color = MaterialTheme.colorScheme.onPrimary
                    )

                    if (uselessTotal > 0.0) {
                        val formattedUseless = String.format("%.2f", uselessTotal)
                        Text(
                            text = "Includes $formattedUseless $baseCurrency noted as discretionary",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                        )
                    } else {
                        Text(
                            text = "All expenditures dynamically split locally",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = onAddExpenseClick,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onPrimary,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = CircleShape,
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add Trip Expense",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black)
                        )
                    }
                }
            }
        }

        if (expenses.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                            modifier = Modifier.size(72.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No recorded expenses yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap 'Add Trip Expense' above or the floating action button to write your first entry!",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            }
        } else {
            items(expenses) { expense ->
                ExpenseItemCard(
                    expense = expense,
                    friends = friends,
                    baseCurrency = baseCurrency,
                    onDelete = { onDeleteExpense(expense) }
                )
            }
        }
    }
}

@Composable
fun ExpenseItemCard(
    expense: Expense,
    friends: List<Friend>,
    baseCurrency: String,
    onDelete: () -> Unit
) {
    val payor = friends.find { it.id == expense.paidById }?.name ?: "Unknown"
    val participants = expense.getParticipantIds().map { pid ->
        friends.find { it.id == pid }?.name ?: "Unknown"
    }

    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault()) }
    val formattedDate = dateFormatter.format(Date(expense.date))

    val convertedAmount = expense.amount * expense.conversionRate
    val formattedConverted = String.format("%.2f", convertedAmount)
    val formattedOriginal = String.format("%.2f", expense.amount)

    val isDark = isSystemInDarkTheme()
    val bgCard = if (expense.isUseless) {
        if (isDark) MinimalWasteBackgroundDark else MinimalWasteBackgroundLight
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderCard = if (expense.isUseless) {
        if (isDark) MinimalWasteBorderDark else MinimalWasteBorderLight
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
    }
    val textWarning = if (isDark) MinimalWasteTextDark else MinimalWasteTextLight

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expense_card_${expense.id}")
            .border(1.dp, borderCard, RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(
            containerColor = bgCard
        ),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val catIcon = remember(expense.category) {
                        getCategoryIcon(expense.category)
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (expense.isUseless) {
                                    textWarning.copy(alpha = 0.12f)
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = catIcon,
                            contentDescription = expense.category,
                            tint = if (expense.isUseless) textWarning else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = expense.title,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = expense.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (expense.isUseless) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(textWarning.copy(alpha = 0.15f))
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "DISCRETIONARY",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Black
                                        ),
                                        color = textWarning
                                    )
                                }
                            }
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$formattedConverted $baseCurrency",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (expense.isUseless) textWarning else MaterialTheme.colorScheme.primary
                    )
                    if (expense.currency != baseCurrency) {
                        Text(
                            text = "Orig: $formattedOriginal ${expense.currency}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = borderCard.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Payments,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Paid by: ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = payor,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(24.dp)
                        .testTag("delete_expense_${expense.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete expense",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Group,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = "Split with: " + if (participants.isEmpty()) "Everyone" else participants.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formattedDate,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

// -----------------------------------------------------------------
// 2. FRIENDS TAB COMPOSE
// -----------------------------------------------------------------
@Composable
fun FriendsTab(
    friends: List<Friend>,
    onAddFriend: (String) -> Unit,
    onDeleteFriend: (Friend) -> Unit
) {
    var newFriendName by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Trip Companions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Add companions to divide group bills evenly or selectively.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newFriendName,
                onValueChange = { newFriendName = it },
                label = { Text("Friend's Name") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("add_friend_input_name"),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                colors = OutlinedTextFieldDefaults.colors()
            )
            Spacer(modifier = Modifier.width(10.dp))
            Button(
                onClick = {
                    if (newFriendName.isNotBlank()) {
                        onAddFriend(newFriendName.trim())
                        newFriendName = ""
                        focusManager.clearFocus()
                    }
                },
                modifier = Modifier
                    .height(56.dp)
                    .testTag("add_friend_confirm_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Default.PersonAdd, contentDescription = "Add Companion")
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Active Trip Members (${friends.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (friends.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Group,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "No members registered yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("friends_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(friends) { friend ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f), RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = friend.name.take(1).uppercase(),
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.ExtraBold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = friend.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            IconButton(
                                onClick = { onDeleteFriend(friend) },
                                modifier = Modifier.testTag("delete_friend_${friend.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove Friend",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------
// 3. BALANCES TAB COMPOSE
// -----------------------------------------------------------------
@Composable
fun BalancesTab(
    friends: List<Friend>,
    balances: Map<Long, Double>,
    settlements: List<DebtTransfer>,
    baseCurrency: String,
    onRecordSettlePayment: (Long, Long, Double) -> Unit
) {
    var selectedTransferForSettlement by remember { mutableStateOf<DebtTransfer?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Debt Settlements",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "We recalculate optimal money transfers to settle all liabilities in the fewest possible steps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Settlement Strategy (Minimal Transfers)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (settlements.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .border(1.dp, Color(0xFF4CAF50).copy(alpha = 0.2f), RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSystemInDarkTheme()) MinimalGreenBackgroundDark else MinimalGreenBackgroundLight
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "No Debts",
                        tint = if (isSystemInDarkTheme()) MinimalGreenTextDark else MinimalGreenTextLight,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Everyone is completely settled!",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isSystemInDarkTheme()) MinimalGreenTextDark else MinimalGreenTextLight
                    )
                    Text(
                        text = "No pending payments or IOUs remaining.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSystemInDarkTheme()) MinimalGreenTextDark.copy(alpha = 0.8f) else MinimalGreenTextLight.copy(alpha = 0.8f)
                    )
                }
            }
        } else {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                settlements.forEach { transfer ->
                    val transferAmountString = String.format("%.2f", transfer.amount)
                    val isDark = isSystemInDarkTheme()
                    val oweTextColor = if (isDark) MinimalWasteTextDark else MinimalWasteTextLight
                    val receiveTextColor = if (isDark) MinimalGreenTextDark else MinimalGreenTextLight

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedTransferForSettlement = transfer }
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f), RoundedCornerShape(24.dp)),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = transfer.fromName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = oweTextColor
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "owes",
                                        modifier = Modifier.size(12.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = transfer.toName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = receiveTextColor
                                    )
                                }
                                Text(
                                    text = "Tap to record instant settlement",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Button(
                                onClick = { selectedTransferForSettlement = transfer },
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                shape = CircleShape,
                                modifier = Modifier.testTag("settle_trans_${transfer.fromId}_to_${transfer.toId}")
                            ) {
                                Text(
                                    text = "$transferAmountString $baseCurrency",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            }
        }

        // Net Balances breakdown
        Text(
            text = "Total Balance Standings",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        friends.forEach { friend ->
            val balance = balances[friend.id] ?: 0.0
            val formattedBal = String.format("%.2f", balance)

            val isDark = isSystemInDarkTheme()
            val greenBg = if (isDark) MinimalGreenBackgroundDark else MinimalGreenBackgroundLight
            val greenTxt = if (isDark) MinimalGreenTextDark else MinimalGreenTextLight
            val greenBrd = if (isDark) MinimalGreenBorderDark else MinimalGreenBorderLight

            val redBg = if (isDark) MinimalWasteBackgroundDark else MinimalWasteBackgroundLight
            val redTxt = if (isDark) MinimalWasteTextDark else MinimalWasteTextLight
            val redBrd = if (isDark) MinimalWasteBorderDark else MinimalWasteBorderLight

            val cardBg = when {
                balance > 0.01 -> greenBg
                balance < -0.01 -> redBg
                else -> MaterialTheme.colorScheme.surface
            }
            val cardBrd = when {
                balance > 0.01 -> greenBrd
                balance < -0.01 -> redBrd
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
            }
            val cardTxt = when {
                balance > 0.01 -> greenTxt
                balance < -0.01 -> redTxt
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .border(1.dp, cardBrd, RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(cardTxt.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = friend.name.take(1).uppercase(),
                                fontWeight = FontWeight.Black,
                                color = cardTxt
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = friend.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        if (balance > 0.01) {
                            Text(
                                text = "Owed: +$formattedBal $baseCurrency",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = cardTxt
                            )
                        } else if (balance < -0.01) {
                            Text(
                                text = "Owes: $formattedBal $baseCurrency",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = cardTxt
                            )
                        } else {
                            Text(
                                text = "Settled",
                                style = MaterialTheme.typography.bodySmall,
                                color = cardTxt
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal - Settle Confirm Dialog
    selectedTransferForSettlement?.let { transfer ->
        AlertDialog(
            onDismissRequest = { selectedTransferForSettlement = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Confirm Settle-up") },
            text = {
                Text(
                    text = "Confirm a manual payment of ${String.format("%.2f", transfer.amount)} $baseCurrency from ${transfer.fromName} to ${transfer.toName}?\n\nThis will record a settlement cost to optimally re-balance they both."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRecordSettlePayment(transfer.fromId, transfer.toId, transfer.amount)
                        selectedTransferForSettlement = null
                    },
                    shape = CircleShape
                ) {
                    Text("Confirm Payment")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedTransferForSettlement = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// -----------------------------------------------------------------
// 4. ANALYTICS / CATEGORIES SPLIT TAB
// -----------------------------------------------------------------
@Composable
fun AnalyticsTab(
    categorySummaries: List<CategorySummary>,
    totalCost: Double,
    uselessTotal: Double,
    baseCurrency: String,
    expensesList: List<Expense>
) {
    val nonDiscretionaryCost = totalCost - uselessTotal
    val uselessPercentage = if (totalCost > 0) ((uselessTotal / totalCost) * 100).toFloat() else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Grand Cost overview
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Total Trip Expenditure",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${String.format("%.2f", totalCost)} $baseCurrency",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Black),
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Small custom progressive indicator gauge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
                ) {
                    if (totalCost > 0) {
                        val goodFrac = (nonDiscretionaryCost / totalCost).toFloat()
                        val uselessFrac = 1.0f - goodFrac
                        Box(
                            modifier = Modifier
                                .weight(if (goodFrac > 0) goodFrac else 0.001f)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        if (uselessFrac > 0) {
                            val textWarningColor = if (isSystemInDarkTheme()) MinimalWasteTextDark else MinimalWasteTextLight
                            Box(
                                modifier = Modifier
                                    .weight(uselessFrac)
                                    .fillMaxHeight()
                                    .background(textWarningColor)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text("Essential", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${String.format("%.2f", nonDiscretionaryCost)} $baseCurrency", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        val textWarningColor = if (isSystemInDarkTheme()) MinimalWasteTextDark else MinimalWasteTextLight
                        Text("Wasted Spend", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${String.format("%.2f", uselessTotal)} $baseCurrency", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = textWarningColor)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Useless Expenditure highlight card (matching "Waste Alert" HTML)
        val isDark = isSystemInDarkTheme()
        if (uselessTotal > 0) {
            val alertBg = if (isDark) MinimalWasteBackgroundDark else MinimalWasteBackgroundLight
            val alertBrd = if (isDark) MinimalWasteBorderDark else MinimalWasteBorderLight
            val alertTxt = if (isDark) MinimalWasteTextDark else MinimalWasteTextLight

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, alertBrd, RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = alertBg),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.TrendingDown,
                                contentDescription = null,
                                tint = alertTxt,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "WASTE ALERT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = alertTxt
                            )
                        }
                        Text(
                            text = "${String.format("%.1f", uselessPercentage)}%",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                            color = alertTxt
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Wasted or non-essential impulse purchases represent ${String.format("%.1f", uselessPercentage)}% of your overall logged companion fund (approx. ${String.format("%.2f", uselessTotal)} $baseCurrency). Review the discretionary checklist below to prune shopping trips.",
                        style = MaterialTheme.typography.bodySmall,
                        color = alertTxt.copy(alpha = 0.9f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Category breakdown list
        Text(
            text = "Expenditure by Category",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (categorySummaries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Add categorized costs to display graphs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            categorySummaries.forEach { summary ->
                val categoryPercent = summary.percentage * 100
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f), RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = getCategoryIcon(summary.category),
                                    contentDescription = summary.category,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = summary.category,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "${String.format("%.2f", summary.amountInBase)} $baseCurrency (${String.format("%.1f", categoryPercent)}%)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { summary.percentage.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                        )
                    }
                }
            }
        }

        // List specific Discretionary items
        val uselessItems = expensesList.filter { it.isUseless }
        if (uselessItems.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            val textWarningColor = if (isDark) MinimalWasteTextDark else MinimalWasteTextLight
            Text(
                text = "Discretionary Cost Cut-down Checklist",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = textWarningColor,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            uselessItems.forEach { item ->
                val convertedVal = item.amount * item.conversionRate
                val formattedVal = String.format("%.2f", convertedVal)
                val itemBg = if (isDark) MinimalWasteBackgroundDark else MinimalWasteBackgroundLight
                val itemBrd = if (isDark) MinimalWasteBorderDark else MinimalWasteBorderLight

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .border(1.dp, itemBrd.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = itemBg),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(item.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = textWarningColor)
                            Text(
                                text = "Category: ${item.category}",
                                style = MaterialTheme.typography.labelSmall,
                                color = textWarningColor.copy(alpha = 0.8f)
                            )
                        }
                        Text(
                            text = "$formattedVal $baseCurrency",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = textWarningColor
                        )
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------
// 5. CURRENCIES / EXCHANGE RATES TAB
// -----------------------------------------------------------------
@Composable
fun RatesTab(
    baseCurrency: String,
    ratesList: List<ExchangeRate>,
    onUpdateRate: (String, Double) -> Unit
) {
    var editCurrencyCode by remember { mutableStateOf<String?>(null) }
    var editRateValue by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Offline Currency Converter",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Review corresponding offline exchange rates. Scale any rate manually to match dynamic bank surcharges.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Exchange Rates (1.00 FC = ? $baseCurrency)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ratesList) { rate ->
                val displayRate = String.format("%.4f", rate.rateToBase)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f), RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = rate.currencyCode.take(2),
                                        fontWeight = FontWeight.Black,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = rate.currencyCode,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = if (rate.currencyCode == baseCurrency) "Active Base Trip Currency"
                                       else "1.00 ${rate.currencyCode} = $displayRate $baseCurrency",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (rate.currencyCode != baseCurrency) {
                            IconButton(
                                onClick = {
                                    editCurrencyCode = rate.currencyCode
                                    editRateValue = rate.rateToBase.toString()
                                },
                                modifier = Modifier.testTag("edit_rate_btn_${rate.currencyCode}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit currency rate",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Active Base",
                                tint = if (isSystemInDarkTheme()) MinimalGreenTextDark else MinimalGreenTextLight,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Edit Rate Dialog
    editCurrencyCode?.let { currency ->
        AlertDialog(
            onDismissRequest = { editCurrencyCode = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Edit Offline Rate") },
            text = {
                Column {
                    Text("Customize conversion rate of 1.00 $currency to equivalent value in $baseCurrency.\n")
                    OutlinedTextField(
                        value = editRateValue,
                        onValueChange = { editRateValue = it },
                        label = { Text("Rate to $baseCurrency") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_rate_input_value")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val rateDoub = editRateValue.toDoubleOrNull()
                        if (rateDoub != null && rateDoub > 0) {
                            onUpdateRate(currency, rateDoub)
                            editCurrencyCode = null
                        }
                    },
                    shape = CircleShape
                ) {
                    Text("Apply Reference")
                }
            },
            dismissButton = {
                TextButton(onClick = { editCurrencyCode = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// -----------------------------------------------------------------
// MODAL DIALOGS
// -----------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseDialog(
    friends: List<Friend>,
    baseCurrency: String,
    ratesMap: Map<String, Double>,
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        amount: Double,
        currency: String,
        paidBy: Long,
        category: String,
        isUseless: Boolean,
        participants: List<Long>
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var selectedCurrency by remember { mutableStateOf(baseCurrency) }
    var paidById by remember { mutableStateOf(friends.firstOrNull()?.id ?: 0L) }
    var selectedCategory by remember { mutableStateOf("Food") }
    var isUseless by remember { mutableStateOf(false) }

    val participantSelection = remember {
        mutableStateMapOf<Long, Boolean>().apply {
            friends.forEach { this[it.id] = true }
        }
    }

    val categories = listOf("Food", "Stay", "Transport", "Activities", "Shopping", "Others")
    val currencies = listOf("USD", "EUR", "GBP", "INR", "JPY", "CAD", "AUD", "SGD")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.95f)
                .testTag("add_expense_dialog"),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Record Trip Cost",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("What did you pay for?") },
                    placeholder = { Text("e.g. Flight, AirBnB, Dinner") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_expense_input_title")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Amount Paid") },
                        placeholder = { Text("0.00") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("add_expense_input_amount")
                    )

                    var expCurrencyDrop by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { expCurrencyDrop = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("currency_selector_dropdown_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(text = selectedCurrency, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                        }

                        DropdownMenu(
                            expanded = expCurrencyDrop,
                            onDismissRequest = { expCurrencyDrop = false }
                        ) {
                            currencies.forEach { curr ->
                                DropdownMenuItem(
                                    text = { Text(curr, fontWeight = FontWeight.Bold) },
                                    onClick = {
                                        selectedCurrency = curr
                                        expCurrencyDrop = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Who Paid for this?",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                var expPaidDrop by remember { mutableStateOf(false) }
                val activePayorName = friends.find { it.id == paidById }?.name ?: "Select Peer"
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { expPaidDrop = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("paid_by_dropdown_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = activePayorName)
                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                    }

                    DropdownMenu(
                        expanded = expPaidDrop,
                        onDismissRequest = { expPaidDrop = false },
                        modifier = Modifier.fillMaxWidth(0.8f)
                    ) {
                        friends.forEach { f ->
                            DropdownMenuItem(
                                text = { Text(f.name) },
                                onClick = {
                                    paidById = f.id
                                    expPaidDrop = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Category",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val isSel = selectedCategory == cat
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            leadingIcon = {
                                Icon(
                                    imageVector = getCategoryIcon(cat),
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            modifier = Modifier.testTag("category_chip_$cat")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val isDark = isSystemInDarkTheme()
                val textWarning = if (isDark) MinimalWasteTextDark else MinimalWasteTextLight
                val bgWarning = if (isDark) MinimalWasteBackgroundDark else MinimalWasteBackgroundLight
                val brdWarning = if (isDark) MinimalWasteBorderDark else MinimalWasteBorderLight

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isUseless) bgWarning else Color.Transparent
                        )
                        .border(
                            width = 1.dp,
                            color = if (isUseless) brdWarning else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { isUseless = !isUseless }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isUseless,
                        onCheckedChange = { isUseless = it },
                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("useless_checkbox")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "Unnecessary / Wasted Spend",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isUseless) textWarning else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Mark this as non-essential impulse buy. Will report in savings checklist.",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUseless) textWarning.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Split Between whom?",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(
                        onClick = {
                            val allSel = participantSelection.values.all { it }
                            friends.forEach { participantSelection[it.id] = !allSel }
                        },
                        modifier = Modifier.testTag("select_all_splits_button")
                    ) {
                        Text(
                            text = if (participantSelection.values.all { it }) "Unselect All" else "Select All",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f), RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        friends.forEach { f ->
                            val isChecked = participantSelection[f.id] ?: false
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { participantSelection[f.id] = !isChecked }
                                    .padding(vertical = 4.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { participantSelection[f.id] = it },
                                    modifier = Modifier.testTag("split_checkbox_${f.id}")
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = f.name, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.testTag("add_expense_dismiss_btn")) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            val parsedAmount = amount.toDoubleOrNull()
                            val selectedParticipants = participantSelection.filter { it.value }.keys.toList()
                            if (title.isNotBlank() && parsedAmount != null && parsedAmount > 0 && selectedParticipants.isNotEmpty() && paidById != 0L) {
                                onConfirm(
                                    title.trim(),
                                    parsedAmount,
                                    selectedCurrency,
                                    paidById,
                                    selectedCategory,
                                    isUseless,
                                    selectedParticipants
                                )
                            }
                        },
                        modifier = Modifier.testTag("add_expense_submit_btn"),
                        enabled = title.isNotBlank() && amount.toDoubleOrNull() != null && participantSelection.any { it.value },
                        shape = CircleShape
                    ) {
                        Text("Add to Log")
                    }
                }
            }
        }
    }
}

@Composable
fun TripConfigDialog(
    currentName: String,
    currentBaseCurrency: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, baseCurrency: String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var selectedBase by remember { mutableStateOf(currentBaseCurrency) }
    val currencies = listOf("USD", "EUR", "GBP", "INR", "JPY", "CAD", "AUD", "SGD")

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                "Trip Configurations",
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Update details for this shared budget. Changing base currency re-anchors optimal stats values.")

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Trip Display Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("config_name_input")
                )

                Column {
                    Text(
                        "Trip Base Reporting Currency",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )

                    var coinDrop by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { coinDrop = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("config_base_dropdown_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = selectedBase, fontWeight = FontWeight.Bold)
                                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        }

                        DropdownMenu(
                            expanded = coinDrop,
                            onDismissRequest = { coinDrop = false },
                            modifier = Modifier.fillMaxWidth(0.7f)
                        ) {
                            currencies.forEach { base ->
                                DropdownMenuItem(
                                    text = { Text(base, fontWeight = FontWeight.Bold) },
                                    onClick = {
                                        selectedBase = base
                                        coinDrop = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(name.trim(), selectedBase)
                    }
                },
                modifier = Modifier.testTag("config_confirm_btn"),
                shape = CircleShape
            ) {
                Text("Save Setup")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("config_dismiss_btn")) {
                Text("Cancel")
            }
        }
    )
}

// Icon helper mapping
fun getCategoryIcon(category: String): androidx.compose.ui.graphics.vector.ImageVector {
    return when (category) {
        "Food" -> Icons.Default.Restaurant
        "Stay" -> Icons.Default.Hotel
        "Transport" -> Icons.Default.DirectionsCar
        "Activities" -> Icons.Default.LocalActivity
        "Shopping" -> Icons.Default.ShoppingBag
        else -> Icons.Default.Payments
    }
}

// -----------------------------------------------------------------
// 6. MULTI-TRIP SELECTION SCREEN COMPOSE
// -----------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripsSelectionScreen(
    viewModel: TripViewModel,
    isDarkTheme: Boolean,
    onToggleDark: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tripsWithStats by viewModel.tripListWithStats.collectAsStateWithLifecycle()
    var showAddTripDialog by remember { mutableStateOf(false) }
    var tripToDelete by remember { mutableStateOf<Trip?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Explore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "Trip Splitter",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onToggleDark(!isDarkTheme) },
                        modifier = Modifier.testTag("trips_list_dark_mode_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle Theme",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddTripDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier
                    .testTag("plan_new_trip_fab")
                    .padding(bottom = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.Flight, contentDescription = "Plan Journey")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Plan Journey", fontWeight = FontWeight.Black)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Elegant Welcome Banner
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "My Adventures",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Plan joint journeys, log costs in any currency globally, and auto-calculate exact group settlements with no math.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (tripsWithStats.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Explore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            modifier = Modifier.size(96.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No trips planned yet",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Where are your exploration dreams taking you? Tap 'Plan Journey' below to split costs offline with companions.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("trips_list_container"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(tripsWithStats) { stats ->
                        TripStatCard(
                            stats = stats,
                            onClick = { viewModel.activeTripId.value = stats.trip.id },
                            onDelete = { tripToDelete = stats.trip }
                        )
                    }
                }
            }
        }
    }

    if (showAddTripDialog) {
        AddTripDialog(
            onDismiss = { showAddTripDialog = false },
            onConfirm = { name, location, start, end, currency, companions ->
                viewModel.createTrip(name, location, start, end, currency, companions)
                showAddTripDialog = false
            }
        )
    }

    if (tripToDelete != null) {
        AlertDialog(
            onDismissRequest = { tripToDelete = null },
            icon = { Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Delete Journey?", fontWeight = FontWeight.Bold) },
            text = { Text("This will permanently remove '${tripToDelete?.name}', erasing all companion names, currency sheets, and debit records. This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        tripToDelete?.let { viewModel.removeTrip(it) }
                        tripToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = CircleShape
                ) {
                    Text("Delete Forever")
                }
            },
            dismissButton = {
                TextButton(onClick = { tripToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun TripStatCard(
    stats: TripStats,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dateStr = remember(stats.trip.startDate, stats.trip.endDate) {
        val formatter = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        val start = formatter.format(Date(stats.trip.startDate))
        val end = formatter.format(Date(stats.trip.endDate))
        "$start - $end"
    }

    val daysText = remember(stats.durationDays) {
        "${stats.durationDays} ${if (stats.durationDays == 1) "day" else "days"}"
    }

    val formattedTotal = remember(stats.totalExpense) {
        String.format("%.2f", stats.totalExpense)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trip_card_${stats.trip.id}")
            .clickable(onClick = onClick)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                shape = RoundedCornerShape(24.dp)
            ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stats.trip.location.uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stats.trip.name,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("delete_trip_${stats.trip.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Trip",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Spending Details Box
                Column {
                    Text(
                        text = "TOTAL SPENT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$formattedTotal ${stats.trip.baseCurrency}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Companions Pill
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Group,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${stats.memberCount}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }

                    // Duration Days Pill
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = daysText,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTripDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Long, Long, String, List<String>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var currencyDropdownExpanded by remember { mutableStateOf(false) }
    val currencies = listOf("USD", "EUR", "INR", "GBP", "JPY", "CAD", "AUD", "SGD")
    var selectedCurrency by remember { mutableStateOf("USD") }

    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    val todayMs = System.currentTimeMillis()
    val defaultStart = dateFormat.format(Date(todayMs))
    val defaultEnd = dateFormat.format(Date(todayMs + 86400000 * 7))

    var startDateStr by remember { mutableStateOf(defaultStart) }
    var endDateStr by remember { mutableStateOf(defaultEnd) }
    var companionsText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Plan New Voyage", fontWeight = FontWeight.Black) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Voyage Name") },
                    placeholder = { Text("e.g. Kyoto Cherry Blossoms") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("add_trip_name_field")
                )

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Destination / Location") },
                    placeholder = { Text("e.g. Kyoto, Japan") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("add_trip_location_field")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = startDateStr,
                        onValueChange = { startDateStr = it },
                        label = { Text("Start Date") },
                        placeholder = { Text("YYYY-MM-DD") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("add_trip_start_date_field")
                    )

                    OutlinedTextField(
                        value = endDateStr,
                        onValueChange = { endDateStr = it },
                        label = { Text("End Date") },
                        placeholder = { Text("YYYY-MM-DD") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("add_trip_end_date_field")
                    )
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    ExposedDropdownMenuBox(
                        expanded = currencyDropdownExpanded,
                        onExpandedChange = { currencyDropdownExpanded = !currencyDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedCurrency,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Base Currency") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = currencyDropdownExpanded) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                                .testTag("add_trip_currency_field")
                        )
                        ExposedDropdownMenu(
                            expanded = currencyDropdownExpanded,
                            onDismissRequest = { currencyDropdownExpanded = false }
                        ) {
                            currencies.forEach { curr ->
                                DropdownMenuItem(
                                    text = { Text(curr, fontWeight = FontWeight.Bold) },
                                    onClick = {
                                        selectedCurrency = curr
                                        currencyDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = companionsText,
                    onValueChange = { companionsText = it },
                    label = { Text("Travel Companions") },
                    placeholder = { Text("Names separated by comma (e.g. Jordan, Bob, Taylor)") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("add_trip_companions_field"),
                    minLines = 2
                )
                Text(
                    text = "* 'Alex (Me)' is automatically included as a member.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && location.isNotBlank()) {
                        val parsedStart = try {
                            dateFormat.parse(startDateStr.trim())?.time ?: todayMs
                        } catch (e: Exception) {
                            todayMs
                        }
                        val parsedEnd = try {
                            dateFormat.parse(endDateStr.trim())?.time ?: (todayMs + 86400000 * 7)
                        } catch (e: Exception) {
                            todayMs + 86400000 * 7
                        }

                        val companions = companionsText.split(",")
                            .map { it.trim() }
                            .filter { it.isNotBlank() }

                        onConfirm(
                            name.trim(),
                            location.trim(),
                            parsedStart,
                            parsedEnd,
                            selectedCurrency,
                            companions
                        )
                    }
                },
                modifier = Modifier.testTag("add_trip_confirm_btn"),
                shape = CircleShape
            ) {
                Text("Launch Adventure")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("add_trip_dismiss_btn")
            ) {
                Text("Cancel")
            }
        }
    )
}
