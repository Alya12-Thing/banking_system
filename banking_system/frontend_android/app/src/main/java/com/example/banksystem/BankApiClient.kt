package com.example.banksystem

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class ApiResult(
    val statusCode: Int,
    val body: String,
    val isSuccess: Boolean
)

class BankApiClient {

    suspend fun request(
        baseUrl: String,
        method: String,
        path: String,
        jsonPayload: String? = null
    ): ApiResult = withContext(Dispatchers.IO) {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val url = URL("$cleanBase$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            connectTimeout = 10000
            readTimeout = 10000
            doInput = true
            if (jsonPayload != null) {
                doOutput = true
                OutputStreamWriter(outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(jsonPayload)
                    writer.flush()
                }
            }
        }

        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = if (stream != null) {
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            } else {
                ""
            }
            ApiResult(statusCode = code, body = text, isSuccess = code in 200..299)
        } finally {
            conn.disconnect()
        }
    }

    fun buildCreateUserPayload(fullName: String, email: String): String =
        JSONObject().apply {
            put("full_name", fullName)
            put("email", email)
        }.toString()

    fun buildKycSessionPayload(userId: Int, callbackUrl: String? = null): String =
        JSONObject().apply {
            put("user_id", userId)
            put("callback_url", callbackUrl ?: JSONObject.NULL)
        }.toString()

    fun buildKycStatusPayload(
        userId: Int,
        kycStatus: String,
        diditSessionId: String? = null
    ): String =
        JSONObject().apply {
            put("user_id", userId)
            put("kyc_status", kycStatus)
            if (diditSessionId != null) {
                put("didit_session_id", diditSessionId)
            }
        }.toString()

    fun buildCreateAccountPayload(userId: Int, initialDeposit: Double): String =
        JSONObject().apply {
            put("user_id", userId)
            put("initial_deposit", initialDeposit)
        }.toString()

    fun buildPayMongoIntentPayload(
        accountId: Int,
        amount: Double,
        description: String,
        txType: String = "DEPOSIT"
    ): String =
        JSONObject().apply {
            put("account_id", accountId)
            put("amount", amount)
            put("description", description)
            put("tx_type", txType)
        }.toString()
}