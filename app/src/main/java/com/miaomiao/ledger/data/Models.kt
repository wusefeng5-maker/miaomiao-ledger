package com.miaomiao.ledger.data

import androidx.annotation.DrawableRes
import com.miaomiao.ledger.R

enum class CatMood(
    val label: String,
    @DrawableRes val imageRes: Int,
) {
    Neutral("乖乖", R.drawable.cat_neutral),
    Happy("开心", R.drawable.cat_happy),
    Confirm("确认", R.drawable.cat_confirm),
    Worried("担心", R.drawable.cat_worried),
    Sad("委屈", R.drawable.cat_sad),
    Eating("吃鱼干", R.drawable.cat_eating),
}

enum class EntryType(val label: String) {
    Expense("支出"),
    Income("收入"),
}

data class LedgerEntry(
    val id: Long,
    val title: String,
    val category: String,
    val amountCents: Long,
    val type: EntryType = EntryType.Expense,
    val account: String = "微信",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

data class LedgerCategory(
    val name: String,
    val type: EntryType = EntryType.Expense,
)

data class PendingPayment(
    val id: Long,
    val source: String,
    val title: String,
    val amountCents: Long,
    val type: EntryType,
    val account: String,
    val category: String,
    val rawText: String,
    val detectedAt: Long = System.currentTimeMillis(),
)

data class BudgetSettings(
    val monthlyBudgetCents: Long = 200_000,
    val dailyReferenceCents: Long = 5_000,
    val warningPercent: Int = 80,
    val autoPostPayments: Boolean = false,
)

data class PetState(
    val fish: Int = 0,
    val coins: Int = 0,
    val intimacy: Int = 1,
    val fedCount: Int = 0,
    val clothes: Int = 0,
    val ownedOutfits: List<String> = emptyList(),
    val currentOutfit: String = "",
    val lastFedAt: Long = 0L,
    val lastTouchedAt: Long = 0L,
)

data class LedgerState(
    val entries: List<LedgerEntry> = emptyList(),
    val budget: BudgetSettings = BudgetSettings(),
    val pet: PetState = PetState(),
    val categories: List<LedgerCategory> = defaultCategories(),
    val pendingPayments: List<PendingPayment> = emptyList(),
)

fun defaultCategories(): List<LedgerCategory> =
    listOf(
        "餐饮",
        "饮品",
        "水果零食",
        "购物",
        "交通",
        "日用",
        "娱乐",
        "医药",
        "学习",
        "美容护肤",
        "服饰",
        "房租水电",
        "人情",
        "宠物",
        "工资",
        "退款",
        "转账收入",
        "其他",
    ).map { LedgerCategory(it, EntryType.Expense) } +
        listOf(
            "工资",
            "兼职",
            "红包",
            "退款",
            "转账收入",
            "理财",
            "其他收入",
        ).map { LedgerCategory(it, EntryType.Income) }
