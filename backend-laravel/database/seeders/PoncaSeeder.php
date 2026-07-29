<?php

namespace Database\Seeders;

use Illuminate\Database\Seeder;
use Illuminate\Support\Facades\Hash;
use App\Models\User;

class PoncaSeeder extends Seeder
{
    /**
     * Run the database seeds.
     */
    public function run(): void
    {
        // Admin
        User::create([
            'nik' => 'ADMIN001',
            'nama' => 'Administrator',
            'email' => 'amremirate03@gmail.com',
            'password' => Hash::make('password'),
            'role' => 'admin',
            'is_active' => true,
            'gaji_perhari' => 0,
            'hari_kerja' => 'Senin-Jumat',
            'jam_masuk_kerja' => '08:00',
            'jam_keluar_kerja' => '17:00',
            'face_reverification_status' => 'PENDING'
        ]);

        // Scanner
        User::create([
            'nik' => 'SCANNER001',
            'nama' => 'Scanner App',
            'email' => 'scanner@ponca.com',
            'password' => Hash::make('password'),
            'role' => 'scanner',
            'is_active' => true,
            'gaji_perhari' => 0,
            'hari_kerja' => 'Senin-Minggu',
            'jam_masuk_kerja' => '00:00',
            'jam_keluar_kerja' => '23:59',
            'face_reverification_status' => 'PENDING'
        ]);
    }
}
