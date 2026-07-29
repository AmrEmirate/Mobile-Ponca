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

        // 1. Seed Default Master Lokasi (Kantor Pusat)
        MasterLokasi::create([
            'id' => 1,
            'nama_place' => 'PONCA FOOD HQ',
            'latitude' => -6.200000,
            'longitude' => 106.816667,
            'radius' => 500.0,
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
            'face_reverification_status' => 'NONE',
        ]);

        // 4. Seed User SCANNER (Kiosk Absensi dengan Data Minimalis / Strip)
        User::create([
            'nik' => '-',
            'email' => 'scanner@poncafood.com',
            'nama' => '-',
            'jabatan' => '-',
            'password' => Hash::make('scanner123'),
            'role' => 'SCANNER',
            'is_active' => true,
            'gaji_perhari' => 0,
            'hari_kerja' => '-',
            'jam_masuk_kerja' => '-',
            'jam_keluar_kerja' => '-',
            'face_reverification_status' => 'NONE',
        ]);

        // 5. Seed User KARYAWAN (Dummy untuk Pemindaian Scanner)
        $dummyKaryawan = [
            ['nama' => 'Budi Santoso', 'jabatan' => 'Staff Produksi', 'email' => 'budi@poncafood.com'],
            ['nama' => 'Siti Aminah', 'jabatan' => 'Quality Control', 'email' => 'siti@poncafood.com'],
            ['nama' => 'Andi Wijaya', 'jabatan' => 'Staf Gudang', 'email' => 'andi@poncafood.com'],
            ['nama' => 'Dewi Lestari', 'jabatan' => 'Operator Mesin', 'email' => 'dewi@poncafood.com'],
            ['nama' => 'Rian Hidayat', 'jabatan' => 'Staff Packing', 'email' => 'rian@poncafood.com'],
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
                'face_reverification_status' => 'NONE',
            ]);
        }
    }
}
