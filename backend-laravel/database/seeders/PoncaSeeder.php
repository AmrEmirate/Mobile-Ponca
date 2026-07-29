<?php

namespace Database\Seeders;

use App\Models\MasterLokasi;
use App\Models\User;
use Illuminate\Database\Seeder;
use Illuminate\Support\Facades\Hash;

class PoncaSeeder extends Seeder
{
    /**
     * Run the database seeds.
     */
    public function run(): void
    {
        // 1. Seed Master Lokasi (Kantor / HQ)
        MasterLokasi::updateOrCreate(
            ['id' => 1],
            [
                'nama_place' => 'PONCA FOOD HQ',
                'latitude' => -6.200000,
                'longitude' => 106.816667,
                'radius' => 500.0,
            ]
        );

        // 2. Define Accounts (Admin, Scanner, Karyawan)
        $accounts = [
            // Admin Account
            [
                'nik' => 'ADM001',
                'email' => 'admin@poncafood.com',
                'nama' => 'Admin Utama',
                'jabatan' => 'Administrator',
                'password' => Hash::make('admin123'),
                'role' => 'ADMIN',
                'is_active' => true,
                'gaji_perhari' => 150000,
                'hari_kerja' => 'Senin,Selasa,Rabu,Kamis,Jumat',
                'jam_masuk_kerja' => '08:00',
                'jam_keluar_kerja' => '17:00',
                'face_reverification_status' => 'NONE',
            ],
            // Scanner Account
            [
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
            ],
            // Karyawan Account 1
            [
                'nik' => '0726001',
                'email' => 'karyawan@poncafood.com',
                'nama' => 'Budi Santoso',
                'jabatan' => 'Staf Produksi',
                'password' => Hash::make('karyawan123'),
                'role' => 'KARYAWAN',
                'is_active' => true,
                'gaji_perhari' => 100000,
                'hari_kerja' => 'Senin,Selasa,Rabu,Kamis,Jumat',
                'jam_masuk_kerja' => '08:00',
                'jam_keluar_kerja' => '17:00',
                'face_reverification_status' => 'NONE',
            ],
            // Karyawan Account 2
            [
                'nik' => '0726002',
                'email' => 'siti@poncafood.com',
                'nama' => 'Siti Rahma',
                'jabatan' => 'Staf Quality Control',
                'password' => Hash::make('password123'),
                'role' => 'KARYAWAN',
                'is_active' => true,
                'gaji_perhari' => 120000,
                'hari_kerja' => 'Senin,Selasa,Rabu,Kamis,Jumat',
                'jam_masuk_kerja' => '08:00',
                'jam_keluar_kerja' => '17:00',
                'face_reverification_status' => 'NONE',
            ],
            // Karyawan Account 3
            [
                'nik' => '0726003',
                'email' => 'ahmad@poncafood.com',
                'nama' => 'Ahmad Hidayat',
                'jabatan' => 'Staf Logistik',
                'password' => Hash::make('password123'),
                'role' => 'KARYAWAN',
                'is_active' => true,
                'gaji_perhari' => 110000,
                'hari_kerja' => 'Senin,Selasa,Rabu,Kamis,Jumat',
                'jam_masuk_kerja' => '08:00',
                'jam_keluar_kerja' => '17:00',
                'face_reverification_status' => 'NONE',
            ],
        ];

        foreach ($accounts as $acc) {
            $existing = User::withTrashed()
                ->where('nik', $acc['nik'])
                ->orWhere('email', $acc['email'])
                ->first();

            if ($existing) {
                if ($existing->trashed()) {
                    $existing->restore();
                }
                $existing->update($acc);
            } else {
                User::create($acc);
            }
        }
    }
}
