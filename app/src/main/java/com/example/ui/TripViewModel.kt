package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.round

data class DebtTransfer(
    val fromId: Long,
    val fromName: String,
    val toId: Long,
    val toName: String,
    val amount: Double
)

data class FriendBalance(
    val friend: Friend,
    val balance: Double // positive means they are owed, negative means they owe
)

data class CategorySummary(
    val category: String,
    val amountInBase: Double,
    val percentage: Float
)

data class TripStats(
    val trip: Trip,
    val memberCount: Int,
    val durationDays: Int,
    val totalExpense: Double
)

@OptIn(ExperimentalCoroutinesApi::class)
class TripViewModel(private val repository: TripRepository) : ViewModel() {

    val activeTripId = MutableStateFlow<Long?>(null) // null means Trips list, non-null means dashboard

    val trips: StateFlow<List<Trip>> = repository.allTrips
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeTrip: StateFlow<Trip?> = activeTripId.flatMapLatest { id ->
        if (id == null) flowOf(null)
        else trips.map { list -> list.find { it.id == id } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val tripListWithStats: StateFlow<List<TripStats>> = combine(
        trips,
        repository.allFriends,
        repository.allExpenses
    ) { tripList, friendList, expenseList ->
        tripList.map { trip ->
            val mCount = friendList.count { it.tripId == trip.id }
            val diff = trip.endDate - trip.startDate
            val days = (diff / (1000 * 60 * 60 * 24)).toInt().coerceAtLeast(0) + 1
            val tAmt = expenseList.filter { it.tripId == trip.id }.sumOf { it.amount * it.conversionRate }
            TripStats(
                trip = trip,
                memberCount = mCount,
                durationDays = days,
                totalExpense = round(tAmt * 100.0) / 100.0
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val friends: StateFlow<List<Friend>> = activeTripId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList())
        else repository.getFriendsForTrip(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<Expense>> = activeTripId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList())
        else repository.getExpensesForTrip(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exchangeRates: StateFlow<List<ExchangeRate>> = repository.allRates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tripConfig: StateFlow<TripConfig> = activeTrip.map { trip ->
        if (trip == null) TripConfig()
        else TripConfig(id = 1, baseCurrency = trip.baseCurrency, tripName = trip.name, activeTripId = trip.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TripConfig())

    // Calculated state: Currency rate map for quick lookup (currencyCode -> rateToBase)
    val ratesMap: StateFlow<Map<String, Double>> = exchangeRates
        .map { list -> list.associate { it.currencyCode to it.rateToBase } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Calculations Flow: Balances and Transfers
    val tripBalances: StateFlow<Map<Long, Double>> = combine(friends, expenses) { friendList, expenseList ->
        val balances = friendList.associate { it.id to 0.0 }.toMutableMap()
        
        for (expense in expenseList) {
            val baseAmount = expense.amount * expense.conversionRate
            val paidBy = expense.paidById
            
            // Increment the share of money paid by the payor
            balances[paidBy] = (balances[paidBy] ?: 0.0) + baseAmount
            
            // Distribute shares among participants
            val participants = expense.getParticipantIds()
            val targetParticipants = if (participants.isEmpty()) {
                friendList.map { it.id } // Fallback to all if empty
            } else {
                participants
            }
            
            if (targetParticipants.isNotEmpty()) {
                val share = baseAmount / targetParticipants.size
                for (pId in targetParticipants) {
                    balances[pId] = (balances[pId] ?: 0.0) - share
                }
            }
        }
        
        // Round to 2 decimal places
        balances.keys.forEach { k ->
            balances[k] = round((balances[k] ?: 0.0) * 100.0) / 100.0
        }
        
        balances
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Optimal settlement transfers
    val debtSettlements: StateFlow<List<DebtTransfer>> = combine(friends, tripBalances) { friendList, balances ->
        val debtors = balances.filter { it.value < -0.01 }.map { it.key to -it.value }.toMutableList()
        val creditors = balances.filter { it.value > 0.01 }.map { it.key to it.value }.toMutableList()
        
        val transfers = mutableListOf<DebtTransfer>()
        
        while (debtors.isNotEmpty() && creditors.isNotEmpty()) {
            debtors.sortByDescending { it.second } // largest debt first
            creditors.sortByDescending { it.second } // largest credit first
            
            val debtor = debtors.first()
            val creditor = creditors.first()
            
            val transferAmount = minOf(debtor.second, creditor.second)
            if (transferAmount < 0.01) break
            
            val fromFriend = friendList.find { it.id == debtor.first }
            val toFriend = friendList.find { it.id == creditor.first }
            
            if (fromFriend != null && toFriend != null) {
                transfers.add(
                    DebtTransfer(
                        fromId = fromFriend.id,
                        fromName = fromFriend.name,
                        toId = toFriend.id,
                        toName = toFriend.name,
                        amount = round(transferAmount * 100.0) / 100.0
                    )
                )
            }
            
            // update remaining balances
            val updatedDebtorDebt = debtor.second - transferAmount
            val updatedCreditorCredit = creditor.second - transferAmount
            
            if (updatedDebtorDebt < 0.01) {
                debtors.removeAt(0)
            } else {
                debtors[0] = debtor.first to updatedDebtorDebt
            }
            
            if (updatedCreditorCredit < 0.01) {
                creditors.removeAt(0)
            } else {
                creditors[0] = creditor.first to updatedCreditorCredit
            }
        }
        
        transfers
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Category Splits State Flow
    val categorySummaries: StateFlow<List<CategorySummary>> = expenses.map { expenseList ->
        if (expenseList.isEmpty()) return@map emptyList()
        
        val categoryTotals = mutableMapOf<String, Double>()
        var grandTotal = 0.0
        
        for (expense in expenseList) {
            val baseAmount = expense.amount * expense.conversionRate
            categoryTotals[expense.category] = (categoryTotals[expense.category] ?: 0.0) + baseAmount
            grandTotal += baseAmount
        }
        
        categoryTotals.map { (cat, amt) ->
            CategorySummary(
                category = cat,
                amountInBase = round(amt * 100.0) / 100.0,
                percentage = if (grandTotal > 0) (amt / grandTotal).toFloat() else 0f
            )
        }.sortedByDescending { it.amountInBase }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Useless / Discretionary Expenditure details
    val uselessExpenditureTotal: StateFlow<Double> = expenses.map { expenseList ->
        val total = expenseList.filter { it.isUseless }.sumOf { it.amount * it.conversionRate }
        round(total * 100.0) / 100.0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val grandTotalCost: StateFlow<Double> = expenses.map { expenseList ->
        val total = expenseList.sumOf { it.amount * it.conversionRate }
        round(total * 100.0) / 100.0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // User actions
    fun createTrip(name: String, location: String, startDate: Long, endDate: Long, baseCurrency: String, companions: List<String>) {
        viewModelScope.launch {
            val trip = Trip(
                name = name,
                location = location,
                startDate = startDate,
                endDate = endDate,
                baseCurrency = baseCurrency
            )
            val newTripId = repository.insertTrip(trip)
            
            // Add initial companions for this trip
            repository.insertFriend(Friend(name = "Alex (Me)", tripId = newTripId))
            for (compName in companions) {
                if (compName.isNotBlank()) {
                    repository.insertFriend(Friend(name = compName.trim(), tripId = newTripId))
                }
            }
            
            // Select the new trip automatically
            activeTripId.value = newTripId
        }
    }

    fun removeTrip(trip: Trip) {
        viewModelScope.launch {
            repository.deleteTrip(trip)
            if (activeTripId.value == trip.id) {
                activeTripId.value = null
            }
        }
    }

    fun addFriend(name: String) {
        val tId = activeTripId.value ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.insertFriend(Friend(name = name, tripId = tId))
        }
    }

    fun removeFriend(friend: Friend) {
        viewModelScope.launch {
            repository.deleteFriend(friend)
        }
    }

    fun addExpense(
        title: String,
        amount: Double,
        currency: String,
        paidById: Long,
        category: String,
        isUseless: Boolean,
        participants: List<Long>,
        date: Long = System.currentTimeMillis()
    ) {
        val tId = activeTripId.value ?: return
        viewModelScope.launch {
            val currentRateMap = ratesMap.value
            val conversionRate = currentRateMap[currency] ?: 1.0
            
            val expense = Expense(
                tripId = tId,
                title = title,
                amount = amount,
                currency = currency,
                conversionRate = conversionRate,
                paidById = paidById,
                category = category,
                date = date,
                splitParticipantIds = participants.joinToString(","),
                isUseless = isUseless
            )
            repository.insertExpense(expense)
        }
    }

    fun removeExpense(expense: Expense) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
        }
    }

    fun updateRate(currencyCode: String, rateToBase: Double) {
        viewModelScope.launch {
            repository.insertRate(ExchangeRate(currencyCode, rateToBase))
            recomputeExpenseConversionRates()
        }
    }

    private suspend fun recomputeExpenseConversionRates() {
        val tId = activeTripId.value ?: return
        val currentExpenses = repository.getExpensesForTrip(tId).first()
        val currentRates = repository.allRates.first().associate { it.currencyCode to it.rateToBase }
        for (expense in currentExpenses) {
            val newRate = currentRates[expense.currency]
            if (newRate != null && newRate != expense.conversionRate) {
                repository.insertExpense(expense.copy(conversionRate = newRate))
            }
        }
    }

    fun setTripBaseCurrency(targetBase: String, newTripName: String? = null) {
        val tId = activeTripId.value ?: return
        viewModelScope.launch {
            val oldTrip = repository.getTripById(tId) ?: return@launch
            val updatedTrip = oldTrip.copy(
                baseCurrency = targetBase,
                name = newTripName ?: oldTrip.name
            )
            repository.insertTrip(updatedTrip)

            val newDefaultRates = getDefaultRatesTable(targetBase)
            repository.insertRates(newDefaultRates)

            val ratesMap = newDefaultRates.associate { it.currencyCode to it.rateToBase }
            val currentExpenses = repository.getExpensesForTrip(tId).first()
            for (expense in currentExpenses) {
                val rate = ratesMap[expense.currency] ?: 1.0
                repository.insertExpense(expense.copy(conversionRate = rate))
            }
        }
    }

    // Reference table of exchange rates relative to different base currencies
    private fun getDefaultRatesTable(baseCurrency: String): List<ExchangeRate> {
        return when (baseCurrency) {
            "USD" -> listOf(
                ExchangeRate("USD", 1.0),
                ExchangeRate("EUR", 1.08),
                ExchangeRate("GBP", 1.27),
                ExchangeRate("INR", 0.012),
                ExchangeRate("JPY", 0.0064),
                ExchangeRate("CAD", 0.73),
                ExchangeRate("AUD", 0.66),
                ExchangeRate("SGD", 0.74)
            )
            "EUR" -> listOf(
                ExchangeRate("EUR", 1.0),
                ExchangeRate("USD", 0.92),
                ExchangeRate("GBP", 1.18),
                ExchangeRate("INR", 0.011),
                ExchangeRate("JPY", 0.0059),
                ExchangeRate("CAD", 0.68),
                ExchangeRate("AUD", 0.61),
                ExchangeRate("SGD", 0.69)
            )
            "INR" -> listOf(
                ExchangeRate("INR", 1.0),
                ExchangeRate("USD", 83.5),
                ExchangeRate("EUR", 90.5),
                ExchangeRate("GBP", 106.3),
                ExchangeRate("JPY", 0.53),
                ExchangeRate("CAD", 61.2),
                ExchangeRate("AUD", 55.4),
                ExchangeRate("SGD", 62.1)
            )
            "GBP" -> listOf(
                ExchangeRate("GBP", 1.0),
                ExchangeRate("USD", 0.78),
                ExchangeRate("EUR", 0.85),
                ExchangeRate("INR", 0.0094),
                ExchangeRate("JPY", 0.0050),
                ExchangeRate("CAD", 0.57),
                ExchangeRate("AUD", 0.52),
                ExchangeRate("SGD", 0.58)
            )
            "JPY" -> listOf(
                ExchangeRate("JPY", 1.0),
                ExchangeRate("USD", 156.4),
                ExchangeRate("EUR", 169.5),
                ExchangeRate("GBP", 199.1),
                ExchangeRate("INR", 1.88),
                ExchangeRate("CAD", 114.7),
                ExchangeRate("AUD", 103.9),
                ExchangeRate("SGD", 116.1)
            )
            "CAD" -> listOf(
                ExchangeRate("CAD", 1.0),
                ExchangeRate("USD", 1.37),
                ExchangeRate("EUR", 1.48),
                ExchangeRate("GBP", 1.74),
                ExchangeRate("INR", 0.016),
                ExchangeRate("JPY", 0.0087),
                ExchangeRate("AUD", 0.91),
                ExchangeRate("SGD", 1.01)
            )
            "AUD" -> listOf(
                ExchangeRate("AUD", 1.0),
                ExchangeRate("USD", 1.51),
                ExchangeRate("EUR", 1.63),
                ExchangeRate("GBP", 1.92),
                ExchangeRate("INR", 0.018),
                ExchangeRate("JPY", 0.0096),
                ExchangeRate("CAD", 1.10),
                ExchangeRate("SGD", 1.12)
            )
            "SGD" -> listOf(
                ExchangeRate("SGD", 1.0),
                ExchangeRate("USD", 1.35),
                ExchangeRate("EUR", 1.46),
                ExchangeRate("GBP", 1.72),
                ExchangeRate("INR", 0.016),
                ExchangeRate("JPY", 0.0086),
                ExchangeRate("CAD", 0.99),
                ExchangeRate("AUD", 0.89)
            )
            else -> listOf(
                ExchangeRate(baseCurrency, 1.0),
                ExchangeRate("USD", 1.0),
                ExchangeRate("EUR", 1.0)
            )
        }
    }
}

class TripViewModelFactory(private val repository: TripRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TripViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TripViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
