# Dokumentasi Aplikasi Lost & Found Kampus

Dokumentasi teknis berdasarkan isi kode aktual di repository. Fokus pada **cara kerja kode**: cara koneksi ke Supabase, alur navigasi layar, alur data, dan bagian kode penting.

---

## 1. Ringkasan Proyek

| Item | Nilai |
| --- | --- |
| Nama aplikasi | Lost & Found Kampus |
| Package | `com.codeid.lostfoundkampus` |
| Bahasa / UI | Java + XML (Material Components) |
| Min / Target / Compile SDK | 24 / 37 / 37 |
| Arsitektur | Activity + Fragment + Repository + Model + Utils |
| Backend aktif | **Supabase** (Auth, PostgREST, Storage, RPC) |
| Sesi | Profil lokal (`SharedPreferences`) + token Supabase terenkripsi (Android Keystore) |
| Build config | `SUPABASE_URL` dan `SUPABASE_PUBLISHABLE_KEY` dibaca dari `local.properties` |

Catatan: `ApiClient.java`, `DatabaseHelper.java`, dan `PasswordUtils.java` masih ada sebagai sisa/legacy, tetapi **tidak dipakai** oleh alur data aktif.

---

## 2. Cara Menyambungkan Aplikasi ke Supabase

### 2.1 Menaruh kredensial (tidak di-commit)

Kredensial disimpan di `local.properties` (file ini di-ignore Git):

```properties
SUPABASE_URL=https://xxxx.supabase.co
SUPABASE_PUBLISHABLE_KEY=sb_publishable_xxx
```

### 2.2 Kredensial masuk ke `BuildConfig`

`app/build.gradle.kts` membaca `local.properties` lalu membuat field `BuildConfig`:

```kotlin
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

defaultConfig {
    // ...
    buildConfigField("String", "SUPABASE_URL",
        "\"${localProps.getProperty("SUPABASE_URL", "")}\"")
    buildConfigField("String", "SUPABASE_KEY",
        "\"${localProps.getProperty("SUPABASE_PUBLISHABLE_KEY", "")}\"")
}
buildFeatures { buildConfig = true }
```

Artinya nilai URL/key bukan hardcode di source Java, tapi diinjeksikan saat build.

### 2.3 Inisialisasi saat aplikasi start

`AndroidManifest.xml` mendaftarkan class Application:

```xml
<application android:name=".LostFoundApp" ...>
```

`LostFoundApp.java` menginisialisasi client sekali saat proses app dibuat:

```java
public class LostFoundApp extends Application {
    @Override public void onCreate() {
        super.onCreate();
        SupabaseClient.init(this); // simpan Application context + siapkan TokenStore
    }
}
```

### 2.4 `SupabaseClient` — pusat semua request HTTP

Semua komunikasi ke Supabase lewat `utils/SupabaseClient.java` (pakai `HttpURLConnection` bawaan Android).

- Base URL: `BuildConfig.SUPABASE_URL + path`
- Header wajib: `apikey: <SUPABASE_KEY>`
- Request terautentikasi menambah: `Authorization: Bearer <access_token>`
- Body JSON dikirim UTF-8; response error diparse menjadi `SupabaseException(status, errorCode, message)`.

```java
private static Result raw(String method, String path, String type, byte[] body,
                          String prefer, String token) throws IOException {
    HttpURLConnection c = (HttpURLConnection)
            new URL(BuildConfig.SUPABASE_URL + path).openConnection();
    c.setRequestMethod(method);
    c.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY);
    if (token != null) c.setRequestProperty("Authorization", "Bearer " + token);
    if (prefer != null) c.setRequestProperty("Prefer", prefer); // mis. return=representation
    if (body != null) { /* tulis body */ }
    // baca response / error stream -> Result{code, body}
}
```

Method yang dipakai repository:
- `publicPost(path, body)` : POST tanpa token user (untuk signup/login Auth).
- `send(method, path, body, prefer)` : request JSON dengan token user (PostgREST/RPC).
- `upload(path, data, mime)` : upload byte ke Storage.
- `download(path)` : ambil byte dari Storage.

### 2.5 Token, refresh otomatis, dan logout paksa

Token disimpan terenkripsi oleh `TokenStore` (AES-GCM, key di Android Keystore, file pref `lostfound_token`).

```java
private static Result authed(... ) throws IOException {
    JSONObject s = store.get();
    if (s == null) throw expired();
    String token = s.optString("access_token");
    if (System.currentTimeMillis() / 1000 > s.optLong("expires_at") - 60) {
        token = refresh(token); // refresh jika hampir expired
    }
    Result r = raw(method, path, type, body, prefer, token);
    if (r.code == 401) r = raw(..., refresh(token)); // retry sekali saat 401
    return check(r);
}
```

`refresh()` disinkronkan (`synchronized`) agar refresh token tidak dipakai balapan. Jika refresh gagal (400/401/403), sesi lokal dibersihkan dan user dilempar ke `LoginActivity`:

```java
private static SupabaseException expired() {
    new SessionManager(app).clearLocal();
    new Handler(Looper.getMainLooper()).post(() -> {
        Toast.makeText(app, "Sesi berakhir, silakan login lagi", Toast.LENGTH_SHORT).show();
        app.startActivity(new Intent(app, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    });
    return new SupabaseException(401, "session_expired", "Sesi berakhir");
}
```

---

## 3. Alur Navigasi & Autentikasi

### 3.1 Splash → penentu arah

`SplashActivity` menunda 1,2 detik lalu mengecek sesi:

```java
SessionManager session = new SessionManager(this);
new Handler(Looper.getMainLooper()).postDelayed(() -> {
    if (session.isLoggedIn()) {
        startActivity(new Intent(this, MainActivity.class));
    } else {
        startActivity(new Intent(this, LoginActivity.class));
    }
    finish();
}, 1200);
```

`SessionManager.isLoggedIn()` mengembalikan `true` hanya jika flag login ada, `userId` tidak kosong, dan token akses ada di `TokenStore`.

### 3.2 Pindah dari Login ke Register (dan balik)

Ini alur navigasi yang dipakai:

```java
// LoginActivity.java
TextView tvGoRegister = findViewById(R.id.tvGoRegister);
tvGoRegister.setOnClickListener(v ->
        startActivity(new Intent(this, RegisterActivity.class)));
```

- Tombol "Daftar" di login **membuka** `RegisterActivity` dengan `startActivity` (Login tetap di back stack).
- Di `RegisterActivity`, tombol "Sudah punya akun / masuk" memanggil `finish()` sehingga kembali ke Login yang sebelumnya:

```java
// RegisterActivity.java
TextView tvGoLogin = findViewById(R.id.tvGoLogin);
tvGoLogin.setOnClickListener(v -> finish());
```

- Saat registrasi berhasil, kode juga memanggil `finish()` setelah menampilkan toast, jadi user kembali ke Login untuk masuk.

```java
UserRepository.RegisterResult result = new UserRepository(getApplicationContext())
        .register(idKampus, nama, noHp, password);
runOnUiThread(() -> {
    Toast.makeText(this, result.message, Toast.LENGTH_SHORT).show();
    if (result.success) finish(); // kembali ke LoginActivity
});
```

### 3.3 Proses Register (kode penting)

Validasi dilakukan dulu di UI (`ValidationUtils`): ID kampus 5-20 alfanumerik, nama tidak kosong, nomor HP valid, password >= 6, konfirmasi sama. Lalu jalan di background thread:

```java
executor.execute(() -> {
    UserRepository.RegisterResult result = new UserRepository(getApplicationContext())
            .register(idKampus, nama, noHp, password);
    runOnUiThread(() -> { /* toast; finish() jika sukses */ });
});
```

`UserRepository.register()` memanggil Supabase Auth signup. Karena Supabase Auth berbasis email, ID kampus diubah jadi email alias:

```java
private static final String DOMAIN = "mhs.domain-anda.id"; // ganti sesuai project
private static String alias(String idKampus) {
    return idKampus.trim().toLowerCase(Locale.ROOT) + "@" + DOMAIN;
}

JSONObject meta = new JSONObject();
meta.put("id_kampus", idKampus.trim());
meta.put("nama_lengkap", nama.trim());
meta.put("no_hp", noHp.trim());
JSONObject body = new JSONObject();
body.put("email", alias(idKampus));
body.put("password", password);
body.put("data", meta); // metadata user
SupabaseClient.publicPost("/auth/v1/signup", body);
return new RegisterResult(true, "Registrasi berhasil");
```

Error `user_already_exists`/`email_exists` dipetakan ke pesan "ID Kampus sudah terdaftar...".

### 3.4 Proses Login

```java
// LoginActivity.doLogin()
executor.execute(() -> {
    try {
        User user = new UserRepository(getApplicationContext()).login(idKampus, password);
        runOnUiThread(() -> {
            if (user == null) {
                Toast.makeText(this, "ID Kampus atau password salah", Toast.LENGTH_SHORT).show();
            } else {
                new SessionManager(this).createSession(
                        user.getId(), user.getNamaLengkap(), user.getIdKampus(), user.getNoHp());
                Intent i = new Intent(this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
                finish();
            }
        });
    } catch (IOException e) {
        runOnUiThread(() -> Toast.makeText(this,
                "Tidak dapat terhubung ke server", Toast.LENGTH_SHORT).show());
    }
});
```

Di repository, login memanggil endpoint token Supabase, menyimpan sesi token, lalu mengambil profil dari tabel `pengguna`:

```java
JSONObject body = new JSONObject();
body.put("email", alias(idKampus));
body.put("password", password);
JSONObject session = new JSONObject(
        SupabaseClient.publicPost("/auth/v1/token?grant_type=password", body));
SupabaseClient.saveSession(session); // simpan access/refresh token terenkripsi

String uid = session.getJSONObject("user").getString("id");
JSONArray rows = new JSONArray(SupabaseClient.send("GET",
        "/rest/v1/pengguna?select=*&id_pengguna=eq." + uid, null, null));
JSONObject d = rows.getJSONObject(0);
return new User(uid, d.getString("id_kampus"), d.getString("nama_lengkap"),
        d.getString("no_hp"), "", "", d.getLong("tanggal_daftar"));
```

Jika Supabase mengembalikan `invalid_credentials`, method mengembalikan `null` (bukan exception) agar UI menampilkan pesan salah password/ID.

### 3.5 Logout

`InfoFragment` memanggil `session.logout()` lalu membuka Login dengan flag clear task:

```java
session.logout();
Intent i = new Intent(requireContext(), LoginActivity.class);
i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
startActivity(i);
```

`SessionManager.logout()` menghapus pref + token lokal, lalu memanggil `SupabaseClient.revoke(accessToken)` di background (best effort).

---

## 4. Alur Data Laporan (Supabase)

### 4.1 Ambil daftar (Beranda)

`HomeFragment` memuat data di `onResume()` lewat `ExecutorService`, lalu update UI di main thread:

```java
executor.execute(() -> {
    List<Report> list = new ReportRepository(requireContext().getApplicationContext()).getAll(filter);
    if (!isAdded()) return;
    requireActivity().runOnUiThread(() -> {
        adapter.setItems(list);
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    });
});
```

`ReportRepository.search()` memanggil RPC Supabase:

```java
JSONObject body = new JSONObject()
        .put("p_jenis", jenisFilter == null || jenisFilter.isEmpty() ? "SEMUA" : jenisFilter)
        .put("p_keyword", keyword == null ? "" : keyword.trim());
return parse(SupabaseClient.send("POST", "/rest/v1/rpc/cari_laporan", body, null));
```

### 4.2 Pencarian

`SearchActivity` memakai debounce 300 ms sebelum query:

```java
private void scheduleSearch() {
    if (pending != null) handler.removeCallbacks(pending);
    pending = this::doSearch;
    handler.postDelayed(pending, 300);
}
```

Filter chip menentukan `SEMUA/HILANG/DITEMUKAN`, lalu memanggil `repo.search(keyword, filter)`.

### 4.3 Tambah / Edit laporan

Form (`AddEditReportActivity`): pilih jenis, isi data, pilih tanggal (`DatePickerDialog`), ambil foto kamera/galeri, simpan.

Ambil foto:
- Kamera: `ActivityResultContracts.TakePicture()` + `FileProvider` (`content://...` dari `file_paths.xml`).
- Galeri: `ActivityResultContracts.PickVisualMedia()`.

URI foto disalin ke storage privat app dan dikompresi (`ImageUtils.copyToPrivateStorage`, max 1024px, JPEG 82%).

Simpan (insert):

```java
Report r = new Report();
r.setJenisLaporan(jenis);
r.setNamaBarang(nama); r.setLokasiTemu(lokasi); r.setNoHpPelapor(noHp);
r.setDeskripsiBarang(deskripsi); r.setTanggalKejadian(tanggal);
r.setTanggalLaporan(System.currentTimeMillis());
r.setStatusLaporan(Report.STATUS_AKTIF);
r.setFotoBarang(currentPhotoPath);   // path lokal sementara
r.setIdPengguna(session.getUserId()); // UUID string user
ok = repo.insert(r) != -1;
```

`ReportRepository.insert()` meng-upload foto dulu (jika path lokal), lalu POST ke PostgREST:

```java
foto = ensureUploaded(r.getFotoBarang()); // upload ke Storage -> return path bucket
JSONObject body = toJson(r, foto);
body.put("id_pengguna", r.getIdPengguna());
JSONArray res = new JSONArray(SupabaseClient.send(
        "POST", "/rest/v1/laporan", body, "return=representation"));
ImageUtils.deleteImageFile(r.getFotoBarang()); // hapus salinan lokal
```

`ensureUploaded()` mengenali path lokal karena diawali `/`; file diupload ke bucket `foto-barang` dengan path `<userId>/<uuid>.jpg`. Jika nilai foto bukan path lokal, dianggap sudah path bucket dan tidak diupload ulang.

Update/delete juga diverifikasi kepemilikan (`id_pengguna` sesi / data lama) dan memakai filter query PostgREST (`?id_laporan=eq...`).

### 4.4 Detail, kontak, status, hapus

`DetailReportActivity` memuat laporan by id, menampilkan badge jenis/status, dan memuat foto via `ImageUtils.loadBitmap()` (background thread).

Aksi pemilik saja (`layoutOwnerActions`/hapus/status/edit) ditampilkan jika `r.getIdPengguna().equals(session.getUserId())`.

Kontak pelapor:

```java
new AlertDialog.Builder(this)
    .setTitle("Hubungi Pelapor")
    .setItems(new String[]{"Telepon", "WhatsApp"}, (d, which) -> {
        if (which == 0) ContactUtils.dialPhone(this, report.getNoHpPelapor());
        else ContactUtils.openWhatsApp(this, report.getNoHpPelapor());
    }).show();
```

- Telepon: `Intent.ACTION_DIAL` ke `tel:` (buka dialer, tidak langsung menelepon).
- WhatsApp: coba `ACTION_VIEW` ke `https://wa.me/<nomor>` dengan package `com.whatsapp`, lalu `com.whatsapp.w4b`, lalu fallback browser. Nomor dinormalisasi (`0xxx` -> `62xxx`).

---

## 5. Struktur File Penting

```text
app/src/main/java/com/codeid/lostfoundkampus/
├── LostFoundApp.java                 # init SupabaseClient
├── activities/
│   ├── SplashActivity.java           # cek sesi -> Main/Login
│   ├── LoginActivity.java            # login + link ke Register
│   ├── RegisterActivity.java         # validasi + daftar + kembali ke Login
│   ├── MainActivity.java             # BottomNavigation + host Fragment
│   ├── AddEditReportActivity.java    # form tambah/edit + kamera/galeri
│   ├── DetailReportActivity.java     # detail + kontak + aksi pemilik
│   └── SearchActivity.java           # cari + debounce + filter chip
├── fragments/
│   ├── HomeFragment.java             # list semua laporan + filter tab
│   ├── MyReportsFragment.java        # list laporan milik user
│   └── InfoFragment.java             # profil + logout
├── adapters/ReportAdapter.java       # RecyclerView laporan + thumbnail async
├── database/
│   ├── ReportRepository.java         # CRUD laporan via Supabase REST/RPC/Storage
│   ├── UserRepository.java           # login/register via Supabase Auth
│   └── DatabaseHelper.java           # LEGACY (SQLite, tidak dipakai)
├── models/Report.java, User.java
└── utils/
    ├── SupabaseClient.java           # HTTP client Supabase + refresh token
    ├── TokenStore.java               # simpan token terenkripsi (Keystore)
    ├── SessionManager.java           # profil sesi lokal + status login
    ├── SupabaseException.java        # error HTTP Supabase
    ├── ImageUtils.java               # kompres, load lokal/Storage, hapus file
    ├── ContactUtils.java             # dialer / WhatsApp
    ├── DateUtils.java, ValidationUtils.java
    ├── ApiClient.java, PasswordUtils.java  # LEGACY
```

Resource utama: `res/layout/*` (activity/fragment/item), `res/menu/bottom_nav_menu.xml`, `res/xml/file_paths.xml` (FileProvider), `res/values/*`.

---

## 6. Model & Penyimpanan Sesi

- `User`: `id` adalah UUID string (dari Supabase Auth), plus id kampus, nama, no HP, tanggal daftar.
- `Report`: `id` int, `idPengguna` string UUID, jenis/status string konstanta, `fotoBarang` bisa path lokal (`/...`) atau path object di bucket Storage.
- `SessionManager` (`lostfound_session_v2`): menyimpan profil user untuk UI.
- `TokenStore` (`lostfound_token`): menyimpan `access_token`, `refresh_token`, `expires_at` secara terenkripsi.

---

## 7. Endpoint Supabase yang Dipakai

| Operasi | Kode | Endpoint Supabase |
| --- | --- | --- |
| Register | `UserRepository.register()` | `POST /auth/v1/signup` |
| Login | `UserRepository.login()` | `POST /auth/v1/token?grant_type=password` |
| Ambil profil | `UserRepository.login()` | `GET /rest/v1/pengguna?select=*&id_pengguna=eq.<uid>` |
| List/cari laporan | `ReportRepository.search()` | `POST /rest/v1/rpc/cari_laporan` |
| Laporan saya | `ReportRepository.getByUser()` | `GET /rest/v1/laporan?...id_pengguna=eq.<uid>` |
| Detail laporan | `ReportRepository.getById()` | `GET /rest/v1/laporan?...id_laporan=eq.<id>` |
| Tambah laporan | `ReportRepository.insert()` | `POST /rest/v1/laporan` |
| Update laporan | `ReportRepository.update()` | `PATCH /rest/v1/laporan?id_laporan=eq.<id>` |
| Update status | `ReportRepository.updateStatus()` | `PATCH /rest/v1/laporan?id_laporan=eq.<id>` |
| Hapus laporan | `ReportRepository.delete()` | `DELETE /rest/v1/laporan?id_laporan=eq.<id>` |
| Upload foto | `ReportRepository.ensureUploaded()` | `POST /storage/v1/object/foto-barang/<uid>/<uuid>.jpg` |
| Download foto | `ImageUtils.loadBitmap()` | `GET /storage/v1/object/authenticated/foto-barang/<path>` |
| Hapus foto | `ReportRepository.deletePhoto()` | `DELETE /storage/v1/object/foto-barang/<path>` |
| Refresh token | `SupabaseClient.refresh()` | `POST /auth/v1/token?grant_type=refresh_token` |
| Logout server | `SupabaseClient.revoke()` | `POST /auth/v1/logout?scope=local` |

---

## 8. Catatan Penting

1. **Konfigurasi wajib**: isi `SUPABASE_URL` dan `SUPABASE_PUBLISHABLE_KEY` di `local.properties`. Tanpa ini request akan gagal.
2. **Domain alias auth**: `UserRepository.DOMAIN` masih placeholder (`mhs.domain-anda.id`) dan harus disesuaikan dengan konfigurasi project.
3. **RLS/policy Supabase** harus mengizinkan operasi yang dipakai (select/insert/update/delete tabel `pengguna` & `laporan`, RPC `cari_laporan`, akses bucket `foto-barang`).
4. **Jaringan di background thread**: Activity/Fragment memanggil repository lewat `ExecutorService` lalu update UI via `runOnUiThread()`/`Handler` (aman dari NetworkOnMainThread).
5. **Sesi**: token disimpan terenkripsi; profil disimpan lokal. Jika token expired dan refresh gagal, user otomatis diarahkan ke login.
6. **Foto**: file lokal hanya sementara; setelah upload sukses ke Storage, path lokal dihapus. Tampilan gambar mendukung path lokal dan path bucket.
7. **Legacy**: `ApiClient.java` (basis URL XAMPP lama), `DatabaseHelper.java` (SQLite lama), `PasswordUtils.java` tidak dipakai alur aktif.
8. **Izin**: hanya `INTERNET`. Kamera/galeri memakai Activity Result API; telepon/WA memakai intent implisit.
