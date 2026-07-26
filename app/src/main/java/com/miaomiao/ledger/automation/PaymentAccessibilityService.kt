package com.miaomiao.ledger.automation

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class PaymentAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // TODO: Read WeChat payment completion page text after vivo permission flow is verified.
    }

    override fun onInterrupt() = Unit
}
