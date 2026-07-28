<?php

namespace Database\Seeders;

use Illuminate\Database\Seeder;
use App\Models\User;
use App\Models\MasterLokasi;
use App\Models\Absensi;
use App\Models\Izin;
use Illuminate\Support\Facades\Hash;

class PoncaSeeder extends Seeder
{
    public function run(): void
    {
        $this->command->info('Memulai proses seeding database...');

        // Admin
        $this->command->info('1. Seeding Admin User...');
        User::firstOrCreate(
            ['email' => 'amremirate03@gmail.com'],
            [
                'password' => Hash::make('PoncaAbsensi001'),
                'nama' => 'Administrator',
                'role' => 'ADMIN',
                'nik' => 'ADMIN-001',
                'jabatan' => 'HRD',
                'gaji_perhari' => 0,
                'foto_profil' => 'https://ui-avatars.com/api/?name=Administrator&background=random',
            ]
        );

        // Scanner
        $this->command->info('2. Seeding Scanner User...');
        User::firstOrCreate(
            ['email' => 'scanner@poncafood.com'],
            [
                'password' => Hash::make('Scanner001'),
                'nama' => 'Mesin Scanner',
                'role' => 'SCANNER',
                'nik' => 'SCANNER-001',
                'jabatan' => 'Scanner',
                'gaji_perhari' => 0,
                'foto_profil' => 'https://ui-avatars.com/api/?name=Scanner&background=random',
            ]
        );

        $this->command->info('');
        $this->command->info('Proses seeding selesai dengan sukses!');
        $this->command->info('====================================================');
        $this->command->info('Akun Admin   : amremirate03@gmail.com | Pass: PoncaAbsensi001');
        $this->command->info('Akun Scanner : scanner@poncafood.com  | Pass: Scanner001');
        $this->command->info('====================================================');
    }
}
