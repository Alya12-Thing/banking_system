package com.example.banksystem

object ApiConfig {
    // Naka-set sa IPv4 ng laptop mo para sa physical Android phone sa parehong Wi-Fi
    const val DEFAULT_BASE_URL = "http://10.0.1.199:8000"

    const val USERS = "/users"
    const val KYC_SESSION = "/kyc/didit/session"
    const val KYC_STATUS = "/kyc/didit/status"
    const val ACCOUNTS = "/accounts"
    const val PAYMONGO_INTENT = "/transactions/paymongo/intent"

    fun userById(userId: Int): String = "/users/$userId"
    fun accountById(accountId: Int): String = "/accounts/$accountId"
    fun completeTransaction(transactionId: Int): String = "/transactions/$transactionId/complete"
    fun transactionsByAccount(accountId: Int): String = "/transactions/account/$accountId"
}