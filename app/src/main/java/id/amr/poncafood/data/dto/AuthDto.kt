package id.amr.poncafood.data.dto

import com.google.gson.annotations.SerializedName

data class LoginRequest(val email: String, val password: String)
data class LoginResponse(val token: String, val user: UserDto)
data class UserDto(val id: Int, val nama: String, val role: String, val fotoReferensi: String?)

data class RegisterFaceRequest(val fotoWajah: String, val targetUserId: Int? = null)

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
    val createdAt: String?,
    @SerializedName("server_time", alternate = ["serverTime"]) val serverTime: String? = null,
    val timezone: String? = null,
    @SerializedName("timezone_abbr", alternate = ["timezoneAbbr"]) val timezoneAbbr: String? = null,
    @SerializedName("master_lokasi_nama", alternate = ["masterLokasiNama"]) val masterLokasiNama: String? = null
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

data class ChangePasswordRequest(
    @SerializedName("password_lama") val passwordLama: String,
    @SerializedName("password_baru") val passwordBaru: String
)
