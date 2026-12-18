# Panduan KDKMP KIT

## Gambaran aplikasi
Aplikasi memiliki tiga menu:
1. **Input** — memilih kelompok dan mengisi dokumen melalui form sederhana.
2. **Pustaka** — membaca buku saku, SOP, pedoman, peraturan dan materi onboarding langsung di aplikasi.
3. **Pengaturan** — melihat status paket dokumen dan informasi penyimpanan.

Pengguna aplikasi tidak perlu memilih ZIP. Semua template dan bahan bacaan tertanam di APK setelah maintainer menambahkan paket aset repository dan menjalankan build.

## Cara mengisi dokumen
1. Buka menu **Input**.
2. Pilih kelompok, misalnya Administrasi Karyawan & SDM.
3. Pilih dokumen seperti Data Karyawan, Absensi Harian, Jadwal Shift, atau Rekap Absensi.
4. Isi kolom pada form. Tampilan form bukan grid Excel atau halaman Word.
5. Tekan **Simpan draft** untuk menyimpan input di perangkat, atau **Ekspor XLSX/DOCX/PDF** untuk menghasilkan dokumen berdasarkan template sumber.
6. Pilih folder dan nama file keluaran pada dialog simpan Android.

Draft form disimpan lokal di perangkat. Ekspor membuat file baru dan tidak mengubah template asli yang tertanam dalam aplikasi.

## Jenis form
- Workbook Excel: aplikasi menampilkan kolom yang dipetakan dalam skema. Sel rumus/rekap yang tidak ditandai sebagai input tidak ditampilkan sebagai kolom isian. Sheet bisa dipilih dari tombol pemilih sheet.
- Word: aplikasi menampilkan kolom data yang dipetakan dari tabel pada dokumen sumber.
- PDF Reviu KDKMP Tahap II: pemetaan awal hanya mencakup 8 kolom identitas di halaman 1. Bagian checklist pembangunan, wawancara, dimensi, observasi, catatan dan tanda tangan pada halaman 2–11 belum dipetakan lengkap. Jangan gunakan ekspor tahap awal sebagai laporan reviu lengkap.

## Cara membaca materi
1. Pilih menu **Pustaka**.
2. Pilih kelompok materi.
3. Buka buku, SOP, PDF atau materi pelatihan.
4. Dokumen scan dan slide tertentu tampil sebagai halaman gambar di pembaca internal; materi berbasis teks tampil sebagai teks yang dapat digulir.

## Format keluaran dan template
- XLSX tetap diekspor sebagai XLSX.
- DOCX tetap diekspor sebagai DOCX.
- PDF tetap diekspor sebagai PDF.
- Aplikasi menyalin template sumber lebih dulu dan hanya mengisi bagian yang dipetakan. Template bawaan tidak ditimpa.
- Pastikan data sudah benar sebelum ekspor. Untuk workbook dengan jumlah baris terbatas, aplikasi menerapkan batas sesuai skema template.

## Instalasi APK untuk pengguna
1. Unduh APK hasil workflow GitHub Actions.
2. Izinkan pemasangan aplikasi dari sumber yang digunakan.
3. Pasang KDKMP KIT.
4. Jalankan aplikasi. Paket modul disiapkan otomatis saat aplikasi pertama kali dibuka.
5. Tidak perlu mengimpor ZIP dan tidak perlu memasang WPS/Office untuk memakai form dan pustaka internal.

## Catatan maintainer repository
Sebelum APK lengkap dibangun, unggah satu kali file `KDKMP-KIT-assets-upload.zip` ke root repository. Workflow GitHub Actions akan mengekstrak paket tersebut ke `app/src/main/assets/`. Paket berisi:
- `source_templates.zip.gz` — 64 template yang dapat diisi.
- `library_assets.zip` — teks untuk 16 bahan pustaka dan 304 halaman visual internal untuk dokumen scan/slide.

Pengguna akhir tidak perlu melakukan langkah ini dan tidak perlu memilih ZIP. Setelah paket aset di-commit ke branch `main`, workflow otomatis memvalidasi aset lalu membangun APK.
