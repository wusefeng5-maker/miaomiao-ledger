package com.miaomiao.ledger.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class LedgerStore(context: Context) {
    private val prefs = context.getSharedPreferences("miaomiao_ledger", Context.MODE_PRIVATE)

    fun load(): LedgerState {
        val raw = prefs.getString(KEY_STATE, null) ?: return LedgerState()
        return runCatching {
            val root = JSONObject(raw)
            val categories = root.optJSONArray("categories").toCategories()
            LedgerState(
                entries = root.optJSONArray("entries").toEntries(),
                budget = root.optJSONObject("budget").toBudget(),
                pet = root.optJSONObject("pet").toPet(),
                categories = categories.ifEmpty { defaultCategories() },
                pendingPayments = root.optJSONArray("pendingPayments").toPendingPayments(),
            )
        }.getOrDefault(LedgerState())
    }

    fun save(state: LedgerState) {
        val root = JSONObject()
            .put("entries", state.entries.toJson())
            .put("budget", state.budget.toJson())
            .put("pet", state.pet.toJson())
            .put("categories", state.categories.toCategoryJson())
            .put("pendingPayments", state.pendingPayments.toPendingJson())
        prefs.edit().putString(KEY_STATE, root.toString()).apply()
    }

    fun addPendingPayment(payment: PendingPayment) {
        val current = load()
        val duplicate = current.pendingPayments.any { it.rawText == payment.rawText && it.amountCents == payment.amountCents } ||
            current.entries.any { it.note.contains(payment.rawText.take(24)) && it.amountCents == payment.amountCents }
        if (duplicate) return

        save(
            current.copy(
                pendingPayments = (listOf(payment) + current.pendingPayments).take(20),
            ),
        )
    }

    fun confirmPayment(paymentId: Long) {
        val current = load()
        val payment = current.pendingPayments.firstOrNull { it.id == paymentId } ?: return
        save(
            current.copy(
                pendingPayments = current.pendingPayments.filterNot { it.id == paymentId },
                entries = (listOf(payment.toEntry()) + current.entries).sortedByDescending { it.createdAt },
                pet = current.pet.copy(
                    fish = current.pet.fish + if (payment.type == EntryType.Expense) 1 else 0,
                    coins = current.pet.coins + 5,
                    intimacy = current.pet.intimacy + 1,
                    lastTouchedAt = System.currentTimeMillis(),
                ),
            ),
        )
    }

    companion object {
        private const val KEY_STATE = "ledger_state_v1"
    }
}

private fun JSONArray?.toEntries(): List<LedgerEntry> {
    if (this == null) return emptyList()
    return List(length()) { index ->
        val item = optJSONObject(index) ?: JSONObject()
        LedgerEntry(
            id = item.optLong("id", System.currentTimeMillis() + index),
            title = item.optString("title", "消费"),
            category = item.optString("category", "餐饮"),
            amountCents = item.optLong("amountCents", 0L),
            type = item.optString("type", EntryType.Expense.name).toEntryType(),
            account = item.optString("account", "微信"),
            note = item.optString("note", ""),
            createdAt = item.optLong("createdAt", System.currentTimeMillis()),
        )
    }.filter { it.amountCents > 0 }
}

private fun JSONArray?.toCategories(): List<LedgerCategory> {
    if (this == null) return defaultCategories()
    return List(length()) { index ->
        val item = optJSONObject(index) ?: JSONObject()
        LedgerCategory(
            name = item.optString("name", "").ifBlank { "其他" },
            type = item.optString("type", EntryType.Expense.name).toEntryType(),
        )
    }.distinctBy { it.type.name + it.name }
}

private fun JSONArray?.toPendingPayments(): List<PendingPayment> {
    if (this == null) return emptyList()
    return List(length()) { index ->
        val item = optJSONObject(index) ?: JSONObject()
        PendingPayment(
            id = item.optLong("id", System.currentTimeMillis() + index),
            source = item.optString("source", "支付通知"),
            title = item.optString("title", "待确认账单"),
            amountCents = item.optLong("amountCents", 0L),
            type = item.optString("type", EntryType.Expense.name).toEntryType(),
            account = item.optString("account", "微信"),
            category = item.optString("category", "餐饮"),
            rawText = item.optString("rawText", ""),
            detectedAt = item.optLong("detectedAt", System.currentTimeMillis()),
        )
    }.filter { it.amountCents > 0 }
}

private fun JSONObject?.toBudget(): BudgetSettings {
    if (this == null) return BudgetSettings()
    return BudgetSettings(
        monthlyBudgetCents = optLong("monthlyBudgetCents", 200_000L),
        dailyReferenceCents = optLong("dailyReferenceCents", 5_000L),
        warningPercent = optInt("warningPercent", 80).coerceIn(1, 100),
        autoPostPayments = optBoolean("autoPostPayments", false),
    )
}

private fun JSONObject?.toPet(): PetState {
    if (this == null) return PetState()
    return PetState(
        fish = optInt("fish", 0).coerceAtLeast(0),
        coins = optInt("coins", 0).coerceAtLeast(0),
        intimacy = optInt("intimacy", 1).coerceAtLeast(1),
        fedCount = optInt("fedCount", 0).coerceAtLeast(0),
        clothes = optInt("clothes", 0).coerceAtLeast(0),
        ownedOutfits = optJSONArray("ownedOutfits").toStringList().ifEmpty { listOf("pink_bow") },
        currentOutfit = optString("currentOutfit", "pink_bow"),
        lastFedAt = optLong("lastFedAt", 0L),
        lastTouchedAt = optLong("lastTouchedAt", 0L),
    )
}

private fun List<LedgerEntry>.toJson(): JSONArray {
    val array = JSONArray()
    forEach { entry ->
        array.put(
            JSONObject()
                .put("id", entry.id)
                .put("title", entry.title)
                .put("category", entry.category)
                .put("amountCents", entry.amountCents)
                .put("type", entry.type.name)
                .put("account", entry.account)
                .put("note", entry.note)
                .put("createdAt", entry.createdAt),
        )
    }
    return array
}

private fun List<LedgerCategory>.toCategoryJson(): JSONArray {
    val array = JSONArray()
    forEach { category ->
        array.put(
            JSONObject()
                .put("name", category.name)
                .put("type", category.type.name),
        )
    }
    return array
}

private fun List<PendingPayment>.toPendingJson(): JSONArray {
    val array = JSONArray()
    forEach { payment ->
        array.put(
            JSONObject()
                .put("id", payment.id)
                .put("source", payment.source)
                .put("title", payment.title)
                .put("amountCents", payment.amountCents)
                .put("type", payment.type.name)
                .put("account", payment.account)
                .put("category", payment.category)
                .put("rawText", payment.rawText)
                .put("detectedAt", payment.detectedAt),
        )
    }
    return array
}

private fun BudgetSettings.toJson(): JSONObject =
    JSONObject()
        .put("monthlyBudgetCents", monthlyBudgetCents)
        .put("dailyReferenceCents", dailyReferenceCents)
        .put("warningPercent", warningPercent)
        .put("autoPostPayments", autoPostPayments)

private fun PetState.toJson(): JSONObject =
    JSONObject()
        .put("fish", fish)
        .put("coins", coins)
        .put("intimacy", intimacy)
        .put("fedCount", fedCount)
        .put("clothes", clothes)
        .put("ownedOutfits", ownedOutfits.toJsonArray())
        .put("currentOutfit", currentOutfit)
        .put("lastFedAt", lastFedAt)
        .put("lastTouchedAt", lastTouchedAt)

private fun String.toEntryType(): EntryType =
    EntryType.entries.firstOrNull { it.name == this } ?: EntryType.Expense

private fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return List(length()) { index -> optString(index) }.filter { it.isNotBlank() }
}

private fun List<String>.toJsonArray(): JSONArray {
    val array = JSONArray()
    forEach { array.put(it) }
    return array
}

private fun PendingPayment.toEntry(): LedgerEntry =
    LedgerEntry(
        id = id,
        title = title,
        category = category,
        amountCents = amountCents,
        type = type,
        account = account,
        note = rawText,
        createdAt = detectedAt,
    )
