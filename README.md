# Muse Hub

Satu app Android untuk menampung semua akun muse.ai milik Dian tanpa log out-log in, plus orkestrator yang membagi tugas prompt ke akun dengan kuota tersisa dan mengumpulkan hasil dalam satu tampilan.

Dibangun dengan Kotlin + Jetpack Compose. Spesifikasi lengkap: [docs/spesifikasi-muse-hub.md](docs/spesifikasi-muse-hub.md).

**Status:** M4 (kuota manual, status sesi, hardening) - spesifikasi v0.1 lengkap.

## Build

```bash
./gradlew assembleDebug
```

APK ada di `app/build/outputs/apk/debug/`.

## Perbaikan

- Fix: crash saat simpan sesi (IV AndroidKeyStore)
- Fix: force close saat tambah akun (22 Des)
- Fix: crash hapus semua data + layar blank buka tugas di WebView
