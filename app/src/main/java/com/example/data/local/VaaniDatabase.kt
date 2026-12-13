package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_account")
data class UserAccountEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "यूज़र",
    val coinBalance: Long = 0L,
    val hostAccountActive: Boolean = false,
    val hostOnline: Boolean = false,
    val hostCity: String = "",
    val hostLanguages: String = "हिंदी • English",
    val hostBio: String = "",
    val hostVideoRate: Long = 20L,
    val hostAudioRate: Long = 20L,
    val hostPhotoPath: String = "",
    val earnedCoins: Long = 0L,
    val totalEarnedCoins: Long = 0L,
    val totalCallsReceived: Long = 0L,
    val bankAccountLinked: Boolean = false,
    val bankHolderName: String = "",
    val bankName: String = "",
    val bankAccountNumber: String = "",
    val bankIfscCode: String = "",
    val payoutUpiId: String = "",
    val freeMessageUsed: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "call_history")
data class CallRecordEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val profileName: String,
    val callType: String,
    val status: String,
    val direction: String,
    val durationSeconds: Long,
    val coinsSpent: Long,
    val coinsEarned: Long,
    val ratePerMinute: Long,
    val createdAtMillis: Long
)

@Entity(tableName = "coin_transactions")
data class CoinTransactionEntity(
    @PrimaryKey val id: String,
    val packTitle: String,
    val amountInr: Long,
    val coinsDelta: Long,
    val txType: String,
    val createdAtMillis: Long
)

@Entity(tableName = "withdrawals")
data class WithdrawalRequestEntity(
    @PrimaryKey val id: String,
    val coinsWithdrawn: Long,
    val amountInr: Long,
    val bankName: String,
    val accountNumberMasked: String,
    val ifscCode: String,
    val upiId: String,
    val accountHolderName: String,
    val status: String,
    val createdAtMillis: Long
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val senderIsMe: Boolean,
    val text: String,
    val createdAtMillis: Long
)

@Dao
interface VaaniDao {
    @Query("SELECT * FROM user_account WHERE id = 1")
    fun observeUserAccount(): Flow<UserAccountEntity?>

    @Query("SELECT * FROM user_account WHERE id = 1")
    suspend fun getUserAccountOnce(): UserAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserAccount(account: UserAccountEntity)

    @Query("SELECT * FROM call_history ORDER BY createdAtMillis DESC")
    fun observeCallHistory(): Flow<List<CallRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallRecord(record: CallRecordEntity)

    @Query("DELETE FROM call_history WHERE id = :id")
    suspend fun deleteCallRecordById(id: String)

    @Query("SELECT * FROM coin_transactions ORDER BY createdAtMillis DESC")
    fun observeCoinTransactions(): Flow<List<CoinTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCoinTransaction(tx: CoinTransactionEntity)

    @Query("SELECT * FROM withdrawals ORDER BY createdAtMillis DESC")
    fun observeWithdrawals(): Flow<List<WithdrawalRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWithdrawal(wd: WithdrawalRequestEntity)

    @Query("SELECT * FROM chat_messages ORDER BY createdAtMillis ASC")
    fun observeAllChatMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity)
}

@Database(
    entities = [
        UserAccountEntity::class,
        CallRecordEntity::class,
        CoinTransactionEntity::class,
        WithdrawalRequestEntity::class,
        ChatMessageEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class VaaniDatabase : RoomDatabase() {
    abstract fun vaaniDao(): VaaniDao

    companion object {
        @Volatile
        private var INSTANCE: VaaniDatabase? = null

        fun getInstance(context: Context): VaaniDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VaaniDatabase::class.java,
                    "vaanitalk_local.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
