package com.example.data

import kotlinx.coroutines.flow.Flow

class TripRepository(private val database: AppDatabase) {
    private val tripDao = database.tripDao()
    private val friendDao = database.friendDao()
    private val expenseDao = database.expenseDao()
    private val exchangeRateDao = database.exchangeRateDao()
    private val tripConfigDao = database.tripConfigDao()

    val allTrips: Flow<List<Trip>> = tripDao.getAllTrips()
    val allFriends: Flow<List<Friend>> = friendDao.getAllFriends()
    val allExpenses: Flow<List<Expense>> = expenseDao.getAllExpenses()
    val allRates: Flow<List<ExchangeRate>> = exchangeRateDao.getAllRates()
    val tripConfig: Flow<TripConfig?> = tripConfigDao.getConfigFlow()

    fun getFriendsForTrip(tripId: Long): Flow<List<Friend>> {
        return friendDao.getFriendsForTrip(tripId)
    }

    fun getExpensesForTrip(tripId: Long): Flow<List<Expense>> {
        return expenseDao.getExpensesForTrip(tripId)
    }

    suspend fun insertTrip(trip: Trip): Long {
        return tripDao.insertTrip(trip)
    }

    suspend fun deleteTrip(trip: Trip) {
        tripDao.deleteTrip(trip)
    }

    suspend fun getTripById(id: Long): Trip? {
        return tripDao.getTripById(id)
    }

    suspend fun insertFriend(friend: Friend): Long {
        return friendDao.insertFriend(friend)
    }

    suspend fun deleteFriend(friend: Friend) {
        friendDao.deleteFriend(friend)
    }

    suspend fun getFriendById(id: Long): Friend? {
        return friendDao.getFriendById(id)
    }

    suspend fun insertExpense(expense: Expense): Long {
        return expenseDao.insertExpense(expense)
    }

    suspend fun deleteExpense(expense: Expense) {
        expenseDao.deleteExpense(expense)
    }

    suspend fun getExpenseById(id: Long): Expense? {
        return expenseDao.getExpenseById(id)
    }

    suspend fun insertRate(rate: ExchangeRate) {
        exchangeRateDao.insertRate(rate)
    }

    suspend fun insertRates(rates: List<ExchangeRate>) {
        exchangeRateDao.insertRates(rates)
    }

    suspend fun getRate(currencyCode: String): ExchangeRate? {
        return exchangeRateDao.getRate(currencyCode)
    }

    suspend fun getTripConfig(): TripConfig? {
        return tripConfigDao.getConfig()
    }

    suspend fun saveTripConfig(config: TripConfig) {
        tripConfigDao.saveConfig(config)
    }
}
