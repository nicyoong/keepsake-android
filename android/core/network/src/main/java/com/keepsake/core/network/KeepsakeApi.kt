package com.keepsake.core.network

import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.Header
import retrofit2.http.Streaming
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * The server contract. No feature calls it in this milestone; it exists so a later sync
 * implementation can use a typed client without changing the UI layer.
 */
interface KeepsakeApi {

    @POST("api/v1/auth/register")
    suspend fun register(@Body body: RegisterRequestDto): AuthResponseDto

    @POST("api/v1/auth/login")
    suspend fun login(@Body body: LoginRequestDto): AuthResponseDto

    @POST("api/v1/auth/refresh")
    suspend fun refresh(@Body body: RefreshRequestDto): AuthResponseDto

    @POST("api/v1/auth/logout")
    suspend fun logout(@Body body: LogoutRequestDto)

    @GET("api/v1/account")
    suspend fun account(): AccountDto

    @GET("api/v1/documents")
    suspend fun documents(
        @Query("page") page: Int,
        @Query("size") size: Int,
    ): PageDto<DocumentDto>

    @POST("api/v1/documents")
    suspend fun createDocument(@Body body: CreateDocumentRequestDto): DocumentDto

    @GET("api/v1/documents/{id}")
    suspend fun document(@Path("id") id: String): DocumentDto

    @PATCH("api/v1/documents/{id}")
    suspend fun updateDocument(@Path("id") id: String, @Body body: UpdateDocumentRequestDto): DocumentDto

    @DELETE("api/v1/documents/{id}")
    suspend fun deleteDocument(@Path("id") id: String)

    @GET("api/v1/entities")
    suspend fun entities(
        @Query("page") page: Int,
        @Query("size") size: Int,
    ): PageDto<EntityDto>

    @POST("api/v1/entities")
    suspend fun createEntity(@Body body: CreateEntityRequestDto): EntityDto

    @GET("api/v1/entities/{id}")
    suspend fun entity(@Path("id") id: String): EntityDto

    @DELETE("api/v1/entities/{id}")
    suspend fun deleteEntity(@Path("id") id: String)

    @GET("api/v1/events")
    suspend fun events(
        @Query("page") page: Int,
        @Query("size") size: Int,
    ): PageDto<EventDto>

    @POST("api/v1/events")
    suspend fun createEvent(@Body body: CreateEventRequestDto): EventDto

    @GET("api/v1/events/{id}")
    suspend fun event(@Path("id") id: String): EventDto

    @DELETE("api/v1/events/{id}")
    suspend fun deleteEvent(@Path("id") id: String)

    @POST("api/v1/sync/push")
    suspend fun push(@Body body: SyncPushRequestDto): SyncPushResponseDto

    @GET("api/v1/sync/pull")
    suspend fun pull(
        @Query("cursor") cursor: String?,
        @Query("limit") limit: Int,
    ): SyncPullResponseDto

    @GET("api/v1/sync/status")
    suspend fun syncStatus(): SyncStatusDto

    @POST("api/v1/devices")
    suspend fun registerDevice(@Body body: RegisterDeviceRequestDto): DeviceDto

    @GET("api/v1/devices")
    suspend fun devices(): List<DeviceDto>

    @DELETE("api/v1/devices/{deviceId}")
    suspend fun deactivateDevice(@Path("deviceId") deviceId: String)

    @POST("api/v1/documents/{id}/uploads")
    suspend fun createUpload(
        @Path("id") documentId: String,
        @Body body: CreateUploadRequestDto,
    ): UploadSessionDto

    @POST("api/v1/uploads/{uploadId}/parts")
    suspend fun uploadPart(
        @Path("uploadId") uploadId: String,
        @Query("partNumber") partNumber: Int,
        @Header("X-Part-SHA256") sha256: String,
        @Body body: RequestBody,
    ): UploadPartResponseDto

    @POST("api/v1/uploads/{uploadId}/complete")
    suspend fun completeUpload(@Path("uploadId") uploadId: String): DocumentVersionDto

    @POST("api/v1/documents/{id}/downloads")
    suspend fun createDownload(
        @Path("id") documentId: String,
        @Body body: CreateDownloadRequestDto,
    ): DownloadTicketDto

    @Streaming
    @GET("api/v1/downloads/{downloadId}")
    suspend fun downloadRange(
        @Path("downloadId") downloadId: String,
        @Header("Range") range: String?,
    ): okhttp3.ResponseBody

    @GET("api/v1/storage/usage")
    suspend fun storageUsage(): StorageUsageDto

    @GET("api/v1/relationships")
    suspend fun relationships(
        @Query("page") page: Int,
        @Query("size") size: Int,
    ): PageDto<RelationshipDto>

    @POST("api/v1/relationships")
    suspend fun createRelationship(@Body body: CreateRelationshipRequestDto): RelationshipDto

    @GET("api/v1/relationships/{id}")
    suspend fun relationship(@Path("id") id: String): RelationshipDto

    @DELETE("api/v1/relationships/{id}")
    suspend fun deleteRelationship(@Path("id") id: String)
}
