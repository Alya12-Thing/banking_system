package com.example.banksystem

import android.app.AlertDialog
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private val apiClient = BankApiClient()

    private var currentUserId = 1
    private var lastSessionId: String? = null
    private var currentAccountId = 1
    private var lastTransactionId = 2

    private var hasIdPhoto = false
    private var hasSelfiePhoto = false
    private var latestIdBitmap: Bitmap? = null
    private var latestIdUri: Uri? = null
    private var latestSelfieBitmap: Bitmap? = null
    private var latestSelfieUri: Uri? = null

    private var dialogIvIdPreview: ImageView? = null
    private var dialogIvSelfiePreview: ImageView? = null
    private var dialogTvDocStatus: TextView? = null

    private val takeIdCameraLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
            if (bitmap != null) {
                latestIdBitmap = bitmap
                latestIdUri = null
                hasIdPhoto = true
                dialogIvIdPreview?.setImageBitmap(bitmap)
                updateDialogDocStatus()
            }
        }

    private val pickIdGalleryLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                latestIdUri = uri
                latestIdBitmap = null
                hasIdPhoto = true
                dialogIvIdPreview?.setImageURI(uri)
                updateDialogDocStatus()
            }
        }

    private val takeSelfieCameraLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
            if (bitmap != null) {
                latestSelfieBitmap = bitmap
                latestSelfieUri = null
                hasSelfiePhoto = true
                dialogIvSelfiePreview?.setImageBitmap(bitmap)
                updateDialogDocStatus()
            }
        }

    private val pickSelfieGalleryLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                latestSelfieUri = uri
                latestSelfieBitmap = null
                hasSelfiePhoto = true
                dialogIvSelfiePreview?.setImageURI(uri)
                updateDialogDocStatus()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val etBaseUrl = findViewById<EditText>(R.id.etBaseUrl)
        val etName = findViewById<EditText>(R.id.etName)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etDeposit = findViewById<EditText>(R.id.etDeposit)
        val etTxAmount = findViewById<EditText>(R.id.etTxAmount)

        val btnCreateUser = findViewById<Button>(R.id.btnCreateUser)
        val btnStartKyc = findViewById<Button>(R.id.btnStartKyc)
        val btnVerifyKyc = findViewById<Button>(R.id.btnVerifyKyc)
        val btnOpenAccount = findViewById<Button>(R.id.btnOpenAccount)
        val btnCreateIntent = findViewById<Button>(R.id.btnCreateIntent)
        val btnCompleteTx = findViewById<Button>(R.id.btnCompleteTx)
        val btnViewAccountAndTx = findViewById<Button>(R.id.btnViewAccountAndTx)
        val tvOutput = findViewById<TextView>(R.id.tvOutput)

        etBaseUrl.setText(ApiConfig.DEFAULT_BASE_URL)
        etName.setText("Al-yahud D. Ariyan")
        etEmail.setText("ariyan@example.com")
        etDeposit.setText("1000.00")
        etTxAmount.setText("500.00")

        btnCreateUser.setOnClickListener {
            val payload = apiClient.buildCreateUserPayload(
                fullName = etName.text.toString().trim(),
                email = etEmail.text.toString().trim()
            )
            executeCall(
                baseUrl = etBaseUrl.text.toString(),
                method = "POST",
                path = ApiConfig.USERS,
                payload = payload,
                tvOutput = tvOutput
            ) { body ->
                currentUserId = JSONObject(body).optInt("id", currentUserId)
            }
        }

        btnStartKyc.setOnClickListener {
            val payload = apiClient.buildKycSessionPayload(userId = currentUserId)
            executeCall(
                baseUrl = etBaseUrl.text.toString(),
                method = "POST",
                path = ApiConfig.KYC_SESSION,
                payload = payload,
                tvOutput = tvOutput
            ) { body ->
                lastSessionId = JSONObject(body).optString("session_id", null)
            }
        }

        btnVerifyKyc.setOnClickListener {
            showKycVerificationDialog(
                baseUrl = etBaseUrl.text.toString(),
                tvOutput = tvOutput
            )
        }

        btnOpenAccount.setOnClickListener {
            val deposit = etDeposit.text.toString().trim().toDoubleOrNull() ?: 0.0
            val payload = apiClient.buildCreateAccountPayload(
                userId = currentUserId,
                initialDeposit = deposit
            )
            executeCall(
                baseUrl = etBaseUrl.text.toString(),
                method = "POST",
                path = ApiConfig.ACCOUNTS,
                payload = payload,
                tvOutput = tvOutput
            ) { body ->
                currentAccountId = JSONObject(body).optInt("id", currentAccountId)
            }
        }

        btnCreateIntent.setOnClickListener {
            val amount = etTxAmount.text.toString().trim().toDoubleOrNull() ?: 0.0
            val payload = apiClient.buildPayMongoIntentPayload(
                accountId = currentAccountId,
                amount = amount,
                description = "Android PayMongo cash-in",
                txType = "DEPOSIT"
            )
            executeCall(
                baseUrl = etBaseUrl.text.toString(),
                method = "POST",
                path = ApiConfig.PAYMONGO_INTENT,
                payload = payload,
                tvOutput = tvOutput
            ) { body ->
                lastTransactionId = JSONObject(body).optInt("id", lastTransactionId)
            }
        }

        btnCompleteTx.setOnClickListener {
            executeCall(
                baseUrl = etBaseUrl.text.toString(),
                method = "POST",
                path = ApiConfig.completeTransaction(lastTransactionId),
                payload = null,
                tvOutput = tvOutput
            )
        }

        btnViewAccountAndTx.setOnClickListener {
            lifecycleScope.launch {
                val base = etBaseUrl.text.toString()
                try {
                    val accRes = apiClient.request(base, "GET", ApiConfig.accountById(currentAccountId))
                    val txRes = apiClient.request(base, "GET", ApiConfig.transactionsByAccount(currentAccountId))
                    tvOutput.text =
                        "ACCOUNT (HTTP ${accRes.statusCode}):\n${accRes.body}\n\n" +
                        "TRANSACTIONS (HTTP ${txRes.statusCode}):\n${txRes.body}"
                } catch (e: Exception) {
                    tvOutput.text = "Error: ${e.message}"
                }
            }
        }
    }

    private fun showKycVerificationDialog(baseUrl: String, tvOutput: TextView) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_kyc_verify, null)

        val spIdType = dialogView.findViewById<Spinner>(R.id.spIdType)
        val etIdNumber = dialogView.findViewById<EditText>(R.id.etIdNumber)
        val tvError = dialogView.findViewById<TextView>(R.id.tvDialogKycError)

        val btnCameraId = dialogView.findViewById<Button>(R.id.btnDialogCameraId)
        val btnGalleryId = dialogView.findViewById<Button>(R.id.btnDialogGalleryId)
        val btnCameraSelfie = dialogView.findViewById<Button>(R.id.btnDialogCameraSelfie)
        val btnGallerySelfie = dialogView.findViewById<Button>(R.id.btnDialogGallerySelfie)

        dialogIvIdPreview = dialogView.findViewById(R.id.ivDialogIdPreview)
        dialogIvSelfiePreview = dialogView.findViewById(R.id.ivDialogSelfiePreview)
        dialogTvDocStatus = dialogView.findViewById(R.id.tvDialogDocStatus)

        val idTypes = listOf(
            "Philippine National ID (PhilSys)",
            "Driver's License",
            "Passport",
            "UMID / SSS ID",
            "Voter's ID",
            "School / Student ID"
        )
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, idTypes)
        spIdType.adapter = adapter

        latestIdBitmap?.let { dialogIvIdPreview?.setImageBitmap(it) }
        latestIdUri?.let { dialogIvIdPreview?.setImageURI(it) }
        latestSelfieBitmap?.let { dialogIvSelfiePreview?.setImageBitmap(it) }
        latestSelfieUri?.let { dialogIvSelfiePreview?.setImageURI(it) }
        updateDialogDocStatus()

        btnCameraId.setOnClickListener { takeIdCameraLauncher.launch(null) }
        btnGalleryId.setOnClickListener { pickIdGalleryLauncher.launch("image/*") }
        btnCameraSelfie.setOnClickListener { takeSelfieCameraLauncher.launch(null) }
        btnGallerySelfie.setOnClickListener { pickSelfieGalleryLauncher.launch("image/*") }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Didit KYC Identity Verification")
            .setView(dialogView)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Submit & Verify", null)
            .create()

        dialog.setOnShowListener {
            val submitBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            submitBtn.setOnClickListener {
                val selectedIdType = spIdType.selectedItem.toString()
                val idNumber = etIdNumber.text.toString().trim()

                if (idNumber.isEmpty()) {
                    tvError.text = "Ilagay ang ID Number mo."
                    return@setOnClickListener
                }
                if (!hasIdPhoto || !hasSelfiePhoto) {
                    tvError.text = "Mag-upload o mag-camera muna ng ID photo at Selfie."
                    return@setOnClickListener
                }

                val payload = apiClient.buildKycStatusPayload(
                    userId = currentUserId,
                    kycStatus = "VERIFIED",
                    diditSessionId = lastSessionId
                )

                executeCall(
                    baseUrl = baseUrl,
                    method = "POST",
                    path = ApiConfig.KYC_STATUS,
                    payload = payload,
                    tvOutput = tvOutput
                ) {
                    tvOutput.text =
                        "KYC VERIFIED!\n" +
                        "ID Type: $selectedIdType\n" +
                        "ID Number: $idNumber\n\n" +
                        tvOutput.text
                }

                dialog.dismiss()
            }
        }

        dialog.show()
    }

    private fun updateDialogDocStatus() {
        val idLabel = if (hasIdPhoto) "Ready" else "Pending"
        val selfieLabel = if (hasSelfiePhoto) "Ready" else "Pending"
        dialogTvDocStatus?.text = "ID Photo: $idLabel | Selfie Photo: $selfieLabel"
    }

    private fun executeCall(
        baseUrl: String,
        method: String,
        path: String,
        payload: String?,
        tvOutput: TextView,
        onSuccess: ((String) -> Unit)? = null
    ) {
        lifecycleScope.launch {
            try {
                val res = apiClient.request(baseUrl, method, path, payload)
                tvOutput.text = "HTTP ${res.statusCode} ($method $path)\n${res.body}"
                if (res.isSuccess) {
                    onSuccess?.invoke(res.body)
                }
            } catch (e: Exception) {
                tvOutput.text = "Error: ${e.message}"
            }
        }
    }
}