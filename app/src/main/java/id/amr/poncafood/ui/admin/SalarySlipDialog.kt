package id.amr.poncafood.ui.admin

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import id.amr.poncafood.data.dto.SalaryReportItemDto
import id.amr.poncafood.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SalarySlipDialog(
    item: SalaryReportItemDto,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val todayDateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", Locale.forLanguageTag("id-ID")))
    val formatRupiah = { num: Int -> "Rp ${String.format(Locale.forLanguageTag("id-ID"), "%,d", num)}" }
    val terbilangStr = convertToTerbilang(item.totalGaji.toLong()) + " Rupiah"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .padding(vertical = 8.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Scrollable Slip Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // --- Header Perusahaan ---
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "PONCA FOOD",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black,
                            color = md_theme_light_primaryContainer,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Jl. Cabe V No.12, RT.2/RW.5, Pd. Cabe Ilir, Kec. Pamulang",
                            style = MaterialTheme.typography.bodySmall,
                            color = industrial_gray,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Kota Tangerang Selatan, Banten 15418",
                            style = MaterialTheme.typography.bodySmall,
                            color = industrial_gray,
                            textAlign = TextAlign.Center
                        )
                    }

                    HorizontalDivider(color = md_theme_light_outlineVariant, thickness = 1.5.dp)

                    // --- Judul & Meta Dokumen ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "SLIP GAJI KARYAWAN",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "No: INV/SLIP/${item.id}/${item.startDate?.replace("-", "") ?: "001"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = industrial_gray
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = md_theme_light_primaryContainer.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = todayDateStr,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = md_theme_light_primaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // --- Data Karyawan & Periode ---
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = surface_container_lowest,
                        border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Nama Karyawan:", style = MaterialTheme.typography.bodySmall, color = industrial_gray)
                                Text(item.nama ?: "-", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("NIK:", style = MaterialTheme.typography.bodySmall, color = industrial_gray)
                                Text(item.nik ?: "-", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Jabatan:", style = MaterialTheme.typography.bodySmall, color = industrial_gray)
                                Text(item.jabatan ?: "Karyawan", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Periode Gaji:", style = MaterialTheme.typography.bodySmall, color = industrial_gray)
                                Text("${item.startDate ?: "-"} s/d ${item.endDate ?: "-"}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // --- Rekap Kehadiran (4 Ringkasan) ---
                    Text("Rekap Kehadiran", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MiniStatBox("Hadir", "${item.totalHadir} hr", success_color, Modifier.weight(1f))
                        MiniStatBox("Telat", "${item.totalTelat} hr", warning_color, Modifier.weight(1f))
                        MiniStatBox("Izin", "${item.totalIzin} hr", Color(0xFF0288D1), Modifier.weight(1f))
                        MiniStatBox("Alpa", "${item.totalAlpa} hr", md_theme_light_error, Modifier.weight(1f))
                    }

                    // --- Tabel Perhitungan Gaji ---
                    Text("Rincian Gaji", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = surface_container_lowest,
                        border = androidx.compose.foundation.BorderStroke(1.dp, md_theme_light_outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Gaji Pokok / Hari", style = MaterialTheme.typography.bodySmall, color = industrial_gray)
                                Text(formatRupiah(item.gajiPerhari), style = MaterialTheme.typography.bodySmall)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Subtotal Kehadiran (${item.totalHadir} Hari)", style = MaterialTheme.typography.bodySmall, color = industrial_gray)
                                Text(formatRupiah(item.totalGaji), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            }
                            HorizontalDivider(color = md_theme_light_outlineVariant.copy(alpha = 0.3f))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Total Penerimaan Kotor", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                Text(formatRupiah(item.totalGaji), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // --- Take Home Pay Box ---
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = success_color.copy(alpha = 0.08f),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, success_color)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("TOTAL GAJI BERSIH (TAKE HOME PAY)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = success_color)
                            Text(
                                formatRupiah(item.totalGaji),
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Black,
                                color = success_color
                            )
                            Text("Terbilang: $terbilangStr", style = MaterialTheme.typography.labelSmall, color = industrial_gray, textAlign = TextAlign.Center)
                        }
                    }

                    // --- Tanda Tangan ---
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Penerima,", style = MaterialTheme.typography.bodySmall, color = industrial_gray)
                            Spacer(modifier = Modifier.height(40.dp))
                            Text(
                                "(${item.nama ?: "Karyawan"})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Finance Ponca Food,", style = MaterialTheme.typography.bodySmall, color = industrial_gray)
                            Spacer(modifier = Modifier.height(40.dp))
                            Text(
                                "( Finance Ponca Food )",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // --- Action Buttons (Cetak PDF & Tutup) ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Tutup", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            printSalarySlipHtml(context, item, todayDateStr, terbilangStr)
                        },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = md_theme_light_primaryContainer,
                            contentColor = md_theme_light_onPrimaryContainer
                        )
                    ) {
                        Text("🖨️ Cetak PDF", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatBox(label: String, value: String, color: Color, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.08f),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = industrial_gray)
        }
    }
}

private fun printSalarySlipHtml(context: Context, item: SalaryReportItemDto, todayStr: String, terbilangStr: String) {
    val formatRupiah = { num: Int -> "Rp ${String.format(Locale.forLanguageTag("id-ID"), "%,d", num)}" }
    val htmlContent = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8">
            <title>Slip Gaji - ${item.nama}</title>
            <style>
                body { font-family: sans-serif; padding: 24px; color: #333; }
                .header { text-align: center; border-bottom: 2px solid #ea580c; padding-bottom: 12px; margin-bottom: 16px; }
                .company-title { font-size: 22px; font-weight: bold; color: #ea580c; }
                .address { font-size: 11px; color: #666; margin-top: 4px; }
                .meta-table { width: 100%; margin-bottom: 16px; font-size: 13px; border-collapse: collapse; }
                .meta-table td { padding: 4px; }
                .section-title { font-weight: bold; font-size: 14px; margin-top: 16px; margin-bottom: 8px; color: #111; }
                .rekap-grid { width: 100%; border-collapse: collapse; margin-bottom: 16px; }
                .rekap-grid td { border: 1px solid #ddd; padding: 8px; text-align: center; font-size: 12px; }
                .table-gaji { width: 100%; border-collapse: collapse; margin-bottom: 20px; font-size: 13px; }
                .table-gaji th, .table-gaji td { border: 1px solid #ddd; padding: 8px; }
                .table-gaji th { background-color: #f3f4f6; text-align: left; }
                .total-box { border: 2px solid #16a34a; background-color: #f0fdf4; padding: 14px; text-align: center; border-radius: 8px; margin-bottom: 30px; }
                .total-amount { font-size: 24px; font-weight: bold; color: #16a34a; margin: 4px 0; }
                .signature-container { display: flex; justify-content: space-between; margin-top: 40px; }
                .sign-box { text-align: center; width: 40%; font-size: 12px; }
                .sign-space { height: 60px; }
            </style>
        </head>
        <body>
            <div class="header">
                <div class="company-title">PONCA FOOD</div>
                <div class="address">Jl. Cabe V No.12, RT.2/RW.5, Pd. Cabe Ilir, Kec. Pamulang</div>
                <div class="address">Kota Tangerang Selatan, Banten 15418</div>
            </div>

            <h3 style="text-align: center; margin-bottom: 20px;">SLIP GAJI KARYAWAN</h3>

            <table class="meta-table">
                <tr>
                    <td width="15%"><strong>Nama</strong></td>
                    <td width="35%">: ${item.nama ?: "-"}</td>
                    <td width="15%"><strong>No. Slip</strong></td>
                    <td width="35%">: INV/SLIP/${item.id}/${item.startDate?.replace("-", "") ?: "001"}</td>
                </tr>
                <tr>
                    <td><strong>NIK</strong></td>
                    <td>: ${item.nik ?: "-"}</td>
                    <td><strong>Tanggal Cetak</strong></td>
                    <td>: $todayStr</td>
                </tr>
                <tr>
                    <td><strong>Jabatan</strong></td>
                    <td>: ${item.jabatan ?: "Karyawan"}</td>
                    <td><strong>Periode Gaji</strong></td>
                    <td>: ${item.startDate ?: "-"} s/d ${item.endDate ?: "-"}</td>
                </tr>
            </table>

            <div class="section-title">Rekap Kehadiran</div>
            <table class="rekap-grid">
                <tr>
                    <td><strong>Hadir</strong><br>${item.totalHadir} Hari</td>
                    <td><strong>Terlambat</strong><br>${item.totalTelat} Hari</td>
                    <td><strong>Izin</strong><br>${item.totalIzin} Hari</td>
                    <td><strong>Alpa</strong><br>${item.totalAlpa} Hari</td>
                </tr>
            </table>

            <div class="section-title">Rincian Gaji & Penerimaan</div>
            <table class="table-gaji">
                <thead>
                    <tr>
                        <th>Komponen</th>
                        <th>Keterangan</th>
                        <th style="text-align: right;">Jumlah</th>
                    </tr>
                </thead>
                <tbody>
                    <tr>
                        <td>Gaji Pokok Harian</td>
                        <td>${formatRupiah(item.gajiPerhari)} / Hari</td>
                        <td style="text-align: right;">${formatRupiah(item.gajiPerhari)}</td>
                    </tr>
                    <tr>
                        <td>Subtotal Kehadiran</td>
                        <td>${item.totalHadir} Hari Hadir Kerja</td>
                        <td style="text-align: right;">${formatRupiah(item.totalGaji)}</td>
                    </tr>
                    <tr style="font-weight: bold; background-color: #f9fafb;">
                        <td colspan="2">Total Penerimaan Kotor</td>
                        <td style="text-align: right;">${formatRupiah(item.totalGaji)}</td>
                    </tr>
                </tbody>
            </table>

            <div class="total-box">
                <div style="font-size: 11px; font-weight: bold; color: #16a34a;">TOTAL GAJI BERSIH (TAKE HOME PAY)</div>
                <div class="total-amount">${formatRupiah(item.totalGaji)}</div>
                <div style="font-size: 11px; color: #555;">Terbilang: $terbilangStr</div>
            </div>

            <table style="width: 100%; margin-top: 40px; text-align: center; font-size: 12px;">
                <tr>
                    <td width="50%">
                        Penerima,<br><br><br><br>
                        <strong>(${item.nama ?: "Karyawan"})</strong>
                    </td>
                    <td width="50%">
                        Tangerang Selatan, ${todayStr}<br>
                        <strong>Finance Ponca Food</strong>,<br><br><br><br>
                        <strong>( Finance Ponca Food )</strong>
                    </td>
                </tr>
            </table>
        </body>
        </html>
    """.trimIndent()

    val webView = WebView(context)
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView?, url: String?) {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
            val printAdapter = webView.createPrintDocumentAdapter("Slip_Gaji_${item.nama}")
            val jobName = "Slip Gaji - ${item.nama}"
            printManager.print(jobName, printAdapter, PrintAttributes.Builder().build())
        }
    }
    webView.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
}

private fun convertToTerbilang(number: Long): String {
    val absNum = kotlin.math.abs(number)
    val angka = arrayOf("", "Satu", "Dua", "Tiga", "Empat", "Lima", "Enam", "Tujuh", "Delapan", "Sembilan", "Sepuluh", "Sebelas")
    return when {
        absNum < 12 -> " " + angka[absNum.toInt()]
        absNum < 20 -> convertToTerbilang(absNum - 10) + " Belas"
        absNum < 100 -> convertToTerbilang(absNum / 10) + " Puluh" + convertToTerbilang(absNum % 10)
        absNum < 200 -> " Seratus" + convertToTerbilang(absNum - 100)
        absNum < 1000 -> convertToTerbilang(absNum / 100) + " Ratus" + convertToTerbilang(absNum % 100)
        absNum < 2000 -> " Seribu" + convertToTerbilang(absNum - 1000)
        absNum < 1000000 -> convertToTerbilang(absNum / 1000) + " Ribu" + convertToTerbilang(absNum % 1000)
        absNum < 1000000000 -> convertToTerbilang(absNum / 1000000) + " Juta" + convertToTerbilang(absNum % 1000000)
        else -> ""
    }.trim()
}
