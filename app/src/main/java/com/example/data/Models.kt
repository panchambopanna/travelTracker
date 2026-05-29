package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trips")
data class Trip(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val location: String,
    val startDate: Long,
    val endDate: Long,
    val baseCurrency: String = "USD"
)

@Entity(tableName = "friends")
data class Friend(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long = 0L,
    val name: String
)

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long = 0L,
    val title: String,
    val amount: Double,
    val currency: String,
    val conversionRate: Double, // Amount * conversionRate = Amount in Base Currency
    val paidById: Long, // Friend ID of the person who paid
    val category: String, // Food, Stay, Transport, Activities, Shopping, Useless, Others
    val date: Long, // timestamp
    val splitParticipantIds: String, // Comma-separated friend IDs, e.g., "1,2,3"
    val isUseless: Boolean = false // marked as discretionary / wasted expense
) {
    fun getParticipantIds(): List<Long> {
        return if (splitParticipantIds.isBlank()) emptyList()
        else splitParticipantIds.split(",").mapNotNull { it.trim().toLongOrNull() }
    }
}

@Entity(tableName = "exchange_rates")
data class ExchangeRate(
    @PrimaryKey val currencyCode: String, // e.g. "USD", "EUR", "INR"
    val rateToBase: Double // How many base currency units for 1 of this currency
)

@Entity(tableName = "trip_config")
data class TripConfig(
    @PrimaryKey val id: Int = 1,
    val baseCurrency: String = "USD",
    val tripName: String = "My Trip",
    val activeTripId: Long = 1L
)
