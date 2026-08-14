package id.amr.poncaabsensi.data.dto

import com.google.gson.annotations.SerializedName

data class CheckInRequest(val latitude: Double, val longitude: Double, val fotoWajah: String, val targetUserId: Int? = null)
data class CheckInResponse(val message: String)

data class CheckOutRequest(val latitude: Double, val longitude: Double, val fotoWajah: String, val targetUserId: Int? = null)
data class CheckOutResponse(val message: String)
data class UploadFaceRequest(val fotoWajah: String)

data class HistoryItemUser(val nama: String? = null, val fotoProfil: String? = null)

data class HistoryItemResponse(
    val id: Int,
    val tanggal: String? = null,
    val waktuMasuk: String? = null,
    val waktuKeluar: String? = null,
    val status: String? = null,
    val keteranganIzin: String? = null,
    val user: HistoryItemUser? = null
)

data class GeofenceDto(
    val id: Int? = null,
    @SerializedName("nama_place", alternate = ["namaPlace"]) val namaPlace: String? = null,
    val tipe: String? = null,
    val latitude: Double,
    val longitude: Double,
    val radius: Float,
    val timezone: String? = "Asia/Jakarta",
    @SerializedName("timezone_abbr", alternate = ["timezoneAbbr"]) val timezoneAbbr: String? = "WIB"
)

data class GeofenceResponse(val data: GeofenceDto)

data class UpdateGeofenceRequest(
    val id: Int? = null,
    @SerializedName("nama_place") val namaPlace: String? = null,
    val tipe: String? = null,
    val latitude: Double,
    val longitude: Double,
    val radius: Float,
    val timezone: String? = "Asia/Jakarta"
)
