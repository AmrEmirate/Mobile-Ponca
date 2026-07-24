<?php

require __DIR__.'/vendor/autoload.php';

$app = require_once __DIR__.'/bootstrap/app.php';
$kernel = $app->make(Illuminate\Contracts\Console\Kernel::class);
$kernel->bootstrap();

$response = Illuminate\Support\Facades\Http::asForm()->post('https://api-us.faceplusplus.com/facepp/v3/detect', [
    'api_key' => '8ZVljyOYTX4lSDawAdhB2JHTrdaNvUwd',
    'api_secret' => 'hwPqw5VkuejXqKNJYyYK_lYmGOCSbeEw'
]);

echo $response->body();
