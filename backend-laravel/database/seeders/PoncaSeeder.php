        User::create([
            'nik' => $adminNik,
            'nama' => 'Amr Emirate Abdurahman',
            'email' => 'amremirate03@gmail.com',
            'password' => Hash::make('PoncaAbsensi001'),
            'role' => 'admin',
            'is_active' => true,
            'gaji_perhari' => 0,
            'hari_kerja' => 'Senin-Jumat',
            'jam_masuk_kerja' => '08:00',
            'jam_keluar_kerja' => '17:00',
            'face_reverification_status' => 'PENDING'
        ]);