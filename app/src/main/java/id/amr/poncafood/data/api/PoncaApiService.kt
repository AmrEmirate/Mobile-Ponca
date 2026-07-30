package id.amr.poncafood.data.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.DELETE
import retrofit2.http.Path
import retrofit2.http.Multipart
import retrofit2.http.Part
import okhttp3.MultipartBody

data class LoginRequest(val email: String, val password: String)
data class LoginResponse(val token: String, val user: UserDto)
data class UserDto(val id: Int, val nama: String, val role: String, val fotoReferensi: String?)

data class RegisterFaceRequest(val fotoWajah: String, val targetUserId: Int? = null)

data class CheckInRequest(val latitude: Double, val longitude: Double, val fotoWajah: String, val targetUserId: Int? = null)
data class CheckInResponse(val message: String)

data class CheckOutRequest(val latitude: Double, val longitude: Double, val fotoWajah: String, val targetUserId: Int? = null)
data class CheckOutResponse(val message: String)
data class UploadFaceRequest(val fotoWajah: String)

data class UserProfileResponse(
    val id: Int,
    val nik: String,
    val nama: String,
    val email: String,
    val jabatan: String,
    val role: String,
    val fotoProfil: String?,
    val jamMasukKerja: String?,
    val jamKeluarKerja: String?,
    val faceReverificationStatus: String?,
    val createdAt: String?
)

data class FaceReverificationUserDto(
    val id: Int,
    val nik: String,
    val nama: String,
    val jabatan: String?,
    val fotoProfil: String?,
    val faceReverificationStatus: String
)

data class FaceReverificationListResponse(val data: List<FaceReverificationUserDto>)

data class HistoryItemUser(val nama: String, val fotoProfil: String? = null)

data class HistoryItemResponse(
    val id: Int,
    val tanggal: String,
    val waktuMasuk: String?,
    val waktuKeluar: String?,
    val status: String,
    val user: HistoryItemUser? = null
)

data class MasterLokasiDto(
    val id: Int,
    val namaPlace: String,
    val tipe: String = "OUTLET", // "PABRIK" or "OUTLET"
    val alamat: String? = null,
    val latitude: Double,
    val longitude: Double,
    val radius: Float,
    val isActive: Boolean = true
)

data class LokasiListResponse(val data: List<MasterLokasiDto>)

data class CreateLokasiRequest(
    val nama_place: String,
    val tipe: String = "OUTLET",
    val alamat: String? = null,
    val latitude: Double,
    val longitude: Double,
    val radius: Float = 100f
)

data class UpdateLokasiRequest(
    val nama_place: String? = null,
    val tipe: String? = null,
    val alamat: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radius: Float? = null,
    val is_active: Boolean? = null
)

data class EmployeeDto(
    val id: Int,
    val nik: String,
    val nama: String,
    val email: String,
    val jabatan: String,
    val role: String = "KARYAWAN",
    val isActive: Boolean = true,
    val gajiPerhari: Int = 0,
    val hariKerja: String = "Senin,Selasa,Rabu,Kamis,Jumat",
    val jamMasukKerja: String = "08:00",
    val jamKeluarKerja: String = "17:00",
    val fotoProfil: String? = null,
    val masterLokasiId: Int? = null,
    val masterLokasi: MasterLokasiDto? = null
)

data class KaryawanDto(
    val id: Int,
    val nik: String,
    val nama: String,
    val jabatan: String?,
    val fotoProfil: String?,
    val hasFotoReferensi: Boolean = false,
    val masterLokasiId: Int? = null,
    val hasCheckedIn: Boolean = false,
    val hasCheckedOut: Boolean = false
)

data class EmployeeListResponse(val data: List<EmployeeDto>)

data class IzinUserDto(
    val nama: String,
    val nik: String?
)

data class IzinItemResponse(
    val id: Int,
    val userId: Int,
    val user: IzinUserDto? = null,
    val jenisIzin: String,
    val deskripsi: String,
    val fotoUrl: String?,
    val status: String,
    val tanggal: String,
    val createdAt: String
)

data class IzinListResponse(
    val data: List<IzinItemResponse>
)

data class IzinRequest(
    val jenisIzin: String,
    val deskripsi: String,
    val fotoBase64: String? = null,
    val targetUserId: Int? = null,
    val tanggal: String? = null
)

data class StatusRequest(
    val status: String
)

data class EmployeeResponse(val message: String, val data: EmployeeDto?)
data class CreateEmployeeRequest(val nik: String, val nama: String, val email: String, val jabatan: String, val password: String = "PoncaAbsensi001", val gajiPerhari: Int = 0, val hariKerja: String = "Senin,Selasa,Rabu,Kamis,Jumat", val jamMasukKerja: String = "08:00", val jamKeluarKerja: String = "17:00", val masterLokasiId: Int? = null)
data class UpdateEmployeeRequest(val nik: String, val nama: String, val email: String, val jabatan: String, val password: String? = null, val isActive: Boolean = true, val gajiPerhari: Int? = null, val hariKerja: String? = null, val jamMasukKerja: String? = null, val jamKeluarKerja: String? = null, val masterLokasiId: Int? = null)
data class SimpleMessageResponse(val message: String)

data class ReportUserDto(val nik: String, val nama: String, val jabatan: String?, val fotoProfil: String? = null)
data class ReportItemDto(
    val id: Int,
    val tanggal: String,
    val waktuMasuk: String?,
    val waktuKeluar: String?,
    val status: String,
    val user: ReportUserDto
)
data class ReportResponse(val data: List<ReportItemDto>)

data class GeofenceDto(
    val id: Int? = null,
    val namaPlace: String? = null,
    val tipe: String? = null,
    val latitude: Double,
    val longitude: Double,
    val radius: Float
)
data class GeofenceResponse(val data: GeofenceDto)
data class UpdateGeofenceRequest(
    val id: Int? = null,
    val nama_place: String? = null,
    val tipe: String? = null,
    val latitude: Double,
    val longitude: Double,
    val radius: Float
)

data class SalaryReportItemDto(
    val id: Int,
    val nik: String,
    val nama: String,
    val fotoProfil: String? = null,
    val jabatan: String?,
    val gajiPerhari: Int,
    val totalHadir: Int,
    val totalTelat: Int,
    val totalGaji: Int
)

data class SalaryReportResponse(val data: List<SalaryReportItemDto>)

data class NextNikResponse(val nik: String)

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
        @retrofit2.http.Query("userId") userId: Int? = null,
        @retrofit2.http.Query("month") month: Int? = null,
        @retrofit2.http.Query("year") year: Int? = null
    ): Response<List<HistoryItemResponse>>

    @GET("api/attendance/geofence")
    suspend fun getEmployeeGeofence(@Header("Authorization") token: String): Response<GeofenceResponse>

    // Employee CRUD for Admin
    @GET("api/admin/employees/next-nik")
    suspend fun getNextNik(@Header("Authorization") token: String): Response<NextNikResponse>

    @GET("api/admin/employees")
    suspend fun getEmployees(
        @Header("Authorization") token: String,
        @retrofit2.http.Query("locationId") locationId: Int? = null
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
        @retrofit2.http.Query("userId") userId: Int? = null
    ): Response<IzinListResponse>

    @GET("api/izin/all")
    suspend fun getAllIzin(
        @Header("Authorization") token: String,
        @retrofit2.http.Query("locationId") locationId: Int? = null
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
        @retrofit2.http.Query("startDate") startDate: String? = null,
        @retrofit2.http.Query("endDate") endDate: String? = null,
        @retrofit2.http.Query("locationId") locationId: Int? = null
    ): Response<ReportResponse>

    @GET("api/admin/geofence")
    suspend fun getGeofence(
        @Header("Authorization") token: String,
        @retrofit2.http.Query("id") id: Int? = null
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
        @retrofit2.http.Query("startDate") startDate: String,
        @retrofit2.http.Query("endDate") endDate: String,
        @retrofit2.http.Query("locationId") locationId: Int? = null
    ): Response<SalaryReportResponse>
}

