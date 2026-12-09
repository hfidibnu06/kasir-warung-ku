# KasirWarungKu

Aplikasi kasir, manajemen stok, pencatatan transaksi dan kas keluar, laporan keuangan periodik, ekspor PDF/struk, serta notifikasi pengingat latar belakang berbasis Android untuk mendukung operasional UMKM dan warung.

## Anggota Kelompok
- **Hafid Ibnu Dakwan** (240201011) — Arsitektur MVVM & Repository, Room Database, Manajemen Produk & Kasir, Riwayat Transaksi & Kas Keluar, Laporan & Analitik, Ekspor PDF, WorkManager, serta Dokumentasi
- **Zahara Aulia** (240201021) — Pengumpulan Kebutuhan Pengguna, Dokumentasi Proyek, dan Materi Presentasi

## Daftar Fitur

### Fitur Inti
- **Manajemen Produk & Stok:** Tambah, cari, ubah, dan pantau produk (kode, nama, harga beli/HPP, harga jual, dan jumlah stok), lengkap dengan perhitungan modal stok, indikator stok menipis (`<= 5`), dan label stok habis (`0`).
- **Kasir & Keranjang Belanja:** Pencarian produk cepat, pemilihan item ke keranjang, pengaturan kuantitas (`+`/`-`), perhitungan otomatis total tagihan dan uang kembalian, serta pengurangan stok otomatis saat transaksi berhasil.
- **Riwayat Transaksi & Kas Keluar:** Melihat daftar transaksi penjualan serta mencatat pengeluaran operasional warung (kas keluar).
- **Laporan Keuangan & Analitik:** Filter berdasarkan periode (*Per Tanggal*, *Per Minggu*, *Per Bulan*, *Semua*), ringkasan omzet, laba kotor, total kas keluar, laba bersih, grafik perbandingan pemasukan vs kas keluar (`SalesChartView`), serta daftar produk terlaris.

### Fitur Tambahan
- **Ekspor PDF & Berbagi Struk (`FileProvider`):** Membuat dan membagikan dokumen PDF struk transaksi maupun ringkasan laporan keuangan.
- **Notifikasi Pengingat Latar Belakang (`WorkManager`):** Menjadwalkan notifikasi pengingat rekap harian melalui `DailyRecapWorker` (serta tombol uji notifikasi langsung).

## Teknologi & Arsitektur
- **Bahasa & UI:** Kotlin, XML Layout, `ViewBinding`, `Material Design`, `Navigation Component` (`nav_graph.xml`)
- **Arsitektur & Data:** `MVVM` (`ViewModel`, `LiveData`), `Repository Pattern` (`WarungRepository`), `Room Database` (`AppDatabase`, `ProductEntity`, `TransactionEntity`, `WarungDao`), `RecyclerView` dengan `ListAdapter`
- **Latar Belakang & Berkas:** `WorkManager` (`CoroutineWorker`), `FileProvider`

## Cara Menjalankan Proyek
1. Pastikan **Android Studio** (dengan JDK 17 dan Android SDK yang sesuai) sudah terpasang di komputer.
2. *Clone* atau unduh repositori ini dari `https://github.com/hfidibnu06/kasir-warung-ku.git`.
3. Buka folder proyek di **Android Studio**, lalu tunggu proses **Gradle Sync** selesai.
4. Hubungkan perangkat Android fisik (atau jalankan emulator), lalu klik **Run** (`Shift + F10`) untuk menginstal dan menjalankan aplikasi.

## Integritas Akademik & Sumber Alat Bantu
Kode aplikasi disusun untuk proyek UAS Mobile Programming dengan bantuan dokumentasi resmi Android serta asisten AI untuk perancangan struktur dan pengecekan teknis; seluruh bagian kode dipahami dan diverifikasi oleh pengembang.
