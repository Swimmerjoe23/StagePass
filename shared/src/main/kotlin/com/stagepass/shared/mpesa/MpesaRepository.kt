package com.stagepass.shared.mpesa

import android.util.Base64
import com.stagepass.shared.mpesa.model.StkPushRequest
import com.stagepass.shared.mpesa.model.StkPushResponse
import com.stagepass.shared.util.Resource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MpesaRepository @Inject constructor(
    private val darajaApi: DarajaApi
) {
    // Replace with your Daraja sandbox / production credentials
    private var consumerKey = "YOUR_CONSUMER_KEY"
    private var consumerSecret = "YOUR_CONSUMER_SECRET"
    private val shortCode = "174379"
    private val passkey = "bfb279f9aa9bdbcf158e97dd71a467cd2e0c893059b10f78e6b72ada1ed2c919"
    private val callbackUrl = "https://mydomain.com/mpesa/callback"

    fun configure(key: String, secret: String) {
        consumerKey = key
        consumerSecret = secret
    }

    fun initiateStkPush(
        phoneNumber: String,
        amount: Double,
        accountRef: String
    ): Flow<Resource<StkPushResponse>> = flow {
        emit(Resource.Loading)
        try {
            val credentials = Base64.encodeToString(
                "$consumerKey:$consumerSecret".toByteArray(),
                Base64.NO_WRAP
            )
            val tokenResponse = darajaApi.getAccessToken("Basic $credentials")
            val timestamp = SimpleDateFormat("yyyyMMddHHmmss", Locale.getDefault()).format(Date())
            val password = Base64.encodeToString(
                "$shortCode$passkey$timestamp".toByteArray(),
                Base64.NO_WRAP
            )
            val sanitizedPhone = phoneNumber.replace("+", "").replace(" ", "")
            val request = StkPushRequest(
                businessShortCode = shortCode,
                password = password,
                timestamp = timestamp,
                amount = amount.toLong().toString(),
                partyA = sanitizedPhone,
                partyB = shortCode,
                phoneNumber = sanitizedPhone,
                callBackUrl = callbackUrl,
                accountReference = accountRef,
                transactionDesc = "StagePass fare"
            )
            val response = darajaApi.stkPush("Bearer ${tokenResponse.accessToken}", request)
            emit(Resource.Success(response))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "M-Pesa payment failed", e))
        }
    }
}
