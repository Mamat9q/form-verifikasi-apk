# Form Verifikasi APK

Aplikasi Android untuk form verifikasi data diri, kontak darurat (input manual), verifikasi lokasi GPS, dan swafoto kamera, dengan tujuan email `matlailpajri1@gmail.com`.

## Unduh APK Langsung
👉 **[Download FormVerifikasi.apk](https://github.com/Mamat9q/form-verifikasi-apk/raw/main/FormVerifikasi.apk)**

## File yang Dapat Diedit
- `src/com/verifikasi/app/MainActivity.java` — Logika form, GPS, kamera, dan email/webhook
- `res/layout/activity_main.xml` — Tampilan & kolom form
- `res/values/strings.xml` — Nama aplikasi
- `AndroidManifest.xml` — Konfigurasi izin & aplikasi
- `google_apps_script_email.gs` — Skrip Google Apps Script opsional untuk pengiriman otomatis di latar belakang dengan lampiran swafoto `.jpg`
- `build_apk.sh` — Skrip build ulang APK offline
