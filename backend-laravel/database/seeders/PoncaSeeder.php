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

        // Hapus data lama (disable foreign key checks untuk MySQL)
        \Illuminate\Support\Facades\Schema::disableForeignKeyConstraints();
        Absensi::truncate();
        Izin::truncate();
        User::truncate();
        MasterLokasi::truncate();
        \Illuminate\Support\Facades\Schema::enableForeignKeyConstraints();

        // Admin
        $this->command->info('1. Seeding 1 Admin User...');
        User::create([
            'email' => 'amremirate03@gmail.com',
            'password' => Hash::make('PoncaAbsensi001'),
            'nama' => 'Administrator',
            'role' => 'ADMIN',
            'nik' => 'ADMIN-001',
            'jabatan' => 'HRD',
            'gaji_perhari' => 0,
            'foto_profil' => 'https://ui-avatars.com/api/?name=Administrator&background=random',
        ]);

        $this->command->info('');
        $this->command->info('Proses seeding selesai dengan sukses!');
        $this->command->info('====================================================');
        $this->command->info('Akun Admin   : amremirate03@gmail.com | Pass: PoncaAbsensi001');
        $this->command->info('====================================================');
    }
}
