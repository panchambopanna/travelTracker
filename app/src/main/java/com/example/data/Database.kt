package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [Trip::class, Friend::class, Expense::class, ExchangeRate::class, TripConfig::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao
    abstract fun friendDao(): FriendDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun exchangeRateDao(): ExchangeRateDao
    abstract fun tripConfigDao(): TripConfigDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "trip_splitter_database"
                )
                .fallbackToDestructiveMigration()
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateInitialData(database)
                }
            }
        }

        suspend fun populateInitialData(db: AppDatabase) {
            // Seed a default config with activeTripId = 1
            db.tripConfigDao().saveConfig(TripConfig(id = 1, baseCurrency = "EUR", tripName = "Graduation Eurotrip", activeTripId = 1L))

            // Seed two distinct trips:
            // Trip 1
            val trip1Id = db.tripDao().insertTrip(
                Trip(
                    id = 1,
                    name = "Graduation Eurotrip",
                    location = "Paris, Rome & Amsterdam",
                    startDate = System.currentTimeMillis() - 86400000 * 3, // 3 days ago
                    endDate = System.currentTimeMillis() + 86400000 * 7, // 7 days from now
                    baseCurrency = "EUR"
                )
            )

            // Trip 2
            val trip2Id = db.tripDao().insertTrip(
                Trip(
                    id = 2,
                    name = "Spontaneous Tokyo Escape",
                    location = "Tokyo & Kyoto, Japan",
                    startDate = System.currentTimeMillis() - 86400000 * 15, // 15 days ago
                    endDate = System.currentTimeMillis() - 86400000 * 8, // 8 days ago
                    baseCurrency = "USD"
                )
            )

            // Seed initial friends for Trip 1
            val alex1Id = db.friendDao().insertFriend(Friend(name = "Alex (Me)", tripId = trip1Id))
            val taylor1Id = db.friendDao().insertFriend(Friend(name = "Taylor", tripId = trip1Id))
            val jordan1Id = db.friendDao().insertFriend(Friend(name = "Jordan", tripId = trip1Id))

            // Seed initial friends for Trip 2
            val alex2Id = db.friendDao().insertFriend(Friend(name = "Alex (Me)", tripId = trip2Id))
            val sora2Id = db.friendDao().insertFriend(Friend(name = "Sora", tripId = trip2Id))

            // Seed exchange rates (general lookup tables)
            db.exchangeRateDao().insertRates(
                listOf(
                    ExchangeRate("USD", 1.0),
                    ExchangeRate("EUR", 1.08),
                    ExchangeRate("GBP", 1.27),
                    ExchangeRate("INR", 0.012),
                    ExchangeRate("JPY", 0.0064),
                    ExchangeRate("CAD", 0.73),
                    ExchangeRate("AUD", 0.66),
                    ExchangeRate("SGD", 0.74)
                )
            )

            // Seed default expenses for Trip 1 (Eurotrip - baseCurrency = EUR)
            db.expenseDao().insertExpense(
                Expense(
                    tripId = trip1Id,
                    title = "Group Welcome Dinner",
                    amount = 120.00,
                    currency = "EUR",
                    conversionRate = 1.0,
                    paidById = alex1Id,
                    category = "Food",
                    date = System.currentTimeMillis() - 86400000 * 2, // 2 days ago
                    splitParticipantIds = "$alex1Id,$taylor1Id,$jordan1Id",
                    isUseless = false
                )
            )

            db.expenseDao().insertExpense(
                Expense(
                    tripId = trip1Id,
                    title = "Colosseum Guided Tours",
                    amount = 150.00,
                    currency = "EUR",
                    conversionRate = 1.0,
                    paidById = taylor1Id,
                    category = "Activities",
                    date = System.currentTimeMillis() - 86400000, // 1 day ago
                    splitParticipantIds = "$alex1Id,$taylor1Id,$jordan1Id",
                    isUseless = false
                )
            )

            db.expenseDao().insertExpense(
                Expense(
                    tripId = trip1Id,
                    title = "Fancy Souvenir Toys",
                    amount = 3000.0,
                    currency = "JPY",
                    conversionRate = 0.0059, // JPY to EUR rate approx
                    paidById = jordan1Id,
                    category = "Shopping",
                    date = System.currentTimeMillis() - 10000,
                    splitParticipantIds = "$jordan1Id",
                    isUseless = true
                )
            )

            // Seed default expenses for Trip 2 (Tokyo Escape - baseCurrency = USD)
            db.expenseDao().insertExpense(
                Expense(
                    tripId = trip2Id,
                    title = "Shinkansen Bullet Train",
                    amount = 160.00,
                    currency = "USD",
                    conversionRate = 1.0,
                    paidById = sora2Id,
                    category = "Transport",
                    date = System.currentTimeMillis() - 86400000 * 14,
                    splitParticipantIds = "$alex2Id,$sora2Id",
                    isUseless = false
                )
            )

            db.expenseDao().insertExpense(
                Expense(
                    tripId = trip2Id,
                    title = "Anime Store Splurge",
                    amount = 45.00,
                    currency = "USD",
                    conversionRate = 1.0,
                    paidById = alex2Id,
                    category = "Shopping",
                    date = System.currentTimeMillis() - 86400000 * 10,
                    splitParticipantIds = "$alex2Id",
                    isUseless = true
                )
            )
        }
    }
}
