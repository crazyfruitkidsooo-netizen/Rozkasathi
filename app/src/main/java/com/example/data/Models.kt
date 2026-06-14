package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class Account(
    @PrimaryKey val id: String, // e.g. "CASH", "BANK", "WALLET", "UPI"
    val name: String,
    val type: String, // "CASH", "BANK", "WALLET", "UPI"
    val initialBalance: Double = 0.0
)

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // "INCOME", "EXPENSE"
    val amount: Double,
    val category: String,
    val subcategory: String = "",
    val accountId: String, // foreign key reference to Account
    val date: Long, // timestamp
    val notes: String = "",
    val isRecurring: Boolean = false,
    val recurringPeriod: String = "NONE", // "NONE", "DAILY", "WEEKLY", "MONTHLY"
    val isVoice: Boolean = false
)

@Entity(tableName = "credit_contacts")
data class CreditContact(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val notes: String = "",
    val balance: Double = 0.0, // positive means they owe us (Lent), negative means we owe them (Borrowed)
    val dateCreated: Long = System.currentTimeMillis(),
    val creditLimit: Double = 0.0
)

@Entity(tableName = "credit_transactions")
data class CreditTransaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactId: Long, // foreign key reference to CreditContact
    val type: String, // "LENT", "BORROWED", "REPAYMENT_RECEIVED", "REPAYMENT_PAID"
    val amount: Double,
    val date: Long,
    val dueDate: Long? = null,
    val notes: String = "",
    val isSettled: Boolean = false,
    val isVoice: Boolean = false
)

@Entity(tableName = "savings_goals")
data class SavingsGoal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetAmount: Double,
    val currentAmount: Double = 0.0,
    val targetDate: Long,
    val notes: String = ""
)

@Entity(tableName = "budgets")
data class Budget(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val limitAmount: Double,
    val monthYear: String // format: "MM-YYYY", e.g. "06-2026"
)

@Entity(tableName = "app_configs")
data class AppConfig(
    @PrimaryKey val configKey: String, // e.g. "PIN_CODE", "LANGUAGE", "DARK_MODE"
    val configValue: String
)
