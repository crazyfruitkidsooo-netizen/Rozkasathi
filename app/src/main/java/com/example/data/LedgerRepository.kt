package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

class LedgerRepository(private val db: AppDatabase) {
    private val accountDao = db.accountDao()
    private val transactionDao = db.transactionDao()
    private val creditContactDao = db.creditContactDao()
    private val creditTransactionDao = db.creditTransactionDao()
    private val savingsGoalDao = db.savingsGoalDao()
    private val budgetDao = db.budgetDao()
    private val appConfigDao = db.appConfigDao()

    // Accounts
    val allAccounts: Flow<List<Account>> = accountDao.getAllAccounts()

    suspend fun checkAndSeedAccounts() {
        withContext(Dispatchers.IO) {
            val existing = accountDao.getAllAccounts().firstOrNull() ?: emptyList()
            if (existing.isEmpty()) {
                accountDao.insertAccount(Account("CASH", "Cash (नकद)", "CASH", 10000.0))
                accountDao.insertAccount(Account("BANK", "Bank (बैंक खाता)", "BANK", 50000.0))
                accountDao.insertAccount(Account("WALLET", "Wallet (वॉलेट)", "WALLET", 2500.0))
                accountDao.insertAccount(Account("UPI", "UPI (GPay / PhonePe)", "UPI", 5000.0))
            }
        }
    }

    suspend fun insertAccount(account: Account) = withContext(Dispatchers.IO) {
        accountDao.insertAccount(account)
    }

    suspend fun updateAccount(account: Account) = withContext(Dispatchers.IO) {
        accountDao.updateAccount(account)
    }

    // Transactions
    val allTransactions: Flow<List<Transaction>> = transactionDao.getAllTransactions()

    suspend fun insertTransaction(transaction: Transaction) = withContext(Dispatchers.IO) {
        val account = accountDao.getAccountById(transaction.accountId)
        if (account != null) {
            val balanceDiff = if (transaction.type == "INCOME") {
                transaction.amount
            } else {
                -transaction.amount
            }
            val updatedAccount = account.copy(initialBalance = account.initialBalance + balanceDiff)
            accountDao.updateAccount(updatedAccount)
        }
        transactionDao.insertTransaction(transaction)
    }

    suspend fun deleteTransaction(transaction: Transaction) = withContext(Dispatchers.IO) {
        val account = accountDao.getAccountById(transaction.accountId)
        if (account != null) {
            val balanceDiff = if (transaction.type == "INCOME") {
                -transaction.amount
            } else {
                transaction.amount
            }
            val updatedAccount = account.copy(initialBalance = account.initialBalance + balanceDiff)
            accountDao.updateAccount(updatedAccount)
        }
        transactionDao.deleteTransaction(transaction)
    }

    // Credit Contacts
    val allContacts: Flow<List<CreditContact>> = creditContactDao.getAllContacts()

    suspend fun getContactById(id: Long): CreditContact? = withContext(Dispatchers.IO) {
        creditContactDao.getContactById(id)
    }

    suspend fun insertContact(contact: CreditContact): Long = withContext(Dispatchers.IO) {
        creditContactDao.insertContact(contact)
    }

    suspend fun updateContact(contact: CreditContact) = withContext(Dispatchers.IO) {
        creditContactDao.updateContact(contact)
    }

    suspend fun deleteContact(contact: CreditContact) = withContext(Dispatchers.IO) {
        creditContactDao.deleteContact(contact)
    }

    // Credit Transactions
    val allCreditTransactions: Flow<List<CreditTransaction>> = creditTransactionDao.getAllCreditTransactions()
    val unsettledDueTransactions: Flow<List<CreditTransaction>> = creditTransactionDao.getUnsettledDueTransactions()

    fun getTransactionsForContact(contactId: Long): Flow<List<CreditTransaction>> = creditTransactionDao.getTransactionsForContact(contactId)

    suspend fun insertCreditTransaction(ct: CreditTransaction) = withContext(Dispatchers.IO) {
        creditTransactionDao.insertCreditTransaction(ct)

        val contact = creditContactDao.getContactById(ct.contactId)
        if (contact != null) {
            val balanceChange = when (ct.type) {
                "LENT" -> ct.amount
                "REPAYMENT_PAID" -> ct.amount
                "BORROWED" -> -ct.amount
                "REPAYMENT_RECEIVED" -> -ct.amount
                else -> 0.0
            }
            val updatedContact = contact.copy(balance = contact.balance + balanceChange)
            creditContactDao.updateContact(updatedContact)
        }
    }

    suspend fun deleteCreditTransaction(ct: CreditTransaction) = withContext(Dispatchers.IO) {
        creditTransactionDao.deleteCreditTransaction(ct)

        val contact = creditContactDao.getContactById(ct.contactId)
        if (contact != null) {
            val balanceChange = when (ct.type) {
                "LENT" -> -ct.amount
                "REPAYMENT_PAID" -> -ct.amount
                "BORROWED" -> ct.amount
                "REPAYMENT_RECEIVED" -> ct.amount
                else -> 0.0
            }
            val updatedContact = contact.copy(balance = contact.balance + balanceChange)
            creditContactDao.updateContact(updatedContact)
        }
    }

    // Savings Goals
    val allSavingsGoals: Flow<List<SavingsGoal>> = savingsGoalDao.getAllSavingsGoals()

    suspend fun insertSavingsGoal(goal: SavingsGoal) = withContext(Dispatchers.IO) {
        savingsGoalDao.insertSavingsGoal(goal)
    }

    suspend fun updateSavingsGoal(goal: SavingsGoal) = withContext(Dispatchers.IO) {
        savingsGoalDao.updateSavingsGoal(goal)
    }

    suspend fun deleteSavingsGoal(goal: SavingsGoal) = withContext(Dispatchers.IO) {
        savingsGoalDao.deleteSavingsGoal(goal)
    }

    // Budgets
    val allBudgets: Flow<List<Budget>> = budgetDao.getAllBudgets()

    fun getBudgetsForMonth(monthYear: String): Flow<List<Budget>> = budgetDao.getBudgetsForMonth(monthYear)

    suspend fun insertBudget(budget: Budget) = withContext(Dispatchers.IO) {
        budgetDao.insertBudget(budget)
    }

    suspend fun updateBudget(budget: Budget) = withContext(Dispatchers.IO) {
        budgetDao.updateBudget(budget)
    }

    suspend fun deleteBudget(budget: Budget) = withContext(Dispatchers.IO) {
        budgetDao.deleteBudget(budget)
    }

    // Configs
    val allConfigs: Flow<List<AppConfig>> = appConfigDao.getAllConfigsFlow()

    suspend fun getConfigByKey(key: String): String? = withContext(Dispatchers.IO) {
        appConfigDao.getConfigByKey(key)?.configValue
    }

    suspend fun saveConfig(key: String, value: String) = withContext(Dispatchers.IO) {
        appConfigDao.insertConfig(AppConfig(key, value))
    }

    suspend fun restoreDatabase(
        accountsList: List<Account>,
        transactionsList: List<Transaction>,
        contactsList: List<CreditContact>,
        creditTxList: List<CreditTransaction>,
        savingsList: List<SavingsGoal>,
        budgetsList: List<Budget>
    ) = withContext(Dispatchers.IO) {
        // Clear all structures
        accountDao.clearTable()
        transactionDao.clearTable()
        creditContactDao.clearTable()
        creditTransactionDao.clearTable()
        savingsGoalDao.clearTable()
        budgetDao.clearTable()

        // Populate database
        accountsList.forEach { accountDao.insertAccount(it) }
        transactionsList.forEach { transactionDao.insertTransaction(it) }
        contactsList.forEach { creditContactDao.insertContact(it) }
        creditTxList.forEach { creditTransactionDao.insertCreditTransaction(it) }
        savingsList.forEach { savingsGoalDao.insertSavingsGoal(it) }
        budgetsList.forEach { budgetDao.insertBudget(it) }
    }
}
