# Dokumentasi Aplikasi Lost & Found Kampus

Dokumentasi teknis aplikasi Android **Lost & Found Kampus** berdasarkan isi repository. Ditujukan untuk mahasiswa/pengembang yang ingin memahami struktur project, fungsi setiap file, alur data, dan potongan kode penting.

> Panduan instalasi/clone/XAMPP ada di `tutroial.md`.

---

## 1. Informasi Umum

| Item | Nilai |
| --- | --- |
| Nama aplikasi | Lost & Found Kampus |
| Repository | `https://github.com/gilangrr07/Lost-Found-Kampus.git` |
| Branch utama | `master` |
| Package aktual | `com.codeid.lostfoundkampus` |
| Bahasa aplikasi | Java |
| Layout | XML |
| Minimum SDK | 24 (Android 7.0 Nougat) |
| Target/compile SDK | 37 |
| Gradle wrapper | 9.6.0 |
| Android Gradle Plugin | 9.4.1 |
| Pola arsitektur | Activity/Fragment + Repository + Model + Utils |
| Penyimpanan data | REST API (JSON) ke server XAMPP; sesi login di `SharedPreferences` |
| Fitur utama | Registrasi/login, lapor barang hilang/ditemukan, foto, pencarian, detail, hubungi pelapor (Telepon/WhatsApp), kelola laporan |

Catatan: file `PRD Lost & Found Kampus.md` menyebut paket `com.codeid.myapplication` dan SQLite lokal. Implementasi saat ini sudah memakai package `com.codeid.lostfoundkampus` dan API jarak jauh. `DatabaseHelper.java` masih ada sebagai basis kode lama, tetapi tidak dipakai oleh jalur data aktif.

---

## 2. Arsitektur dan Alur Data

```mermaid
flowchart LR
  UI[Activity / Fragment] -->|ExecutorService| REPO[Repository]
  REPO --> JSON[JSON request]
  JSON --> API[ApiClient - HttpURLConnection]
  API --> PHP[PHP API di XAMPP]
  PHP --> DB[(MySQL lostfound_db)]
  PHP -->|JSON response| API
  API --> REPO
  REPO --> MODEL[Report / User]
  MODEL --> UI
  SESSION[SessionManager - SharedPreferences] --> UI
```

Karakteristik penting:

1. Semua request HTTP berada di `ApiClient` memakai `HttpURLConnection` bawaan Android (tanpa library jaringan tambahan).
2. `ReportRepository` dan `UserRepository` mengubah JSON menjadi objek `Report`/`User`.
3. Activity/Fragment menjalankan operasi jaringan di `ExecutorService`, lalu memperbarui UI lewat `runOnUiThread`/`Handler`.
4. Sesi login disimpan lokal melalui `SharedPreferences`, bukan token server.
5. Tidak ada permission runtime: kamera memakai `TakePicture` + `FileProvider`, galeri memakai photo picker, telepon/WA memakai `ACTION_DIAL`/`ACTION_VIEW`.

---

## 3. Struktur Project

```text
LostFoundKampus/
├── .gitignore                         # Mengabaikan .idea/, *.zip, build, local.properties
├── build.gradle.kts                   # Root build file (plugin dideklarasikan tapi tidak diterapkan)
├── settings.gradle.kts                # Nama root project + modul :app
├── gradle.properties                  # Properti Gradle
├── gradle/
│   ├── libs.versions.toml             # Versi AGP & dependency (version catalog)
│   ├── gradle-daemon-jvm.properties
│   └── wrapper/
│       ├── gradle-wrapper.jar
│       └── gradle-wrapper.properties  # Gradle 9.6.0
├── gradlew / gradlew.bat              # Gradle wrapper
├── PRD Lost & Found Kampus.md         # Dokumen produk (referensi)
├── tutroial.md                        # Tutorial clone → XAMPP → database
├── dokumentasi.md                     # Dokumentasi teknis ini
└── app/
    ├── .gitignore                     # /build
    ├── build.gradle.kts               # Konfigurasi modul aplikasi
    └── src/
        ├── androidTest/java/.../ExampleInstrumentedTest.java
        ├── test/java/.../ExampleUnitTest.java
        └── main/
            ├── AndroidManifest.xml
            ├── keepRules/rules.keep
            ├── java/com/codeid/lostfoundkampus/
            │   ├── activities/
            │   │   ├── SplashActivity.java
            │   │   ├── LoginActivity.java
            │   │   ├── RegisterActivity.java
            │   │   ├── MainActivity.java
            │   │   ├── AddEditReportActivity.java
            │   │   ├── DetailReportActivity.java
            │   │   └── SearchActivity.java
            │   ├── fragments/
            │   │   ├── HomeFragment.java
            │   │   ├── MyReportsFragment.java
            │   │   └── InfoFragment.java
            │   ├── adapters/
            │   │   └── ReportAdapter.java
            │   ├── models/
            │   │   ├── Report.java
            │   │   └── User.java
            │   ├── database/
            │   │   ├── DatabaseHelper.java
            │   │   ├── ReportRepository.java
            │   │   └── UserRepository.java
            │   └── utils/
            │       ├── ApiClient.java
            │       ├── ContactUtils.java
            │       ├── DateUtils.java
            │       ├── ImageUtils.java
            │       ├── PasswordUtils.java
            │       ├── SessionManager.java
            │       └── ValidationUtils.java
            └── res/
                ├── layout/            # 11 file layout
                ├── values/            # colors, strings, themes, dimens
                ├── values-night/      # themes.xml
                ├── xml/               # file_paths, backup_rules, data_extraction_rules
                ├── menu/              # bottom_nav_menu.xml
                ├── drawable/          # bg_badge, placeholder, launcher
                └── mipmap-*/          # ikon aplikasi
```

File yang **tidak ikut di Git** (sesuai `.gitignore`): folder `.idea/`, file `local.properties`, arsip `*.zip` (termasuk `stitch_campus_lost_found_ui.zip`), folder `build/`, dan `.gradle/`.

---

## 4. Fungsi Setiap File

### 4.1 File build dan konfigurasi

| File | Fungsi |
| --- | --- |
| `settings.gradle.kts` | Mendefinisikan `rootProject.name = "LostFoundKampus"` dan menyertakan modul `:app`; mengatur repositori `google()` dan `mavenCentral()`. |
| `build.gradle.kts` (root) | Mendeklarasikan plugin Android tanpa menerapkannya ke root. |
| `app/build.gradle.kts` | Mengatur namespace, `applicationId`, min/target SDK, Java 11, build type release, dan dependency AppCompat/Material/RecyclerView/Activity KTX. |
| `gradle/libs.versions.toml` | Version catalog: AGP 9.4.1, JUnit 4.13.2, Espresso 3.7.0, AppCompat 1.8.0, Material 1.14.0, Activity KTX 1.13.0, ConstraintLayout 2.2.2, RecyclerView 1.4.0. |
| `gradle/wrapper/gradle-wrapper.properties` | Menentukan distribusi Gradle 9.6.0 beserta hash keamanan. |
| `app/src/main/AndroidManifest.xml` | Mendeklarasikan `INTERNET`, `usesCleartextTraffic`, `FileProvider`, dan seluruh Activity. Tidak ada permission kamera/lokasi/telepon. |
| `app/src/main/keepRules/rules.keep` | Aturan keep untuk R8 bila optimasi aktif (saat ini `enable = false`). |

### 4.2 Activities

| File | Fungsi utama |
| --- | --- |
| `SplashActivity.java` | Menampilkan splash ±1,2 detik, lalu memilih `MainActivity` jika `SessionManager.isLoggedIn()` atau `LoginActivity` jika belum. |
| `LoginActivity.java` | Validasi field kosong, memanggil `UserRepository.login()` di background, menyimpan sesi, lalu membuka `MainActivity` dengan flag `CLEAR_TASK`. |
| `RegisterActivity.java` | Validasi ID Kampus (5–20 alfanumerik), nama, HP, password ≥6, konfirmasi sama; memanggil `UserRepository.register()`. |
| `MainActivity.java` | Host `BottomNavigationView` (Beranda / Laporan Saya / Info) dan mengganti Fragment di `fragmentContainer`. |
| `AddEditReportActivity.java` | Form tambah/edit laporan: radio jenis, field teks, DatePicker, kamera, galeri, preview foto, validasi, simpan via `ReportRepository`. |
| `DetailReportActivity.java` | Menampilkan detail laporan, badge jenis/status, foto, tombol Hubungi Pelapor, Edit, Hapus, Ubah Status (hanya untuk pemilik). |
| `SearchActivity.java` | Pencarian dengan debounce 300 ms + chip filter (Semua/Hilang/Ditemukan), menampilkan hasil atau empty state. |

### 4.3 Fragments

| File | Fungsi utama |
| --- | --- |
| `HomeFragment.java` | Daftar laporan dari `getAll(filter)` dengan tab Semua/Hilang/Ditemukan, FAB tambah laporan, dan pintu ke halaman pencarian. |
| `MyReportsFragment.java` | Daftar laporan milik pengguna yang login melalui `getByUser(userId)`. |
| `InfoFragment.java` | Menampilkan nama, ID Kampus, no HP, versi aplikasi, dan tombol logout. |

### 4.4 Adapter, Model, Database, Utils

| File | Fungsi utama |
| --- | --- |
| `ReportAdapter.java` | `RecyclerView.Adapter` untuk kartu laporan; mengikat teks, badge warna, thumbnail (thread pool 2), dan klik item ke `DetailReportActivity`. |
| `Report.java` | Model laporan + konstanta `HILANG`, `DITEMUKAN`, `AKTIF`, `DIKEMBALIKAN`. |
| `User.java` | Model akun pengguna (id, ID kampus, nama, HP, hash, salt, tanggal daftar). |
| `DatabaseHelper.java` | `SQLiteOpenHelper` berisi DDL tabel `pengguna` dan `laporan` (**legacy**, tidak dipanggil jalur aktif). |
| `ReportRepository.java` | CRUD laporan via API, pencarian, upload foto, dan mapping JSON ↔ `Report`. |
| `UserRepository.java` | Registrasi dan login via API, mapping data user dari JSON. |
| `ApiClient.java` | `BASE_URL`, `postJson()`, `get()`, `postMultipart()`, `downloadBitmap()`, `enc()`, `isRemote()`. |
| `ContactUtils.java` | Membuka dialer telepon (`ACTION_DIAL`) dan WhatsApp langsung (`ACTION_VIEW` + `setPackage`). |
| `SessionManager.java` | Menyimpan/membaca/menghapus sesi di `SharedPreferences` `lostfound_session`. |
| `ValidationUtils.java` | Validasi ID Kampus, nomor HP, normalisasi nomor untuk WhatsApp, dan pengecekan empty. |
| `ImageUtils.java` | Menyalin foto ke penyimpanan privat, kompresi JPEG 1024 px/82%, load bitmap lokal/URL, hapus file lokal. |
| `DateUtils.java` | Konversi `yyyy-MM-dd` ↔ tampilan `dd MMM yyyy` (locale `id`) dan `todayIso()`. |
| `PasswordUtils.java` | PBKDF2WithHmacSHA1 + salt Base64 (**legacy**, tidak dipakai jalur API saat ini). |

### 4.5 Resource dan layout

| File | Dipakai oleh / Fungsi |
| --- | --- |
| `activity_splash.xml` | Tampilan awal SplashActivity. |
| `activity_login.xml`, `activity_register.xml` | Form masuk dan daftar. |
| `activity_main.xml` | Container Fragment + `BottomNavigationView`. |
| `fragment_home.xml` | Header, kolom pencarian, `TabLayout`, RecyclerView, FAB. |
| `fragment_my_reports.xml` | RecyclerView laporan sendiri + empty state. |
| `fragment_info.xml` | Profil singkat + tombol Keluar. |
| `activity_add_edit_report.xml` | Form laporan + preview foto. |
| `activity_detail_report.xml` | Detail laporan + tombol aksi. |
| `activity_search.xml` | EditText pencarian, `ChipGroup` filter, RecyclerView hasil. |
| `item_report.xml` | Kartu satu laporan di RecyclerView. |
| `bottom_nav_menu.xml` | Menu navigasi bawah: `nav_home`, `nav_my_reports`, `nav_info`. |
| `file_paths.xml` | Konfigurasi `FileProvider` untuk URI kamera. |
| `colors.xml`, `strings.xml`, `themes.xml`, `dimens.xml` | Warna (#1E3A8A, #F59E0B, dll.), teks UI, tema Material, dan ukuran. |
| `drawable/bg_badge.xml`, `bg_image_placeholder.xml` | Background badge status/jenis dan placeholder foto. |
| `mipmap-*/ic_launcher*` | Ikon aplikasi. |

### 4.6 Test

| File | Fungsi |
| --- | --- |
| `ExampleUnitTest.java` | Contoh unit test JUnit lokal. |
| `ExampleInstrumentedTest.java` | Contoh instrumented test dengan Espresso. |

---

## 5. Alur Fitur Utama

### 5.1 Registrasi → Login → Splash

```text
RegisterActivity
  → validasi lokal
  → UserRepository.register() → POST register.php
  → sukses → kembali ke LoginActivity

LoginActivity
  → UserRepository.login() → POST login.php
  → sukses → SessionManager.createSession(...)
  → MainActivity

SplashActivity (pembukaan berikutnya)
  → isLoggedIn() ? MainActivity : LoginActivity
```

### 5.2 Beranda dan pencarian

```text
HomeFragment.onResume()
  → ReportRepository.getAll(filter)
  → GET laporan_list.php?jenis=...
  → ReportAdapter.setItems()
  → klik kartu → DetailReportActivity

SearchActivity
  → TextWatcher/ChipGroup → debounce 300 ms
  → ReportRepository.search(keyword, filter)
  → GET laporan_list.php?jenis=...&q=...
```

### 5.3 Tambah/edit laporan

```text
AddEditReportActivity
  → isi form + pilih tanggal
  → kamera (TakePicture + FileProvider) atau galeri (PickVisualMedia)
  → ImageUtils.copyToPrivateStorage()
  → validasi
  → ReportRepository.insert()/update()
  → upload_foto.php bila foto lokal
  → laporan_add.php / laporan_update.php
```

Saat edit, aplikasi menolak laporan yang `id_pengguna`-nya berbeda dengan sesi.

### 5.4 Detail dan Hubungi Pelapor

```text
DetailReportActivity
  → GET laporan_detail.php?id=...
  → tampilkan data + badge + foto

klik "Hubungi Pelapor"
  → AlertDialog: Telepon / WhatsApp
  → Telepon: ACTION_DIAL "tel:<nomor>"
  → WhatsApp: ACTION_VIEW "https://wa.me/<62...>" + setPackage("com.whatsapp")
```

### 5.5 Kelola laporan & logout

```text
MyReportsFragment → GET laporan_list.php?id_pengguna=<sesi>
DetailReportActivity → Update status / Hapus (id_pengguna ikut dikirim, diverifikasi server)
InfoFragment → SessionManager.logout() → LoginActivity (CLEAR_TASK)
```

---

## 6. Kode Penting

### 6.1 `ApiClient` — pusat HTTP

```java
public static final String BASE_URL = "http://192.168.1.4/lostfound_api/";

public static JSONObject postJson(String endpoint, JSONObject body) throws IOException, JSONException {
    HttpURLConnection conn = (HttpURLConnection) new URL(BASE_URL + endpoint).openConnection();
    conn.setRequestMethod("POST");
    conn.setConnectTimeout(15000);
    conn.setReadTimeout(15000);
    conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
    conn.setDoOutput(true);
    try (OutputStream os = conn.getOutputStream();
         BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(os, "UTF-8"))) {
        writer.write(body.toString());
    }
    return readResponse(conn);
}
```

`BASE_URL` harus disesuaikan: `http://10.0.2.2/lostfound_api/` untuk emulator, atau IP PC untuk HP fisik.

### 6.2 `UserRepository` — registrasi & login

```java
body.put("id_kampus", idKampus.trim());
body.put("password", password);
JSONObject res = ApiClient.postJson("login.php", body);
if (!res.optBoolean("success", false)) return null;
JSONObject d = res.getJSONObject("data");
return new User(
        d.optInt("id_pengguna"),
        d.optString("id_kampus"),
        d.optString("nama_lengkap"),
        d.optString("no_hp"),
        "", "",
        d.optLong("tanggal_daftar", 0)
);
```

### 6.3 `ReportRepository` — query, upload, mapping

```java
public List<Report> search(String keyword, String jenisFilter) {
    String jenis = (jenisFilter == null || jenisFilter.isEmpty()) ? "SEMUA" : jenisFilter;
    String q = keyword == null ? "" : keyword.trim();
    return list("laporan_list.php?jenis=" + ApiClient.enc(jenis) + "&q=" + ApiClient.enc(q));
}

private String ensureUploaded(String foto) {
    if (foto == null || foto.isEmpty()) return foto;
    if (ApiClient.isRemote(foto)) return foto;
    File f = new File(foto);
    if (!f.exists()) return foto;
    JSONObject res = ApiClient.postMultipart("upload_foto.php", new HashMap<>(), "foto", f);
    if (res.optBoolean("success", false)) {
        String url = res.optString("url", null);
        if (url != null && !url.isEmpty()) return url;
    }
    return foto;
}
```

### 6.4 `ContactUtils` — telepon & WhatsApp langsung

```java
public static void openWhatsApp(Context context, String phone) {
    String wa = ValidationUtils.normalizePhoneForWa(phone);
    if (wa.isEmpty()) {
        Toast.makeText(context, "Nomor WhatsApp tidak tersedia", Toast.LENGTH_SHORT).show();
        return;
    }
    Uri uri = Uri.parse("https://wa.me/" + wa);
    if (startDirect(context, uri, "com.whatsapp")) return;
    if (startDirect(context, uri, "com.whatsapp.w4b")) return;
    try {
        context.startActivity(new Intent(Intent.ACTION_VIEW, uri));
    } catch (ActivityNotFoundException e) {
        Toast.makeText(context, "WhatsApp tidak tersedia", Toast.LENGTH_SHORT).show();
    }
}

private static boolean startDirect(Context context, Uri uri, String packageName) {
    Intent intent = new Intent(Intent.ACTION_VIEW, uri);
    intent.setPackage(packageName);
    try {
        context.startActivity(intent);
        return true;
    } catch (ActivityNotFoundException e) {
        return false;
    }
}
```

`normalizePhoneForWa()` mengubah `0812…` menjadi `62812…`, membuang spasi, tanda hubung, dan `+`. Fallback akhir membuka browser/aplikasi default bila WA tidak terpasang. Karena memakai `startActivity` (bukan `resolveActivity`), tidak perlu mendeklarasikan `<queries>` untuk package visibility di target SDK 37.

### 6.5 `SessionManager` — sesi login

```java
public void createSession(int userId, String nama, String idKampus, String noHp) {
    prefs.edit()
            .putBoolean(KEY_LOGGED_IN, true)
            .putInt(KEY_USER_ID, userId)
            .putString(KEY_NAMA, nama)
            .putString(KEY_ID_KAMPUS, idKampus)
            .putString(KEY_NO_HP, noHp)
            .apply();
}
```

### 6.6 `AddEditReportActivity` — kamera, galeri, simpan

```java
File file = File.createTempFile("capture_", ".jpg", dir);
cameraUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
cameraLauncher.launch(cameraUri);

pickMedia.launch(new PickVisualMediaRequest.Builder()
        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build());
```

```java
r.setTanggalLaporan(System.currentTimeMillis());
r.setStatusLaporan(Report.STATUS_AKTIF);
r.setFotoBarang(currentPhotoPath);
r.setIdPengguna(session.getUserId());
ok = repo.insert(r) != -1;
```

### 6.7 `ReportAdapter` — kartu & thumbnail aman

```java
h.ivFoto.setImageResource(android.R.drawable.ic_menu_gallery);
String path = r.getFotoBarang();
h.ivFoto.setTag(path);
if (path != null && !path.isEmpty()) {
    imgExecutor.execute(() -> {
        Bitmap bmp = ImageUtils.loadBitmap(path, 200);
        mainHandler.post(() -> {
            if (path.equals(h.ivFoto.getTag())) {
                h.ivFoto.setImageBitmap(bmp != null ? bmp :
                        android.R.drawable.ic_menu_report_image);
            }
        });
    });
}
```

Pengecekan `setTag` mencegah gambar lama tampil pada baris yang didaur ulang RecyclerView.

### 6.8 `ImageUtils` — kompresi & path

```java
Bitmap bitmap = decodeSampled(context, sourceUri, 1024);
bitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos);
return outFile.getAbsolutePath();
```

File disimpan di `context.getFilesDir()/report_images/`. `loadBitmap()` juga bisa mengunduh URL bila path diawali `http://` atau `https://`.

### 6.9 `DatabaseHelper` — skema lama (referensi)

```java
+ R_JENIS + " TEXT NOT NULL CHECK(" + R_JENIS + " IN ('HILANG','DITEMUKAN')), "
+ R_STATUS + " TEXT NOT NULL DEFAULT 'AKTIF' CHECK(" + R_STATUS
  + " IN ('AKTIF','DITEMUKAN','DIKEMBALIKAN')), "
+ "FOREIGN KEY(" + R_ID_PENGGUNA + ") REFERENCES " + TABLE_USERS + "(" + U_ID + ")"
```

Skema ini menjadi acuan SQL MySQL di `tutroial.md`.

### 6.10 `ValidationUtils` — aturan input

```java
return p.matches("^(\\+62|62|0)[0-9]{8,13}$");   // HP

String p = phone.trim().replace(" ", "").replace("-", "").replace("+", "");
if (p.startsWith("0")) p = "62" + p.substring(1); // WhatsApp
```

---

## 7. Database dan API (Ringkasan)

### 7.1 Tabel `pengguna`

| Kolom | Tipe MySQL | Fungsi |
| --- | --- | --- |
| `id_pengguna` | INT AUTO_INCREMENT PK | ID akun, dipakai sesi & `id_pengguna` laporan |
| `id_kampus` | VARCHAR(20) UNIQUE | NIM/NIP untuk login |
| `nama_lengkap` | VARCHAR(100) | Nama pengguna |
| `no_hp` | VARCHAR(20) | Diisi otomatis ke form laporan |
| `password_hash`, `salt` | VARCHAR(255) | Disiapkan untuk hashing password |
| `tanggal_daftar` | BIGINT | Waktu daftar (epoch milidetik) |

### 7.2 Tabel `laporan`

| Kolom | Tipe MySQL | Fungsi |
| --- | --- | --- |
| `id_laporan` | INT AUTO_INCREMENT PK | ID laporan |
| `jenis_laporan` | ENUM('HILANG','DITEMUKAN') | Filter tab/pencarian |
| `nama_barang`, `lokasi_temu`, `deskripsi_barang` | VARCHAR/TEXT | Informasi barang |
| `no_hp_pelapor` | VARCHAR(20) | Kontak, dipakai telepon/WA |
| `tanggal_kejadian` | DATE | Tanggal kejadian |
| `tanggal_laporan` | BIGINT | Urutan terbaru |
| `status_laporan` | ENUM('AKTIF','DITEMUKAN','DIKEMBALIKAN') | Status penyelesaian |
| `foto_barang` | VARCHAR(500) | URL hasil upload / path lokal |
| `id_pengguna` | INT FK | Pemilik laporan |

Relasi: satu `pengguna` memiliki banyak `laporan` (1:N).

### 7.3 Endpoint

| Endpoint | Dipanggil dari | Method |
| --- | --- | --- |
| `register.php` | `UserRepository.register()` | POST JSON |
| `login.php` | `UserRepository.login()` | POST JSON |
| `laporan_add.php` | `ReportRepository.insert()` | POST JSON |
| `laporan_update.php` | `ReportRepository.update()` | POST JSON |
| `laporan_delete.php` | `ReportRepository.delete()` | POST JSON |
| `laporan_update_status.php` | `ReportRepository.updateStatus()` | POST JSON |
| `laporan_detail.php?id=` | `ReportRepository.getById()` | GET |
| `laporan_list.php?jenis=&q=&id_pengguna=` | `getAll()`, `search()`, `getByUser()` | GET |
| `upload_foto.php` | `ReportRepository.ensureUploaded()` | POST multipart |

Detail request/response ada di `tutroial.md` bagian 7.

---

## 8. Konfigurasi Build

```kotlin
android {
    namespace = "com.codeid.lostfoundkampus"
    defaultConfig {
        applicationId = "com.codeid.lostfoundkampus"
        minSdk = 24
        targetSdk = 37
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
```

Perintah umum:

```powershell
.\gradlew assembleDebug     # build APK debug
.\gradlew clean              # bersihkan output build
.\gradlew test               # unit test lokal
.\gradlew connectedAndroidTest  # instrumented test (butuh emulator/HP)
```

---

## 9. Perubahan Terbaru

**Hubungi Pelapor via WhatsApp sekarang langsung membuka aplikasi WhatsApp.**

Sebelumnya aplikasi hanya membuka `https://wa.me/<nomor>` dengan intent implicit, sehingga pengguna bisa melihat chooser/browser. Sekarang `ContactUtils.startDirect()` menargetkan `com.whatsapp` terlebih dahulu, lalu `com.whatsapp.w4b` (WhatsApp Business), baru fallback ke browser jika keduanya tidak terpasang.

Perilaku telepon tidak berubah: tetap `ACTION_DIAL` (membuka dialer tanpa langsung menelepon).

---

## 10. Catatan Penting dan Keterbatasan

1. **File PHP tidak ada di repository ini.** Siapkan sendiri di `htdocs/lostfound_api/` sesuai kontrak pada `tutroial.md`.
2. **`BASE_URL` bersifat development.** Alamat IP PC bisa berubah; perbarui ketika WiFi/IP berubah.
3. **HTTP plaintext diizinkan** lewat `android:usesCleartextTraffic="true"`. Untuk produksi, gunakan HTTPS.
4. **Password dikirim apa adanya dari Android ke `register.php`/`login.php`.** Lakukan hashing/verifikasi di server; `PasswordUtils.java` belum terpakai.
5. **Foto antarperangkat** hanya tampil bila `upload_foto.php` mengembalikan URL yang bisa diakses HP (bukan `localhost`).
6. **Sesi berupa `user_id` lokal**, bukan token server. Jika akun dihapus di server, sesi lokal tidak otomatis valid.
7. **PRD vs implementasi:** PRD menyebut SQLite lokal dan package `com.codeid.myapplication`; kode aktual memakai API dan `com.codeid.lostfoundkampus`.
8. **Tanpa runtime permission:** foto memakai photo picker/`TakePicture`, dokumen privat aplikasi, dan intent dialer/WA.

---

## 11. Ringkasan Singkat untuk Pengembang

```text
Ui layer       : activities/ + fragments/ + adapters/
Domain/model   : models/Report.java, models/User.java
Data layer     : database/ReportRepository.java, UserRepository.java, utils/ApiClient.java
Session        : utils/SessionManager.java
Media          : utils/ImageUtils.java + res/xml/file_paths.xml
Contact        : utils/ContactUtils.java
Validation     : utils/ValidationUtils.java
Config         : AndroidManifest.xml, build.gradle.kts, gradle/libs.versions.toml
Backend        : PHP + MySQL di XAMPP (di luar repository)
```

Untuk langkah instalasi lengkap, lihat `tutroial.md`.
