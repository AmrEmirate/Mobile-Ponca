<?php

namespace App\Models;

use Illuminate\Database\Eloquent\Model;

class MasterLokasi extends Model
{
    protected $table = 'master_lokasis';

    protected $fillable = [
        'nama_place',
        'latitude',
        'longitude',
        'radius',
    ];

    protected $casts = [
        'latitude' => 'double',
        'longitude' => 'double',
        'radius' => 'double',
    ];
}
