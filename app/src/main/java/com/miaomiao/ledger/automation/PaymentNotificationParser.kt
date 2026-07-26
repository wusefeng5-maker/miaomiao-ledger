package com.miaomiao.ledger.automation

import com.miaomiao.ledger.data.EntryType
import com.miaomiao.ledger.data.PendingPayment
import kotlin.math.roundToLong

object PaymentNotificationParser {
    private val paymentWords = listOf("支付", "付款", "扣款", "消费", "收款", "到账", "入账", "退款", "转账")
    private val incomeWords = listOf("收款", "到账", "入账", "退款", "收到", "转入", "收入")
    private val amountPatterns = listOf(
        Regex("""[¥￥]\s*([0-9]+(?:[.,][0-9]{1,2})?)"""),
        Regex("""(?:金额|付款|支付|收款|到账|入账|退款|消费|扣款)[^0-9¥￥]{0,8}([0-9]+(?:[.,][0-9]{1,2})?)"""),
        Regex("""([0-9]+(?:[.,][0-9]{1,2})?)\s*元"""),
    )

    fun parse(packageName: String, text: String, postedAt: Long): PendingPayment? {
        val source = when (packageName) {
            "com.tencent.mm" -> "微信"
            "com.eg.android.AlipayGphone" -> "支付宝"
            else -> return null
        }
        val compact = text.replace(Regex("""\s+"""), " ").trim()
        if (compact.length < 4 || paymentWords.none { compact.contains(it) }) return null

        val amount = extractAmount(compact) ?: return null
        val type = if (incomeWords.any { compact.contains(it) }) EntryType.Income else EntryType.Expense
        val category = when {
            type == EntryType.Income && compact.contains("退款") -> "退款"
            type == EntryType.Income -> "转账收入"
            compact.contains("餐") || compact.contains("饭") || compact.contains("外卖") -> "餐饮"
            compact.contains("奶茶") || compact.contains("咖啡") || compact.contains("饮") -> "饮品"
            compact.contains("公交") || compact.contains("地铁") || compact.contains("打车") -> "交通"
            compact.contains("药") || compact.contains("医院") -> "医药"
            else -> "其他"
        }

        return PendingPayment(
            id = postedAt + compact.hashCode().toLong(),
            source = source,
            title = if (type == EntryType.Income) "$source 收入" else "$source 支出",
            amountCents = amount,
            type = type,
            account = source,
            category = category,
            rawText = compact.take(260),
            detectedAt = postedAt,
        )
    }

    private fun extractAmount(text: String): Long? {
        for (pattern in amountPatterns) {
            val match = pattern.find(text) ?: continue
            val value = match.groupValues.getOrNull(1)?.replace(",", ".")?.toDoubleOrNull() ?: continue
            if (value in 0.01..100000.0) return (value * 100).roundToLong()
        }
        return null
    }
}
