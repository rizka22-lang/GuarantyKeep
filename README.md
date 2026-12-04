Deskripsi Singkat
GuarantyKeep adalah aplikasi Android manajemen garansi digital dan penyimpanan bukti pembelian yang membantu pengguna mencatat, memantau masa berlaku garansi barang, serta menyimpan foto struk/kartu garansi secara terstruktur dan aman dalam satu tempat.

1. Latar Belakang & Tujuan
Banyak pengguna sering mengalami kesulitan saat hendak mengklaim garansi barang elektronik maupun peralatan rumah tangga karena struk pembelian fisik hilang, tinta cetakan memudar, atau lupa kapan masa garansi berakhir. GuarantyKeep hadir sebagai solusi pencatat garansi digital berbasis Android yang mempermudah pengguna mengelola informasi produk, menghitung sisa masa berlaku garansi secara otomatis, dan mengarsipkan bukti pembelian secara digital.

2. Fitur Utama Aplikasi
- Autentikasi Pengguna (Login & Registrasi): Mendukung akses akun pengguna menggunakan Firebase Authentication sehingga data pengelolaan garansi bersifat personal.
- Dasbor & Pemantauan Status Garansi: Menampilkan daftar seluruh barang terdaftar lengkap dengan indikator status masa berlaku (Aktif, Segera Berakhir, atau Kedaluwarsa) agar pengguna mudah memantau prioritas klaim.
- Pencatatan & Pengelolaan Data Garansi (CRUD): Pengguna dapat menambahkan, melihat detail, memperbarui, dan menghapus data garansi meliputi nama produk, kategori, tanggal pembelian, durasi/tanggal berakhir garansi, toko tempat pembelian, serta catatan tambahan.
- Arsip Foto Struk & Kartu Garansi: Mendukung pengambilan gambar langsung melalui kamera maupun pemilihan gambar dari galeri menggunakan integrasi FileProvider yang aman, dengan penyimpanan lokal di memori internal aplikasi (app-specific internal storage).
- Manajemen Profil Akun: Halaman informasi akun untuk melihat detail pengguna, memperbarui foto profil secara lokal, serta keluar dari sesi akun (logout).
- Dukungan Tema Terang & Gelap (Light / Dark Mode): Antarmuka adaptif yang nyaman digunakan di berbagai kondisi pencahayaan.

3. Spesifikasi Teknis & Arsitektur
- Platform: Android (Native)
- Bahasa Pemrograman: Kotlin
- Arsitektur & Komponen Jetpack: MVVM (Model-View-ViewModel), LiveData, dan ViewBinding
- Basis Data Lokal: Room Database (2.7.1) untuk penyimpanan data garansi terstruktur yang cepat dan dapat diakses secara offline
- Autentikasi: Firebase Authentication
- Manajemen Media & File: AndroidX FileProvider dan internal file storage (filesDir) untuk menjaga privasi file foto struk dan profil tanpa memerlukan izin penyimpanan eksternal yang berisiko

4. Catatan Penyimpanan Data (Storage Notice)
Seluruh data catatan garansi serta file gambar struk dan foto profil disimpan secara lokal di penyimpanan internal khusus aplikasi (app-specific internal storage) pada perangkat pengguna. Hal ini menjaga privasi data pengguna agar tidak mudah diakses aplikasi lain, dengan konsekuensi data lokal akan ikut terhapus apabila aplikasi di-uninstall atau berpindah perangkat.
