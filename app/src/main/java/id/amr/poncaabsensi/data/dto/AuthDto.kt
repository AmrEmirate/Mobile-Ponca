package id.amr.poncaabsensi.data.dto

import com.google.gson.annotations.SerializedName

data class LoginRequest(val email: String, val password: String)
data class LoginResponse(val token: String, val user: UserDto)
data class UserDto(
    val id: Int,
    val nama: String,
    val role: String,
    val fotoReferensi: String? = null,
    @SerializedName("foto_profil", alternate = ["fotoProfil"]) val fotoProfil: String? = null
)

data class RegisterFaceRequest(val fotoWajah: String, val targetUserId: Int? = null)

data class UserProfileResponse(
    val id: Int = 0,
    val nik: String? = null,
    val nama: String? = null,
    val email: String? = null,
    val jabatan: String? = null,
    val role: String? = null,
    @SerializedName("foto_profil", alternate = ["fotoProfil"]) val fotoProfil: String? = null,
    @SerializedName("jam_masuk_kerja", alternate = ["jamMasukKerja"]) val jamMasukKerja: String? = null,
    @SerializedName("jam_keluar_kerja", alternate = ["jamKeluarKerja"]) val jamKeluarKerja: String? = null,
    @SerializedName("face_reverification_status", alternate = ["faceReverificationStatus"]) val faceReverificationStatus: String? = null,
    @SerializedName("created_at", alternate = ["createdAt"]) val createdAt: String? = null,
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
