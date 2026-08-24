package id.amr.poncaabsensi.data.api

import id.amr.poncaabsensi.data.dto.*
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface PoncaApiService {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>
    
    @GET("api/auth/me")
    suspend fun getProfile(@Header("Authorization") token: String): Response<UserProfileResponse>

    @GET("api/auth/karyawan")
    suspend fun getKaryawanList(@Header("Authorization") token: String): Response<List<KaryawanDto>>

    @POST("api/auth/register-face")
    suspend fun registerFace(
        @Header("Authorization") token: String,
        @Body request: RegisterFaceRequest
    ): Response<SimpleMessageResponse>

    @POST("api/auth/request-face-reverification")
    suspend fun requestFaceReverification(
        @Header("Authorization") token: String
    ): Response<SimpleMessageResponse>

    @POST("api/auth/change-password")
    suspend fun changePassword(
        @Header("Authorization") token: String,
        @Body request: ChangePasswordRequest
    ): Response<SimpleMessageResponse>

    @POST("api/attendance/check-in")
    suspend fun checkIn(
        @Header("Authorization") token: String,
        @Body request: CheckInRequest
    ): Response<CheckInResponse>

    @POST("api/attendance/check-out")
    suspend fun checkOut(
        @Header("Authorization") token: String,
        @Body request: CheckOutRequest
    ): Response<CheckOutResponse>
    
    @GET("api/attendance/history")
    suspend fun getHistory(
        @Header("Authorization") token: String,
        @Query("userId") userId: Int? = null,
        @Query("month") month: Int? = null,
        @Query("year") year: Int? = null
    ): Response<List<HistoryItemResponse>>

    @GET("api/attendance/geofence")
    suspend fun getEmployeeGeofence(@Header("Authorization") token: String): Response<GeofenceResponse>

    // Employee CRUD for Admin
    @GET("api/admin/employees/next-nik")
    suspend fun getNextNik(@Header("Authorization") token: String): Response<NextNikResponse>

    @GET("api/admin/employees")
    suspend fun getEmployees(
        @Header("Authorization") token: String,
        @Query("locationId") locationId: Int? = null
    ): Response<EmployeeListResponse>

    @POST("api/admin/employees")
    suspend fun createEmployee(
        @Header("Authorization") token: String,
        @Body request: CreateEmployeeRequest
    ): Response<EmployeeResponse>

    @PUT("api/admin/employees/{id}")
    suspend fun updateEmployee(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body request: UpdateEmployeeRequest
    ): Response<EmployeeResponse>

    @GET("api/admin/employees/{id}")
    suspend fun getEmployeeById(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<EmployeeResponse>

    @GET("api/admin/face-reverifications")
    suspend fun getPendingFaceReverifications(
        @Header("Authorization") token: String
    ): Response<FaceReverificationListResponse>

    @POST("api/admin/face-reverifications/{id}/approve")
    suspend fun approveFaceReverification(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<SimpleMessageResponse>

    @POST("api/admin/face-reverifications/{id}/reject")
    suspend fun rejectFaceReverification(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<SimpleMessageResponse>

    @DELETE("api/admin/employees/{id}")
    suspend fun deleteEmployee(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<SimpleMessageResponse>

    // Izin Endpoints
    @POST("api/izin")
    suspend fun createIzin(
        @Header("Authorization") token: String,
        @Body request: IzinRequest
    ): Response<SimpleMessageResponse>

    @GET("api/izin/me")
    suspend fun getMyIzin(
        @Header("Authorization") token: String,
        @Query("userId") userId: Int? = null
    ): Response<IzinListResponse>

    @GET("api/izin/all")
    suspend fun getAllIzin(
        @Header("Authorization") token: String,
        @Query("locationId") locationId: Int? = null
    ): Response<IzinListResponse>

    @PUT("api/izin/{id}/status")
    suspend fun updateIzinStatus(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body request: StatusRequest
    ): Response<SimpleMessageResponse>
    
    @POST("api/admin/employees/{id}/face")
    suspend fun uploadFaceReference(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body request: UploadFaceRequest
    ): Response<SimpleMessageResponse>

    @Multipart
    @POST("api/admin/employees/import")
    suspend fun importEmployees(
        @Header("Authorization") token: String,
        @Part file: MultipartBody.Part
    ): Response<SimpleMessageResponse>

    @GET("api/admin/report")
    suspend fun getReport(
        @Header("Authorization") token: String,
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null,
        @Query("locationId") locationId: Int? = null
    ): Response<ReportResponse>

    @GET("api/admin/geofence")
    suspend fun getGeofence(
        @Header("Authorization") token: String,
        @Query("id") id: Int? = null
    ): Response<GeofenceResponse>

    @POST("api/admin/geofence")
    suspend fun updateGeofence(
        @Header("Authorization") token: String,
        @Body request: UpdateGeofenceRequest
    ): Response<SimpleMessageResponse>

    // Master Lokasi CRUD
    @GET("api/lokasi")
    suspend fun getLokasis(
        @Header("Authorization") token: String
    ): Response<LokasiListResponse>

    @POST("api/admin/lokasi")
    suspend fun createLokasi(
        @Header("Authorization") token: String,
        @Body request: CreateLokasiRequest
    ): Response<SimpleMessageResponse>

    @PUT("api/admin/lokasi/{id}")
    suspend fun updateLokasi(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body request: UpdateLokasiRequest
    ): Response<SimpleMessageResponse>

    @DELETE("api/admin/lokasi/{id}")
    suspend fun deleteLokasi(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<SimpleMessageResponse>

    @GET("api/admin/salary-report")
    suspend fun getSalaryReport(
        @Header("Authorization") token: String,
        @Query("startDate") startDate: String,
        @Query("endDate") endDate: String,
        @Query("locationId") locationId: Int? = null
    ): Response<SalaryReportResponse>

    // Notifications
    @GET("api/notifications")
    suspend fun getNotifications(
        @Header("Authorization") token: String
    ): Response<NotificationListResponse>

    @POST("api/notifications/{id}/read")
    suspend fun markNotificationAsRead(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<SimpleMessageResponse>

    @POST("api/notifications/read-all")
    suspend fun markAllNotificationsAsRead(
        @Header("Authorization") token: String
    ): Response<SimpleMessageResponse>

    // Courier Tracking & Route APIs
    @GET("api/courier/assignment/today")
    suspend fun getTodayCourierAssignment(
        @Header("Authorization") token: String
    ): Response<CourierAssignmentResponse>

    @POST("api/courier/assignment/{id}/start")
    suspend fun startCourierAssignment(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<CourierAssignmentResponse>

    @POST("api/courier/assignment/{id}/complete")
    suspend fun completeCourierAssignment(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<CourierAssignmentResponse>

    @POST("api/courier/locations/batch")
    suspend fun batchCourierLocations(
        @Header("Authorization") token: String,
        @Body request: LocationBatchRequest
    ): Response<GenericCourierResponse>

    @POST("api/courier/deviations")
    suspend fun logCourierDeviations(
        @Header("Authorization") token: String,
        @Body request: DeviationBatchRequest
    ): Response<GenericCourierResponse>

    @POST("api/courier/stops/{stopId}/checkin")
    suspend fun checkInCourierStop(
        @Header("Authorization") token: String,
        @Path("stopId") stopId: Int,
        @Body request: CheckInStopRequest
    ): Response<GenericCourierResponse>

    @POST("api/courier/stops/{stopId}/checkout")
    suspend fun checkOutCourierStop(
        @Header("Authorization") token: String,
        @Path("stopId") stopId: Int,
        @Body request: CheckOutStopRequest
    ): Response<GenericCourierResponse>
}
