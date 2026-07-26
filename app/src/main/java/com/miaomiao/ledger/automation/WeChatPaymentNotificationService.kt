package com.miaomiao.ledger.automation

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.miaomiao.ledger.data.LedgerStore

class WeChatPaymentNotificationService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val packageName = sbn.packageName ?: return
        val text = notification.collectText()
        val payment = PaymentNotificationParser.parse(packageName, text, sbn.postTime) ?: return

        val store = LedgerStore(applicationContext)
        val state = store.load()
        if (state.budget.autoPostPayments) {
            store.addPendingPayment(payment)
            store.confirmPayment(payment.id)
            LedgerNotifications.show(
                context = applicationContext,
                id = payment.id.hashCode(),
                title = "已自动记一笔${payment.type.label}",
                text = "${payment.account} ${formatMoney(payment.amountCents)} 已入账，可在喵喵账本里修改。",
            )
        } else {
            store.addPendingPayment(payment)
            LedgerNotifications.show(
                context = applicationContext,
                id = payment.id.hashCode(),
                title = "发现一笔${payment.type.label}",
                text = "${payment.account} ${formatMoney(payment.amountCents)}，打开喵喵账本确认后再入账。",
            )
        }
    }
}

private fun Notification.collectText(): String {
    val parts = mutableListOf<String>()
    extras.getCharSequence(Notification.EXTRA_TITLE)?.let { parts += it.toString() }
    extras.getCharSequence(Notification.EXTRA_TEXT)?.let { parts += it.toString() }
    extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.let { parts += it.toString() }
    extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.let { parts += it.toString() }
    extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.forEach { parts += it.toString() }
    return parts.joinToString(" ")
}

private fun formatMoney(cents: Long): String {
    val yuan = cents / 100
    val cent = kotlin.math.abs(cents % 100)
    return if (cent == 0L) "¥$yuan" else "¥$yuan.${cent.toString().padStart(2, '0')}"
}
