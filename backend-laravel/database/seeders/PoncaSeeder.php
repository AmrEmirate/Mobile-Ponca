<?php

namespace Database\Seeders;

use App\Models\Absensi;
use App\Models\Izin;
use App\Models\MasterLokasi;
use App\Models\User;
use Carbon\Carbon;
use Illuminate\Database\Seeder;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Hash;

class PoncaSeeder extends Seeder
{
    /**
     * Run the database seeds.
     */
    public function run(): void
    {
        // Disable Foreign Key checks before truncation
        DB::statement('SET FOREIGN_KEY_CHECKS=0;');
        Absensi::truncate();
        Izin::truncate();
        MasterLokasi::truncate();
        User::truncate();
        DB::statement('SET FOREIGN_KEY_CHECKS=1;');

        // 1. Seed Master Lokasi (10 Data Dummy)
        $locations = [
            [
                'id' => 1,
                'nama_place' => 'PONCA FOOD HQ',
                'latitude' => -6.200000,
                'longitude' => 106.816667,
                'radius' => 500.0,
            ],
            [
                'id' => 2,
                'nama_place' => 'Cabang Jakarta Selatan',
                'latitude' => -6.260700,
                'longitude' => 106.810600,
                'radius' => 300.0,
            ],
            [
                'id' => 3,
                'nama_place' => 'Cabang Jakarta Barat',
                'latitude' => -6.168300,
                'longitude' => 106.758900,
                'radius' => 300.0,
            ],
            [
                'id' => 4,
                'nama_place' => 'Cabang Bandung Utama',
                'latitude' => -6.917500,
                'longitude' => 107.619100,
                'radius' => 400.0,
            ],
            [
                'id' => 5,
                'nama_place' => 'Cabang Surabaya Center',
                'latitude' => -7.257500,
                'longitude' => 112.752100,
                'radius' => 400.0,
            ],
            [
                'id' => 6,
                'nama_place' => 'Cabang Semarang Kota',
                'latitude' => -6.966700,
                'longitude' => 110.416700,
                'radius' => 300.0,
            ],
            [
                'id' => 7,
                'nama_place' => 'Cabang Medan Merdeka',
                'latitude' => -3.595200,
                'longitude' => 98.672200,
                'radius' => 300.0,
            ],
            [
                'id' => 8,
                'nama_place' => 'Cabang Makassar Pantai',
                'latitude' => -5.147700,
                'longitude' => 119.432700,
                'radius' => 300.0,
            ],
            [
                'id' => 9,
                'nama_place' => 'Cabang Bali Denpasar',
                'latitude' => -8.409500,
                'longitude' => 115.188900,
                'radius' => 500.0,
            ],
            [
                'id' => 10,
                'nama_place' => 'Gudang Logistik Depok',
                'latitude' => -6.402500,
                'longitude' => 106.794200,
                'radius' => 500.0,
            ],
        ];

        foreach ($locations as $loc) {
            MasterLokasi::create($loc);
        }

        // 2. Seed Users (Admin amremirate03@gmail.com, Admin poncafood, Scanner, & 10 Karyawan)
        $hashedPassword = Hash::make('password123');

        // Main Admin User
        $adminPrimary = User::create([
            'nik' => 'ADM001',
            'email' => 'amremirate03@gmail.com',
            'nama' => 'Amr Emirate (Admin Utama)',
            'jabatan' => 'Administrator Utama',
            'password' => Hash::make('admin123'),
            'role' => 'ADMIN',
            'is_active' => true,
            'gaji_perhari' => 200000,
            'hari_kerja' => 'Senin,Selasa,Rabu,Kamis,Jumat',
            'jam_masuk_kerja' => '08:00',
            'jam_keluar_kerja' => '17:00',
            'face_reverification_status' => 'NONE',
        ]);

        // Secondary Admin User
        User::create([
            'nik' => 'ADM002',
            'email' => 'admin@poncafood.com',
            'nama' => 'Admin Ponca',
            'jabatan' => 'Administrator',
            'password' => Hash::make('admin123'),
            'role' => 'ADMIN',
            'is_active' => true,
            'gaji_perhari' => 150000,
            'hari_kerja' => 'Senin,Selasa,Rabu,Kamis,Jumat',
            'jam_masuk_kerja' => '08:00',
            'jam_keluar_kerja' => '17:00',
            'face_reverification_status' => 'NONE',
        ]);

        // Scanner User
        $scanner = User::create([
            'nik' => 'SCN001',
            'email' => 'scanner@poncafood.com',
            'nama' => 'Scanner Device',
            'jabatan' => 'Operator Scanner Absensi',
            'password' => Hash::make('scanner123'),
            'role' => 'SCANNER',
            'is_active' => true,
            'gaji_perhari' => 100000,
            'hari_kerja' => 'Senin,Selasa,Rabu,Kamis,Jumat,Sabtu,Minggu',
            'jam_masuk_kerja' => '07:00',
            'jam_keluar_kerja' => '18:00',
            'face_reverification_status' => 'NONE',
        ]);

        // 10 Karyawan Users
        $employeesData = [
            [
                'nik' => '0726001',
                'email' => 'karyawan@poncafood.com',
                'nama' => 'Budi Santoso',
                'jabatan' => 'Staf Produksi',
                'password' => Hash::make('karyawan123'),
                'role' => 'KARYAWAN',
                'is_active' => true,
                'gaji_perhari' => 100000,
            ],
            [
                'nik' => '0726002',
                'email' => 'siti@poncafood.com',
                'nama' => 'Siti Rahma',
                'jabatan' => 'Staf Quality Control',
                'password' => $hashedPassword,
                'role' => 'KARYAWAN',
                'is_active' => true,
                'gaji_perhari' => 120000,
            ],
            [
                'nik' => '0726003',
                'email' => 'ahmad@poncafood.com',
                'nama' => 'Ahmad Hidayat',
                'jabatan' => 'Staf Logistik',
                'password' => $hashedPassword,
                'role' => 'KARYAWAN',
                'is_active' => true,
                'gaji_perhari' => 110000,
            ],
            [
                'nik' => '0726004',
                'email' => 'dewi@poncafood.com',
                'nama' => 'Dewi Lestari',
                'jabatan' => 'Admin Keuangan',
                'password' => $hashedPassword,
                'role' => 'KARYAWAN',
                'is_active' => true,
                'gaji_perhari' => 130000,
            ],
            [
                'nik' => '0726005',
                'email' => 'eko@poncafood.com',
                'nama' => 'Eko Prasetyo',
                'jabatan' => 'Supervisor Gudang',
                'password' => $hashedPassword,
                'role' => 'KARYAWAN',
                'is_active' => true,
                'gaji_perhari' => 140000,
            ],
            [
                'nik' => '0726006',
                'email' => 'fajar@poncafood.com',
                'nama' => 'Fajar Nugraha',
                'jabatan' => 'Operator Mesin',
                'password' => $hashedPassword,
                'role' => 'KARYAWAN',
                'is_active' => true,
                'gaji_perhari' => 105000,
            ],
            [
                'nik' => '0726007',
                'email' => 'gita@poncafood.com',
                'nama' => 'Gita Gutawa',
                'jabatan' => 'Staf HR & GA',
                'password' => $hashedPassword,
                'role' => 'KARYAWAN',
                'is_active' => true,
                'gaji_perhari' => 125000,
            ],
            [
                'nik' => '0726008',
                'email' => 'hendra@poncafood.com',
                'nama' => 'Hendra Wijaya',
                'jabatan' => 'Driver Distribusi',
                'password' => $hashedPassword,
                'role' => 'KARYAWAN',
                'is_active' => true,
                'gaji_perhari' => 115000,
            ],
            [
                'nik' => '0726009',
                'email' => 'indah@poncafood.com',
                'nama' => 'Indah Permata',
                'jabatan' => 'Staf Pemasaran',
                'password' => $hashedPassword,
                'role' => 'KARYAWAN',
                'is_active' => true,
                'gaji_perhari' => 110000,
            ],
            [
                'nik' => '0726010',
                'email' => 'joko@poncafood.com',
                'nama' => 'Joko Susilo',
                'jabatan' => 'Staf Maintenance',
                'password' => $hashedPassword,
                'role' => 'KARYAWAN',
                'is_active' => true,
                'gaji_perhari' => 105000,
            ],
        ];

        $karyawanList = [];
        foreach ($employeesData as $empData) {
            $empData['hari_kerja'] = 'Senin,Selasa,Rabu,Kamis,Jumat';
            $empData['jam_masuk_kerja'] = '08:00';
            $empData['jam_keluar_kerja'] = '17:00';
            $empData['face_reverification_status'] = 'NONE';
            $karyawanList[] = User::create($empData);
        }

        // 3. Seed Absensis (15 Data Dummy)
        $today = Carbon::today('Asia/Jakarta');
        $statuses = ['TEPAT_WAKTU', 'TEPAT_WAKTU', 'TERLAMBAT', 'TEPAT_WAKTU', 'ALPA'];

        $absensiCount = 0;
        for ($day = 10; $day >= 1; $day--) {
            $tgl = $today->copy()->subDays($day);
            foreach ($karyawanList as $index => $emp) {
                if (($index + $day) % 2 == 0) {
                    $st = $statuses[($day + $index) % count($statuses)];
                    $waktuMasuk = $st === 'ALPA' ? null : $tgl->copy()->setTime(7, 50)->addMinutes(($index * 5) % 40);
                    $waktuKeluar = $st === 'ALPA' ? null : $tgl->copy()->setTime(17, 00)->addMinutes(($index * 3) % 30);

                    Absensi::create([
                        'user_id' => $emp->id,
                        'scanner_id' => $scanner->id,
                        'tanggal' => $tgl->toDateString(),
                        'waktu_masuk' => $waktuMasuk,
                        'waktu_keluar' => $waktuKeluar,
                        'status' => $st,
                        'lat_masuk' => -6.200000 + ($index * 0.0001),
                        'lng_masuk' => 106.816667 + ($index * 0.0001),
                    ]);
                    $absensiCount++;
                    if ($absensiCount >= 15) break 2;
                }
            }
        }

        // 4. Seed Izins (12 Data Dummy)
        $jenisIzinList = ['Sakit', 'Cuti Tahunan', 'Izin Urusan Keluarga', 'Izin Khusus'];
        $statusIzinList = ['APPROVED', 'PENDING', 'REJECTED', 'APPROVED'];

        for ($i = 0; $i < 12; $i++) {
            $emp = $karyawanList[$i % count($karyawanList)];
            $tglIzin = $today->copy()->subDays($i + 1);

            Izin::create([
                'user_id' => $emp->id,
                'jenis_izin' => $jenisIzinList[$i % count($jenisIzinList)],
                'deskripsi' => 'Pengajuan izin dummy #' . ($i + 1) . ' oleh ' . $emp->nama,
                'status' => $statusIzinList[$i % count($statusIzinList)],
                'tanggal' => $tglIzin->toDateString(),
            ]);
        }
    }
}
