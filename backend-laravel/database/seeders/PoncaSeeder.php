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

        // 2. Helper NIK Generator Otomatis untuk Admin
        $generateNikAdmin = function (int $counter) {
            return 'ADM' . str_pad((string)$counter, 3, '0', STR_PAD_LEFT);
        };

        // 3. Seed User ADMIN (Akun Utama & Pendukung)
        User::create([
            'nik' => $generateNikAdmin(1), // ADM001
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

        User::create([
            'nik' => $generateNikAdmin(2), // ADM002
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
    }
}
