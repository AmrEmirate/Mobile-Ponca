package id.amr.poncafood.ui.admin

import androidx.compose.foundation.BorderStroke

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Base64
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import id.amr.poncafood.R
import id.amr.poncafood.data.dto.SalaryReportItemDto
import java.io.ByteArrayOutputStream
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
    val formatRupiah = { num: Number -> "Rp ${String.format(Locale.forLanguageTag("id-ID"), "%,d", num.toLong())}" }

    // --- State Opsi Komponen Slip Gaji ---
    var includeUangMakan by remember { mutableStateOf(true) }
    var includeUangTransport by remember { mutableStateOf(true) }
    var insentifInput by remember { mutableStateOf("0") }

    // Kalkulasi Dinamis dengan Long untuk mencegah integer overflow
    val totalUangMakan = if (includeUangMakan) item.totalHadir.toLong() * 15000L else 0L
    val totalUangTransport = if (includeUangTransport) item.totalHadir.toLong() * 10000L else 0L
    val insentifValue = insentifInput.filter { it.isDigit() }.take(10).toLongOrNull() ?: 0L

    val totalTakeHomePay = item.totalGaji.toLong() + totalUangMakan + totalUangTransport + insentifValue
    val terbilangStr = convertToTerbilang(totalTakeHomePay) + " Rupiah"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .padding(vertical = 8.dp),
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            shadowElevation = 6.dp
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // --- Form Pengaturan Komponen Gaji Sebelum Cetak ---
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "⚙️ Pengaturan Komponen Gaji Slip",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = includeUangMakan,
                                    onCheckedChange = { includeUangMakan = it }
                                )
                                Text(
                                    text = "Uang Makan (Rp 15.000 / hari × ${item.totalHadir} hari = ${formatRupiah(item.totalHadir * 15000)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Black
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = includeUangTransport,
                                    onCheckedChange = { includeUangTransport = it }
                                )
                                Text(
                                    text = "Uang Transport (Rp 10.000 / hari × ${item.totalHadir} hari = ${formatRupiah(item.totalHadir * 10000)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Black
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Insentif Tambahan (Rp):",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.Black
                                )
                                OutlinedTextField(
                                    value = insentifInput,
                                    onValueChange = { newValue ->
                                        if (newValue.all { it.isDigit() } && newValue.length <= 10) {
                                            insentifInput = newValue
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).height(50.dp),
                                    textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                                    placeholder = { Text("0", fontSize = 13.sp) }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // --- Header Kop Perusahaan (Logo Pojok Kiri + Teks Sejajar Ke Atas) ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_ponca),
                            contentDescription = "Logo Ponca Food",
                            modifier = Modifier.height(50.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "PONCA FOOD",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = Color.Black,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Jl. Cabe V No.12, RT.2/RW.5, Pd. Cabe Ilir, Pamulang",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.DarkGray
                            )
                            Text(
                                text = "Tangerang Selatan, Banten 15418",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.DarkGray
                            )
                        }
                    }

                    // Double line separator
                    Column {
                        HorizontalDivider(color = Color.Black, thickness = 2.dp)
                        Spacer(modifier = Modifier.height(2.dp))
                        HorizontalDivider(color = Color.Black, thickness = 1.dp)
                    }

                    // --- Title ---
                    Text(
                        text = "SLIP GAJI KARYAWAN",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = Color.Black,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // --- Table Metadata Karyawan ---
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.Black, RoundedCornerShape(4.dp))
                            .background(Color.White)
                            .padding(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text("No. Invoice", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                Text(": INV/SLIP/${item.id}/${item.startDate?.replace("-", "") ?: "001"}", modifier = Modifier.weight(2f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text("Nama Karyawan", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                Text(": ${item.nama ?: "-"}", modifier = Modifier.weight(2f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text("NIK / Jabatan", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                Text(": ${item.nik ?: "-"} / ${item.jabatan ?: "Karyawan"}", modifier = Modifier.weight(2f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text("Periode Gaji", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                Text(": ${item.startDate ?: "-"} s/d ${item.endDate ?: "-"}", modifier = Modifier.weight(2f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // --- Rekap Kehadiran ---
                    Text("1. REKAP KEHADIRAN", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.Black)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.Black, RoundedCornerShape(4.dp))
                            .background(Color(0xFFF8F8F8))
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BwStatCol("Hadir", "${item.totalHadir} Hari")
                        BwStatCol("Terlambat", "${item.totalTelat} Hari")
                        BwStatCol("Izin/Sakit", "${item.totalIzin} Hari")
                        BwStatCol("Alpa", "${item.totalAlpa} Hari")
                    }

                    // --- Tabel Rincian Gaji (Penerimaan vs Potongan) ---
                    Text("2. RINCIAN GAJI & PENERIMAAN", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.Black)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.Black, RoundedCornerShape(4.dp))
                    ) {
                        Column {
                            // Table Header
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFE0E0E0))
                                    .padding(8.dp)
                            ) {
                                Text("KOMPONEN PENERIMAAN", modifier = Modifier.weight(2f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text("JUMLAH", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                            }
                            HorizontalDivider(color = Color.Black, thickness = 1.dp)

                            // Rows
                            TableRowItem("Gaji Pokok / Hari", formatRupiah(item.gajiPerhari))
                            HorizontalDivider(color = Color.LightGray)
                            TableRowItem("Subtotal Kehadiran (${item.totalHadir} Hari Kerja)", formatRupiah(item.totalGaji))
                            
                            if (includeUangMakan) {
                                HorizontalDivider(color = Color.LightGray)
                                TableRowItem("Uang Makan (${item.totalHadir} Hari × Rp 15.000)", formatRupiah(totalUangMakan))
                            }

                            if (includeUangTransport) {
                                HorizontalDivider(color = Color.LightGray)
                                TableRowItem("Uang Transport (${item.totalHadir} Hari × Rp 10.000)", formatRupiah(totalUangTransport))
                            }

                            if (insentifValue > 0) {
                                HorizontalDivider(color = Color.LightGray)
                                TableRowItem("Insentif Tambahan", formatRupiah(insentifValue))
                            }

                            HorizontalDivider(color = Color.Black, thickness = 1.dp)
                            
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF5F5F5))
                                    .padding(8.dp)
                            ) {
                                Text("TOTAL PENERIMAAN KOTOR", modifier = Modifier.weight(2f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(formatRupiah(totalTakeHomePay), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                            }
                        }
                    }

                    // --- Take Home Pay Box (Hitam Putih Standar) ---
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, Color.Black, RoundedCornerShape(4.dp))
                            .background(Color(0xFFF0F0F0))
                            .padding(12.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("TOTAL GAJI BERSIH (TAKE HOME PAY)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.Black)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                formatRupiah(totalTakeHomePay),
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Black,
                                color = Color.Black
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("Terbilang: $terbilangStr", style = MaterialTheme.typography.labelSmall, color = Color.DarkGray, textAlign = TextAlign.Center)
                        }
                    }

                    // --- Tanda Tangan Block ---
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("Penerima,", style = MaterialTheme.typography.bodySmall, color = Color.Black)
                            Spacer(modifier = Modifier.height(44.dp))
                            Text("(${item.nama ?: "Karyawan"})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("Tangerang Selatan, $todayDateStr", style = MaterialTheme.typography.bodySmall, color = Color.Black)
                            Text("Finance Ponca Food,", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(30.dp))
                            Text("( Finance Ponca Food )", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color.Black)
                    ) {
                        Text("Tutup", fontWeight = FontWeight.Bold, color = Color.Black)
                    }

                    Button(
                        onClick = {
                            printSalarySlipHtml(
                                context = context,
                                item = item,
                                todayStr = todayDateStr,
                                terbilangStr = terbilangStr,
                                includeUangMakan = includeUangMakan,
                                totalUangMakan = totalUangMakan,
                                includeUangTransport = includeUangTransport,
                                totalUangTransport = totalUangTransport,
                                insentifValue = insentifValue,
                                totalTakeHomePay = totalTakeHomePay
                            )
                        },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Black,
                            contentColor = Color.White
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
private fun BwStatCol(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.DarkGray)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Color.Black)
    }
}

@Composable
private fun TableRowItem(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
    ) {
        Text(label, modifier = Modifier.weight(2f), style = MaterialTheme.typography.bodySmall, color = Color.Black)
        Text(value, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, color = Color.Black)
    }
}

private fun printSalarySlipHtml(
    context: Context,
    item: SalaryReportItemDto,
    todayStr: String,
    terbilangStr: String,
    includeUangMakan: Boolean,
    totalUangMakan: Long,
    includeUangTransport: Boolean,
    totalUangTransport: Long,
    insentifValue: Long,
    totalTakeHomePay: Long
) {
    val formatRupiah = { num: Number -> "Rp ${String.format(Locale.forLanguageTag("id-ID"), "%,d", num.toLong())}" }

    // Encode drawable/logo_ponca to base64 PNG data URL
    val logoBase64 = try {
        val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.logo_ponca)
        val byteArrayOutputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, byteArrayOutputStream)
        val byteArray = byteArrayOutputStream.toByteArray()
        "data:image/png;base64," + Base64.encodeToString(byteArray, Base64.NO_WRAP)
    } catch (e: Exception) { "" }

    val htmlContent = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8">
            <title>Slip Gaji - ${item.nama}</title>
            <style>
                @page { size: A4; margin: 15mm; }
                body { font-family: 'Helvetica Neue', Arial, sans-serif; color: #000; background: #fff; line-height: 1.4; padding: 10px; }
                .kop { display: flex; align-items: center; justify-content: flex-start; margin-bottom: 10px; }
                .logo { height: 48px; margin-right: 14px; }
                .kop-text { text-align: left; }
                .company-title { font-size: 20px; font-weight: 900; letter-spacing: 1px; color: #000; text-transform: uppercase; margin: 0; line-height: 1.1; }
                .address { font-size: 11px; color: #333; margin-top: 2px; }
                .double-divider { border-top: 2px solid #000; border-bottom: 1px solid #000; height: 2px; margin: 10px 0 16px 0; }
                .doc-title { text-align: center; font-size: 16px; font-weight: bold; text-transform: uppercase; margin-bottom: 14px; letter-spacing: 0.5px; }
                .meta-table { width: 100%; border-collapse: collapse; margin-bottom: 16px; font-size: 12px; border: 1px solid #000; }
                .meta-table td { padding: 6px 10px; }
                .section-header { font-size: 12px; font-weight: bold; text-transform: uppercase; margin-top: 14px; margin-bottom: 6px; border-bottom: 1px solid #000; padding-bottom: 2px; }
                .rekap-table { width: 100%; border-collapse: collapse; margin-bottom: 16px; font-size: 12px; }
                .rekap-table th, .rekap-table td { border: 1px solid #000; padding: 6px; text-align: center; }
                .rekap-table th { background-color: #f0f0f0; }
                .gaji-table { width: 100%; border-collapse: collapse; margin-bottom: 16px; font-size: 12px; }
                .gaji-table th, .gaji-table td { border: 1px solid #000; padding: 7px 10px; }
                .gaji-table th { background-color: #e0e0e0; text-align: left; }
                .thp-box { border: 2px solid #000; background-color: #f5f5f5; padding: 12px; text-align: center; margin-bottom: 24px; }
                .thp-title { font-size: 11px; font-weight: bold; letter-spacing: 0.5px; }
                .thp-amount { font-size: 22px; font-weight: 900; margin: 4px 0; }
                .terbilang { font-size: 11px; font-style: italic; color: #333; }
                .sign-table { width: 100%; margin-top: 30px; font-size: 12px; border-collapse: collapse; page-break-inside: avoid; }
                .sign-table td { text-align: center; vertical-align: top; }
                .sign-space { height: 58px; }
            </style>
        </head>
        <body>
            <div class="kop">
                ${if (logoBase64.isNotEmpty()) "<img class='logo' src='$logoBase64' alt='Ponca Food'>" else ""}
                <div class="kop-text">
                    <div class="company-title">PONCA FOOD</div>
                    <div class="address">Jl. Cabe V No.12, RT.2/RW.5, Pd. Cabe Ilir, Kec. Pamulang</div>
                    <div class="address">Kota Tangerang Selatan, Banten 15418</div>
                </div>
            </div>

            <div class="double-divider"></div>

            <div class="doc-title">SLIP GAJI KARYAWAN</div>

            <table class="meta-table">
                <tr>
                    <td width="20%"><strong>No. Invoice</strong></td>
                    <td width="30%">: INV/SLIP/${item.id}/${item.startDate?.replace("-", "") ?: "001"}</td>
                    <td width="20%"><strong>Tanggal Cetak</strong></td>
                    <td width="30%">: $todayStr</td>
                </tr>
                <tr>
                    <td><strong>Nama Karyawan</strong></td>
                    <td>: ${item.nama ?: "-"}</td>
                    <td><strong>Periode Gaji</strong></td>
                    <td>: ${item.startDate ?: "-"} s/d ${item.endDate ?: "-"}</td>
                </tr>
                <tr>
                    <td><strong>NIK / Jabatan</strong></td>
                    <td colspan="3">: ${item.nik ?: "-"} / ${item.jabatan ?: "Karyawan"}</td>
                </tr>
            </table>

            <div class="section-header">1. Rekap Kehadiran</div>
            <table class="rekap-table">
                <thead>
                    <tr>
                        <th>Hadir</th>
                        <th>Terlambat</th>
                        <th>Izin / Sakit</th>
                        <th>Alpa</th>
                    </tr>
                </thead>
                <tbody>
                    <tr>
                        <td><strong>${item.totalHadir} Hari</strong></td>
                        <td><strong>${item.totalTelat} Hari</strong></td>
                        <td><strong>${item.totalIzin} Hari</strong></td>
                        <td><strong>${item.totalAlpa} Hari</strong></td>
                    </tr>
                </tbody>
            </table>

            <div class="section-header">2. Rincian Gaji & Penerimaan</div>
            <table class="gaji-table">
                <thead>
                    <tr>
                        <th>Komponen Penerimaan</th>
                        <th style="text-align: right;">Jumlah (Rp)</th>
                    </tr>
                </thead>
                <tbody>
                    <tr>
                        <td>Gaji Pokok / Hari (${formatRupiah(item.gajiPerhari)})</td>
                        <td style="text-align: right;">${formatRupiah(item.gajiPerhari)}</td>
                    </tr>
                    <tr>
                        <td>Subtotal Kehadiran (${item.totalHadir} Hari Kerja)</td>
                        <td style="text-align: right;">${formatRupiah(item.totalGaji)}</td>
                    </tr>
                    ${if (includeUangMakan) "<tr><td>Uang Makan (${item.totalHadir} Hari &times; Rp 15.000)</td><td style='text-align: right;'>${formatRupiah(totalUangMakan)}</td></tr>" else ""}
                    ${if (includeUangTransport) "<tr><td>Uang Transport (${item.totalHadir} Hari &times; Rp 10.000)</td><td style='text-align: right;'>${formatRupiah(totalUangTransport)}</td></tr>" else ""}
                    ${if (insentifValue > 0) "<tr><td>Insentif Tambahan</td><td style='text-align: right;'>${formatRupiah(insentifValue)}</td></tr>" else ""}
                    <tr style="font-weight: bold; background-color: #f0f0f0;">
                        <td>TOTAL PENERIMAAN KOTOR</td>
                        <td style="text-align: right;">${formatRupiah(totalTakeHomePay)}</td>
                    </tr>
                </tbody>
            </table>

            <div class="thp-box">
                <div class="thp-title">TOTAL GAJI BERSIH (TAKE HOME PAY)</div>
                <div class="thp-amount">${formatRupiah(totalTakeHomePay)}</div>
                <div class="terbilang">Terbilang: $terbilangStr</div>
            </div>

            <table class="sign-table">
                <tr>
                    <td style="width: 48%;">
                        <div style="visibility: hidden;">Tangerang Selatan, $todayStr</div>
                        <div>Penerima (Karyawan),</div>
                        <div class="sign-space"></div>
                        <div><strong>( ${item.nama ?: "Karyawan"} )</strong></div>
                    </td>
                    <td style="width: 4%;"></td>
                    <td style="width: 48%;">
                        <div>Tangerang Selatan, $todayStr</div>
                        <div>Finance Ponca Food,</div>
                        <div class="sign-space"></div>
                        <div><strong>( Finance / Manager )</strong></div>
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
        absNum == 0L -> "Nol"
        absNum < 12 -> " " + angka[absNum.toInt()]
        absNum < 20 -> convertToTerbilang(absNum - 10) + " Belas"
        absNum < 100 -> convertToTerbilang(absNum / 10) + " Puluh" + convertToTerbilang(absNum % 10)
        absNum < 200 -> " Seratus" + convertToTerbilang(absNum - 100)
        absNum < 1000 -> convertToTerbilang(absNum / 100) + " Ratus" + convertToTerbilang(absNum % 100)
        absNum < 2000 -> " Seribu" + convertToTerbilang(absNum - 1000)
        absNum < 1000000 -> convertToTerbilang(absNum / 1000) + " Ribu" + convertToTerbilang(absNum % 1000)
        absNum < 1000000000 -> convertToTerbilang(absNum / 1000000) + " Juta" + convertToTerbilang(absNum % 1000000)
        absNum < 1000000000000L -> convertToTerbilang(absNum / 1000000000) + " Miliar" + convertToTerbilang(absNum % 1000000000)
        else -> ""
    }.trim()
}
