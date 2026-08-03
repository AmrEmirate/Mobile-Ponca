package id.amr.poncafood.data.dto

data class CheckInRequest(val latitude: Double, val longitude: Double, val fotoWajah: String, val targetUserId: Int? = null)
data class CheckInResponse(val message: String)

data class CheckOutRequest(val latitude: Double, val longitude: Double, val fotoWajah: String, val targetUserId: Int? = null)
data class CheckOutResponse(val message: String)
data class UploadFaceRequest(val fotoWajah: String)

data class HistoryItemUser(val nama: String, val fotoProfil: String? = null)

data class HistoryItemResponse(
    val id: Int,
    val tanggal: String,
    val waktuMasuk: String?,
    val waktuKeluar: String?,
    val status: String,
    val keteranganIzin: String? = null,
    val user: HistoryItemUser? = null
)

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
