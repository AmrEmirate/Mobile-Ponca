<?php

namespace Database\Seeders;

use Illuminate\Database\Seeder;
use App\Models\User;
use App\Models\MasterLokasi;
use App\Models\Absensi;
use App\Models\Izin;
use Illuminate\Support\Facades\Hash;
use Carbon\Carbon;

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

        // Master Lokasi
        $this->command->info('Membuat Master Lokasi...');
        MasterLokasi::create([
            'nama_place' => 'PONCA FOOD HQ',
            'latitude' => -6.3351622,
            'longitude' => 106.7692376,
            'radius' => 50,
        ]);

        // Admin
        $this->command->info('1. Seeding 1 Admin User...');
        User::create([
            'email' => 'admin@poncafood.com',
            'password' => Hash::make('PoncaAbsensi001'),
            'nama' => 'Administrator',
            'role' => 'ADMIN',
            'nik' => 'ADMIN-001',
            'jabatan' => 'HRD',
            'gaji_perhari' => 0,
            'foto_profil' => 'https://ui-avatars.com/api/?name=Administrator&background=random',
        ]);

        // Scanner
        $this->command->info('2. Seeding 1 Scanner User...');
        User::create([
            'email' => 'scanner@poncafood.com',
            'password' => Hash::make('PoncaAbsensi001'),
            'nama' => 'Device Scanner',
            'role' => 'SCANNER',
            'nik' => 'SCAN-001',
            'jabatan' => 'Alat Scan',
            'gaji_perhari' => 0,
            'foto_profil' => 'https://ui-avatars.com/api/?name=Device+Scanner&background=random',
        ]);

        // 10 Karyawan
        $this->command->info('3. Seeding 10 Karyawan...');
        $karyawans = [];
        for ($i = 1; $i <= 10; $i++) {
            $k = User::create([
                'email' => "karyawan{$i}@poncafood.com",
                'password' => Hash::make('123456'),
                'nama' => "Karyawan Ponca {$i}",
                'role' => 'KARYAWAN',
                'nik' => 'KRY-20260' . str_pad($i, 2, '0', STR_PAD_LEFT),
                'jabatan' => $i % 2 === 0 ? 'Staff Produksi' : 'Staff Gudang',
                'gaji_perhari' => 100000 + ($i * 5000),
                'hari_kerja' => 'Senin,Selasa,Rabu,Kamis,Jumat,Sabtu',
                'jam_masuk_kerja' => '08:00',
                'jam_keluar_kerja' => '17:00',
                'foto_profil' => "https://ui-avatars.com/api/?name=Karyawan+Ponca+{$i}&background=random",
            ]);
            $karyawans[] = $k;
        }

        // Absensi data
        $this->command->info('4. Seeding Absensi untuk 10 Karyawan dari tanggal 20 s/d 24...');
        $dates = [20, 21, 22, 23, 24];
        $year = 2026;
        $month = 7; // Juli

        $absensiCount = 0;
        $izinCount = 0;

        for ($i = 0; $i < count($karyawans); $i++) {
            $k = $karyawans[$i];
            foreach ($dates as $d) {
                $dateOnly = Carbon::createFromDate($year, $month, $d)->toDateString();

                // Custom scenario for date 22
                if ($d === 22) {
                    if ($i === 0 || $i === 4) { // Karyawan 1 & 5: ALPA
                        Absensi::create([
                            'user_id' => $k->id,
                            'tanggal' => $dateOnly,
                            'status' => 'ALPA',
                        ]);
                        $absensiCount++;
                        continue;
                    }
                    if ($i === 1) { // Karyawan 2: Izin PENDING
                        Izin::create([
                            'user_id' => $k->id,
                            'jenis_izin' => 'Sakit',
                            'deskripsi' => 'Demam tinggi',
                            'status' => 'PENDING',
                            'tanggal' => $dateOnly,
                        ]);
                        $izinCount++;
                        continue;
                    }
                    if ($i === 2) { // Karyawan 3: Izin APPROVED
                        Izin::create([
                            'user_id' => $k->id,
                            'jenis_izin' => 'Cuti',
                            'deskripsi' => 'Acara keluarga',
                            'status' => 'APPROVED',
                            'tanggal' => $dateOnly,
                        ]);
                        $izinCount++;
                        continue;
                    }
                    if ($i === 3) { // Karyawan 4: Izin REJECTED
                        Izin::create([
                            'user_id' => $k->id,
                            'jenis_izin' => 'Lainnya',
                            'deskripsi' => 'Urusan pribadi mendadak',
                            'status' => 'REJECTED',
                            'tanggal' => $dateOnly,
                        ]);
                        $izinCount++;
                        continue;
                    }
                }

                // Jam Masuk acak antara 07:30 s/d 08:30 WIB
                $randomMenitMasuk = 30 + rand(0, 59);
                $jamMasukWib = intdiv($randomMenitMasuk, 60) + 7;
                $menitMasukReal = $randomMenitMasuk % 60;

                // Jam Keluar acak antara 17:00 s/d 18:00 WIB
                $randomMenitKeluar = rand(0, 59);

                $isTelat = ($jamMasukWib > 8) || ($jamMasukWib === 8 && $menitMasukReal > 0);

                // UTC timestamps (WIB - 7)
                $masukUtc = Carbon::createFromDate($year, $month, $d)
                    ->setTime($jamMasukWib - 7, $menitMasukReal)
                    ->setTimezone('UTC');
                $keluarUtc = Carbon::createFromDate($year, $month, $d)
                    ->setTime(17 - 7, $randomMenitKeluar)
                    ->setTimezone('UTC');

                Absensi::create([
                    'user_id' => $k->id,
                    'tanggal' => $dateOnly,
                    'waktu_masuk' => $masukUtc,
                    'waktu_keluar' => $keluarUtc,
                    'status' => $isTelat ? 'TERLAMBAT' : 'TEPAT_WAKTU',
                    'lat_masuk' => -6.3351622 + (mt_rand(0, 100) / 1000000),
                    'lng_masuk' => 106.7692376 + (mt_rand(0, 100) / 1000000),
                ]);
                $absensiCount++;
            }
        }

        $this->command->info('');
        $this->command->info("✅ {$absensiCount} data absensi berhasil dibuat.");
        $this->command->info("✅ {$izinCount} data izin berhasil dibuat.");
        $this->command->info('');
        $this->command->info('Proses seeding selesai dengan sukses!');
        $this->command->info('====================================================');
        $this->command->info('Akun Admin   : admin@poncafood.com | Pass: PoncaAbsensi001');
        $this->command->info('Akun Scanner : scanner@poncafood.com | Pass: PoncaAbsensi001');
        $this->command->info('Akun Karyawan: karyawan1@poncafood.com s/d karyawan10@poncafood.com | Pass: 123456');
        $this->command->info('====================================================');
    }
}
