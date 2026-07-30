package id.amr.poncafood.data.dto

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
