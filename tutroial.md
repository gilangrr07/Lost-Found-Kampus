# Tutorial Menjalankan Lost & Found Kampus (Clone → Database XAMPP)

Panduan ini ditujukan untuk pengguna baru: mulai dari mengambil kode dari GitHub sampai database siap dipakai aplikasi Android.

> **Penting:** repository ini berisi **aplikasi Android (client)** saja. File PHP API dan folder `lostfound_api` **tidak termasuk** di repository ini. Aplikasi akan menampilkan pesan "Tidak dapat terhubung ke server" sampai API PHP disiapkan di XAMPP dan `BASE_URL` di `ApiClient.java` disesuaikan.

---

## 1. Prasyarat

| Kebutuhan | Keterangan |
| --- | --- |
| Git | Untuk `clone`/`pull` repository |
| Android Studio | Versi terbaru yang mendukung project ini (project memakai Gradle wrapper 9.6.0 dan AGP 9.4.1) |
| JDK | Ikuti JDK yang disarankan Android Studio saat instalasi; biarkan Gradle wrapper mengunduh Gradle-nya sendiri |
| XAMPP | Berisi Apache, MySQL/MariaDB, dan phpMyAdmin |
| Perangkat/emulator Android | Minimum API 24 (Android 7.0) |
| Jaringan | HP fisik dan PC harus satu WiFi; emulator memakai alamat khusus `10.0.2.2` untuk mengakses PC |

---

## 2. Clone repository ke laptop

Buka terminal/Command Prompt/PowerShell, lalu pilih folder kerja:

```powershell
cd D:\Android Studio Project
git clone https://github.com/gilangrr07/Lost-Found-Kampus.git
cd Lost-Found-Kampus
```

Jika folder sudah pernah di-clone dan ingin mengambil update terbaru:

```powershell
cd "D:\Android Studio Project\LostFoundKampus"
git pull origin master
```

Cek hasil clone:

```powershell
git status
git remote -v
```

Pastikan remote `origin` mengarah ke:

```text
https://github.com/gilangrr07/Lost-Found-Kampus.git
```

---

## 3. Buka project di Android Studio

1. Buka Android Studio.
2. Pilih **File → Open…**.
3. Arahkan ke folder hasil clone, misalnya `D:\Android Studio Project\LostFoundKampus`.
4. Klik **OK** dan tunggu proses **Gradle Sync** selesai.
5. Jika diminta mengunduh SDK/platform atau JDK, izinkan.
6. Pastikan tidak ada error merah di tab **Build**.

Alternatif lewat terminal (di dalam folder project):

```powershell
.\gradlew assembleDebug
```

Jika berhasil akan muncul:

```text
BUILD SUCCESSFUL
```

APK debug berada di:

```text
app\build\outputs\apk\debug\app-debug.apk
```

---

## 4. Siapkan folder API di XAMPP

1. Instal XAMPP, lalu buka **XAMPP Control Panel**.
2. Klik **Start** pada modul **Apache** dan **MySQL**.
3. Buka File Explorer dan masuk ke folder:

```text
C:\xampp\htdocs\
```

4. Buat folder baru dengan nama:

```text
lostfound_api
```

5. Letakkan file-file PHP API di dalam folder tersebut. Struktur yang diharapkan aplikasi:

```text
C:\xampp\htdocs\lostfound_api\
├── register.php
├── login.php
├── laporan_add.php
├── laporan_update.php
├── laporan_delete.php
├── laporan_update_status.php
├── laporan_detail.php
├── laporan_list.php
├── upload_foto.php
└── uploads\              (folder untuk foto, harus bisa ditulis)
```

> Nama folder `lostfound_api` harus sama dengan path di `ApiClient.BASE_URL`. Jika folder diganti nama, `BASE_URL` juga harus diganti.

---

## 5. Buat database di XAMPP (phpMyAdmin)

### 5.1 Buka phpMyAdmin

1. Di browser, buka:

```text
http://localhost/phpmyadmin
```

2. Login dengan pengaturan default XAMPP:

| Field | Nilai |
| --- | --- |
| Username | `root` |
| Password | *(kosong)* |

3. Klik tab **SQL** (bukan **Databases**, agar bisa langsung menjalankan perintah di bawah).

### 5.2 Jalankan SQL pembuatan database dan tabel

Salin seluruh SQL berikut ke kolom SQL phpMyAdmin, lalu klik **Go**:

```sql
CREATE DATABASE IF NOT EXISTS lostfound_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE lostfound_db;

CREATE TABLE IF NOT EXISTS pengguna (
  id_pengguna     INT AUTO_INCREMENT PRIMARY KEY,
  id_kampus       VARCHAR(20)  NOT NULL UNIQUE,
  nama_lengkap    VARCHAR(100) NOT NULL,
  no_hp           VARCHAR(20)  NOT NULL,
  password_hash   VARCHAR(255) NOT NULL,
  salt            VARCHAR(255) NOT NULL,
  tanggal_daftar  BIGINT       NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS laporan (
  id_laporan       INT AUTO_INCREMENT PRIMARY KEY,
  jenis_laporan    ENUM('HILANG','DITEMUKAN') NOT NULL,
  nama_barang      VARCHAR(150) NOT NULL,
  lokasi_temu      VARCHAR(200) NOT NULL,
  no_hp_pelapor    VARCHAR(20)  NOT NULL,
  deskripsi_barang TEXT         NULL,
  tanggal_kejadian DATE         NOT NULL,
  tanggal_laporan  BIGINT       NOT NULL,
  status_laporan   ENUM('AKTIF','DITEMUKAN','DIKEMBALIKAN')
                   NOT NULL DEFAULT 'AKTIF',
  foto_barang      VARCHAR(500) NULL,
  id_pengguna      INT          NOT NULL,
  CONSTRAINT fk_laporan_pengguna
    FOREIGN KEY (id_pengguna) REFERENCES pengguna(id_pengguna)
    ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_laporan_jenis     ON laporan(jenis_laporan);
CREATE INDEX idx_laporan_pengguna  ON laporan(id_pengguna);
CREATE INDEX idx_laporan_waktu     ON laporan(tanggal_laporan);
```

### 5.3 Catatan tipe data

- `no_hp` dan `no_hp_pelapor` memakai `VARCHAR`, **bukan angka**, supaya `0` di depan (contoh `0812…`) tidak hilang dan tanda `+` tetap tersimpan.
- `tanggal_laporan` dan `tanggal_daftar` memakai `BIGINT` karena aplikasi mengirim `System.currentTimeMillis()` dalam **milidetik**.
- `foto_barang` menyimpan **URL/path** hasil upload, bukan gambar mentah.
- `password_hash` + `salt` disiapkan untuk API. Di kode Android memang ada `PasswordUtils.java`, tetapi jalur registrasi/login saat ini mengirim `password` ke PHP, jadi hashing sebaiknya dilakukan di sisi server (mis. `password_hash()` / `password_verify()` di PHP).

### 5.4 Cek database

Setelah SQL berhasil, di panel kiri phpMyAdmin harus muncul database `lostfound_db` dengan 2 tabel:

```text
lostfound_db
├── pengguna
└── laporan
```

---

## 6. Hubungkan API PHP ke database

File PHP di `C:\xampp\htdocs\lostfound_api\` harus terhubung ke database dengan kredensial default XAMPP. Contoh koneksi:

```php
<?php
$host = "localhost";
$user = "root";
$pass = "";
$db   = "lostfound_db";

$conn = new mysqli($host, $user, $pass, $db);
$conn->set_charset("utf8mb4");

if ($conn->connect_error) {
    http_response_code(500);
    echo json_encode(["success" => false, "message" => "Koneksi database gagal"]);
    exit;
}
```

---

## 7. Kontrak endpoint yang dipakai aplikasi

Aplikasi mengirim/menerima JSON dengan format berikut. Pastikan PHP mengembalikan `success` untuk setiap request.

| Endpoint | Method | Request | Response sukses |
| --- | --- | --- | --- |
| `register.php` | POST JSON | `id_kampus`, `nama_lengkap`, `no_hp`, `password` | `{"success":true,"message":"Registrasi berhasil"}` |
| `login.php` | POST JSON | `id_kampus`, `password` | `{"success":true,"data":{"id_pengguna":1,"id_kampus":"12345","nama_lengkap":"…","no_hp":"0812…","tanggal_daftar":1700000000000}}` |
| `laporan_add.php` | POST JSON | field laporan + `id_pengguna` + `foto_barang` | `{"success":true,"id_laporan":1}` |
| `laporan_update.php` | POST JSON | `id_laporan`, `id_pengguna`, field laporan | `{"success":true}` |
| `laporan_delete.php` | POST JSON | `id_laporan`, `id_pengguna` | `{"success":true}` |
| `laporan_update_status.php` | POST JSON | `id_laporan`, `id_pengguna`, `status_laporan` | `{"success":true}` |
| `laporan_detail.php?id=1` | GET | — | `{"success":true,"data":{…field laporan…}}` |
| `laporan_list.php?jenis=SEMUA&q=&id_pengguna=1` | GET | query opsional | `{"success":true,"data":[{…}, …]}` |
| `upload_foto.php` | POST multipart | field `foto` | `{"success":true,"url":"http://…/uploads/nama.jpg"}` |

Nilai `jenis`: `SEMUA`, `HILANG`, `DITEMUKAN`.
Nilai `status_laporan`: `AKTIF`, `DITEMUKAN`, `DIKEMBALIKAN`.

---

## 8. Atur alamat server di aplikasi

Buka file:

```text
app/src/main/java/com/codeid/lostfoundkampus/utils/ApiClient.java
```

Ubah baris `BASE_URL`:

### Untuk emulator Android

```java
public static final String BASE_URL = "http://10.0.2.2/lostfound_api/";
```

`10.0.2.2` adalah alamat emulator untuk mesin host (PC tempat XAMPP berjalan).

### Untuk HP fisik (satu WiFi dengan PC)

```java
public static final String BASE_URL = "http://192.168.1.4/lostfound_api/";
```

Cari IP PC dengan perintah:

```powershell
ipconfig
```

Lihat baris **IPv4 Address** pada adapter WiFi yang aktif, lalu ganti `192.168.1.4` dengan IP tersebut.

> Jika Apache berjalan di port 8080, sertakan port: `http://192.168.1.4:8080/lostfound_api/`.

Aplikasi sudah mengizinkan HTTP (`android:usesCleartextTraffic="true"`), jadi tidak perlu HTTPS untuk development lokal.

---

## 9. Uji koneksi

### Dari browser PC

```text
http://localhost/lostfound_api/laporan_list.php?jenis=SEMUA
```

Harus tampil JSON, minimal:

```json
{"success":true,"data":[]}
```

### Dari browser HP

```text
http://192.168.1.4/lostfound_api/laporan_list.php?jenis=SEMUA
```

Ganti IP sesuai IP PC. Jika tidak bisa dibuka:

- pastikan Apache **Running** di XAMPP;
- pastikan PC dan HP satu WiFi;
- matikan/firewall izinkan Apache (port 80/8080);
- pastikan folder bernama tepat `lostfound_api`.

---

## 10. Jalankan aplikasi

1. Di Android Studio, pilih target emulator/HP.
2. Klik **Run 'app'** (tombol ▶).
3. Saat pertama dibuka, aplikasi menampilkan splash lalu halaman **Login**.
4. Klik **Daftar**, isi:
   - ID Kampus: 5–20 huruf/angka, contoh `12345`
   - Nama lengkap
   - Nomor HP, contoh `081234567890`
   - Password minimal 6 karakter + konfirmasi sama
5. Login dengan ID Kampus dan password tersebut.
6. Buat laporan pertama lewat tombol **+**, isi data, ambil/foto galeri, lalu **Simpan Laporan**.
7. Cek di phpMyAdmin:

```sql
USE lostfound_db;
SELECT * FROM pengguna;
SELECT * FROM laporan;
```

---

## 11. Masalah umum

| Gejala | Penyebab | Solusi |
| --- | --- | --- |
| "Tidak dapat terhubung ke server" | `BASE_URL` salah / Apache mati / beda WiFi | Cek langkah 8 dan 9 |
| `404 Not Found` | Nama folder API bukan `lostfound_api` | Rename folder atau ubah `BASE_URL` |
| Login selalu gagal | `login.php` belum membuat sesi/JSON `data` | Cek response endpoint dengan browser/Postman |
| Foto tidak tampil di HP lain | `upload_foto.php` mengembalikan `localhost`/path lokal | Kembalikan URL yang bisa diakses HP, mis. `http://192.168.1.4/lostfound_api/uploads/...` |
| Error koneksi database di PHP | Kredensial beda / database belum dibuat | Cek langkah 5–6 |
| Gradle sync gagal | Gradle/SDK belum terunduh | Nyalakan internet, izinkan Android Studio mengunduh komponen, lalu `.\gradlew assembleDebug` |

---

## 12. Ringkasan singkat

```text
git clone  →  buka di Android Studio  →  atur BASE_URL
XAMPP: Start Apache + MySQL  →  phpMyAdmin  →  SQL lostfound_db
letakkan PHP di htdocs/lostfound_api  →  Run app  →  daftar, login, lapor
```

Untuk penjelasan struktur file, fungsi tiap kelas, dan potongan kode penting, baca `dokumentasi.md`.
