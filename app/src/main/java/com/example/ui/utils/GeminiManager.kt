package com.example.ui.utils

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object GeminiManager {
    private const val TAG = "GeminiManager"
    
    // Configured with high timeouts for robust API requests
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val mediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun parseTransactionWithVoice(context: Context, text: String): ParsedTransaction? = withContext(Dispatchers.IO) {
        val todayStr = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(Date())
        
        val systemPrompt = """
            You are a highly reliable mobile finance parsing engine for the "LedgerPro Offline" accounting app.
            Parse the user's natural language input (which could be in Hindi, English, Hinglish, or mixed regional languages) into a structured JSON representation of a ledger entry.
            
            Current Date & Day: $todayStr
            
            Transaction Types:
            - "INCOME": General earnings, salary, sales, pugar, profit, interest, cash back.
            - "EXPENSE": Any personal or business payment made, food, gasoline, shopping, bill payments.
            - "LENT": Giving credit or cash/loan to a person/customer (दिया). They now owe us money.
            - "BORROWED": Taking credit or cash/loan from a person/distributor (लिया). We now owe them money.
            - "REPAYMENT_RECEIVED": Someone returning money they borrowed from us (मिला).
            - "REPAYMENT_PAID": Us returning money we previously borrowed from someone else (वापस चुकाया).

            Standard Categories:
            "Food", "Groceries", "Salary", "Rent", "Utilities", "Investments", "Sale", "Transport", "Farming", "Household", "Other"
            
            Guidelines:
            1. Correctly identify the numeric "amount". If no numeric amount is stated directly, write 0.
            2. Match to the closest standard category. If lending/udhari or unclear, use "Other".
            3. Generate a crisp, clear transaction "notes" field (e.g. "Tea and samosa with friends" or "Paid electricity bill"). In English or clean Roman readable text.
            4. If the type is "LENT", "BORROWED", "REPAYMENT_RECEIVED", or "REPAYMENT_PAID", ALWAYS extract the contact name into the "contactName" field (e.g. "Ramesh", "John"). If no name is mentioned, omit or default to "WalkIn Client".
            5. Map the payment account of the transaction. Default to "CASH" (or "BANK" if digital terms like 'gpay', 'paytm', 'card', 'bank', 'phonepe' are found).
            
            You MUST output ONLY a valid RAW JSON object matching this schema. Avoid any extra writing, introductory sentences, code-blocks or markdown wrapping. 

            Schema format:
            {
              "type": "EXPENSE" | "INCOME" | "LENT" | "BORROWED" | "REPAYMENT_RECEIVED" | "REPAYMENT_PAID",
              "amount": 0.0,
              "category": "Food" | "Groceries" | "Salary" | "Rent" | "Utilities" | "Investments" | "Sale" | "Transport" | "Farming" | "Household" | "Other",
              "notes": "Brief details",
              "contactName": "Name or empty string",
              "account": "CASH" | "BANK"
            }
        """.trimIndent()

        // We try calling the active API key. If we get a quota/request error, we rotate and retry up to 5 times!
        var attempts = 0
        val maxAttempts = 5
        var currentKey = GeminiKeyRotator.getActiveKey(context)

        while (attempts < maxAttempts) {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$currentKey"
            
            val requestBodyJson = JSONObject().apply {
                val contentsArray = JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply { put("text", "User entered transcribed voice text: \"$text\"") })
                        })
                    })
                }
                put("contents", contentsArray)
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", systemPrompt) })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    // Force JSON response if supported
                    put("responseMimeType", "application/json")
                    put("temperature", 0.1)
                })
            }

            val request = Request.Builder()
                .url(url)
                .post(requestBodyJson.toString().toRequestBody(mediaType))
                .header("Content-Type", "application/json")
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    val code = response.code
                    val bodyStr = response.body?.string() ?: ""

                    if (code == 200) {
                        // Success! Let's parse
                        val jsonResponse = JSONObject(bodyStr)
                        val textResult = jsonResponse.getJSONArray("candidates")
                            .getJSONObject(0)
                            .getJSONObject("content")
                            .getJSONArray("parts")
                            .getJSONObject(0)
                            .getString("text")

                        val parsed = parseJsonToTransaction(textResult)
                        if (parsed != null) {
                            return@withContext parsed
                        }
                    } else if (code == 429 || code == 403 || code == 400 && bodyStr.contains("API_KEY_INVALID")) {
                        Log.e(TAG, "API call failed with response code $code. Key might be exhausted: ${currentKey.take(5)}...")
                        currentKey = GeminiKeyRotator.rotateKey(context)
                    } else {
                        Log.e(TAG, "Unspecified error code: $code. Response: $bodyStr")
                        currentKey = GeminiKeyRotator.rotateKey(context)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Exception during call: ${e.message}", e)
                currentKey = GeminiKeyRotator.rotateKey(context)
            }

            attempts++
        }

        return@withContext null
    }

    private fun parseJsonToTransaction(rawText: String): ParsedTransaction? {
        try {
            // Clean markdown blocks if any
            var jsonStr = rawText.trim()
            if (jsonStr.startsWith("```json")) {
                jsonStr = jsonStr.substringAfter("```json")
            }
            if (jsonStr.endsWith("```")) {
                jsonStr = jsonStr.substringBeforeLast("```")
            }
            jsonStr = jsonStr.trim()

            val obj = JSONObject(jsonStr)
            return ParsedTransaction(
                type = obj.optString("type", "EXPENSE"),
                amount = obj.optDouble("amount", 0.0),
                category = obj.optString("category", "Other"),
                notes = obj.optString("notes", ""),
                contactName = obj.optString("contactName", ""),
                account = obj.optString("account", "CASH")
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed parsing JSON output: $rawText", e)
            return null
        }
    }
}

data class ParsedTransaction(
    val type: String, // INCOME, EXPENSE, LENT, BORROWED, REPAYMENT_RECEIVED, REPAYMENT_PAID
    val amount: Double,
    val category: String,
    val notes: String,
    val contactName: String = "",
    val account: String = "CASH" // CASH or BANK
)
