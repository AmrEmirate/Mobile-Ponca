package id.amr.poncaabsensi.data.dto

import com.google.gson.annotations.SerializedName

data class EmployeeDto(
    val id: Int,
    val nik: String = "",
    val nama: String = "",
    val email: String = "",
    val jabatan: String? = "",
    val role: String? = "KARYAWAN",
    @SerializedName("is_active", alternate = ["isActive"]) val isActive: Boolean = true,
    @SerializedName("gaji_perhari", alternate = ["gajiPerhari"]) val gajiPerhari: Int = 0,
    @SerializedName("hari_kerja", alternate = ["hariKerja"]) val hariKerja: String? = "Senin,Selasa,Rabu,Kamis,Jumat",
    @SerializedName("jam_masuk_kerja", alternate = ["jamMasukKerja"]) val jamMasukKerja: String? = "08:00",
    @SerializedName("jam_keluar_kerja", alternate = ["jamKeluarKerja"]) val jamKeluarKerja: String? = "17:00",
    @SerializedName("foto_profil", alternate = ["fotoProfil"]) val fotoProfil: String? = null,
    @SerializedName("master_lokasi_id", alternate = ["masterLokasiId"]) val masterLokasiId: Int? = null,
    @SerializedName("master_lokasi", alternate = ["masterLokasi"]) val masterLokasi: MasterLokasiDto? = null
)

data class KaryawanDto(
    val id: Int,
    val nik: String? = null,
    val nama: String? = null,
    val jabatan: String? = null,
    val fotoProfil: String? = null,
    val hasFotoReferensi: Boolean = false,
    val masterLokasiId: Int? = null,
    val hasCheckedIn: Boolean = false,
    val hasCheckedOut: Boolean = false
)

data class EmployeeListResponse(val data: List<EmployeeDto>)

data class EmployeeResponse(val message: String, val data: EmployeeDto?)
data class CreateEmployeeRequest(val nik: String, val nama: String, val email: String, val jabatan: String, val password: String = "PoncaAbsensi001", val gajiPerhari: Int = 0, val hariKerja: String = "Senin,Selasa,Rabu,Kamis,Jumat", val jamMasukKerja: String = "08:00", val jamKeluarKerja: String = "17:00", val masterLokasiId: Int? = null)
data class UpdateEmployeeRequest(val nik: String, val nama: String, val email: String, val jabatan: String, val password: String? = null, @SerializedName("is_active") val isActive: Boolean = true, val gajiPerhari: Int? = null, val hariKerja: String? = null, val jamMasukKerja: String? = null, val jamKeluarKerja: String? = null, val masterLokasiId: Int? = null)
data class SimpleMessageResponse(val message: String)

data class ReportUserDto(
    val id: Int? = null,
    val nik: String? = null,
    val nama: String? = null,
    val jabatan: String? = null,
    val role: String? = null,
    val fotoProfil: String? = null
)

data class ReportItemDto(
    val id: Int,
    val tanggal: String? = null,
    val waktuMasuk: String? = null,
    val waktuKeluar: String? = null,
    val latMasuk: Double? = null,
    val lngMasuk: Double? = null,
    val latKeluar: Double? = null,
    val lngKeluar: Double? = null,
    val alamatMasuk: String? = null,
    val alamatKeluar: String? = null,
    val fotoMasuk: String? = null,
    val fotoKeluar: String? = null,
    val status: String? = null,
    val keteranganIzin: String? = null,
    val user: ReportUserDto? = null
)
data class ReportResponse(val data: List<ReportItemDto>)

data class SalaryReportItemDto(
    val id: Int,
    val nik: String? = null,
    val nama: String? = null,
    val fotoProfil: String? = null,
    val jabatan: String? = null,
    val gajiPerhari: Int = 0,
    val totalHadir: Int = 0,
    val totalTelat: Int = 0,
    val totalIzin: Int = 0,
    val totalAlpa: Int = 0,
    val totalGaji: Int = 0,
    val startDate: String? = null,
    val endDate: String? = null
)

data class SalaryReportResponse(val data: List<SalaryReportItemDto>)

data class NextNikResponse(val nik: String? = null)

