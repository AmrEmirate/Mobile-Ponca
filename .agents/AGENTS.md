# Antigravity Agents Rules

## Pre-Execution Analysis
Sebelum memulai eksekusi penulisan kode atau perubahan besar, Anda WAJIB mempelajari dan memahami isi project terlebih dahulu (struktur direktori, alur logika yang ada) agar tidak memicu problem atau bug baru. Jika project atau konteks yang relevan sudah pernah dipelajari sebelumnya di sesi yang sama, Anda tidak perlu mengulang proses pembelajaran secara mendalam.

## Validation
Setiap habis mengerjakan suatu tugas, Anda WAJIB memeriksa error menggunakan:
1. `npx tsc --noEmit` di dalam direktori `backend` (jika ada). **Dilarang keras menjalankan `tsc` tanpa `--noEmit` atau `npm run build`** agar tidak menghasilkan folder `dist/`.
2. `.\gradlew assembleDebug` (atau android lint) di direktori utama proyek Android.

Hal ini untuk memastikan tidak ada error kompilasi setelah kode diubah.

## Larangan Folder dist
Dilarang membuat atau meng-commit folder `dist/`. Pastikan folder `dist/` selalu diabaikan di `.gitignore`.

## Version Control
Setiap selesai mengerjakan suatu tugas, Anda WAJIB melakukan commit dan push ke repositori GitHub.
Gunakan perintah `git add .`, `git commit -m "Deskripsi perubahan"`, dan `git push` di direktori yang relevan.
