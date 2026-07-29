<?php

namespace Database\Seeders;

use Illuminate\Database\Seeder;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Facades\Schema;
use App\Models\User;
use App\Models\MasterLokasi;
use Carbon\Carbon;

class PoncaSeeder extends Seeder
{
    /**
     * Run the database seeds.
     */
    public function run(): void
    {
        Schema::disableForeignKeyConstraints();
        User::truncate();
        MasterLokasi::truncate();
        Schema::enableForeignKeyConstraints();

        $now = Carbon::now('Asia/Jakarta');
        $prefix = $now->format('my');

        // Master Lokasi Default
        MasterLokasi::create([
            'nama_place' => 'HQ PONCA FOOD',
            'latitude' => -6.3351622,
            'longitude' => 106.7692376,
            'radius' => 50,
        ]);

        // 1. Admin
        $adminNik = $prefix . '001';
        $adminPasswordStr = 'PoncaAbsensi' . substr($adminNik, -3);

        User::create([
            'nik' => $adminNik,
            'nama' => 'Amr Emirate Abdurahman',
            'email' => 'amremirate03@gmail.com',
            'password' => Hash::make($adminPasswordStr),
            'role' => 'ADMIN',
            'jabatan' => 'Admin Utama',
            'is_active' => true,
            'gaji_perhari' => 0,
            'hari_kerja' => 'Senin,Selasa,Rabu,Kamis,Jumat',
            'jam_masuk_kerja' => '08:00',
            'jam_keluar_kerja' => '17:00',
            'face_reverification_status' => 'NONE',
        ]);

        // 2. Scanner
        $scannerNik = $prefix . '002';
        $scannerPasswordStr = 'PoncaAbsensi' . substr($scannerNik, -3);

        User::create([
            'nik' => $scannerNik,
            'nama' => 'Scanner Presensi',
            'email' => 'scanner@ponca.com',
            'password' => Hash::make($scannerPasswordStr),
            'role' => 'SCANNER',
            'jabatan' => 'Scanner',
            'is_active' => true,
            'gaji_perhari' => 0,
            'hari_kerja' => 'Senin,Selasa,Rabu,Kamis,Jumat',
            'jam_masuk_kerja' => '08:00',
            'jam_keluar_kerja' => '17:00',
            'face_reverification_status' => 'NONE',
        ]);

        $this->command->info('====================================================');
        $this->command->info('Seeding database Ponca Food berhasil!');
        $this->command->info("Admin   : amremirate03@gmail.com | NIK: {$adminNik} | Pass: {$adminPasswordStr}");
        $this->command->info("Scanner : scanner@ponca.com | NIK: {$scannerNik} | Pass: {$scannerPasswordStr}");
        $this->command->info('====================================================');
    }
}