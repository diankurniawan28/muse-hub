# Spesifikasi Muse Hub v0.1

Tanggal: 21 Desember 2026. Pemilik spesifikasi: maestro-android. Status: disetujui untuk mulai M0.

## 1. Ringkasan

Satu app Android untuk menampung semua akun muse.ai milik Dian tanpa log out-log in, plus orkestrator yang membagi tugas prompt ke akun dengan kuota tersisa dan mengumpulkan hasil dalam satu tampilan.

## 2. Prinsip kepatuhan (wajib, tidak bisa dinegosiasi)

1. Login manual per akun di WebView; app tidak pernah menyimpan password.
2. Tidak membuat akun otomatis atau massal, tidak scraping, tidak bypass captcha/security check.
3. Security check dari Meta ditampilkan ke user di WebView; user yang menyelesaikannya.
4. Pengiriman prompt selalu dipicu user (satu tap per kirim). Tidak ada kampanye otomatis tanpa pengawasan.
5. Tidak meniru muse2api (headless browser yang mengetik sendiri).

## 3. Arsitektur

Kotlin + Jetpack Compose, single module `app` untuk M0-M2, minSdk 29, package `id.dian.musehub`.

- `SessionCookieStore`: cookie sesi per akun (muse.ai + domain login Meta) disimpan terenkripsi Android Keystore (EncryptedFile, format JSON). Tidak pernah dicatat di log.
- `AccountRepository` (Room): akun `{id, label, createdAt, lastActiveAt, quotaNote}`.
- `WebViewScreen`: satu WebView. Saat pindah akun: simpan cookie akun aktif, hapus cookie domain muse.ai, restore cookie akun tujuan.
- `Orchestrator`: antrian tugas `{prompt, targetAccount, status}`; memilih akun secara manual atau otomatis (kuota tersisa / least-recently-used); membuka WebView akun terpilih dengan prompt siap.
- `TaskRepository` (Room): tugas dan metadata hasil.

Alur kirim (M3): user membuat tugas -> orkestrator memilih akun -> konfirmasi "Kirim via Akun B" -> satu tap -> WebView akun B terbuka dengan prompt di clipboard dan tombol isi -> user menekan kirim di muse.ai. Mode auto-fill/auto-send: nonaktif default, dengan peringatan ToS bila diaktifkan.

## 4. Fitur per milestone

- **M0 (hari ini):** scaffold proyek yang bisa build, layar daftar akun kosong, navigasi dasar.
- **M1:** tambah akun via WebView login, deteksi sesi (cookie `hatch_sess`), simpan terenkripsi, persisten setelah app restart, switch akun.
- **M2:** chat per akun dalam WebView, metadata riwayat percakapan tersimpan lokal.
- **M3:** orkestrator antrian, distribusi ke akun, konfirmasi per kirim, failover manual.
- **M4:** pembacaan kuota (manual atau parse ringan), notifikasi sesi kedaluwarsa, hardening.

## 5. Kriteria selesai per milestone

- **M0:** `./gradlew assembleDebug` sukses, layar terbuka, navigasi jalan.
- **M1:** tambah 2 akun, restart app, kedua sesi masih aktif dan terpisah; cookie disk terenkripsi (bukan plaintext).
- **M2:** satu prompt terkirim via WebView dengan satu tap; metadata tersimpan.
- **M3:** 3 tugas ke 2 akun, distribusi sesuai kuota, tiap kirim butuh satu konfirmasi.

## 6. Pengujian tanpa akun nyata

- Unit: `SessionCookieStore` encrypt/decrypt, isolasi cookie antar akun.
- UI: WebView memuat halaman login muse.ai tanpa kredensial; cookie dummy di-set lalu app direstart, cookie terpulihkan.
- Logika: pemilihan akun orkestrator dengan kuota palsu (fake).
- Dilarang: login akun muse.ai siapa pun untuk test, membuat akun baru untuk test.

## 7. Risiko

- muse.ai tanpa API resmi: UI web bisa berubah sewaktu-waktu; parsing dibuat seminimal mungkin.
- Meta bisa curiga banyak akun dari satu perangkat: mitigasi login manual, tanpa automasi credential, tanpa berbagi sesi antar akun.
- Kuota tetap dihitung per akun: app hanya mendistribusikan pemakaian, tidak menaikkan total kuota.

## 8. Teknologi

Kotlin 2.x, Compose BOM, Room, DataStore, Security Crypto (EncryptedFile), Coroutines/Flow, Navigation Compose, WorkManager (mulai M4).
