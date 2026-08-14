package id.amr.poncaabsensi.data.dto

import com.google.gson.annotations.SerializedName

data class MasterLokasiDto(
    val id: Int,
    @SerializedName("nama_place", alternate = ["namaPlace"]) val namaPlace: String = "",
    val tipe: String = "OUTLET", // "PABRIK" or "OUTLET"
    val alamat: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val radius: Float = 100f,
    val timezone: String = "Asia/Jakarta",
    @SerializedName("timezone_abbr", alternate = ["timezoneAbbr"]) val timezoneAbbr: String = "WIB",
    @SerializedName("is_active", alternate = ["isActive"]) val isActive: Boolean = true
)

data class LokasiListResponse(val data: List<MasterLokasiDto>)

data class CreateLokasiRequest(
    @SerializedName("nama_place") val namaPlace: String,
    val tipe: String = "OUTLET",
    val alamat: String? = null,
    val latitude: Double,
    val longitude: Double,
    val radius: Float = 100f,
    val timezone: String = "Asia/Jakarta"
)

data class UpdateLokasiRequest(
    @SerializedName("nama_place") val namaPlace: String? = null,
    val tipe: String? = null,
    val alamat: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radius: Float? = null,
    val timezone: String? = null,
    @SerializedName("is_active") val isActive: Boolean? = null
)

