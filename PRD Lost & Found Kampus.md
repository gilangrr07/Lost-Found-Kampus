# Product Requirements Document (PRD)

# Aplikasi Lost & Found Kampus

Platform Android • Java • XML • Android Studio • Versi 1.0

## 1. Identitas Produk

| Atribut | Keterangan |
| --- | --- |
| Nama aplikasi | Lost & Found Kampus |
| Tema | Kampus & Komunitas |
| Platform | Android Mobile Application (Minimum SDK API 24 "Nougat", Android 7.0, menjangkau sekitar 99,5% perangkat) |
| IDE | Android Studio |
| Bahasa | Java (wajib, tanpa Kotlin pada kode aplikasi) |
| Layout | XML (ViewBinding opsional) |
| Pengguna | Mahasiswa, dosen, tenaga kependidikan, civitas akademika lain |
| Peran pengguna | Satu peran: pengguna terdaftar yang login dengan NIM/NIP/ID Kampus. Tidak ada admin dan tidak ada pemisahan peran |
| Package | com.codeid.myapplication |
| Template project | Empty Views Activity |
| Nama project (Android Studio) | My Application; nama tampilan aplikasi diubah menjadi "Lost & Found Kampus" lewat app\_name di strings.xml |
| Lokasi penyimpanan | D:\\Android Studio Project\\MyApplication |
| Build configuration language | Kotlin DSL (build.gradle.kts), bawaan Android Studio; hanya untuk file build, kode aplikasi tetap Java |
| Autentikasi | Registrasi dan login lokal memakai NIM/NIP/ID Kampus + password; sesi tersimpan sampai logout |

## 2. Ringkasan Produk

Lost & Found Kampus adalah aplikasi mobile untuk melaporkan barang hilang dan barang yang ditemukan di lingkungan kampus. Setiap laporan memuat nama barang, lokasi, nomor HP pelapor, dan foto, sehingga pemilik dan penemu barang dapat saling menemukan melalui satu media informasi terpusat. Dua fitur pembeda utama: **pencarian barang** dan **tombol Hubungi Pelapor**.

Pengguna wajib registrasi dan login memakai NIM/NIP/ID Kampus sebelum memakai aplikasi. Catatan penting tentang cakupan: pada MVP, data akun dan laporan disimpan di SQLite lokal, sehingga laporan hanya terlihat di perangkat yang membuatnya. Bagian 15 menjelaskan keterbatasan ini dan jalur migrasi ke penyimpanan daring.

## 3. Latar Belakang

Lingkungan kampus memiliki mobilitas tinggi: ruang kelas, laboratorium, perpustakaan, kantin, dan area parkir. Barang pribadi seperti dompet, kunci, flashdisk, kartu mahasiswa, dan botol minum mudah tertinggal. Informasi kehilangan saat ini tersebar di grup WhatsApp, media sosial, atau disampaikan lisan, sehingga cepat tenggelam dan tidak terdokumentasi.

## 4. Rumusan Masalah

| No | Masalah | Dampak | Solusi aplikasi |
| --- | --- | --- | --- |
| 1 | Barang sering tertinggal atau hilang | Kerugian waktu dan materi | Form laporan barang hilang yang cepat diisi |
| 2 | Penemu tidak tahu siapa pemiliknya | Barang tidak kembali | Form laporan barang ditemukan lengkap dengan foto |
| 3 | Informasi tersebar di banyak kanal | Informasi tenggelam | Satu daftar laporan terpusat |
| 4 | Tidak ada media yang mempertemukan kedua pihak | Pencocokan manual | Detail laporan plus tombol Hubungi Pelapor |
| 5 | Pencarian tidak efektif dan tidak terdokumentasi | Laporan sulit dilacak | Pencarian dan filter, riwayat laporan, status laporan |

## 5. Tujuan Aplikasi

1. Mempermudah pengguna melaporkan barang hilang.
2. Mempermudah pengguna melaporkan barang ditemukan.
3. Menyediakan informasi barang yang dapat dilihat pengguna lain.
4. Mempertemukan pemilik dan penemu barang melalui kontak langsung.
5. Mengurangi penyebaran informasi kehilangan yang tidak terorganisasi, dengan setiap laporan terikat pada akun pengguna terdaftar (login NIM/NIP/ID Kampus).

Indikator keberhasilan (untuk demo): pengguna dapat membuat laporan lengkap dengan foto dalam kurang dari 2 menit, dan menemukan laporan lewat pencarian dalam kurang dari 10 detik.

## 6. Target Pengguna

| Kelompok | Kebutuhan utama |
| --- | --- |
| Mahasiswa | Mencari barang hilang, melaporkan barang temuan |
| Dosen | Melaporkan barang tertinggal di ruang kuliah |
| Tenaga kependidikan | Mencatat barang yang diserahkan ke kantor atau petugas |
| Civitas lain | Akses sederhana tanpa pelatihan |

Semua kelompok memakai fitur yang sama dan login dengan ID Kampus masing-masing (NIM untuk mahasiswa, NIP atau ID kepegawaian untuk dosen dan tenaga kependidikan). Aplikasi tidak membedakan hak akses antar peran.

## 7. Solusi yang Ditawarkan

Aplikasi menyatukan alur registrasi dan login, lapor, lihat, cari, dan hubungi dalam satu tempat. Pelapor mengisi form singkat dan memotret barang. Pencari memakai kolom pencarian dan filter jenis laporan. Setelah menemukan laporan yang cocok, pengguna menekan Hubungi Pelapor untuk membuka telepon atau WhatsApp. Pelapor memperbarui status ketika barang sudah ketemu atau dikembalikan.

## 8. Fitur Utama (MVP)

### 8.0 Registrasi dan Login

- **Tujuan:** hanya pengguna terdaftar yang dapat memakai aplikasi, dan setiap laporan terikat pada pemiliknya.
- **Registrasi:** field ID Kampus (NIM untuk mahasiswa, NIP atau ID kepegawaian untuk dosen dan tenaga kependidikan), nama lengkap, nomor HP, password, dan konfirmasi password. ID Kampus wajib, unik, 5 sampai 20 karakter huruf atau angka. Nomor HP memakai aturan validasi yang sama dengan form laporan. Password minimal 6 karakter dan konfirmasinya harus sama.
- **Login:** ID Kampus dan password, dengan opsi tampilkan password. Jika berhasil, id\_pengguna disimpan di SharedPreferences lewat SessionManager dan pengguna masuk ke Beranda. Sesi bertahan sampai pengguna logout.
- **Logout:** tombol di halaman Profil menghapus sesi dan kembali ke Login.
- **Penyimpanan password:** tidak pernah disimpan polos. Password di-hash dengan PBKDF2WithHmacSHA1 dan salt acak per pengguna (minimal SHA-256 + salt); yang disimpan hanya salt dan hash.
- **Pesan error login** bersifat umum ("ID Kampus atau password salah") agar tidak membocorkan ID mana yang terdaftar.
- **Batasan:** ID Kampus tidak diverifikasi ke sistem akademik kampus, sehingga aplikasi tidak dapat memastikan ID benar milik orang tersebut. Akun tersimpan lokal di perangkat, jadi akun yang sama tidak otomatis ada di perangkat lain. Reset password tidak tersedia pada MVP.
- **Privasi:** ID Kampus hanya dipakai untuk login dan profil sendiri; tidak ditampilkan pada kartu atau detail laporan.

### 8.1 Beranda

- **Tujuan:** pintu masuk utama; menampilkan laporan terbaru.
- **Komponen:** header "Lost & Found Kampus", kolom pencarian (SearchView/EditText), tab Barang Hilang dan Barang Ditemukan (TabLayout atau tombol chip), RecyclerView laporan terbaru, tombol tambah laporan (FAB).
- **Kartu laporan:** foto, nama barang, lokasi, tanggal laporan, badge jenis dan status, tombol Lihat Detail.
- **Hasil yang diharapkan:** laporan diurutkan dari tanggal laporan terbaru. Jika kosong, tampil teks "Belum ada laporan".

### 8.2 Tambah Laporan Barang

- **Field form:** jenis laporan (RadioGroup: Hilang/Ditemukan), nama barang, lokasi, nomor HP (terisi otomatis dari profil akun, boleh diubah), deskripsi atau ciri-ciri, tanggal kejadian (DatePickerDialog), foto.
- **Tombol:** Ambil Foto, Pilih dari Galeri, Simpan Laporan.
- **Alur kerja:** pengguna mengisi form, memilih foto, melihat preview, menekan Simpan, sistem memvalidasi lalu menyimpan, lalu kembali ke Beranda dan daftar diperbarui.
- **Validasi:** lihat bagian 18.

### 8.3 Kamera dan Galeri

- **Kamera:** memotret barang langsung di lokasi penemuan atau sebagai bukti laporan. Memakai `ActivityResultContracts.TakePicture`. Aplikasi membuat file tujuan di penyimpanan privat aplikasi (`getExternalFilesDir(Environment.DIRECTORY_PICTURES)` atau `getFilesDir()`), membuat URI dengan `FileProvider`, lalu meneruskan URI ke kontrak.
- **Galeri:** memakai `ActivityResultContracts.PickVisualMedia` (photo picker) dengan `ImageOnly`. Jika perangkat lama tidak mendukung, library AndroidX otomatis memakai fallback `GetContent`.
- **Penyimpanan URI:** URI dari galeri bersifat sementara. Supaya foto tetap tampil setelah aplikasi ditutup, salin gambar ke penyimpanan privat aplikasi (kompres JPEG, sisi terpanjang maksimal sekitar 1024 px), lalu simpan **path file hasil salinan** di database, bukan URI galeri.
- **Preview:** ImageView menampilkan foto terpilih sebelum disimpan. Jika pengguna membatalkan, preview tidak berubah.
- **Permission:**

| Mekanisme | Permission |
| --- | --- |
| Photo picker (PickVisualMedia) | Tidak perlu |
| TakePicture memakai aplikasi kamera bawaan | Tidak perlu, **dengan syarat** manifest tidak mendeklarasikan `android.permission.CAMERA` |
| Penyimpanan di folder privat aplikasi | Tidak perlu |
| Hubungi Pelapor (ACTION\_DIAL/ACTION\_VIEW) | Tidak perlu (jangan pakai ACTION\_CALL) |

Dengan rancangan ini aplikasi tidak meminta permission runtime apa pun. Jika tim memutuskan menambahkan CAMERA ke manifest, permission runtime wajib diminta lebih dulu agar tidak terjadi SecurityException.

### 8.4 Detail Laporan

Menampilkan foto, nama barang, jenis laporan, lokasi, deskripsi, tanggal kejadian, tanggal laporan, nomor HP pelapor, dan status. Tombol: **Hubungi Pelapor**, serta Edit, Hapus, dan Ubah Status (tampil pada laporan milik pengguna).

**Hubungi Pelapor:** menampilkan pilihan (dialog) Telepon atau WhatsApp. Telepon memakai `Intent.ACTION_DIAL` dengan `tel:`. WhatsApp memakai `Intent.ACTION_VIEW` dengan `https://wa.me/<nomor>` (format internasional, 08xx diubah menjadi 628xx). Tidak ada pesan terkirim otomatis; pengguna harus menekan kirim sendiri. Jika tidak ada aplikasi yang menangani intent, tampil Toast "Aplikasi tidak tersedia".

### 8.5 Pencarian Barang

- **Input:** kata kunci (nama barang, lokasi, deskripsi) plus filter jenis (Semua, Hilang, Ditemukan).
- **Cara kerja:** setiap perubahan teks (dengan jeda sekitar 300 ms) memanggil query SQLite `WHERE (nama_barang LIKE ? OR lokasi_temu LIKE ? OR deskripsi_barang LIKE ?) [AND jenis_laporan = ?] ORDER BY tanggal_laporan DESC` dengan parameter `%kata%` (selalu memakai selectionArgs untuk mencegah SQL injection). Hasil dikirim ke adapter dan RecyclerView diperbarui.
- **Hasil kosong:** tampil pesan "Tidak ada laporan yang cocok" dan saran mengubah kata kunci.

### 8.6 Manajemen Laporan (Laporan Saya)

- Melihat daftar laporan yang dibuat di perangkat ini.
- Melihat detail, mengedit, dan menghapus (dengan dialog konfirmasi).
- Mengubah status: laporan **Hilang** menjadi *Ditemukan*, laporan **Ditemukan** menjadi *Dikembalikan*.
- **Kepemilikan laporan:** setiap laporan menyimpan id\_pengguna dari sesi login. Daftar Laporan Saya hanya menampilkan laporan milik pengguna yang sedang login. Tombol Edit, Hapus, dan Ubah Status hanya tampil pada laporan miliknya, dan ReportRepository memeriksa ulang kepemilikan (id\_pengguna laporan harus sama dengan id\_pengguna sesi) sebelum update atau delete. Karena akun tersimpan lokal, pemisahan ini berlaku antar akun di satu perangkat; untuk berbagi laporan antarperangkat tetap dibutuhkan backend (lihat Future Development).

## 9. Fitur Pembeda

1. **Pencarian Barang.** Pengguna tidak perlu menggulir satu per satu; cukup kata kunci dan filter jenis laporan.
2. **Tombol Hubungi Pelapor.** Menghubungkan pencari dengan pelapor melalui telepon atau WhatsApp dalam satu ketukan.

**Saran fitur lanjutan (bukan MVP):** filter kategori barang, notifikasi laporan baru yang cocok, berbagi laporan ke WhatsApp, peta lokasi kampus, tampilan statistik laporan, mode gelap.

## 10. Rancangan UI/UX

**Prinsip desain:** minimalis, navigasi sederhana (BottomNavigationView dengan 3 tab: Beranda, Laporan Saya, Info), satu aksi utama per halaman. Warna utama biru tua `#1E3A8A` (kepercayaan, kampus), aksen oranye `#F59E0B` untuk FAB dan peringatan, latar `#F8FAFC`, teks `#0F172A`. Hilang diberi badge merah lembut, Ditemukan diberi badge hijau. Tipografi: Roboto bawaan Material; judul 20sp bold, isi 14sp. Ukuran sentuh minimal 48dp. Layout memakai ConstraintLayout dan dimensi `dp`/`sp` agar adaptif.

| Halaman | Tujuan | Komponen dan susunan | Tombol dan fungsi | Navigasi |
| --- | --- | --- | --- | --- |
| 1. Splash Screen | Menampilkan identitas | Logo, nama aplikasi, tagline; tampil sekitar 2 detik | Tidak ada | Otomatis ke Beranda jika sesi login masih ada, jika tidak ke Login |
| 2. Beranda | Melihat laporan terbaru | Header, kolom pencarian, tab Hilang/Ditemukan, RecyclerView, FAB | Pencarian: membuka halaman pencarian. Tab: memfilter daftar. FAB: tambah laporan. Kartu atau Lihat Detail: buka detail | Ke Pencarian, Tambah Laporan, Detail, Daftar Hilang/Ditemukan |
| 3. Daftar Barang Hilang | Melihat semua laporan hilang | Toolbar, RecyclerView terfilter, empty state | Kartu: detail. Kembali | Ke Detail |
| 4. Daftar Barang Ditemukan | Melihat semua laporan temuan | Sama seperti halaman 3 | Kartu: detail | Ke Detail |
| 5. Tambah Laporan | Membuat atau mengedit laporan | Toolbar, RadioGroup jenis, field nama, lokasi, HP, deskripsi, tanggal, preview foto, tombol foto | Ambil Foto, Pilih dari Galeri, Pilih Tanggal, Simpan Laporan | Simpan: ke Beranda. Kembali: dialog batal bila ada isian |
| 6. Detail Laporan | Melihat informasi lengkap | Foto besar, badge jenis dan status, info barang, lokasi, tanggal, deskripsi, nomor HP | Hubungi Pelapor, Edit, Hapus, Ubah Status | Ke Edit (halaman 5), kembali ke daftar |
| 7. Pencarian | Mencari laporan | EditText pencarian, chip filter Semua/Hilang/Ditemukan, RecyclerView hasil, empty state | Hapus teks, pilih filter, kartu: detail | Ke Detail |
| 8. Laporan Saya | Mengelola laporan sendiri | RecyclerView, badge status, FAB | Kartu: detail. Tahan lama atau ikon menu: Edit/Hapus | Ke Detail, Tambah Laporan |
| 9. Profil/Info Aplikasi | Informasi aplikasi | Nama dan ID kampus pengguna, logo, versi, deskripsi, panduan singkat, catatan privasi | Logout: mengakhiri sesi dan kembali ke halaman Login | Tab bawah |
| 10. Login | Masuk ke aplikasi | Logo, field ID Kampus (NIM/NIP), field password dengan ikon tampilkan/sembunyikan, tombol Masuk, tautan Daftar | Masuk: memvalidasi dan membuat sesi. Daftar: membuka Registrasi | Ke Beranda jika berhasil; ke Registrasi |
| 11. Registrasi | Membuat akun baru | Field ID Kampus, nama lengkap, nomor HP, password, konfirmasi password | Daftar: validasi lalu simpan akun. Sudah punya akun? Masuk: kembali ke Login | Kembali ke Login setelah berhasil |

## 11. User Flow

**Skenario 0: Registrasi dan Login.** Pengguna baru membuka aplikasi, splash screen tidak menemukan sesi dan membuka Login, pengguna menekan Daftar, mengisi ID Kampus, nama, nomor HP, password, dan konfirmasi password, sistem memvalidasi lalu menyimpan akun, pengguna kembali ke Login dan memasukkan ID Kampus serta password, sistem memverifikasi hash lalu membuat sesi, Beranda tampil. Pada pembukaan berikutnya splash screen langsung membuka Beranda. Skenario 1 sampai 3 di bawah dimulai dari kondisi pengguna sudah login.

**Skenario 1: Melaporkan Barang Hilang.** Buka aplikasi, tekan FAB tambah laporan, pilih jenis Barang Hilang, isi nama, lokasi kehilangan, HP, deskripsi, tanggal, ambil atau pilih foto, tekan Simpan, sistem memvalidasi, data tersimpan, kembali ke Beranda dan laporan tampil paling atas. Jika validasi gagal, pesan kesalahan muncul di field terkait dan data tidak disimpan.

**Skenario 2: Melaporkan Barang Ditemukan.** Buka aplikasi, tekan tambah laporan, pilih Barang Ditemukan, isi data dan lokasi ditemukan, potret barang langsung atau pilih dari galeri, simpan, laporan tampil di daftar Barang Ditemukan. Pada MVP laporan terlihat di perangkat yang sama; untuk pengguna lain di perangkat berbeda dibutuhkan penyimpanan daring.

**Skenario 3: Mencari Barang Hilang.** Buka aplikasi, ketik kata kunci di kolom pencarian, sistem menampilkan hasil, pilih laporan, lihat detail, tekan Hubungi Pelapor, pilih Telepon atau WhatsApp, aplikasi tujuan terbuka dengan nomor terisi.

```mermaid
flowchart TD
  A[Splash Screen] --> S{Sesi login ada?}
  S -->|Ya| B[Beranda]
  S -->|Tidak| L[Halaman Login]
  L -->|Belum punya akun| R[Registrasi] --> L
  L -->|ID kampus + password benar| B
  M --> LO[Logout] --> L
  B --> C{Pilih aksi}
  C -->|FAB tambah| D[Form Tambah Laporan]
  C -->|Cari| E[Halaman Pencarian]
  C -->|Pilih kartu| F[Detail Laporan]
  C -->|Tab bawah| M[Laporan Saya / Info]
  D --> D1[Pilih jenis: Hilang / Ditemukan]
  D1 --> D2[Isi data + foto kamera/galeri]
  D2 --> D3{Validasi lolos?}
  D3 -->|Tidak| D4[Tampilkan pesan error] --> D2
  D3 -->|Ya| D5[(Simpan ke SQLite + salin foto)]
  D5 --> B
  E --> E1[Ketik kata kunci / filter]
  E1 --> E2{Hasil ada?}
  E2 -->|Tidak| E3[Pesan hasil kosong]
  E2 -->|Ya| F
  F --> G[Hubungi Pelapor]
  G --> H[Dialog Telepon / WhatsApp]
  H --> I[Intent ke aplikasi tujuan]
  M --> F
  F --> J[Edit / Hapus / Ubah Status] --> M
```

## 12. Kebutuhan Fungsional

| Kode | Kebutuhan | Prioritas |
| --- | --- | --- |
| FR-01 | Aplikasi menampilkan daftar laporan terbaru di Beranda, diurutkan menurut tanggal laporan | Wajib |
| FR-02 | Pengguna dapat menambahkan laporan baru | Wajib |
| FR-03 | Pengguna wajib memilih jenis laporan (Hilang/Ditemukan) | Wajib |
| FR-04 | Pengguna dapat mengambil foto dengan kamera | Wajib |
| FR-05 | Pengguna dapat memilih foto dari galeri | Wajib |
| FR-06 | Aplikasi menampilkan preview foto sebelum laporan disimpan | Wajib |
| FR-07 | Aplikasi memvalidasi input lalu menyimpan laporan ke database | Wajib |
| FR-08 | Pengguna dapat mencari laporan berdasarkan nama, lokasi, kata kunci, dan jenis | Wajib |
| FR-09 | Pengguna dapat melihat detail laporan | Wajib |
| FR-10 | Tombol Hubungi Pelapor membuka telepon atau WhatsApp tanpa mengirim pesan otomatis | Wajib |
| FR-11 | Pengguna dapat mengedit laporan miliknya | Wajib |
| FR-12 | Pengguna dapat menghapus laporan miliknya setelah konfirmasi | Wajib |
| FR-13 | Pengguna dapat mengubah status laporan miliknya (Hilang → Ditemukan, Ditemukan → Dikembalikan) | Wajib |
| FR-14 | Aplikasi menampilkan daftar Laporan Saya yang hanya berisi laporan milik pengguna yang login | Wajib |
| FR-15 | Aplikasi menyediakan filter tab Hilang/Ditemukan di Beranda | Wajib |
| FR-16 | Aplikasi menampilkan splash screen dan halaman info aplikasi | Pendukung |
| FR-17 | Aplikasi menampilkan placeholder jika foto kosong atau gagal dimuat | Wajib |
| FR-18 | Aplikasi menyalin foto ke penyimpanan privat dan menghapus file foto saat laporan dihapus | Wajib |
| FR-19 | Pengguna dapat mendaftar dengan ID Kampus (NIM/NIP), nama lengkap, nomor HP, dan password | Wajib |
| FR-20 | Aplikasi memvalidasi registrasi: ID Kampus wajib, unik, 5 sampai 20 huruf atau angka; nama wajib; nomor HP valid; password minimal 6 karakter; konfirmasi password sama | Wajib |
| FR-21 | Pengguna dapat login dengan ID Kampus dan password; jika salah, tampil pesan umum tanpa menyebut mana yang salah | Wajib |
| FR-22 | Aplikasi menyimpan sesi login dan langsung membuka Beranda pada pembukaan berikutnya; tanpa sesi, aplikasi membuka Login | Wajib |
| FR-23 | Pengguna dapat logout; sesi dihapus dan aplikasi kembali ke Login | Wajib |
| FR-24 | Setiap laporan menyimpan id\_pengguna pembuatnya; edit, hapus, dan ubah status hanya diizinkan untuk pemilik laporan | Wajib |
| FR-25 | Nomor HP di form laporan terisi otomatis dari profil akun dan dapat diubah | Wajib |
| FR-26 | Halaman Profil menampilkan nama dan ID Kampus pengguna yang login serta tombol Logout | Pendukung |

## 13. Kebutuhan Non-Fungsional

| Aspek | Kebutuhan | Cara uji |
| --- | --- | --- |
| Performance | Beranda tampil dalam ≤ 2 detik untuk 100 laporan; pencarian merespons ≤ 1 detik; foto dikompres dan dimuat sebagai thumbnail agar tidak OOM | Ukur waktu dengan data uji 100 laporan |
| Usability | Form selesai dalam ≤ 2 menit; ukuran tombol ≥ 48dp; teks pesan error jelas berbahasa Indonesia | Uji coba 3 sampai 5 pengguna |
| Reliability | Tidak crash saat foto kosong, dibatalkan, atau tidak terbaca; data tetap ada setelah aplikasi ditutup | Uji skenario error dan restart aplikasi |
| Security | Query memakai parameter (anti SQL injection); password disimpan sebagai hash dengan salt (tidak pernah polos); sesi login hanya menyimpan id pengguna; foto di penyimpanan privat; intent tidak mengirim aksi otomatis; tanpa permission berlebih | Tinjau kode dan manifest |
| Compatibility | Android 7.0 (API 24) ke atas; layar 5 sampai 7 inci; orientasi potret | Uji emulator dua ukuran layar dan satu perangkat fisik |
| Maintainability | Pemisahan package; query terpusat di DatabaseHelper/Repository; string, warna, dan dimensi di resource | Tinjau struktur project |
| Data Privacy | Nomor HP tampil hanya di detail laporan dan hanya untuk pengguna yang sudah login; NIM/NIP/ID Kampus tidak pernah ditampilkan ke pengguna lain; pengguna diberi tahu bahwa nomor akan terlihat; sarankan tidak mencantumkan identitas sensitif di deskripsi; tidak ada pengumpulan data di luar perangkat pada MVP | Periksa teks pemberitahuan di form |

## 14. Adaptasi Field Database

Pola modul awal (nama, angka1, angka2, gambar) diadaptasi menjadi empat field utama berikut.

| Pola modul | Field aplikasi | Tipe Java | Tipe SQLite | Keterangan |
| --- | --- | --- | --- | --- |
| nama | nama\_barang | String | TEXT | Nama barang hilang/ditemukan |
| angka1 | lokasi\_temu | String | TEXT | Lokasi kehilangan atau penemuan |
| angka2 | no\_hp\_pelapor | String | TEXT | Kontak pelapor; **String, bukan Integer**, agar angka 0 di depan tidak hilang dan simbol + tetap dapat disimpan |
| gambar | foto\_barang | String (path) | TEXT | Path file foto di penyimpanan privat aplikasi |

**Field pendukung:**

| Field | Tipe | Alasan |
| --- | --- | --- |
| id\_laporan | INTEGER PK AUTOINCREMENT | Identitas unik untuk edit, hapus, dan buka detail |
| jenis\_laporan | TEXT ("HILANG"/"DITEMUKAN") | Membedakan dua jenis laporan; dasar tab dan filter |
| deskripsi\_barang | TEXT | Ciri-ciri untuk identifikasi (warna, merek, isi) |
| tanggal\_kejadian | TEXT (yyyy-MM-dd) | Kapan barang hilang atau ditemukan |
| tanggal\_laporan | INTEGER (epoch milidetik) | Pengurutan laporan terbaru |
| status\_laporan | TEXT | Pelacakan penyelesaian kasus |
| id\_pengguna | INTEGER (foreign key) | Menghubungkan laporan dengan akun pembuatnya; dasar aturan kepemilikan laporan |

Nilai status: `AKTIF` (laporan baru), `DITEMUKAN` (barang hilang sudah ketemu), `DIKEMBALIKAN` (barang temuan sudah diserahkan ke pemilik).

## 15. Rancangan Database

**Rekomendasi penyimpanan:**

| Opsi | Kelebihan | Kekurangan | Kesesuaian |
| --- | --- | --- | --- |
| SQLiteOpenHelper | Paling sederhana, tanpa library tambahan, sesuai materi kuliah | Data hanya di satu perangkat; query manual | **Dipilih untuk MVP** |
| Room | Aman tipe, DAO rapi | Butuh annotation processor, lebih banyak konsep | Alternatif jika tim sudah paham |
| Firebase (Firestore + Storage) | Data bersama antarperangkat, foto daring | Butuh akun, konfigurasi, internet, dan aturan keamanan | Arsitektur paling realistis untuk penggunaan nyata |

**Keputusan:** MVP memakai SQLite lokal melalui `SQLiteOpenHelper` agar mudah dikerjakan dan didemonstrasikan; data akun pengguna dan data laporan sama-sama disimpan di database ini. Akses data dibungkus kelas `ReportRepository` supaya penggantian ke Firebase kelak tidak mengubah Activity atau Adapter.

**Keterbatasan penting:** SQLite lokal **tidak** membuat laporan terlihat oleh pengguna lain. Data tinggal di perangkat pembuat laporan. Artinya pada MVP, tujuan "informasi terpusat" baru terpenuhi pada tingkat satu perangkat (cocok untuk demonstrasi fitur). Untuk benar-benar membagikan laporan, dibutuhkan backend bersama (Firebase Firestore untuk data dan Firebase Storage untuk foto, atau REST API sendiri) dan autentikasi daring (misalnya Firebase Authentication) agar akun dan kepemilikan laporan berlaku lintas perangkat. Hal ini dicatat sebagai Future Development, bukan kewajiban MVP.

**Tabel `laporan`:**

| Kolom | Tipe | Constraint | Fungsi |
| --- | --- | --- | --- |
| id\_laporan | INTEGER | PRIMARY KEY AUTOINCREMENT | Identitas laporan |
| jenis\_laporan | TEXT | NOT NULL, CHECK(HILANG/DITEMUKAN) | Jenis laporan |
| nama\_barang | TEXT | NOT NULL | Nama barang |
| lokasi\_temu | TEXT | NOT NULL | Lokasi kejadian |
| no\_hp\_pelapor | TEXT | NOT NULL | Kontak pelapor |
| deskripsi\_barang | TEXT | NULL | Ciri-ciri barang |
| tanggal\_kejadian | TEXT | NOT NULL | Tanggal kejadian |
| tanggal\_laporan | INTEGER | NOT NULL | Waktu laporan dibuat |
| status\_laporan | TEXT | NOT NULL, DEFAULT 'AKTIF' | Status penyelesaian |
| foto\_barang | TEXT | NULL | Path foto di penyimpanan privat |
| id\_pengguna | INTEGER | NOT NULL, FOREIGN KEY ke pengguna(id\_pengguna) | Pemilik laporan |

**Tabel `pengguna`:**

| Kolom | Tipe | Constraint | Fungsi |
| --- | --- | --- | --- |
| id\_pengguna | INTEGER | PRIMARY KEY AUTOINCREMENT | Identitas akun |
| id\_kampus | TEXT | NOT NULL, UNIQUE | NIM/NIP/ID Kampus untuk login; String agar angka 0 di depan tetap ada |
| nama\_lengkap | TEXT | NOT NULL | Nama pengguna |
| no\_hp | TEXT | NOT NULL | Nomor HP untuk mengisi otomatis form laporan |
| password\_hash | TEXT | NOT NULL | Hash password (Base64) |
| salt | TEXT | NOT NULL | Salt acak per pengguna (Base64) |
| tanggal\_daftar | INTEGER | NOT NULL | Waktu akun dibuat |

**Relasi:** satu pengguna memiliki banyak laporan (1:N) melalui `laporan.id_pengguna` yang merujuk `pengguna.id_pengguna`. Saat laporan dibuat, `id_pengguna` diambil dari sesi login. Jika kelak ditambah kategori, dibuat tabel `kategori` dengan relasi satu kategori ke banyak laporan.

**Penyimpanan data dan foto:** teks disimpan di file database SQLite aplikasi. Foto disimpan sebagai berkas JPEG di folder privat aplikasi dan database hanya menyimpan path-nya. Foto tidak disimpan sebagai BLOB karena membebani database dan memperlambat query daftar.

## 16. Spesifikasi Teknis

| Komponen | Spesifikasi |
| --- | --- |
| Bahasa dan IDE | Java, Android Studio, XML layout |
| SDK | minSdk 24; compile dan target SDK terbaru |
| Daftar laporan | RecyclerView + `ReportAdapter` (extends `RecyclerView.Adapter`) + ViewHolder |
| Kartu | MaterialCardView |
| Navigasi antar halaman | Intent eksplisit dengan extra `id_laporan` |
| Kamera | `ActivityResultContracts.TakePicture` + FileProvider |
| Galeri | `ActivityResultContracts.PickVisualMedia` |
| Pemuatan gambar | `BitmapFactory` dengan `inSampleSize`, atau library Glide (opsional) |
| Database | SQLite via `SQLiteOpenHelper` |
| Kontak | `Intent.ACTION_DIAL` dan `Intent.ACTION_VIEW` (wa.me) |
| Format nomor | Normalisasi: hapus spasi dan tanda hubung; awalan `0` diganti `62` untuk WhatsApp |
| Permission manifest | Tidak ada (lihat bagian 8.3) |
| Aturan umum | Operasi database dan kompresi gambar dijalankan di thread terpisah (ExecutorService) agar UI tidak macet |
| Autentikasi | Login lokal dengan ID Kampus (NIM/NIP) + password. Password di-hash dengan PBKDF2WithHmacSHA1 dan salt acak 16 byte per pengguna (minimal SHA-256 + salt). ID Kampus tidak diverifikasi ke sistem akademik |
| Sesi login | SharedPreferences (id\_pengguna dan status login) lewat SessionManager; dihapus saat logout |

## 17. Struktur Project Android

```
com.codeid.myapplication
├── activities
│   ├── SplashActivity.java
│   ├── LoginActivity.java
│   ├── RegisterActivity.java
│   ├── MainActivity.java            (host BottomNavigationView)
│   ├── AddEditReportActivity.java   (tambah dan edit laporan)
│   ├── DetailReportActivity.java
│   └── SearchActivity.java
├── fragments
│   ├── HomeFragment.java
│   ├── MyReportsFragment.java
│   └── InfoFragment.java
├── adapters
│   └── ReportAdapter.java
├── models
│   ├── Report.java
│   └── User.java
├── database
│   ├── DatabaseHelper.java          (SQLiteOpenHelper)
│   ├── ReportRepository.java        (CRUD dan query pencarian)
│   └── UserRepository.java          (registrasi dan login)
└── utils
    ├── SessionManager.java          (simpan dan baca sesi login)
    ├── PasswordUtils.java           (hash dan verifikasi password)
    ├── ImageUtils.java              (salin, kompres, hapus file foto)
    ├── ContactUtils.java            (intent telepon dan WhatsApp, normalisasi nomor)
    ├── ValidationUtils.java         (aturan validasi form)
    └── DateUtils.java
```

| Berkas | Fungsi |
| --- | --- |
| Report.java | Model data sesuai kolom tabel |
| DatabaseHelper | Membuat dan mengelola versi database |
| ReportRepository | Insert, update, delete, getAll, getByJenis, search, getById, updateStatus |
| ReportAdapter | Mengikat data ke kartu dan menangani klik item |
| ImageUtils | Menyalin foto ke penyimpanan privat, kompresi, pembersihan file |
| ContactUtils | Membangun intent telepon dan WhatsApp |
| User.java | Model akun pengguna sesuai kolom tabel pengguna |
| UserRepository | Registrasi, pengecekan ID Kampus unik, verifikasi login |
| SessionManager | Menyimpan, membaca, dan menghapus sesi login |
| PasswordUtils | Membuat salt, menghitung hash, dan memverifikasi password |

**Struktur res/layout:**

| File | Dipakai oleh |
| --- | --- |
| activity\_splash.xml | SplashActivity |
| activity\_main.xml | MainActivity (container fragment + bottom navigation) |
| fragment\_home.xml | Beranda: pencarian, tab, RecyclerView, FAB |
| fragment\_my\_reports.xml | Laporan Saya |
| fragment\_info.xml | Profil/Info aplikasi |
| activity\_add\_edit\_report.xml | Form laporan |
| activity\_detail\_report.xml | Detail laporan |
| activity\_search.xml | Pencarian |
| item\_report.xml | Kartu laporan |
| dialog\_contact\_options.xml (opsional) | Pilihan Telepon/WhatsApp |
| activity\_login.xml | LoginActivity |
| activity\_register.xml | RegisterActivity |

Berkas pendukung: `res/xml/file_paths.xml` (FileProvider), `res/menu/bottom_nav_menu.xml`, `values/colors.xml`, `strings.xml`, `themes.xml`, `dimens.xml`, dan drawable placeholder foto.

Daftar halaman Barang Hilang dan Barang Ditemukan (halaman 3 dan 4) tidak memakai Activity terpisah: keduanya adalah `HomeFragment` dengan filter jenis laporan, sehingga layout dan kode tidak duplikat.

## 18. Validasi dan Penanganan Error

| Kondisi | Respons aplikasi |
| --- | --- |
| Nama barang kosong | `setError("Nama barang wajib diisi")`; simpan dibatalkan |
| Lokasi kosong | `setError("Lokasi wajib diisi")` |
| Jenis laporan belum dipilih | Toast atau teks error di RadioGroup |
| Nomor HP kosong atau tidak valid | Format valid: angka saja (boleh diawali +), panjang 10 sampai 14 digit, diawali 08 atau +62/62. Jika tidak: "Nomor HP tidak valid" |
| Foto belum dipilih | Tidak memblokir; tampil peringatan "Foto membantu identifikasi barang" dan pengguna boleh lanjut |
| Pengguna membatalkan kamera atau galeri | Callback menerima hasil kosong/false; preview sebelumnya dipertahankan; tanpa pesan error |
| Foto gagal dimuat | Tampilkan gambar placeholder; tidak crash |
| URI/path foto tidak dapat diakses | Tangkap exception, tampil placeholder, laporan tetap terbuka |
| Data gagal disimpan | Tampil Toast "Laporan gagal disimpan, coba lagi"; isian form tidak dihapus |
| Database tidak dapat diakses | Tangkap exception, tampil pesan, tidak crash; catat di Logcat |
| Hasil pencarian kosong | Tampil empty state "Tidak ada laporan yang cocok" |
| Tidak ada aplikasi telepon/WhatsApp | Tampil Toast "Aplikasi tidak tersedia" |
| Edit laporan yang bukan milik pengguna | Tombol Edit/Hapus/Ubah Status disembunyikan; jika tetap dipanggil, ReportRepository menolak (id\_pengguna tidak sama dengan sesi) dan tampil pesan "Anda tidak berhak mengubah laporan ini" |
| Penyimpanan perangkat penuh | Tampil pesan gagal simpan foto |
| ID Kampus kosong atau formatnya tidak valid | Error "ID Kampus wajib diisi (5 sampai 20 huruf atau angka)"; akun tidak dibuat |
| ID Kampus sudah terdaftar | Error "ID Kampus sudah terdaftar, silakan login" |
| Password kurang dari 6 karakter | Error "Password minimal 6 karakter" |
| Konfirmasi password tidak sama | Error pada field konfirmasi; akun tidak dibuat |
| ID Kampus atau password salah saat login | Pesan umum "ID Kampus atau password salah" (tidak menyebut mana yang salah); sesi tidak dibuat |
| Sesi tidak ditemukan atau rusak | Sesi dihapus dan aplikasi membuka halaman Login |
| Pengguna lupa password | Tidak tersedia pada MVP karena akun bersifat lokal; reset password lewat verifikasi dicatat sebagai Future Development |

## 19. Batasan Sistem

**MVP (wajib):** registrasi dan login (ID kampus + password, sesi, logout), tambah laporan, kamera dan galeri, preview foto, SQLite lokal, beranda dengan RecyclerView, tab Hilang/Ditemukan, detail laporan, pencarian, Hubungi Pelapor, edit, hapus, ubah status, Laporan Saya, splash dan info aplikasi.

**Future Development (bukan kewajiban MVP):** Firebase (data dan foto bersama antarperangkat), autentikasi daring (Firebase Authentication, verifikasi email kampus, reset password), kategori barang, notifikasi, chat internal, lokasi pada peta atau GPS, pengenalan gambar dengan AI, mode gelap, berbagi laporan ke WhatsApp, moderasi laporan oleh admin.

Batasan tambahan: hanya satu bahasa (Indonesia), orientasi potret, satu foto per laporan.

## 20. Roadmap Pengembangan

| Tahap | Pekerjaan | Hasil yang dicapai |
| --- | --- | --- |
| 1 | Persiapan project Android Studio (Empty Views Activity, Java, API 24, package com.codeid.myapplication) | Project Java berjalan di emulator; Git repository siap |
| 2 | Struktur package | Package activities, fragments, adapters, models, database, utils terbentuk |
| 3 | Database dan model | `Report`, `User`, `DatabaseHelper`, `ReportRepository`, `UserRepository` dapat insert dan query |
| 4 | Desain XML | Semua layout (termasuk Login dan Registrasi), warna, string, dan tema selesai |
| 5 | Registrasi, login, dan sesi | Akun dapat dibuat, login memverifikasi hash password, sesi tersimpan, logout berfungsi, splash mengarahkan ke Login atau Beranda |
| 6 | Beranda | Kerangka beranda, tab, dan pencarian tampil |
| 7 | Tambah laporan | Form lengkap dengan validasi dan nomor HP terisi dari profil |
| 8 | Kamera dan galeri | Foto terpilih, preview tampil, foto tersalin ke penyimpanan privat |
| 9 | Penyimpanan laporan | Data, id\_pengguna, dan path foto tersimpan serta bertahan setelah restart |
| 10 | RecyclerView dan Adapter | Daftar laporan tampil sebagai kartu |
| 11 | Detail laporan | Semua informasi tampil benar dari `id_laporan` |
| 12 | Pencarian | Kata kunci dan filter menghasilkan daftar yang benar |
| 13 | Hubungi Pelapor | Telepon dan WhatsApp terbuka dengan nomor yang benar |
| 14 | Pengelolaan laporan | Edit, hapus (dengan konfirmasi), dan ubah status berfungsi hanya untuk pemilik laporan |
| 15 | Testing dan debugging | Seluruh skenario Black Box lulus; bug diperbaiki; APK demo siap |

## 21. Skenario Pengujian (Black Box)

Status awal seluruh pengujian: **Belum diuji**. Kolom diisi saat pengujian.

| ID | Fitur | Skenario | Hasil yang diharapkan | Status |
| --- | --- | --- | --- | --- |
| TC-01 | Beranda | Buka aplikasi dengan data ada | Daftar laporan tampil terurut terbaru | Belum diuji |
| TC-02 | Beranda | Buka aplikasi tanpa data | Pesan "Belum ada laporan" tampil | Belum diuji |
| TC-03 | Tambah laporan | Isi semua field valid, simpan | Laporan tersimpan dan tampil di beranda | Belum diuji |
| TC-04 | Validasi | Kosongkan nama barang, simpan | Error "Nama barang wajib diisi", tidak tersimpan | Belum diuji |
| TC-05 | Validasi | Kosongkan lokasi, simpan | Error lokasi tampil | Belum diuji |
| TC-06 | Validasi | Isi HP "abc123" | Error nomor HP tidak valid | Belum diuji |
| TC-07 | Validasi | Jenis laporan belum dipilih | Pesan pilih jenis laporan | Belum diuji |
| TC-08 | Kamera | Tekan Ambil Foto, ambil foto | Preview foto tampil | Belum diuji |
| TC-09 | Kamera | Tekan Ambil Foto lalu batal | Kembali ke form tanpa crash, preview tidak berubah | Belum diuji |
| TC-10 | Galeri | Pilih foto dari galeri | Preview foto tampil | Belum diuji |
| TC-11 | Galeri | Batal memilih foto | Form tetap utuh tanpa crash | Belum diuji |
| TC-12 | Penyimpanan | Simpan laporan berfoto, tutup paksa, buka lagi | Laporan dan foto tetap tampil | Belum diuji |
| TC-13 | Tab | Pilih tab Barang Hilang lalu Barang Ditemukan | Daftar terfilter sesuai jenis | Belum diuji |
| TC-14 | Pencarian | Cari kata "dompet" | Hanya laporan yang cocok tampil | Belum diuji |
| TC-15 | Pencarian | Cari berdasarkan lokasi ("perpustakaan") | Laporan dengan lokasi tersebut tampil | Belum diuji |
| TC-16 | Pencarian | Cari kata yang tidak ada | Pesan "Tidak ada laporan yang cocok" | Belum diuji |
| TC-17 | Detail | Ketuk kartu laporan | Seluruh data laporan tampil sesuai | Belum diuji |
| TC-18 | Hubungi Pelapor | Pilih Telepon | Dialer terbuka dengan nomor terisi, belum menelepon | Belum diuji |
| TC-19 | Hubungi Pelapor | Pilih WhatsApp | WhatsApp terbuka ke nomor format 62, tidak ada pesan terkirim otomatis | Belum diuji |
| TC-20 | Edit | Ubah nama barang lalu simpan | Data diperbarui di daftar dan detail | Belum diuji |
| TC-21 | Hapus | Hapus laporan, konfirmasi Ya | Laporan dan file fotonya hilang | Belum diuji |
| TC-22 | Hapus | Hapus laporan, pilih Batal | Laporan tetap ada | Belum diuji |
| TC-23 | Status | Ubah laporan Hilang menjadi Ditemukan | Badge status berubah | Belum diuji |
| TC-24 | Foto rusak | Hapus file foto manual lalu buka detail | Placeholder tampil, tidak crash | Belum diuji |
| TC-25 | Registrasi | Isi semua field valid, tekan Daftar | Akun tersimpan dan kembali ke Login | Belum diuji |
| TC-26 | Registrasi | Daftar dengan ID Kampus yang sudah terdaftar | Error "ID Kampus sudah terdaftar", akun tidak dibuat | Belum diuji |
| TC-27 | Registrasi | Isi password 4 karakter | Error "Password minimal 6 karakter" | Belum diuji |
| TC-28 | Registrasi | Konfirmasi password berbeda dari password | Error pada field konfirmasi, akun tidak dibuat | Belum diuji |
| TC-29 | Login | Masukkan ID Kampus dan password yang benar | Masuk ke Beranda | Belum diuji |
| TC-30 | Login | Masukkan password yang salah | Pesan "ID Kampus atau password salah", tetap di Login | Belum diuji |
| TC-31 | Sesi | Login, tutup paksa aplikasi, buka lagi | Langsung masuk Beranda tanpa login ulang | Belum diuji |
| TC-32 | Logout | Tekan Logout di halaman Profil, lalu tekan tombol Back | Sesi dihapus, kembali ke Login, Back tidak membuka Beranda | Belum diuji |
| TC-33 | Kepemilikan | Buat laporan di akun A, logout, login sebagai akun B | Laporan A tidak muncul di Laporan Saya milik B, dan tombol Edit/Hapus tidak tampil di detailnya | Belum diuji |
| TC-34 | Keamanan password | Periksa isi tabel pengguna di database | Kolom password\_hash dan salt berisi nilai terenkode, bukan password asli | Belum diuji |

## 22. Kesimpulan

PRD ini menetapkan aplikasi Lost & Found Kampus berbasis Java dan XML dengan login NIM/NIP/ID Kampus sebagai gerbang masuk, satu peran pengguna, empat field utama (nama\_barang, lokasi\_temu, no\_hp\_pelapor, foto\_barang), dua fitur pembeda (pencarian dan Hubungi Pelapor), dan penyimpanan SQLite lokal untuk MVP. Cakupan dijaga agar realistis untuk mahasiswa semester 5.

**Hasil pemeriksaan konsistensi:**

| Pemeriksaan | Hasil |
| --- | --- |
| Setiap fitur di bagian 8 punya kebutuhan FR | Ya (FR-01 sampai FR-18) |
| Setiap field form punya kolom database | Ya; semua field form dipetakan ke tabel `laporan` |
| Setiap skenario user flow punya uji | Ya (TC-03, TC-14 sampai TC-19, TC-25 sampai TC-34) |
| Permission konsisten antara fitur dan manifest | Ya; tanpa permission runtime, dengan syarat CAMERA tidak dideklarasikan |
| Penyimpanan foto konsisten | Ya; path privat di database, bukan URI sementara galeri |
| Kepemilikan laporan | **Ya:** ditegakkan lewat login lokal: id\_pengguna laporan dicocokkan dengan sesi sebelum edit, hapus, atau ubah status; berlaku antar akun di satu perangkat |
| Berbagi laporan antarpengguna | **Perhatian:** tidak tercapai dengan SQLite lokal; dicatat sebagai keterbatasan dan jalur migrasi ke Firebase |
| Halaman 3 dan 4 di UI | Diimplementasikan sebagai filter pada satu fragment, tidak ada konflik dengan struktur project |
| Login dan sesi konsisten di user flow, FR, database, dan pengujian | Ya; Skenario 0, FR-19 sampai FR-26, tabel pengguna, TC-25 sampai TC-34 |
| Keamanan akun | Ya; password di-hash dengan salt, ID Kampus tidak ditampilkan ke pengguna lain |

Catatan tentang berbagi laporan antarpengguna (akun dan laporan masih bersifat lokal) sebaiknya disampaikan secara terbuka kepada dosen pembimbing saat demonstrasi, atau diputuskan oleh tim apakah MVP langsung memakai Firebase.
