package com.stagepass.shared.mpesa

import com.stagepass.shared.mpesa.model.AccessTokenResponse
import com.stagepass.shared.mpesa.model.StkPushRequest
import com.stagepass.shared.mpesa.model.StkPushResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

interface DarajaApi {

    @GET("oauth/v1/generate?grant_type=client_credentials")
    suspend fun getAccessToken(
        @Header("Authorization") credentials: String
    ): AccessTokenResponse

    @POST("mpesa/stkpush/v1/processrequest")
    suspend fun stkPush(
        @Header("Authorization") token: String,
        @Body request: StkPushRequest
    ): StkPushResponse
}
