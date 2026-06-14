package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts")
    fun getAllAccounts(): Flow<List<Account>>

    @Query("DELETE FROM accounts")
    suspend fun clearTable()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: Account)

    @Update
    suspend fun updateAccount(account: Account)

    @Query("UPDATE accounts SET initialBalance = :balance WHERE id = :accountId")
    suspend fun updateBalance(accountId: String, balance: Double)

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getAccountById(id: String): Account?
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("DELETE FROM transactions")
    suspend fun clearTable()

    @Query("SELECT * FROM transactions WHERE date >= :start AND date <= :end ORDER BY date DESC")
    fun getTransactionsInRange(start: Long, end: Long): Flow<List<Transaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: Transaction): Long

    @Delete
    suspend fun deleteTransaction(transaction: Transaction)

    @Query("SELECT * FROM transactions WHERE isRecurring = 1")
    suspend fun getRecurringTransactions(): List<Transaction>
}

@Dao
interface CreditContactDao {
    @Query("SELECT * FROM credit_contacts ORDER BY name ASC")
    fun getAllContacts(): Flow<List<CreditContact>>

    @Query("DELETE FROM credit_contacts")
    suspend fun clearTable()

    @Query("SELECT * FROM credit_contacts WHERE id = :id")
    suspend fun getContactById(id: Long): CreditContact?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: CreditContact): Long

    @Update
    suspend fun updateContact(contact: CreditContact)

    @Delete
    suspend fun deleteContact(contact: CreditContact)

    @Query("UPDATE credit_contacts SET balance = :newBalance WHERE id = :contactId")
    suspend fun updateContactBalance(contactId: Long, newBalance: Double)
}

@Dao
interface CreditTransactionDao {
    @Query("SELECT * FROM credit_transactions ORDER BY date DESC")
    fun getAllCreditTransactions(): Flow<List<CreditTransaction>>

    @Query("DELETE FROM credit_transactions")
    suspend fun clearTable()

    @Query("SELECT * FROM credit_transactions WHERE contactId = :contactId ORDER BY date DESC")
    fun getTransactionsForContact(contactId: Long): Flow<List<CreditTransaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreditTransaction(creditTransaction: CreditTransaction): Long

    @Delete
    suspend fun deleteCreditTransaction(creditTransaction: CreditTransaction)

    @Query("SELECT * FROM credit_transactions WHERE dueDate IS NOT NULL AND isSettled = 0 ORDER BY dueDate ASC")
    fun getUnsettledDueTransactions(): Flow<List<CreditTransaction>>
}

@Dao
interface SavingsGoalDao {
    @Query("SELECT * FROM savings_goals ORDER BY targetDate ASC")
    fun getAllSavingsGoals(): Flow<List<SavingsGoal>>

    @Query("DELETE FROM savings_goals")
    suspend fun clearTable()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingsGoal(goal: SavingsGoal)

    @Update
    suspend fun updateSavingsGoal(goal: SavingsGoal)

    @Delete
    suspend fun deleteSavingsGoal(goal: SavingsGoal)
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE monthYear = :monthYear")
    fun getBudgetsForMonth(monthYear: String): Flow<List<Budget>>

    @Query("SELECT * FROM budgets")
    fun getAllBudgets(): Flow<List<Budget>>

    @Query("DELETE FROM budgets")
    suspend fun clearTable()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: Budget)

    @Update
    suspend fun updateBudget(budget: Budget)

    @Delete
    suspend fun deleteBudget(budget: Budget)
}

@Dao
interface AppConfigDao {
    @Query("SELECT * FROM app_configs WHERE configKey = :key")
    suspend fun getConfigByKey(key: String): AppConfig?

    @Query("SELECT * FROM app_configs")
    fun getAllConfigsFlow(): Flow<List<AppConfig>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfig(config: AppConfig)
}
