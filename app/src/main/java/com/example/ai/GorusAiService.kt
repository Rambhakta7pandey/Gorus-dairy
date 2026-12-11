package com.example.ai

import android.util.Log
import com.example.model.AppLanguage
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiLedgerDraft(
    val type: String, // INCOME or EXPENSE
    val category: String,
    val title: String,
    val amount: Double,
    val notes: String = ""
)

data class AiActionDraft(
    val actionType: String, // LOG_DELIVERY, ADD_CUSTOMER, RECORD_PAYMENT, ADD_TRANSACTION, ADD_PERSONAL_TRANSACTION, ADD_PRODUCT
    val customerName: String = "",
    val phone: String = "",
    val shift: String = "MORNING",
    val milkType: String = "COW",
    val quantityLitres: Double = 0.0,
    val ratePerLitre: Double = 0.0,
    val amount: Double = 0.0,
    val title: String = "",
    val category: String = "OTHER_EXPENSE",
    val financeType: String = "EXPENSE",
    val method: String = "CASH",
    val notes: String = ""
)

data class AiAssistantResponse(
    val replyText: String,
    val actions: List<AiActionDraft>
)

object GorusAiService {
    private const val TAG = "GorusAiService"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_SERVER_PHRASES = listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded"
    )

    private val ledgerSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Short friendly confirmation in user language"),
            "entries" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "type" to Schema.enumeration(listOf("INCOME", "EXPENSE")),
                        "category" to Schema.string(description = "Exact allowed category enum"),
                        "title" to Schema.string(description = "Concise readable title"),
                        "amount" to Schema.double(description = "Numeric amount in NPR"),
                        "notes" to Schema.string(description = "Optional extra note")
                    ),
                    optionalProperties = listOf("notes")
                )
            )
        )
    )

    private val commandSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(description = "Friendly, brief response in Nepali or English matching user language"),
            "actions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "actionType" to Schema.enumeration(
                            listOf(
                                "LOG_DELIVERY",
                                "ADD_CUSTOMER",
                                "RECORD_PAYMENT",
                                "ADD_TRANSACTION",
                                "ADD_PERSONAL_TRANSACTION",
                                "NONE"
                            )
                        ),
                        "customerName" to Schema.string(),
                        "phone" to Schema.string(),
                        "shift" to Schema.enumeration(listOf("MORNING", "EVENING")),
                        "milkType" to Schema.enumeration(listOf("COW", "BUFFALO", "PURE", "MIXED")),
                        "quantityLitres" to Schema.double(),
                        "ratePerLitre" to Schema.double(),
                        "amount" to Schema.double(),
                        "title" to Schema.string(),
                        "category" to Schema.string(),
                        "financeType" to Schema.enumeration(listOf("INCOME", "EXPENSE")),
                        "method" to Schema.enumeration(listOf("CASH", "BANK_TRANSFER", "ESEWA", "KHALTI", "OTHER")),
                        "notes" to Schema.string()
                    ),
                    optionalProperties = listOf(
                        "customerName", "phone", "shift", "milkType", "quantityLitres",
                        "ratePerLitre", "amount", "title", "category", "financeType", "method", "notes"
                    )
                )
            )
        )
    )

    private val fieldAssistSchema = Schema.obj(
        properties = mapOf(
            "cleanedText" to Schema.string(description = "Clean formatted field value extracted from spoken or rough input"),
            "suggestedNumber" to Schema.double(description = "Numeric value if input contains a rate/price/quantity, otherwise 0")
        ),
        optionalProperties = listOf("suggestedNumber")
    )

    private fun ledgerConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = ledgerSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun commandConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = commandSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun fieldConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = fieldAssistSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryLedgerModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = ledgerConfig(ThinkingLevel.LOW))
    }
    private val fallbackLedgerModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = ledgerConfig(ThinkingLevel.MINIMAL))
    }

    private val primaryCommandModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = commandConfig(ThinkingLevel.LOW))
    }
    private val fallbackCommandModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = commandConfig(ThinkingLevel.MINIMAL))
    }

    private val primaryFieldModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = fieldConfig(ThinkingLevel.MINIMAL))
    }
    private val fallbackFieldModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = fieldConfig(ThinkingLevel.LOW))
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun collectStream(model: GenerativeModel, prompt: String): String {
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val t = chunk.text
            if (!t.isNullOrEmpty()) sb.append(t)
        }
        return sb.toString()
    }

    suspend fun parseVoiceLedger(
        utterance: String,
        isPersonalScope: Boolean,
        language: AppLanguage
    ): Pair<String, List<AiLedgerDraft>> {
        val allowedCategories = if (isPersonalScope) {
            "INCOME: [SALARY, PERSONAL_SALES, LOAN_RECEIVED, GIFT, OTHER_INCOME]. " +
                "EXPENSE: [FOOD_TIFFIN, VEGETABLES, SCHOOL_FEES, CLOTHES_DRESS, GAS_ELECTRICITY, HEALTH_MEDICINE, TRANSPORTATION, PERSONAL_LOAN, OTHER_EXPENSE]."
        } else {
            "INCOME: [MILK_SALES, PRODUCT_SALES, CUSTOMER_PAYMENTS, LOAN_RECEIVED, OTHER_INCOME]. " +
                "EXPENSE: [MILK_PURCHASE, DANA_PITHO, GHAS, LOAN_REPAYMENT, TRANSPORTATION, SALARY, EQUIPMENT, OTHER_EXPENSE]."
        }

        val langHint = if (language == AppLanguage.NEPALI) "Respond summary in Nepali." else "Respond summary in concise English."
        val prompt = """
            You are Gorus Dairy & Household Finance Parser for Nepal.
            Extract EVERY income or expense item spoken by the user (English, Nepali, or Romanized Nepali like "dana pitho 2500, ghas 800, school fee 4000").
            Allowed categories strictly: $allowedCategories
            $langHint
            User input: "$utterance"
        """.trimIndent()

        val rawJson = runWithFallback(primaryLedgerModel, fallbackLedgerModel) { model ->
            collectStream(model, prompt)
        }
        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty response.")

        val obj = JSONObject(rawJson)
        val summary = obj.optString("summary", "")
        val arr = obj.optJSONArray("entries")
        val list = mutableListOf<AiLedgerDraft>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val amount = item.optDouble("amount", 0.0)
                val title = item.optString("title", "").trim()
                if (amount > 0 && title.isNotEmpty()) {
                    list.add(
                        AiLedgerDraft(
                            type = item.optString("type", "EXPENSE"),
                            category = item.optString("category", "OTHER_EXPENSE"),
                            title = title,
                            amount = amount,
                            notes = item.optString("notes", "")
                        )
                    )
                }
            }
        }
        return summary to list
    }

    suspend fun runAssistantCommand(
        utterance: String,
        role: UserRole,
        customerNames: List<String>,
        language: AppLanguage
    ): AiAssistantResponse {
        val langHint = if (language == AppLanguage.NEPALI) "Reply strictly in simple friendly Nepali." else "Reply in simple friendly English."
        val customersHint = customerNames.take(30).joinToString(", ")
        val prompt = """
            You are Gorus Dairy Farm Smart Assistant helping farmers, staff, and customers in Nepal (English, Nepali, or Romanized Nepali).
            User role: ${role.name}.
            Existing workspace customers: [$customersHint].
            Interpret the user's request and emit structured actions if they want to:
            - LOG_DELIVERY (e.g. "Sita ko 2 litre bihana gai ko dudh lekha" -> customerName, shift=MORNING/EVENING, milkType=COW/BUFFALO/PURE, quantityLitres)
            - ADD_CUSTOMER (name, phone, ratePerLitre)
            - RECORD_PAYMENT (customerName, amount, method)
            - ADD_TRANSACTION (farm business income/expense: title, amount, financeType, category in [MILK_SALES, PRODUCT_SALES, CUSTOMER_PAYMENTS, LOAN_RECEIVED, OTHER_INCOME, MILK_PURCHASE, DANA_PITHO, GHAS, LOAN_REPAYMENT, TRANSPORTATION, SALARY, EQUIPMENT, OTHER_EXPENSE])
            - ADD_PERSONAL_TRANSACTION (personal/family income/expense: title, amount, financeType, category in [SALARY, PERSONAL_SALES, LOAN_RECEIVED, GIFT, OTHER_INCOME, FOOD_TIFFIN, VEGETABLES, SCHOOL_FEES, CLOTHES_DRESS, GAS_ELECTRICITY, HEALTH_MEDICINE, TRANSPORTATION, PERSONAL_LOAN, OTHER_EXPENSE])
            - NONE (if just asking a question about dairy farming or app help).
            $langHint
            Input: "$utterance"
        """.trimIndent()

        val rawJson = runWithFallback(primaryCommandModel, fallbackCommandModel) { model ->
            collectStream(model, prompt)
        }
        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty response.")

        val obj = JSONObject(rawJson)
        val reply = obj.optString("reply", "")
        val arr = obj.optJSONArray("actions")
        val actions = mutableListOf<AiActionDraft>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val a = arr.optJSONObject(i) ?: continue
                val type = a.optString("actionType", "NONE")
                if (type != "NONE") {
                    actions.add(
                        AiActionDraft(
                            actionType = type,
                            customerName = a.optString("customerName", ""),
                            phone = a.optString("phone", ""),
                            shift = a.optString("shift", "MORNING"),
                            milkType = a.optString("milkType", "COW"),
                            quantityLitres = a.optDouble("quantityLitres", 0.0),
                            ratePerLitre = a.optDouble("ratePerLitre", 0.0),
                            amount = a.optDouble("amount", 0.0),
                            title = a.optString("title", ""),
                            category = a.optString("category", "OTHER_EXPENSE"),
                            financeType = a.optString("financeType", "EXPENSE"),
                            method = a.optString("method", "CASH"),
                            notes = a.optString("notes", "")
                        )
                    )
                }
            }
        }
        return AiAssistantResponse(replyText = reply, actions = actions)
    }

    suspend fun assistFormText(
        fieldHint: String,
        spokenText: String,
        language: AppLanguage
    ): Pair<String, Double> {
        val langHint = if (language == AppLanguage.NEPALI) "Use clean Nepali or English spelling appropriate for Nepal." else "Use clean capitalization and spelling."
        val prompt = """
            Clean and format spoken user dictation for a dairy farm form field.
            Field type: "$fieldHint".
            $langHint
            Spoken text: "$spokenText"
            If the user spoke a number/rate/price, put it in suggestedNumber as well.
        """.trimIndent()

        val rawJson = runWithFallback(primaryFieldModel, fallbackFieldModel) { model ->
            collectStream(model, prompt)
        }
        if (rawJson.isBlank()) return spokenText to 0.0
        val obj = JSONObject(rawJson)
        return obj.optString("cleanedText", spokenText).ifBlank { spokenText } to obj.optDouble("suggestedNumber", 0.0)
    }
}
