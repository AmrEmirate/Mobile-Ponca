<?php

use Illuminate\Foundation\Inspiring;
use Illuminate\Support\Facades\Artisan;
use Illuminate\Support\Facades\Schedule;

Artisan::command('inspire', function () {
    $this->comment(Inspiring::quote());
})->purpose('Display an inspiring quote');

// Cron Job: Mark ALPA setiap hari pukul 00:00 WIB (17:00 UTC)
Schedule::command('attendance:mark-alpa')->dailyAt('17:00')->timezone('Asia/Jakarta');
