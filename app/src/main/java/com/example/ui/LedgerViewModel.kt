package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class LedgerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: LedgerRepository

    init {
        val db = AppDatabase.getDatabase(application)
        repository = LedgerRepository(db)

        viewModelScope.launch {
            repository.checkAndSeedAccounts()
            loadSavedConfig()
        }
    }

    // Dynamic Lists from Database
    val accounts: StateFlow<List<Account>> = repository.allAccounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<Transaction>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contacts: StateFlow<List<CreditContact>> = repository.allContacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val creditTransactions: StateFlow<List<CreditTransaction>> = repository.allCreditTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savingsGoals: StateFlow<List<SavingsGoal>> = repository.allSavingsGoals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<Budget>> = repository.allBudgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val configs: StateFlow<List<AppConfig>> = repository.allConfigs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val voiceLogs: StateFlow<List<VoiceLogItem>> = combine(
        transactions,
        creditTransactions,
        contacts
    ) { txList, ctxList, contactList ->
        val logs = mutableListOf<VoiceLogItem>()
        txList.filter { it.isVoice }.forEach { tx ->
            logs.add(VoiceLogItem(
                id = tx.id,
                isCredit = false,
                amount = tx.amount,
                type = tx.type,
                date = tx.date,
                notes = tx.notes,
                categoryOrContact = tx.category,
                details = "Account: ${tx.accountId}",
                originalObject = tx
            ))
        }
        ctxList.filter { it.isVoice }.forEach { ctx ->
            val cName = contactList.find { it.id == ctx.contactId }?.name ?: "Unknown Customer"
            logs.add(VoiceLogItem(
                id = ctx.id,
                isCredit = true,
                amount = ctx.amount,
                type = ctx.type,
                date = ctx.date,
                notes = ctx.notes,
                categoryOrContact = cName,
                details = "Customer: $cName",
                originalObject = ctx
            ))
        }
        logs.sortedByDescending { it.date }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val oldTransactionsCount: StateFlow<Int> = transactions
        .map { list ->
            val cutoff = System.currentTimeMillis() - 31536000000L
            list.count { it.date < cutoff }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // UI Navigation & Interactive State
    var activeTab = MutableStateFlow("DASHBOARD") // "DASHBOARD", "TRANSACTIONS", "CREDIT", "SAVINGS", "BUDGETS", "SETTINGS"
    var selectedContactId = MutableStateFlow<Long?>(null)

    // Filter states
    val transactionSearchQuery = MutableStateFlow("")
    val transactionTypeFilter = MutableStateFlow("ALL") // "ALL", "INCOME", "EXPENSE"
    val transactionAccountFilter = MutableStateFlow("ALL") // "ALL" or accountId
    val durationFilter = MutableStateFlow("ALL") // "ALL", "DAILY", "WEEKLY", "MONTHLY", "YEARLY"
    val transactionCategoryFilter = MutableStateFlow("ALL")
    val transactionSubcategoryFilter = MutableStateFlow("")
    val transactionMinAmountFilter = MutableStateFlow("")
    val transactionMaxAmountFilter = MutableStateFlow("")
    val transactionStartDateFilter = MutableStateFlow<Long?>(null)
    val transactionEndDateFilter = MutableStateFlow<Long?>(null)

    fun clearAllFilters() {
        transactionSearchQuery.value = ""
        transactionTypeFilter.value = "ALL"
        transactionAccountFilter.value = "ALL"
        durationFilter.value = "ALL"
        transactionCategoryFilter.value = "ALL"
        transactionSubcategoryFilter.value = ""
        transactionMinAmountFilter.value = ""
        transactionMaxAmountFilter.value = ""
        transactionStartDateFilter.value = null
        transactionEndDateFilter.value = null
    }

    // PIN Lock & Privacy Security
    val pinSetupState = MutableStateFlow<String?>(null) // Registered PIN code
    val isAppLockedNow = MutableStateFlow(false)
    val appLanguage = MutableStateFlow("EN") // "EN" or "HI"
    val isBusinessMode = MutableStateFlow(true) // Business vs PersonalMode
    val tutorialCompleted = MutableStateFlow(false) // Tutorial Completion Flow
    val appTheme = MutableStateFlow("LIGHT") // "LIGHT", "DARK", "HIGH_CONTRAST"

    // Load initial settings
    private suspend fun loadSavedConfig() {
        val savedLanguage = repository.getConfigByKey("LANGUAGE") ?: "EN"
        appLanguage.value = savedLanguage

        val savedPin = repository.getConfigByKey("PIN_CODE")
        pinSetupState.value = savedPin
        if (!savedPin.isNullOrBlank()) {
            isAppLockedNow.value = true
        }

        val businessParam = repository.getConfigByKey("BUSINESS_MODE") ?: "TRUE"
        isBusinessMode.value = businessParam == "TRUE"

        val savedTutorial = repository.getConfigByKey("TUTORIAL_COMPLETED") ?: "FALSE"
        tutorialCompleted.value = savedTutorial == "TRUE"

        val savedTheme = repository.getConfigByKey("THEME_MODE") ?: "LIGHT"
        appTheme.value = savedTheme
    }

    fun changeTheme(theme: String) {
        appTheme.value = theme
        viewModelScope.launch {
            repository.saveConfig("THEME_MODE", theme)
        }
    }

    fun exportDatabaseToJson(): String {
        try {
            val root = org.json.JSONObject()
            
            // 1. Accounts
            val accountsArray = org.json.JSONArray()
            accounts.value.forEach {
                val obj = org.json.JSONObject()
                obj.put("id", it.id)
                obj.put("name", it.name)
                obj.put("type", it.type)
                obj.put("initialBalance", it.initialBalance)
                accountsArray.put(obj)
            }
            root.put("accounts", accountsArray)

            // 2. Transactions
            val transactionsArray = org.json.JSONArray()
            transactions.value.forEach {
                val obj = org.json.JSONObject()
                obj.put("id", it.id)
                obj.put("type", it.type)
                obj.put("amount", it.amount)
                obj.put("category", it.category)
                obj.put("subcategory", it.subcategory)
                obj.put("accountId", it.accountId)
                obj.put("date", it.date)
                obj.put("notes", it.notes)
                obj.put("isRecurring", it.isRecurring)
                obj.put("recurringPeriod", it.recurringPeriod)
                obj.put("isVoice", it.isVoice)
                transactionsArray.put(obj)
            }
            root.put("transactions", transactionsArray)

            // 3. Contacts
            val contactsArray = org.json.JSONArray()
            contacts.value.forEach {
                val obj = org.json.JSONObject()
                obj.put("id", it.id)
                obj.put("name", it.name)
                obj.put("phone", it.phone)
                obj.put("notes", it.notes)
                obj.put("balance", it.balance)
                obj.put("dateCreated", it.dateCreated)
                obj.put("creditLimit", it.creditLimit)
                contactsArray.put(obj)
            }
            root.put("credit_contacts", contactsArray)

            // 4. Credit Transactions
            val creditTxArray = org.json.JSONArray()
            creditTransactions.value.forEach {
                val obj = org.json.JSONObject()
                obj.put("id", it.id)
                obj.put("contactId", it.contactId)
                obj.put("type", it.type)
                obj.put("amount", it.amount)
                obj.put("date", it.date)
                if (it.dueDate != null) obj.put("dueDate", it.dueDate)
                obj.put("notes", it.notes)
                obj.put("isSettled", it.isSettled)
                obj.put("isVoice", it.isVoice)
                creditTxArray.put(obj)
            }
            root.put("credit_transactions", creditTxArray)

            // 5. Savings Goals
            val savingsArray = org.json.JSONArray()
            savingsGoals.value.forEach {
                val obj = org.json.JSONObject()
                obj.put("id", it.id)
                obj.put("name", it.name)
                obj.put("targetAmount", it.targetAmount)
                obj.put("currentAmount", it.currentAmount)
                obj.put("targetDate", it.targetDate)
                obj.put("notes", it.notes)
                savingsArray.put(obj)
            }
            root.put("savings_goals", savingsArray)

            // 6. Budgets
            val budgetsArray = org.json.JSONArray()
            budgets.value.forEach {
                val obj = org.json.JSONObject()
                obj.put("id", it.id)
                obj.put("category", it.category)
                obj.put("limitAmount", it.limitAmount)
                obj.put("monthYear", it.monthYear)
                budgetsArray.put(obj)
            }
            root.put("budgets", budgetsArray)

            return root.toString(2)
        } catch (e: Exception) {
            e.printStackTrace()
            return ""
        }
    }

    suspend fun importDatabaseFromJson(jsonString: String): Boolean {
        try {
            val root = org.json.JSONObject(jsonString)
            
            val accountsList = mutableListOf<Account>()
            if (root.has("accounts")) {
                val array = root.getJSONArray("accounts")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    accountsList.add(Account(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        type = obj.getString("type"),
                        initialBalance = obj.optDouble("initialBalance", 0.0)
                    ))
                }
            }

            val transactionsList = mutableListOf<Transaction>()
            if (root.has("transactions")) {
                val array = root.getJSONArray("transactions")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    transactionsList.add(Transaction(
                        id = obj.optLong("id", 0),
                        type = obj.getString("type"),
                        amount = obj.getDouble("amount"),
                        category = obj.getString("category"),
                        subcategory = obj.optString("subcategory", ""),
                        accountId = obj.getString("accountId"),
                        date = obj.getLong("date"),
                        notes = obj.optString("notes", ""),
                        isRecurring = obj.optBoolean("isRecurring", false),
                        recurringPeriod = obj.optString("recurringPeriod", "NONE"),
                        isVoice = obj.optBoolean("isVoice", false)
                    ))
                }
            }

            val contactsList = mutableListOf<CreditContact>()
            if (root.has("credit_contacts")) {
                val array = root.getJSONArray("credit_contacts")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    contactsList.add(CreditContact(
                        id = obj.optLong("id", 0),
                        name = obj.getString("name"),
                        phone = obj.optString("phone", ""),
                        notes = obj.optString("notes", ""),
                        balance = obj.optDouble("balance", 0.0),
                        dateCreated = obj.optLong("dateCreated", System.currentTimeMillis()),
                        creditLimit = obj.optDouble("creditLimit", 0.0)
                    ))
                }
            }

            val creditTxList = mutableListOf<CreditTransaction>()
            if (root.has("credit_transactions")) {
                val array = root.getJSONArray("credit_transactions")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    creditTxList.add(CreditTransaction(
                        id = obj.optLong("id", 0),
                        contactId = obj.getLong("contactId"),
                        type = obj.getString("type"),
                        amount = obj.getDouble("amount"),
                        date = obj.getLong("date"),
                        dueDate = if (obj.has("dueDate")) obj.getLong("dueDate") else null,
                        notes = obj.optString("notes", ""),
                        isSettled = obj.optBoolean("isSettled", false),
                        isVoice = obj.optBoolean("isVoice", false)
                    ))
                }
            }

            val savingsList = mutableListOf<SavingsGoal>()
            if (root.has("savings_goals")) {
                val array = root.getJSONArray("savings_goals")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    savingsList.add(SavingsGoal(
                        id = obj.optLong("id", 0),
                        name = obj.getString("name"),
                        targetAmount = obj.getDouble("targetAmount"),
                        currentAmount = obj.optDouble("currentAmount", 0.0),
                        targetDate = obj.getLong("targetDate"),
                        notes = obj.optString("notes", "")
                    ))
                }
            }

            val budgetsList = mutableListOf<Budget>()
            if (root.has("budgets")) {
                val array = root.getJSONArray("budgets")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    budgetsList.add(Budget(
                        id = obj.optLong("id", 0),
                        category = obj.getString("category"),
                        limitAmount = obj.getDouble("limitAmount"),
                        monthYear = obj.getString("monthYear")
                    ))
                }
            }

            repository.restoreDatabase(
                accountsList,
                transactionsList,
                contactsList,
                creditTxList,
                savingsList,
                budgetsList
            )
            return true
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    fun completeTutorial() {
        tutorialCompleted.value = true
        viewModelScope.launch {
            repository.saveConfig("TUTORIAL_COMPLETED", "TRUE")
        }
    }

    fun resetTutorial() {
        tutorialCompleted.value = false
        viewModelScope.launch {
            repository.saveConfig("TUTORIAL_COMPLETED", "FALSE")
        }
    }

    fun changeLanguage(lang: String) {
        appLanguage.value = lang
        viewModelScope.launch {
            repository.saveConfig("LANGUAGE", lang)
        }
    }

    fun setPinCode(pin: String?) {
        pinSetupState.value = pin
        if (pin.isNullOrBlank()) {
            isAppLockedNow.value = false
        }
        viewModelScope.launch {
            repository.saveConfig("PIN_CODE", pin ?: "")
        }
    }

    fun unlockApp(enteredPin: String): Boolean {
        val saved = pinSetupState.value
        return if (saved == enteredPin) {
            isAppLockedNow.value = false
            true
        } else {
            false
        }
    }

    fun toggleBusinessMode() {
        val newVal = !isBusinessMode.value
        isBusinessMode.value = newVal
        viewModelScope.launch {
            repository.saveConfig("BUSINESS_MODE", if (newVal) "TRUE" else "FALSE")
        }
    }

    // Core Business operations
    fun addAccount(name: String, type: String, balance: Double) {
        viewModelScope.launch {
            repository.insertAccount(Account(
                id = name.uppercase().replace(" ", "_"),
                name = name,
                type = type,
                initialBalance = balance
            ))
        }
    }

    fun addTransaction(type: String, amount: Double, category: String, subcategory: String, accountId: String, notes: String, isRec: Boolean = false, recPeriod: String = "NONE", isVoice: Boolean = false) {
        viewModelScope.launch {
            repository.insertTransaction(Transaction(
                type = type,
                amount = amount,
                category = category,
                subcategory = subcategory,
                accountId = accountId,
                date = System.currentTimeMillis(),
                notes = notes,
                isRecurring = isRec,
                recurringPeriod = recPeriod,
                isVoice = isVoice
            ))
        }
    }

    fun deleteTransaction(tx: Transaction) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
        }
    }

    fun addContact(name: String, phone: String, notes: String = "", creditLimit: Double = 0.0) {
        viewModelScope.launch {
            repository.insertContact(CreditContact(
                name = name,
                phone = phone,
                notes = notes,
                balance = 0.0,
                creditLimit = creditLimit
            ))
        }
    }

    fun updateContactLimit(contactId: Long, limit: Double) {
        viewModelScope.launch {
            val contact = repository.getContactById(contactId)
            if (contact != null) {
                repository.updateContact(contact.copy(creditLimit = limit))
            }
        }
    }

    fun deleteVoiceLogItem(item: VoiceLogItem) {
        viewModelScope.launch {
            if (item.isCredit) {
                repository.deleteCreditTransaction(item.originalObject as CreditTransaction)
            } else {
                repository.deleteTransaction(item.originalObject as Transaction)
            }
        }
    }

    fun updateVoiceLogItem(
        item: VoiceLogItem,
        newAmount: Double,
        newType: String,
        newCategoryOrContact: String,
        newNotes: String
    ) {
        viewModelScope.launch {
            if (item.isCredit) {
                val old = item.originalObject as CreditTransaction
                val contactList = contacts.value
                val cleanName = if (newCategoryOrContact.isBlank()) "WalkIn Client" else newCategoryOrContact.trim()
                val existing = contactList.find { it.name.trim().equals(cleanName, ignoreCase = true) }
                val targetContactId = if (existing != null) {
                    existing.id
                } else {
                    repository.insertContact(CreditContact(
                        name = cleanName,
                        phone = "",
                        notes = "Created via Voice Edit",
                        balance = 0.0
                    ))
                }
                repository.deleteCreditTransaction(old)
                repository.insertCreditTransaction(CreditTransaction(
                    id = old.id,
                    contactId = targetContactId,
                    type = newType,
                    amount = newAmount,
                    date = old.date,
                    dueDate = old.dueDate,
                    isSettled = old.isSettled,
                    isVoice = true
                ))
            } else {
                val old = item.originalObject as Transaction
                repository.deleteTransaction(old)
                repository.insertTransaction(Transaction(
                    id = old.id,
                    type = newType,
                    amount = newAmount,
                    category = newCategoryOrContact,
                    subcategory = old.subcategory,
                    accountId = old.accountId,
                    date = old.date,
                    notes = newNotes,
                    isRecurring = old.isRecurring,
                    recurringPeriod = old.recurringPeriod,
                    isVoice = true
                ))
            }
        }
    }

    fun reconcileAndArchiveOldTransactions(onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val cutoff = System.currentTimeMillis() - 31536000000L
            val oldTxs = transactions.value.filter { it.date < cutoff }
            if (oldTxs.isEmpty()) {
                onDone(0)
                return@launch
            }

            val groupedByAccount = oldTxs.groupBy { it.accountId }
            groupedByAccount.forEach { (accountId, txList) ->
                val account = repository.allAccounts.firstOrNull()?.find { it.id == accountId }
                if (account != null) {
                    val sumOfExpenses = txList.filter { it.type == "EXPENSE" }.sumOf { it.amount }
                    val sumOfIncomes = txList.filter { it.type == "INCOME" }.sumOf { it.amount }
                    val balanceDiff = sumOfExpenses - sumOfIncomes
                    val updatedAccount = account.copy(initialBalance = account.initialBalance + balanceDiff)
                    repository.updateAccount(updatedAccount)
                }
            }

            try {
                val archiveArray = org.json.JSONArray()
                oldTxs.forEach {
                    val obj = org.json.JSONObject()
                    obj.put("id", it.id)
                    obj.put("type", it.type)
                    obj.put("amount", it.amount)
                    obj.put("category", it.category)
                    obj.put("subcategory", it.subcategory)
                    obj.put("accountId", it.accountId)
                    obj.put("date", it.date)
                    obj.put("notes", it.notes)
                    archiveArray.put(obj)
                }
                
                val previousArchives = repository.getConfigByKey("ARCHIVED_TXS") ?: "[]"
                val previousArray = org.json.JSONArray(previousArchives)
                for (i in 0 until archiveArray.length()) {
                    previousArray.put(archiveArray.get(i))
                }
                repository.saveConfig("ARCHIVED_TXS", previousArray.toString())
            } catch (e: Exception) {
                e.printStackTrace()
            }

            oldTxs.forEach { repository.deleteTransaction(it) }
            onDone(oldTxs.size)
        }
    }

    fun addCreditTransaction(contactId: Long, type: String, amount: Double, notes: String, dueDate: Long?) {
        viewModelScope.launch {
            repository.insertCreditTransaction(CreditTransaction(
                contactId = contactId,
                type = type,
                amount = amount,
                notes = notes,
                date = System.currentTimeMillis(),
                dueDate = dueDate,
                isSettled = false
            ))
        }
    }

    fun addVoiceCreditTransaction(contactName: String, type: String, amount: Double, notes: String, dueDate: Long? = null) {
        viewModelScope.launch {
            val contactList = contacts.value
            val cleanName = if (contactName.isBlank()) "WalkIn Client" else contactName.trim()
            val existing = contactList.find { it.name.trim().equals(cleanName, ignoreCase = true) }
            val targetContactId = if (existing != null) {
                existing.id
            } else {
                repository.insertContact(CreditContact(
                    name = cleanName,
                    phone = "",
                    notes = "Created via AI Voice Input",
                    balance = 0.0
                ))
            }
            repository.insertCreditTransaction(CreditTransaction(
                contactId = targetContactId,
                type = type,
                amount = amount,
                notes = notes,
                date = System.currentTimeMillis(),
                dueDate = dueDate,
                isSettled = false,
                isVoice = true
            ))
        }
    }

    fun getTransactionsForContact(contactId: Long): Flow<List<CreditTransaction>> {
        return repository.getTransactionsForContact(contactId)
    }

    fun deleteCreditTransaction(ct: CreditTransaction) {
        viewModelScope.launch {
            repository.deleteCreditTransaction(ct)
        }
    }

    fun settleCredit(contact: CreditContact) {
        viewModelScope.launch {
            val amt = contact.balance
            if (amt == 0.0) return@launch

            val type = if (amt > 0) "REPAYMENT_RECEIVED" else "REPAYMENT_PAID"
            val absAmt = Math.abs(amt)

            repository.insertCreditTransaction(CreditTransaction(
                contactId = contact.id,
                type = type,
                amount = absAmt,
                notes = "Settled Account (पूर्ण भुगतान)",
                date = System.currentTimeMillis(),
                isSettled = true
            ))
        }
    }

    fun addSavingsGoal(name: String, target: Double, targetDate: Long, notes: String) {
        viewModelScope.launch {
            repository.insertSavingsGoal(SavingsGoal(
                name = name,
                targetAmount = target,
                currentAmount = 0.0,
                targetDate = targetDate,
                notes = notes
            ))
        }
    }

    fun depositToSavings(goal: SavingsGoal, amount: Double) {
        viewModelScope.launch {
            repository.insertSavingsGoal(goal.copy(currentAmount = goal.currentAmount + amount))
        }
    }

    fun addBudget(category: String, limit: Double, monthYear: String) {
        viewModelScope.launch {
            repository.insertBudget(Budget(
                category = category,
                limitAmount = limit,
                monthYear = monthYear
            ))
        }
    }

    fun deleteBudget(budget: Budget) {
        viewModelScope.launch {
            repository.deleteBudget(budget)
        }
    }

    fun deleteContactAndData(contact: CreditContact, txs: List<CreditTransaction>) {
        viewModelScope.launch {
            // Delete credit transactions
            txs.forEach { repository.deleteCreditTransaction(it) }
            repository.deleteContact(contact)
            selectedContactId.value = null
        }
    }

    // Financial Analysis helpers
    fun getFinancialHealthScore(
        transactions: List<Transaction>,
        budgets: List<Budget>
    ): Double {
        // Base health starts at 100
        var score = 85.0
        val monthTxs = transactions.filter {
            val diff = System.currentTimeMillis() - it.date
            diff <= 30L * 24 * 60 * 60 * 1000
        }
        val income = monthTxs.filter { it.type == "INCOME" }.sumOf { it.amount }
        val expense = monthTxs.filter { it.type == "EXPENSE" }.sumOf { it.amount }

        if (income > 0) {
            val ratio = expense / income
            if (ratio > 0.8) score -= 15
            else if (ratio < 0.5) score += 10
        } else if (expense > 0) {
            score -= 20
        }

        // Budget infractions
        budgets.forEach { b ->
            val spentCat = monthTxs.filter { it.type == "EXPENSE" && it.category == b.category }.sumOf { it.amount }
            if (spentCat > b.limitAmount) {
                score -= 5
            }
        }
        return score.coerceIn(10.0, 100.0)
    }

    // Hindi-English Dictionary Translations
    fun translate(en: String): String {
        val l = appLanguage.value
        if (l == "EN") return en
        return hindiDictionary[en] ?: en
    }

    private val hindiDictionary = mapOf(
        "Dashboard" to "डैशबोर्ड",
        "Transactions" to "लेन-देन",
        "Credit (Udhari)" to "उधारी खाता",
        "Budgets" to "बजट योजना",
        "Savings Goals" to "बचत लक्ष्य",
        "Settings" to "सेटिंग्स",
        "LedgerPro Offline" to "लेजरप्रो ऑफलाइन",
        "Income" to "आय (कमाई)",
        "Expense" to "खर्च",
        "Net Balance" to "कुल शुद्ध राशि",
        "Profit & Loss" to "लाभ और हानि",
        "Total Income" to "कुल आय",
        "Total Expenses" to "कुल खर्चे",
        "Business Mode" to "व्यापारिक मोड",
        "Personal Mode" to "व्यक्तिगत मोड",
        "Cash Flow" to "नकद प्रवाह",
        "Owes You" to "उन्हें देना है",
        "You Owe" to "हमें चुकाना है",
        "Accounts" to "खाते / माध्यम",
        "Add Transaction" to "लेन-देन जोड़ें",
        "AI Voice Assistant" to "एआई आवाज़ सहायक (बोलकर लिखें)",
        "AI Voice" to "बोलकर एंट्री",
        "Manual Entry" to "मैनुअल एंट्री",
        "AI Voice Input" to "एआई वॉइस इनपुट",
        "Add Udhari Customer" to "नया उधारी ग्राहक जोड़ें",
        "Savings Goals Tracker" to "बचत लक्ष्य ट्रैकर",
        "Manage Budgets" to "बजट प्रबंधित करें",
        "PIN protection enabled" to "पिन सुरक्षा सक्रिय है",
        "PIN protection disabled" to "पिन सुरक्षा निष्क्रिय है",
        "Enter PIN" to "पिन दर्ज करें",
        "Set PIN" to "पिन सेट करें",
        "Remove PIN" to "पिन हटाएं",
        "Select Language" to "भाषा चुनें",
        "Hindi" to "हिन्दी",
        "English" to "अंग्रेजी",
        "Recent Transactions" to "हाल के लेन-देन",
        "Borrowed" to "उधार लिया",
        "Lent" to "उधार दिया",
        "Search Transactions" to "लेन-देन खोजें",
        "Financial Health Score" to "वित्तीय स्वास्थ्य स्कोर",
        "Over Budget Alert!" to "बजट से अधिक चेतावनी!",
        "Category" to "श्रेणी",
        "Amount" to "राशि",
        "Notes" to "टिप्पणी / विवरण",
        "Date" to "तारीख",
        "Account" to "खाता / माध्यम",
        "Save" to "सुरक्षित करें",
        "Cancel" to "रद्द करें",
        "Add Goal" to "नया लक्ष्य जोड़ें",
        "Active Savings Goals" to "सक्रिय बचत लक्ष्य",
        "Add Budget Limit" to "बजट सीमा जोड़ें",
        "Weekly" to "साप्ताहिक",
        "Monthly" to "मासिक",
        "Yearly" to "वार्षिक",
        "Daily" to "दैनिक",
        "All Period" to "सभी समय",
        "Due Date" to "भुगतान तिथि",
        "Reminders" to "स्मरण पत्र",
        "Statement" to "खाता बही (स्टेटमेंट)",
        "Share Statement" to "स्टेटमेंट साझा करें",
        "Excel/CSV" to "एक्सेल/सीएसवी",
        "Settle Account" to "पूर्ण भुगतान करें",
        "Contact View" to "संपर्क बही",
        "Udhari Ledger Log" to "उधारी खाता लॉग",
        "No recent logs" to "कोई हालिया लॉग नहीं है",
        "Add Lending Log" to "उधारी एंट्री लिखें",
        "Select Category" to "श्रेणी चुनें",
        "Food" to "भोजन / खाना",
        "Groceries" to "राशन / किराना",
        "Salary" to "वेतन / पगार",
        "Rent" to "किराया / भाड़ा",
        "Utilities" to "बिजली / पानी",
        "Investments" to "निवेश",
        "Sale" to "बिक्री / व्यापार",
        "Transport" to "यातायात / पेट्रोल",
        "Farming" to "खेती / बीज",
        "Household" to "घर खर्च",
        "Other" to "अन्य खर्च",
        "Budgets Summary" to "बजट सारांश",
        "Total Budget" to "कुल बजट सीमा",
        "Spent from Budget" to "बजट खर्चे",
        "All systems safe!" to "सभी खर्चे नियंत्रण में हैं!",
        "Category Nearing Limit!" to "बजट सीमा के समीप!",
        "Nearing Budget Limit!" to "बजट सीमा के निकट!",
        "Nearing limit" to "सीमा के पास",
        "Over budget" to "बजट सीमा के बाहर",
        "Safe" to "सुरक्षित",
        "Reset Filters" to "फ़िल्टर साफ़ करें",
        "Filter by Date Range" to "तारीख सीमा चुनें",
        "Start Date" to "आरम्भ तिथि",
        "End Date" to "समाप्ति तिथि",
        "Min Amount" to "न्यूनतम राशि",
        "Max Amount" to "अधिकतम राशि",
        "Subcategory" to "उप-श्रेणी",
        "Advanced Filters" to "उन्नत फ़िल्टर",
        "Under Budget Categories" to "बजट क्षेत्र के अंतर्गत",
        "Skip Guide" to "गाइड छोड़ें",
        "Welcome to LedgerPro" to "लेजरप्रो में स्वागत है",
        "100% Offline Financial Ledger" to "100% ऑफलाइन व्यक्तिगत वित्तीय लेज़र",
        "Double-Entry Bookkeeping" to "डबल-एंट्री बहीखाता",
        "Track Cash, Banks & UPI Wallets" to "नकद, बैंक और यूपीआई खाते",
        "AI Voice Entry Assistant" to "एआई आवाज़ सहायक",
        "Dual English, Hindi, Hinglish Voice Parsing" to "अंग्रेज़ी, हिंदी, हिंग्लिश वॉइस पार्सिंग",
        "Udhari (Credit Book) khata" to "उधारी खाता (क्रेडिट बुक)",
        "Lent & Borrowed Ledger Records" to "उधार दिया/लिया रिकॉर्ड",
        "Budgets & Savings Goals" to "बजट और बचत लक्ष्य",
        "Financial Boundary Alerters" to "वित्तीय सीमा व अलर्ट",
        "Safety Lock & Data Export" to "सुरक्षा लॉक और डेटा एक्सपोर्ट",
        "Complete Control Over Your Ledger" to "डेटा पर आपका पूरा नियंत्रण",
        "Pro Tip:" to "काम की बात:",
        "Next" to "अगला",
        "Back" to "पीछे",
        "Got It!" to "समझ गए!",
        "LedgerPro Guide" to "लेजरप्रो गाइड",
        "Replay Onboarding Guide" to "गाइड फिर से देखें",
        "Replay the step-by-step onboarding tutorial to learn all core and smart accounting features." to "बहीखाते के सभी स्मार्ट और मुख्य फीचर्स सीखने के लिए चरण-दर-चरण ट्यूटोरियल फिर से शुरू करें।",
        "App Appearance Theme" to "एप्लिकेशन थीम (रंग-रूप)",
        "Switch themes to optimize visibility under low-light office or home environments." to "कम रोशनी वाले कार्यालय या घरेलू वातावरण में थीम बदलें।",
        "Light" to "लाइट मोड",
        "Dark" to "डार्क मोड",
        "High-Contrast" to "हाई-कॉन्ट्रैस्ट मोड",
        "Backup & Restore Offline" to "ऑफ़ライン बैकअप व रीस्टोर",
        "Instantly export your complete ledger data to a secure local JSON file, or restore existing transactions with a single click at any time." to "सुरक्षित JSON फ़ाइल में अपना पूरा बहीखाता डेटा निर्यात करें, या रीस्टोर करें।",
        "Export JSON" to "JSON निर्यात करें",
        "Restore JSON" to "JSON रीस्टोर करें",
        "Overview" to "संक्षिप्त विवरण",
        "Visual Analytics" to "ग्राफ और विश्लेषण",
        "Income vs Expenses" to "कमाई बनाम खर्च",
        "Spending Breakdown by Category" to "श्रेणी के आधार पर खर्च",
        "LedgerPro Smart Financial Analysis" to "लेज़रप्रो स्मार्ट वित्तीय विश्लेषण",
        "Total" to "कुल योग"
    )
}

data class VoiceLogItem(
    val id: Long,
    val isCredit: Boolean,
    val amount: Double,
    val type: String,
    val date: Long,
    val notes: String,
    val categoryOrContact: String,
    val details: String,
    val originalObject: Any
)
