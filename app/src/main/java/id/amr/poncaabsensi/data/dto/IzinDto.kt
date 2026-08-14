package id.amr.poncaabsensi.data.dto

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
