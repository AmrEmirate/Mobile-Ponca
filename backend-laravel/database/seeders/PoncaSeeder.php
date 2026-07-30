<?php

namespace Database\Seeders;

use App\Models\Absensi;
use App\Models\Izin;
use App\Models\MasterLokasi;
use App\Models\User;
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

        // 1. Seed Master Lokasi (Pabrik & Outlets)
        $pabrikHq = MasterLokasi::create([
            'id' => 1,
            'nama_place' => 'PONCA FOOD HQ (Pabrik Utama)',
            'tipe' => 'PABRIK',
            'alamat' => 'Jl. Industri Food No. 1, Jakarta',
            'latitude' => -6.200000,
            'longitude' => 106.816667,
            'radius' => 500.0,
            'is_active' => true,
        ]);

        $outletDepok = MasterLokasi::create([
            'id' => 2,
            'nama_place' => 'Outlet Depok',
            'tipe' => 'OUTLET',
            'alamat' => 'Jl. Margonda Raya No. 45, Depok',
            'latitude' => -6.402484,
            'longitude' => 106.794241,
            'radius' => 100.0,
            'is_active' => true,
        ]);

        $outletKarawang = MasterLokasi::create([
            'id' => 3,
            'nama_place' => 'Outlet Karawang',
            'tipe' => 'OUTLET',
            'alamat' => 'Jl. Galuh Mas Raya No. 12, Karawang',
            'latitude' => -6.306111,
            'longitude' => 107.300556,
            'radius' => 100.0,
            'is_active' => true,
        ]);

        // 2. Helper NIK Generator Otomatis
        $generateNik = function (string $prefix, int $counter) {
            return $prefix . str_pad((string)$counter, 3, '0', STR_PAD_LEFT);
        };

        // 3. Seed User ADMIN Utama
        User::create([
            'nik' => $generateNik('ADM', 1), // ADM001
            'email' => 'amremirate03@gmail.com',
            'nama' => 'Amr Emirate',
            'jabatan' => 'Administrator Utama',
            'password' => Hash::make('admin123'),
            'role' => 'ADMIN',
            'is_active' => true,
            'gaji_perhari' => 200000,
            'hari_kerja' => 'Senin,Selasa,Rabu,Kamis,Jumat',
            'jam_masuk_kerja' => '08:00',
            'jam_keluar_kerja' => '17:00',
            'master_lokasi_id' => $pabrikHq->id,
            'face_reverification_status' => 'NONE',
        ]);

        // 4. Seed User SCANNER (Kiosk Absensi dengan Data Minimalis / Strip)
        User::create([
            'nik' => '-',
            'email' => 'scanner@poncafood.com',
            'nama' => 'Scanner Depok',
            'jabatan' => 'Scanner Kiosk Depok',
            'password' => Hash::make('scanner123'),
            'role' => 'SCANNER',
            'is_active' => true,
            'gaji_perhari' => 0,
            'hari_kerja' => '-',
            'jam_masuk_kerja' => '-',
            'jam_keluar_kerja' => '-',
            'master_lokasi_id' => $outletDepok->id,
            'face_reverification_status' => 'NONE',
        ]);

        // 5. Seed User KARYAWAN (Dummy untuk Pemindaian Scanner)
        $dummyKaryawan = [
            ['nama' => 'Budi Santoso', 'jabatan' => 'Staff Produksi', 'email' => 'budi@poncafood.com', 'lokasi_id' => 1],
            ['nama' => 'Siti Aminah', 'jabatan' => 'Quality Control', 'email' => 'siti@poncafood.com', 'lokasi_id' => 1],
            ['nama' => 'Andi Wijaya', 'jabatan' => 'Staf Gudang', 'email' => 'andi@poncafood.com', 'lokasi_id' => 2],
            ['nama' => 'Dewi Lestari', 'jabatan' => 'Kasir Outlet', 'email' => 'dewi@poncafood.com', 'lokasi_id' => 2],
            ['nama' => 'Rian Hidayat', 'jabatan' => 'Staff Packing', 'email' => 'rian@poncafood.com', 'lokasi_id' => 3],
        ];

        foreach ($dummyKaryawan as $index => $karyawan) {
            User::create([
                'nik' => $generateNik('KRY', $index + 1), // KRY001, KRY002, dst.
                'email' => $karyawan['email'],
                'nama' => $karyawan['nama'],
                'jabatan' => $karyawan['jabatan'],
                'password' => Hash::make('karyawan123'),
                'role' => 'KARYAWAN',
                'is_active' => true,
                'gaji_perhari' => 100000,
                'hari_kerja' => 'Senin,Selasa,Rabu,Kamis,Jumat',
                'jam_masuk_kerja' => '08:00',
                'jam_keluar_kerja' => '17:00',
                'master_lokasi_id' => $karyawan['lokasi_id'],
                'face_reverification_status' => 'NONE',
            ]);
        }
    }
}
