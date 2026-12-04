# Persiapan publish ke Google Play

Checklist dan teks siap-tempel untuk Play Console. Teks deklarasi ditulis dalam bahasa Inggris karena direview oleh tim Google.

## 1. Sebelum upload

- [ ] Buat upload key Play terpisah dari kunci rilis GitHub (lihat `keystore.properties.example`), lalu isi `keystore.properties`.
- [ ] Aktifkan **Play App Signing** saat membuat aplikasi di Play Console.
- [ ] Naikkan `versionCode` di `app/build.gradle.kts` setiap rilis.
- [ ] Build: `./gradlew bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`.
- [ ] Simpan `app/build/outputs/mapping/release/mapping.txt` (Play Console biasanya mengambilnya otomatis dari AAB; kalau tidak, upload manual).
- [x] Siapkan ikon launcher dan layar pembuka dengan monogram AL.
- [ ] Host [kebijakan privasi](PRIVACY_POLICY.md) di URL publik yang memenuhi persyaratan Play Console.
- [ ] Siapkan video demo (lihat bagian 3), unggah ke YouTube sebagai *unlisted*.

## 2. App content (Play Console → Monitor and improve → App content)

### Privacy policy
URL kebijakan privasi yang sudah di-host.

### Data safety
- Does your app collect or share any of the required user data types? **No.**
  Alasan: tidak ada izin INTERNET; semua data diproses dan disimpan di perangkat. Data yang hanya diproses di perangkat tidak termasuk "collected" menurut definisi Play.
- Is all of the user data collected by your app encrypted in transit? Tidak relevan (tidak ada pengiriman data).
- Do you provide a way for users to request that their data is deleted? Data terhapus saat uninstall / clear data.

### Ads
Tidak ada iklan.

### Target audience
Pilih 18+ atau 13+ (bukan anak-anak), supaya tidak masuk program Families yang aturannya lebih ketat untuk Device Admin dan usage access.

## 3. Deklarasi izin

### Foreground service — `specialUse`

**Description of functionality:**
> While a lock session is active (started by the user with "Lock now", by a schedule the user created, or by a daily screen-time limit the user enabled), a foreground service keeps the lock in force: whenever the user unlocks the phone before the timer ends, the service immediately locks the screen again (DevicePolicyManager.lockNow) and shows a countdown over the lock screen. The service shows an ongoing notification with a live countdown and stops itself as soon as the timer ends. It never runs outside a lock session.

**User impact if deferred or interrupted:**
> The lock session the user deliberately started would silently end early: the user could unlock and use the phone during a period they chose to block, which defeats the app's only purpose (helping people with impulsive phone use keep a self-imposed break).

**Why no other type fits:** bukan media, lokasi, sinkronisasi data, telepon, kesehatan, atau perangkat terhubung; `systemExempted` hanya untuk aplikasi sistem/DPC.

**Video (≈30 detik):** buka aplikasi → pilih 1 menit → Lock now → konfirmasi → layar terkunci, countdown muncul → unlock dengan PIN → layar langsung terkunci lagi → tarik notifikasi, tunjukkan countdown → tunggu habis, HP bisa dipakai, notifikasi hilang.

### Full-screen intent (`USE_FULL_SCREEN_INTENT`)
Pilih: **app does not qualify** (bukan alarm atau telepon). Konsekuensinya izin tidak diberikan otomatis di Android 14+. Aplikasi sudah menanganinya: izin ini opsional di Pengaturan, dan tanpa izin ini lock tetap berjalan dengan countdown di notifikasi.

### Exact alarms (`SCHEDULE_EXACT_ALARM`)
Tidak perlu deklarasi (yang butuh deklarasi adalah `USE_EXACT_ALARM`, yang tidak dipakai). Izin diminta ke pengguna dan aplikasi tetap jalan dengan alarm tidak tepat waktu kalau ditolak.

### Device Admin
Tidak ada formulir khusus, tapi reviewer memeriksa perilakunya. Yang sudah disesuaikan:
- Hanya memakai kebijakan `force-lock`.
- Secara default Device Admin bisa dinonaktifkan langsung dari aplikasi atau Setelan HP, jadi uninstall tetap jelas.
- Penghalang penonaktifan (jeda 15 menit dan lock saat dinonaktifkan lewat Setelan) hanya aktif lewat **Mode ketat** yang dinyalakan sendiri oleh pengguna dengan penjelasan yang jelas.

Risiko yang tersisa: reviewer bisa saja tetap menilai Mode ketat sebagai mempersulit uninstall. Kalau aplikasi ditolak karena itu, opsi tercepat adalah menyembunyikan Mode ketat di build release.

### Usage access (`PACKAGE_USAGE_STATS`)
Izin akses khusus yang diberikan pengguna di Setelan; dipakai untuk fitur inti Statistik dan batas harian. Sebutkan di deskripsi toko dan kebijakan privasi (sudah).

## 4. Deskripsi toko (draf)

**Judul:** Auto Lock Device — Phone Break Timer

**Deskripsi singkat:** Lock your phone for a set time, on a schedule, or after your daily screen-time limit.

**Deskripsi lengkap (ringkas):**
> Struggle to put your phone down? Auto Lock Device locks your screen for as long as you choose. Unlocking early just locks it again, with a countdown on the lock screen.
>
> • Lock now: 1 minute to 8 hours
> • Schedules: lock automatically every night or during study time
> • Daily limit: lock after a set amount of screen time
> • Statistics: weekly, monthly and yearly screen time per app, including time on the home screen
> • Commitment: loosening your rules only takes effect 24 hours later
> • Works offline. No ads, no tracking, no internet permission.
>
> Uses Device Admin only to lock the screen. You can turn it off any time in the app or in Settings.
