<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;

class Absensi extends Model
{
    protected $table = 'absensis';

    protected $fillable = [
        'user_id',
        'scanner_id',
        'tanggal',
        'waktu_masuk',
        'waktu_keluar',
        'foto_masuk',
        'foto_keluar',
        'status',
        'lat_masuk',
        'lng_masuk',
    ];

    protected $casts = [
        'tanggal' => 'date',
        'waktu_masuk' => 'datetime',
        'waktu_keluar' => 'datetime',
        'lat_masuk' => 'double',
        'lng_masuk' => 'double',
    ];

    public function user()
    {
        return $this->belongsTo(User::class, 'user_id');
    }

    public function scanner()
    {
        return $this->belongsTo(User::class, 'scanner_id');
    }
}
