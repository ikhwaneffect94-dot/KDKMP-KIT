# KDKMP KIT — Android

Aplikasi Android offline untuk mengelompokkan dan membuka dokumen/modul KDKMP dari paket ZIP sumber. Antarmuka dibuat minimalis dan responsif.

## Fitur
- Impor ZIP paket KDKMP satu kali ke penyimpanan aplikasi.
- Kelompok dokumen dibuat otomatis mengikuti nama folder pada ZIP.
- Pencarian nama file dan kelompok modul.
- Buka dokumen melalui aplikasi yang sesuai di Android (WPS Office, Microsoft Office, pembaca PDF, dan sebagainya).
- Sebelum dibuka, aplikasi membuat salinan kerja ke folder keluaran pilihan pengguna.
- Nama file, ekstensi, dan isi template sumber tidak diubah oleh aplikasi.
- Template sumber di penyimpanan privat aplikasi tidak ditimpa ketika salinan kerja diedit.
- Tidak memerlukan akun, backend, atau koneksi internet setelah aplikasi terpasang dan ZIP diimpor.

## Isi paket sumber yang dipetakan
ZIP yang dipakai sebagai dasar pengembangan berisi 80 file dalam 11 folder:

| Kelompok | Jumlah |
|---|---:|
| Pengelolaan Stok dan Barang | 12 |
| Buku Administrasi KDKMP | 14 |
| Pelaporan dan Evaluasi | 10 |
| Administrasi Karyawan dan SDM | 12 |
| Operasional Manajer KDKMP | 10 |
| Verval Sapras KDKMP | 3 |
| Keuangan KDKMP | 1 |
| Dokumen Pendukung | 11 |
| Materi Onboarding | 5 |
| Struktur KDKMP | 1 |
| Buku Saku KDKMP | 1 |
| **Total** | **80** |

Format sumber: 40 XLSX, 25 DOCX, 11 PDF, dan 4 PPTX.

## Cara menggunakan APK
1. Pasang APK di perangkat Android.
2. Salin ZIP paket KDKMP sumber ke perangkat Android (misalnya folder Downloads).
3. Buka **KDKMP KIT** → **Impor ZIP** → pilih ZIP sumber.
4. Pilih **Folder hasil** dan tentukan lokasi penyimpanan, misalnya `Documents/KDKMP KIT`.
5. Buka salah satu kelompok dokumen.
6. Tekan **Isi / Buka** pada file yang dibutuhkan.
7. Pilih aplikasi pembuka. Isi dokumen lalu simpan dari aplikasi tersebut.
8. Hasil kerja berada di folder yang dipilih, di dalam subfolder kelompok modul.

## Catatan penting tentang template
Aplikasi tidak mengubah struktur, layout, rumus, tabel, atau gaya dari template sumber. Ketika tombol **Isi / Buka** dipilih, aplikasi menyalin file sumber secara utuh ke folder hasil dan membuka salinan tersebut. Penyuntingan dilakukan oleh aplikasi Office/PDF yang dipasang di ponsel. Dengan demikian, kemampuan mengedit dan menyimpan dokumen bergantung pada aplikasi pihak ketiga yang digunakan. File sumber di dalam KDKMP KIT tetap utuh.

Paket ZIP asli tidak dibundel ke source repository/APK karena berukuran besar. Pengguna mengimpor ZIP yang sama pada penggunaan pertama. Daftar katalog sumber ada di `app/src/main/assets/catalog.json`.

## Build dari GitHub
Workflow GitHub Actions berjalan otomatis pada push ke `main`, dan dapat dijalankan manual melalui tab **Actions** → **Build Android APK** → **Run workflow**.

Hasil APK tersedia pada bagian **Artifacts** di workflow run dengan nama `KDKMP-KIT-Android-APK`. File build adalah APK debug untuk uji/pasang langsung, bukan APK rilis yang ditandatangani untuk Play Store.

## Build lokal
Persyaratan: JDK 17, Gradle 8.9, Android SDK Platform 35, dan Android Build Tools 35.0.0.
```bash
gradle --no-daemon assembleDebug
```
APK berada di `app/build/outputs/apk/debug/app-debug.apk`.

## Struktur proyek
```text
KDKMP-KIT/
├── .github/workflows/build-apk.yml
├── app/src/main/assets/catalog.json
├── app/src/main/java/id/kdkmp/kit/MainActivity.kt
├── app/src/main/res/values/themes.xml
├── app/src/main/AndroidManifest.xml
├── app/build.gradle.kts
├── build.gradle.kts
├── gradle.properties
└── settings.gradle.kts
```
