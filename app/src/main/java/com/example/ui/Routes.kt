package com.example.ui

object Routes {
    const val DASHBOARD = "dashboard"
    const val CUSTOMERS = "customers"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"
    const val CUSTOMER_DETAIL = "customer_detail/{customerId}"
    const val PAYWALL = "paywall"
    const val ACTIVATION = "activation"
    const val BACKUP = "backup"
    const val PRIVACY = "privacy"
    const val ABOUT = "about"

    fun customerDetail(customerId: Long): String = "customer_detail/$customerId"
}
