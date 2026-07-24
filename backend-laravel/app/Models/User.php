<?php

namespace App\Models;

use Illuminate\Foundation\Auth\User as Authenticatable;

class User extends Authenticatable
{
    protected $fillable = [
        'nik',
        'nama',
        'jabatan',
        'email',
        'password',
        'foto_referensi',
        'foto_profil',
        'role',
        'is_active',
        'gaji_perhari',
        'hari_kerja',
        'jam_masuk_kerja',
        'jam_keluar_kerja',
        'face_reverification_status',
    ];

    protected $hidden = [
        'password',
    ];

    protected $casts = [
        'is_active' => 'boolean',
        'gaji_perhari' => 'integer',
    ];

    public function absensi()
    {
        return $this->hasMany(Absensi::class, 'user_id');
    }

    public function absensiScanned()
    {
        return $this->hasMany(Absensi::class, 'scanner_id');
    }

    public function izin()
    {
        return $this->hasMany(Izin::class, 'user_id');
    }
}
