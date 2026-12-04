# GuarantyKeep

**GuarantyKeep** adalah aplikasi Android manajemen garansi digital dan pengarsipan bukti pembelian yang membantu pengguna mencatat informasi produk, memantau masa berlaku garansi secara otomatis, serta menyimpan foto struk/kartu garansi dengan aman di perangkat.

---

## Fitur Utama

- **Autentikasi Akun Pengguna:** Mendukung proses masuk (*Login*), pendaftaran (*Register*), dan keluar akun (*Logout*) berbasis Firebase Authentication agar data terkelola per akun.
- **Dasbor Pemantauan Garansi:** Menampilkan seluruh daftar barang terdaftar lengkap dengan indikator status otomatis (**Garansi Aktif** vs **Masa Garansi Habis**).
- **Manajemen Data Garansi (CRUD):** Tambah, lihat detail, perbarui, dan hapus catatan garansi mencakup nama produk, toko/marketplace, tanggal pembelian, tanggal berakhir garansi, serta catatan tambahan.
- **Arsip Foto Struk & Kartu Garansi:** Mendukung pengambilan gambar langsung melalui **Kamera** maupun pemilihan dari **Galeri** menggunakan `FileProvider`, dengan penyimpanan lokal di memori internal khusus aplikasi (*app-specific internal storage*).
- **Validasi Form & Penanganan State Lengkap:** Dilengkapi validasi input wajib, format email, dan format tanggal kalender (`dd/MM/yyyy`), serta dukungan *Loading State*, *Empty State*, dan *Error State* (termasuk *fallback placeholder* apabila file gambar lokal tidak tersedia).
- **Manajemen Profil Akun & Tema Adaptif:** Halaman informasi akun untuk melihat profil pengguna, memperbarui foto profil secara lokal, serta dukungan tampilan *Light Mode* dan *Dark Mode*.

---

## Teknologi & Arsitektur

- **Bahasa Pemrograman:** Kotlin
- **Arsitektur:** MVVM (*Model-View-ViewModel*) dengan `ViewModel`, `LiveData`, dan `ViewBinding`
- **Basis Data Lokal:** Room Database untuk penyimpanan data garansi terstruktur secara offline
- **Autentikasi:** Firebase Authentication
- **Manajemen Media & Penyimpanan:** AndroidX `FileProvider` dan internal storage (`filesDir`)
- **UI & Komponen:** Material Components for Android, RecyclerView, CardView, dan DatePickerDialog

---

### Catatan Penyimpanan Lokal
Data catatan garansi serta file foto struk dan profil disimpan secara lokal di *app-specific internal storage* perangkat untuk menjaga privasi pengguna tanpa memerlukan izin penyimpanan eksternal publik. Penghapusan aplikasi (*uninstall*) akan turut menghapus data lokal yang tersimpan.
