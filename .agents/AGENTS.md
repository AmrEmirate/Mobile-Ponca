# Antigravity Agents Rules

## Pre-Execution Analysis
Sebelum memulai eksekusi penulisan kode atau perubahan besar, Anda WAJIB mempelajari dan memahami isi project terlebih dahulu (struktur direktori, alur logika yang ada) agar tidak memicu problem atau bug baru. Jika project atau konteks yang relevan sudah pernah dipelajari sebelumnya di sesi yang sama, Anda tidak perlu mengulang proses pembelajaran secara mendalam.

## Validation
Setiap habis mengerjakan suatu tugas, Anda WAJIB memeriksa error menggunakan:
1. `npx tsc` di dalam direktori `backend`
2. `.\gradlew assembleDebug` (atau android lint) di direktori utama proyek Android

Hal ini untuk memastikan tidak ada error kompilasi setelah kode diubah.

## Version Control
Setiap selesai mengerjakan suatu tugas, Anda WAJIB melakukan commit dan push ke repositori GitHub.
Gunakan perintah `git add .`, `git commit -m "Deskripsi perubahan"`, dan `git push` di direktori yang relevan.

## Android Architecture (UI vs Logic)
Jangan pernah menaruh logika bisnis yang rumit (seperti pemanggilan API, perhitungan waktu, atau manipulasi *database*) secara langsung di dalam *Composable function*. Semua state dan logika bisnis WAJIB diletakkan di dalam `ViewModel` dan diobservasi menggunakan `StateFlow`. UI hanya bertugas merender data.

## UI Styling & Theming
Hindari penggunaan warna, ukuran, atau gaya font yang *hardcoded* (ditulis manual) di Jetpack Compose. Selalu gunakan token standar *Material Design 3* yang ada di `MaterialTheme.colorScheme` dan `MaterialTheme.typography`, atau referensikan gaya yang sudah ada di file `Theme.kt` agar UI aplikasi tetap konsisten.

## Backend API Standard
Setiap membuat endpoint API baru di Node.js (`backend`), pastikan selalu membungkus logika dengan `try-catch`. Format respons yang dikembalikan WAJIB berupa JSON standar (misal `{ success: true/false, message: "...", data: {...} }`). Jangan pernah membiarkan error tidak tertangkap (*unhandled error*) yang bisa menyebabkan server *crash*.

## Hardware Permissions
Untuk fitur yang membutuhkan Kamera, Lokasi (GPS), atau Akses Penyimpanan di Android, agen WAJIB menambahkan logika pengecekan *Permission* secara *runtime* menggunakan `accompanist-permissions` atau standar Android M sebelum mengeksekusi fitur tersebut agar aplikasi tidak *crash* jika izin ditolak oleh pengguna.

## Secret & Environment Variables
Jangan pernah meng-*commit* atau menuliskan data rahasia seperti kunci JWT (*JWT Secret*), URL Database, atau *password* secara *hardcoded* di dalam *source code*. Semua *secret key* WAJIB menggunakan _Environment Variables_ (`process.env`) dan pastikan file `.env` selalu berada di dalam `.gitignore`.

## Input Sanitization & Injection Prevention
Semua data yang masuk dari pengguna (*client*) melalui `req.body`, `req.query`, atau `req.params` WAJIB divalidasi sebelum diproses. Jangan pernah mengeksekusi _query database_ dengan data mentah dari *user* untuk mencegah serangan SQL Injection atau NoSQL Injection.

## Password Hashing
Dilarang keras menyimpan sandi (*password*) maupun PIN pengguna dalam format teks biasa (*plain text*). Semua bentuk autentikasi berbasis sandi WAJIB dienkripsi/di-_hash_ menggunakan algoritma yang aman seperti `bcrypt` sebelum disimpan ke dalam basis data.

## Rate Limiting & Brute Force Protection
Pada *endpoint* yang bersifat sensitif seperti *Login*, verifikasi PIN, atau pengiriman foto wajah (*face verification*), agen harus sangat berhati-hati. Jika memungkinkan, implementasikan pembatasan permintaan (*Rate Limiting*) agar server tidak tumbang akibat serangan *brute force* atau *spam request*.
