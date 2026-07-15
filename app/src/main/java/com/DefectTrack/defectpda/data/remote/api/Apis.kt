package com.DefectTrack.defectpda.data.remote.api

import com.DefectTrack.defectpda.data.remote.dto.*
import retrofit2.Response
import retrofit2.http.*

interface AuthApi {
    @POST("/api/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("/api/v1/auth/refresh")
    suspend fun refresh(@Body request: RefreshRequest): Response<LoginResponse>
}

interface DeviceApi {
    @GET("/api/v1/devices")
    suspend fun getDevices(@Query("lineId") lineId: String?): Response<List<DeviceDto>>

    @POST("/api/v1/devices/bind")
    suspend fun bindDevice(@Body request: BindDeviceRequest): Response<Unit>

    @POST("/api/v1/stations/bind-operator")
    suspend fun bindOperator(@Body request: BindOperatorRequest): Response<Unit>
}

interface SessionApi {
    @GET("/api/v1/sessions")
    suspend fun getSessions(@Query("lineId") lineId: String): Response<List<SessionDto>>

    @POST("/api/v1/sessions")
    suspend fun createSession(@Body request: CreateSessionRequest): Response<SessionDto>

    @PATCH("/api/v1/sessions/{id}/end")
    suspend fun endSession(@Path("id") id: String): Response<Unit>
}

interface CarrierApi {
    @GET("/api/v1/sessions/{sessionId}/carriers")
    suspend fun getMappings(@Path("sessionId") sessionId: String): Response<List<CarrierMappingDto>>

    @POST("/api/v1/sessions/{sessionId}/carriers/bind")
    suspend fun bindCarrier(
        @Path("sessionId") sessionId: String,
        @Body request: BindCarrierRequest
    ): Response<Void>

    @GET("/api/v1/templates")
    suspend fun getTemplates(@Query("supplierId") supplierId: String): Response<List<TemplateDto>>
}

interface QuantityApi {
    @POST("/api/v1/quantity")
    suspend fun submitQuantity(@Body request: QuantityRequest): Response<Unit>

    @GET("/api/v1/quantity")
    suspend fun getQuantities(@Query("sessionId") sessionId: String): Response<List<QuantityDto>>
}

interface ExceptionApi {
    @GET("/api/v1/exceptions")
    suspend fun getExceptions(
        @Query("lineId") lineId: String,
        @Query("status") status: String? = null,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 50
    ): Response<PagedResponse<ExceptionDto>>

    @POST("/api/v1/exceptions/{id}/handle")
    suspend fun handleException(
        @Path("id") id: String,
        @Body request: HandleExceptionRequest
    ): Response<Unit>
}

interface StatisticsApi {
    @GET("/api/v1/statistics/overview")
    suspend fun getOverview(@Query("lineId") lineId: String?): Response<List<StatsCacheDto>>

    @GET("/api/v1/statistics/style/{sessionId}")
    suspend fun getStyleDetail(@Path("sessionId") sessionId: String): Response<StyleDetailDto>

    @POST("/api/v1/feedback")
    suspend fun submitFeedback(@Body request: FeedbackRequest): Response<Unit>
}

interface FeedbackApi {
    @GET("/api/v1/feedback")
    suspend fun getFeedback(@Query("sessionId") sessionId: String?): Response<List<FeedbackDto>>

    @POST("/api/v1/feedback")
    suspend fun createFeedback(@Body req: CreateFeedbackRequest): Response<Unit>
}

interface SyncApi {
    @POST("/api/v1/sync/operations")
    suspend fun syncOperations(@Body request: SyncRequest): Response<SyncResult>
}

interface UpdateApi {
    @GET("/api/v1/app/version")
    suspend fun getLatestVersion(): Response<VersionInfoDto>

    @Streaming
    @GET("/api/v1/app/download")
    suspend fun downloadApk(): Response<okhttp3.ResponseBody>
}

interface PresetApi {
    @GET("/api/v1/mapping-presets")
    suspend fun getPresets(): Response<List<PresetDto>>

    @GET("/api/v1/mapping-presets/{id}/items")
    suspend fun getPresetItems(@Path("id") presetId: String): Response<PresetItemsDto>
}

/** 供应商 / 款号下拉数据（管理端 GET 无角色限制，班组长可读）。 */
interface ReferenceApi {
    @GET("/api/v1/admin/suppliers")
    suspend fun getSuppliers(): Response<List<SupplierDto>>

    @GET("/api/v1/admin/styles")
    suspend fun getStyles(@Query("supplierId") supplierId: String?): Response<List<StyleDto>>
}

interface CodeMappingApi {
    @GET("/api/v1/admin/code-mappings")
    suspend fun getMappings(@Query("type") type: String): Response<List<CodeMappingDto>>

    @POST("/api/v1/admin/code-mappings")
    suspend fun createMapping(@Body req: Map<String, Any>): Response<Map<String, String>>

    @PUT("/api/v1/admin/code-mappings/{id}")
    suspend fun updateMapping(@Path("id") id: String, @Body req: Map<String, Any>): Response<Map<String, String>>

    @DELETE("/api/v1/admin/code-mappings/{id}")
    suspend fun deleteMapping(@Path("id") id: String): Response<Map<String, String>>
}
