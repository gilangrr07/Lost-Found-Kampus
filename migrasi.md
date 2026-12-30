# Panduan Migrasi Backend Lost & Found Kampus: PHP + MySQL ke Supabase

> Disusun 29 Desember 2026 dari pembacaan kode pada commit `9e7a66c`.
> Kode Java dan SQL di dokumen ini adalah **rancangan yang belum dikompilasi atau dijalankan**. Uji tiap tahap sebelum lanjut.

## Catatan yang perlu dikonfirmasi

Source PHP **tidak ada di repository**. Yang tersedia hanya daftar endpoint, kontrak, dan skema MySQL di `tutroial.md`. Cek hal berikut pada folder `htdocs\lostfound_api` milikmu:

| No | Yang perlu dicek | Asumsi rancangan ini |
|---|---|---|
| 1 | Cara `register.php`/`login.php` menyimpan password | Tidak diketahui; pengguna daftar ulang |
| 2 | Kolom yang dicari `laporan_list.php` saat `q` diisi | Nama, lokasi, deskripsi (PRD bagian 8.5) |
| 3 | Urutan daftar | `tanggal_laporan` terbaru dulu (PRD FR-01) |
| 4 | Cek kepemilikan di PHP | Diganti RLS |
| 5 | Validasi file di `upload_foto.php` | JPEG/PNG/WebP, maksimal 5 MB |
| 6 | Skema MySQL asli sama dengan `tutroial.md` | Sama |

## Urutan pengerjaan

Nomor bab mengikuti topik. Kerjakan dengan urutan ini, di branch terpisah (`git checkout -b migrasi-supabase`):

| Langkah | Bab | Hasil |
|---|---|---|
| A | 7, 8, 12, 13 | Database, RLS, dan bucket siap |
| B | 9 | Auth terkonfigurasi |
| C | 14, 15, 16 | Klien HTTP dan sesi |
| D | 10, 11 | Login dan registrasi |
| E | 23, 17 | Upload foto dan tambah laporan |
| F | 19, 20, 22, 21 | Daftar, detail, laporan saya, pencarian |
| G | 18 | Edit, hapus, ubah status |
| H | 24, 25, 28 | Error, pengujian, bersih-bersih |

---

## 1. Pendahuluan dan tujuan

Backend lama hanya bisa dipakai jika PC berisi XAMPP menyala dan HP berada di jaringan yang sama. Tujuan migrasi:

1. Aplikasi bisa dipakai lewat internet dengan HTTPS.
2. Hak akses ditegakkan di server, bukan dipercaya dari aplikasi.
3. UI dan fitur tetap sama, kode tetap Java + XML.

## 2. Arsitektur backend lama

```text
Activity/Fragment -> ExecutorService -> Repository -> ApiClient (HttpURLConnection)
  -> http://192.168.1.4/lostfound_api/*.php -> MySQL lostfound_db + folder uploads/
```

| Endpoint | Method | Dipanggil dari |
|---|---|---|
| `register.php` | POST JSON | `UserRepository.register` |
| `login.php` | POST JSON | `UserRepository.login` |
| `laporan_add.php` | POST JSON | `ReportRepository.insert` |
| `laporan_update.php` | POST JSON | `ReportRepository.update` |
| `laporan_delete.php` | POST JSON | `ReportRepository.delete` |
| `laporan_update_status.php` | POST JSON | `ReportRepository.updateStatus` |
| `laporan_detail.php?id=` | GET | `ReportRepository.getById` |
| `laporan_list.php?jenis=&q=&id_pengguna=` | GET | `getAll`, `getByUser`, `search` |
| `upload_foto.php` | POST multipart | `ReportRepository.ensureUploaded` |

Database: tabel `pengguna` (PK `id_pengguna` INT) dan `laporan` (PK `id_laporan` INT), relasi satu ke banyak lewat `laporan.id_pengguna` dengan `ON DELETE CASCADE`.

**Masalah keamanan yang terlihat di sisi aplikasi:** request tidak membawa token. `id_pengguna` dikirim begitu saja oleh aplikasi, sehingga kecuali PHP punya pemeriksaan lain, siapa pun di jaringan itu bisa mengaku sebagai pengguna lain.

## 3. Struktur kode saat ini

Semua di `app/src/main/java/com/codeid/lostfoundkampus/`.

| File | Peran | Kena migrasi? |
|---|---|---|
| `activities/SplashActivity` | Cek `isLoggedIn()` | Tidak |
| `activities/LoginActivity` | Login | Ya (pesan error) |
| `activities/RegisterActivity` | Registrasi | Tidak |
| `activities/MainActivity` | Navigasi bawah | Tidak |
| `activities/AddEditReportActivity` | Tambah/edit, kamera, galeri | Ya (tipe ID) |
| `activities/DetailReportActivity` | Detail, hubungi, status, hapus | Ya (tipe ID) |
| `activities/SearchActivity` | Pencarian (jeda 300 ms) | Tidak |
| `fragments/HomeFragment` | Daftar dan tab filter | Tidak |
| `fragments/MyReportsFragment` | Laporan milik sendiri | Ya (tipe ID) |
| `fragments/InfoFragment` | Profil dan logout | Tidak |
| `adapters/ReportAdapter` | Kartu dan thumbnail | Tidak |
| `models/Report`, `models/User` | Model | Ya |
| `database/ReportRepository`, `database/UserRepository` | Akses data | Ya, ditulis ulang |
| `database/DatabaseHelper` | SQLite lama, tidak dipakai | Dihapus di akhir |
| `utils/ApiClient` | HTTP ke PHP | Diganti |
| `utils/SessionManager` | SharedPreferences `lostfound_session` | Ya |
| `utils/ImageUtils` | Kompres dan muat foto | Ya |
| `utils/PasswordUtils` | PBKDF2, tidak dipanggil | Dihapus di akhir |
| `utils/ContactUtils`, `DateUtils`, `ValidationUtils` | Kontak, tanggal, validasi | Tidak |

Perilaku lama yang sebaiknya **tidak** ikut dipindahkan:

- `ensureUploaded` mengirim path lokal jika upload gagal, sehingga foto tidak tampil di HP lain.
- `list()` menelan semua error, jadi saat offline muncul seolah-olah tidak ada laporan.
- `login()` mengembalikan `null` untuk error jaringan, sehingga muncul "ID Kampus atau password salah".

## 4. Fitur yang bergantung pada backend

| Fitur | Method |
|---|---|
| Registrasi, login | `UserRepository.register/login` |
| Sesi dan logout | `SessionManager` |
| Tambah laporan | `insert` |
| Edit, hapus, ubah status | `update`, `delete`, `updateStatus` |
| Beranda (Semua/Hilang/Ditemukan) | `getAll` |
| Detail | `getById` |
| Pencarian dan filter | `search` |
| Laporan Saya | `getByUser` |
| Foto | `ensureUploaded`, `ImageUtils.loadBitmap` |

Telepon dan WhatsApp hanya memakai Intent, jadi tidak berubah.

## 5. Perbandingan

| Aspek | Lama | Baru |
|---|---|---|
| Server | XAMPP di PC | Supabase (hosted) |
| API | File PHP | Data API, Auth API, Storage API |
| Database | MySQL | PostgreSQL |
| Autentikasi | `login.php`, tanpa token | Supabase Auth (JWT + refresh token) |
| ID pengguna | `int` | `uuid` (`String` di Java) |
| ID laporan | `int` | `bigint identity` (tetap `int` di Java) |
| Hak akses | Di PHP/aplikasi | RLS |
| Foto | Folder `uploads/`, URL | Bucket privat, path objek |
| Transport | HTTP | HTTPS |

## 6. Arsitektur baru

```text
Activity/Fragment -> ExecutorService -> Repository -> SupabaseClient
  -> /auth/v1     (signup, token, logout)
  -> /rest/v1     (tabel pengguna, laporan, rpc/cari_laporan) -> PostgreSQL + RLS
  -> /storage/v1  (bucket foto-barang)                        -> RLS storage.objects
```

Pola Activity/Fragment + Repository + Model + Utils dipertahankan. Signature publik repository hampir sama; yang berubah hanya `userId` dari `int` ke `String`.

---

## 7. Rancangan database PostgreSQL

**Tujuan:** memindahkan skema dengan nama tabel dan kolom yang sama.

`pengguna`

| Kolom | Tipe | Catatan |
|---|---|---|
| `id_pengguna` | `uuid` PK | sama dengan `auth.users.id` |
| `id_kampus` | `varchar(20)` | unik tanpa membedakan huruf besar/kecil |
| `nama_lengkap`, `no_hp` | `varchar` | |
| `tanggal_daftar` | `bigint` | epoch milidetik |

`password_hash` dan `salt` dihapus karena password dikelola Supabase Auth.

`laporan` memakai kolom yang sama dengan MySQL. `ENUM` diganti `text` + `check`, dan `foto_barang` berisi path objek seperti `<uuid>/<nama>.jpg`.

## 8. SQL tabel, relasi, constraint, index, trigger

**File:** simpan sebagai `supabase/schema.sql` (baru, di root repo). **Cara pakai:** Dashboard > SQL Editor, jalankan sekali pada project baru.

```sql
create table public.pengguna (
  id_pengguna    uuid primary key references auth.users(id) on delete cascade,
  id_kampus      varchar(20)  not null check (id_kampus ~ '^[A-Za-z0-9]{5,20}$'),
  nama_lengkap   varchar(100) not null check (length(trim(nama_lengkap)) > 0),
  no_hp          varchar(20)  not null
                 check (regexp_replace(no_hp, '[ -]', '', 'g') ~ '^(\+62|62|0)[0-9]{8,13}$'),
  tanggal_daftar bigint not null default (extract(epoch from now()) * 1000)::bigint
);
create unique index uq_pengguna_id_kampus on public.pengguna (lower(id_kampus));

create table public.laporan (
  id_laporan       bigint generated always as identity primary key,
  jenis_laporan    text not null check (jenis_laporan in ('HILANG','DITEMUKAN')),
  nama_barang      varchar(150) not null check (length(trim(nama_barang)) > 0),
  lokasi_temu      varchar(200) not null check (length(trim(lokasi_temu)) > 0),
  no_hp_pelapor    varchar(20)  not null
                   check (regexp_replace(no_hp_pelapor, '[ -]', '', 'g') ~ '^(\+62|62|0)[0-9]{8,13}$'),
  deskripsi_barang text,
  tanggal_kejadian date not null,
  tanggal_laporan  bigint not null default (extract(epoch from now()) * 1000)::bigint,
  status_laporan   text not null default 'AKTIF'
                   check (status_laporan in ('AKTIF','DITEMUKAN','DIKEMBALIKAN')),
  foto_barang      varchar(500),
  id_pengguna      uuid not null default auth.uid()
                   references public.pengguna(id_pengguna) on delete cascade,
  -- foto hanya boleh menunjuk folder milik pelapor
  constraint foto_milik_sendiri
    check (foto_barang is null or starts_with(foto_barang, id_pengguna::text || '/'))
);
create index idx_laporan_jenis    on public.laporan (jenis_laporan);
create index idx_laporan_pengguna on public.laporan (id_pengguna);
create index idx_laporan_waktu    on public.laporan (tanggal_laporan desc);

-- Profil dibuat otomatis saat akun Auth dibuat
create function public.buat_pengguna() returns trigger
language plpgsql security definer set search_path = '' as $$
declare v_id text := trim(new.raw_user_meta_data ->> 'id_kampus');
begin
  if v_id is null or lower(v_id) <> split_part(lower(new.email), '@', 1) then
    raise exception 'ID Kampus tidak cocok dengan akun';
  end if;
  insert into public.pengguna (id_pengguna, id_kampus, nama_lengkap, no_hp)
  values (new.id, v_id,
          trim(new.raw_user_meta_data ->> 'nama_lengkap'),
          trim(new.raw_user_meta_data ->> 'no_hp'));
  return new;
end $$;
revoke execute on function public.buat_pengguna() from public, anon, authenticated;

create trigger setelah_daftar after insert on auth.users
for each row execute function public.buat_pengguna();

-- Daftar dan pencarian (kata kunci dikirim sebagai parameter, bukan dirangkai ke URL)
create function public.cari_laporan(p_jenis text default 'SEMUA', p_keyword text default '')
returns setof public.laporan
language sql stable security invoker set search_path = '' as $$
  select * from public.laporan l
  where (p_jenis = 'SEMUA' or l.jenis_laporan = p_jenis)
    and (trim(coalesce(p_keyword,'')) = ''
      or strpos(lower(l.nama_barang), lower(trim(p_keyword))) > 0
      or strpos(lower(l.lokasi_temu), lower(trim(p_keyword))) > 0
      or strpos(lower(coalesce(l.deskripsi_barang,'')), lower(trim(p_keyword))) > 0)
  order by l.tanggal_laporan desc
$$;
```

Trigger ini membuat akun tanpa metadata (misalnya dibuat manual lewat Dashboard) ditolak.

**Cara uji:** Table Editor menampilkan kedua tabel, dan `select * from public.cari_laporan();` berjalan tanpa error.

## 9. Konfigurasi Supabase Auth

**Tujuan:** login memakai NIM/NIP + password tanpa pengguna melihat email.

1. Buat project Supabase. Catat **Project URL** dan **publishable key** (`sb_publishable_...`) dari Settings > API Keys. Key lama `anon`/`service_role` sedang dipensiunkan pada akhir 2026, jadi jangan dipakai.
2. Authentication > Sign In / Providers > Email: aktifkan provider, **matikan Confirm email**, biarkan pendaftaran aktif.
3. Panjang password minimum: 6, sama dengan `RegisterActivity`.

**Strategi alias:** `alias = id_kampus huruf kecil + "@" + domain`. Gunakan subdomain milik sendiri atau kampus (dengan izin). Di contoh: `mhs.domain-anda.id`. Ganti sebelum ada pengguna, karena mengubahnya belakangan membuat akun lama tidak bisa login.

**Keterbatasan alias:**
- Tidak ada email masuk, jadi tidak ada verifikasi maupun reset password mandiri.
- Tidak membuktikan bahwa pendaftar adalah pemilik NIM (lihat bab 27).
- Auth bisa menolak domain tertentu; uji satu pendaftaran lebih dulu.

**Cara uji:** dilakukan pada bab 11.

---

## 10. Login dengan NIM/NIP dan password

Kerjakan bab 14–16 dulu.

**Tujuan:** mengganti `login.php` dengan `POST /auth/v1/token?grant_type=password`.
**File:** `database/UserRepository.java`, `models/User.java`, `activities/LoginActivity.java`.
**Perubahan:** `User.id` menjadi `String` (field, constructor, `getId`, `setId`). `passwordHash` dan `salt` boleh tetap ada sampai bab 28.

```java
// UserRepository.java
private static final String DOMAIN = "mhs.domain-anda.id"; // ganti

private static String alias(String idKampus) {
    return idKampus.trim().toLowerCase(Locale.ROOT) + "@" + DOMAIN;
}

/** null = ID/password salah. IOException = masalah jaringan/server. */
public User login(String idKampus, String password) throws IOException {
    if (!ValidationUtils.isValidIdKampus(idKampus)) return null;
    try {
        JSONObject body = new JSONObject();
        body.put("email", alias(idKampus));
        body.put("password", password);
        JSONObject session = new JSONObject(
                SupabaseClient.publicPost("/auth/v1/token?grant_type=password", body));
        SupabaseClient.saveSession(session);

        String uid = session.getJSONObject("user").getString("id");
        JSONArray rows = new JSONArray(SupabaseClient.send("GET",
                "/rest/v1/pengguna?select=*&id_pengguna=eq." + uid, null, null));
        JSONObject d = rows.getJSONObject(0);
        return new User(uid, d.getString("id_kampus"), d.getString("nama_lengkap"),
                d.getString("no_hp"), "", "", d.getLong("tanggal_daftar"));
    } catch (SupabaseException e) {
        if ("invalid_credentials".equals(e.errorCode)) return null;
        throw e;
    } catch (JSONException e) {
        throw new IOException("Respons server tidak valid", e);
    }
}
```

```java
// LoginActivity.doLogin(): ganti isi executor.execute
executor.execute(() -> {
    User user = null;
    String gagal = "ID Kampus atau password salah";
    try {
        user = new UserRepository(getApplicationContext()).login(idKampus, password);
    } catch (IOException e) {
        gagal = "Tidak dapat terhubung ke server";
    }
    final User hasil = user;
    final String pesan = gagal;
    runOnUiThread(() -> {
        if (hasil == null) {
            Toast.makeText(this, pesan, Toast.LENGTH_SHORT).show();
        } else {
            new SessionManager(this).createSession(hasil.getId(), hasil.getNamaLengkap(),
                    hasil.getIdKampus(), hasil.getNoHp());
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
            finish();
        }
    });
});
```

**SQL:** tidak ada tambahan.
**Cara uji:** login benar masuk Beranda; password salah memunculkan pesan umum; mode pesawat memunculkan pesan koneksi.

## 11. Registrasi

**Tujuan:** mengganti `register.php` dengan `POST /auth/v1/signup`. Field `data` menjadi metadata yang dibaca trigger bab 8.
**File:** `database/UserRepository.java`. `RegisterActivity` tidak berubah.

```java
public RegisterResult register(String idKampus, String nama, String noHp, String password) {
    try {
        JSONObject meta = new JSONObject();
        meta.put("id_kampus", idKampus.trim());
        meta.put("nama_lengkap", nama.trim());
        meta.put("no_hp", noHp.trim());
        JSONObject body = new JSONObject();
        body.put("email", alias(idKampus));
        body.put("password", password);
        body.put("data", meta);
        SupabaseClient.publicPost("/auth/v1/signup", body);
        // Sesi dari signup sengaja tidak disimpan: alur lama kembali ke Login.
        return new RegisterResult(true, "Registrasi berhasil");
    } catch (SupabaseException e) {
        if ("user_already_exists".equals(e.errorCode) || "email_exists".equals(e.errorCode))
            return new RegisterResult(false, "ID Kampus sudah terdaftar, silakan login");
        return new RegisterResult(false, "Registrasi gagal (" + e.status + ")");
    } catch (Exception e) {
        return new RegisterResult(false, "Tidak dapat terhubung ke server");
    }
}
```

**Cara uji:** daftar akun baru, lalu cek Authentication > Users dan tabel `pengguna`. Daftar ulang dengan NIM sama (juga beda huruf besar/kecil) harus ditolak.

## 12. Row Level Security

**Tujuan:** server yang menentukan siapa boleh apa. **File:** tambahkan ke `supabase/schema.sql`.

Sejak perubahan Supabase 2026, tabel baru di `public` tidak otomatis bisa diakses Data API. `GRANT` menentukan role boleh mengakses tabel, RLS menentukan barisnya. Keduanya wajib.

```sql
alter table public.pengguna enable row level security;
alter table public.laporan  enable row level security;

revoke all on public.pengguna, public.laporan from anon, authenticated;
grant usage on schema public to authenticated;
grant select on public.pengguna to authenticated;
grant select, delete on public.laporan to authenticated;
grant insert (jenis_laporan, nama_barang, lokasi_temu, no_hp_pelapor, deskripsi_barang,
              tanggal_kejadian, foto_barang, id_pengguna)
  on public.laporan to authenticated;
grant update (jenis_laporan, nama_barang, lokasi_temu, no_hp_pelapor, deskripsi_barang,
              tanggal_kejadian, foto_barang, status_laporan)
  on public.laporan to authenticated;

revoke execute on function public.cari_laporan(text, text) from public, anon;
grant execute on function public.cari_laporan(text, text) to authenticated;

create policy "lihat profil sendiri" on public.pengguna
  for select to authenticated using (id_pengguna = (select auth.uid()));

create policy "lihat semua laporan" on public.laporan
  for select to authenticated using (true);

create policy "tambah laporan sendiri" on public.laporan
  for insert to authenticated with check (id_pengguna = (select auth.uid()));

create policy "ubah laporan sendiri" on public.laporan
  for update to authenticated
  using (id_pengguna = (select auth.uid()))
  with check (id_pengguna = (select auth.uid()));

create policy "hapus laporan sendiri" on public.laporan
  for delete to authenticated using (id_pengguna = (select auth.uid()));
```

Kolom `id_pengguna` dan `tanggal_laporan` tidak bisa diubah, dan `tanggal_laporan` diisi server.

**Cara uji (SQL Editor, ganti UUID dengan akun uji):**

```sql
begin;
set local role authenticated;
set local request.jwt.claims = '{"sub":"UUID-USER-A","role":"authenticated"}';
update public.laporan set nama_barang = 'coba'
 where id_pengguna <> 'UUID-USER-A' returning *;   -- harus 0 baris
rollback;
```

## 13. Supabase Storage

**Tujuan:** mengganti folder `uploads/`. Bucket dibuat privat agar hanya pengguna login yang melihat foto.

```sql
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('foto-barang', 'foto-barang', false, 5242880,
        array['image/jpeg','image/png','image/webp']);

create policy "lihat foto" on storage.objects for select to authenticated
using (bucket_id = 'foto-barang');

create policy "upload ke folder sendiri" on storage.objects for insert to authenticated
with check (bucket_id = 'foto-barang'
  and (storage.foldername(name))[1] = (select auth.uid())::text);

create policy "hapus foto sendiri" on storage.objects for delete to authenticated
using (bucket_id = 'foto-barang'
  and (storage.foldername(name))[1] = (select auth.uid())::text);
```

Tidak ada policy `update` karena setiap upload memakai nama baru.
**Cara uji:** setelah bab 23, upload ke folder UUID orang lain harus ditolak.

---

## 14. Koneksi Supabase dari Android Java

**Tujuan:** menaruh URL dan key di konfigurasi build.

**File 1:** `local.properties` (sudah diabaikan Git)

```properties
SUPABASE_URL=https://PROJECT-REF.supabase.co
SUPABASE_PUBLISHABLE_KEY=sb_publishable_xxxxx
```

**File 2:** `app/build.gradle.kts`

```kotlin
import java.util.Properties

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    // ...konfigurasi yang sudah ada tetap
    buildFeatures { buildConfig = true }
    defaultConfig {
        // ...
        buildConfigField("String", "SUPABASE_URL",
            "\"${localProps.getProperty("SUPABASE_URL", "")}\"")
        buildConfigField("String", "SUPABASE_KEY",
            "\"${localProps.getProperty("SUPABASE_PUBLISHABLE_KEY", "")}\"")
    }
}
```

**File 3 (baru):** `LostFoundApp.java` di package `com.codeid.lostfoundkampus`

```java
package com.codeid.lostfoundkampus;

import android.app.Application;
import com.codeid.lostfoundkampus.utils.SupabaseClient;

public class LostFoundApp extends Application {
    @Override public void onCreate() {
        super.onCreate();
        SupabaseClient.init(this);
    }
}
```

**File 4:** di `AndroidManifest.xml`, tambahkan `android:name=".LostFoundApp"` pada `<application>`.

Publishable key memang boleh ada di APK; pelindung data adalah RLS. **Secret key atau `service_role` tidak boleh ada di aplikasi.**

**Cara uji:** Build berhasil setelah bab 15 dan 16 dibuat (ketiganya saling membutuhkan).

## 15. API dengan HttpURLConnection

**Tujuan:** pengganti `ApiClient` dengan gaya yang sama, tanpa library baru.

Aturan header: publishable key dikirim di `apikey`. `Authorization: Bearer` hanya berisi **access token pengguna**.

**File baru:** `utils/SupabaseException.java`

```java
package com.codeid.lostfoundkampus.utils;

import java.io.IOException;

public class SupabaseException extends IOException {
    public final int status;
    public final String errorCode;
    public SupabaseException(int status, String errorCode, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }
}
```

**File baru:** `utils/SupabaseClient.java`

```java
package com.codeid.lostfoundkampus.utils;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.codeid.lostfoundkampus.BuildConfig;
import com.codeid.lostfoundkampus.activities.LoginActivity;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public final class SupabaseClient {
    private static Context app;
    private static TokenStore store;

    public static void init(Context context) {
        app = context.getApplicationContext();
        store = new TokenStore(app);
    }

    private static class Result {
        int code;
        byte[] body;
        String text() { return new String(body, StandardCharsets.UTF_8); }
    }

    private static Result raw(String method, String path, String type, byte[] body,
                              String prefer, String token) throws IOException {
        HttpURLConnection c = (HttpURLConnection)
                new URL(BuildConfig.SUPABASE_URL + path).openConnection();
        try {
            c.setRequestMethod(method); // PATCH didukung HttpURLConnection Android
            c.setConnectTimeout(15000);
            c.setReadTimeout(30000);
            c.setRequestProperty("apikey", BuildConfig.SUPABASE_KEY);
            if (token != null) c.setRequestProperty("Authorization", "Bearer " + token);
            if (prefer != null) c.setRequestProperty("Prefer", prefer);
            if (body != null) {
                c.setRequestProperty("Content-Type", type);
                c.setDoOutput(true);
                c.setFixedLengthStreamingMode(body.length);
                try (OutputStream os = c.getOutputStream()) { os.write(body); }
            }
            Result r = new Result();
            r.code = c.getResponseCode();
            InputStream in = r.code < 400 ? c.getInputStream() : c.getErrorStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            if (in != null) {
                try (InputStream is = in) {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = is.read(buf)) != -1) out.write(buf, 0, n);
                }
            }
            r.body = out.toByteArray();
            return r;
        } finally {
            c.disconnect();
        }
    }

    private static Result check(Result r) throws SupabaseException {
        if (r.code >= 200 && r.code < 300) return r;
        String code = "", msg = "HTTP " + r.code;
        try {
            JSONObject o = new JSONObject(r.text());
            code = o.optString("error_code", o.optString("code", ""));
            msg = o.optString("msg", o.optString("message", msg));
        } catch (JSONException ignored) {}
        throw new SupabaseException(r.code, code, msg);
    }

    private static byte[] utf8(JSONObject o) {
        return o == null ? null : o.toString().getBytes(StandardCharsets.UTF_8);
    }

    /** Tanpa token pengguna: signup dan login. */
    public static String publicPost(String path, JSONObject body) throws IOException {
        return check(raw("POST", path, "application/json", utf8(body), null, null)).text();
    }

    /** JSON dengan token pengguna. */
    public static String send(String method, String path, JSONObject body, String prefer)
            throws IOException {
        return authed(method, path, "application/json", utf8(body), prefer).text();
    }

    public static void upload(String path, byte[] data, String mime) throws IOException {
        authed("POST", path, mime, data, null);
    }

    public static byte[] download(String path) throws IOException {
        return authed("GET", path, null, null, null).body;
    }

    private static Result authed(String method, String path, String type, byte[] body,
                                 String prefer) throws IOException {
        JSONObject s = store.get();
        if (s == null) throw expired();
        String token = s.optString("access_token");
        if (System.currentTimeMillis() / 1000 > s.optLong("expires_at") - 60) {
            token = refresh(token);
        }
        Result r = raw(method, path, type, body, prefer, token);
        if (r.code == 401) r = raw(method, path, type, body, prefer, refresh(token));
        return check(r);
    }

    /** synchronized: refresh token hanya boleh dipakai bergantian. */
    private static synchronized String refresh(String stale) throws IOException {
        JSONObject s = store.get();
        if (s == null) throw expired();
        if (!s.optString("access_token").equals(stale)) return s.optString("access_token");
        try {
            JSONObject body = new JSONObject().put("refresh_token", s.optString("refresh_token"));
            Result r = raw("POST", "/auth/v1/token?grant_type=refresh_token",
                    "application/json", utf8(body), null, null);
            if (r.code == 400 || r.code == 401 || r.code == 403) throw expired();
            JSONObject baru = new JSONObject(check(r).text());
            saveSession(baru);
            return baru.getString("access_token");
        } catch (JSONException e) {
            throw new IOException("Respons refresh tidak valid", e);
        }
    }

    public static void saveSession(JSONObject session) throws IOException {
        try {
            long expiresAt = session.optLong("expires_at",
                    System.currentTimeMillis() / 1000 + session.optLong("expires_in", 3600));
            store.save(new JSONObject()
                    .put("access_token", session.getString("access_token"))
                    .put("refresh_token", session.getString("refresh_token"))
                    .put("expires_at", expiresAt));
        } catch (JSONException e) {
            throw new IOException("Sesi tidak valid", e);
        }
    }

    private static SupabaseException expired() {
        new SessionManager(app).clearLocal();
        new Handler(Looper.getMainLooper()).post(() -> {
            Toast.makeText(app, "Sesi berakhir, silakan login lagi", Toast.LENGTH_SHORT).show();
            app.startActivity(new Intent(app, LoginActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        });
        return new SupabaseException(401, "session_expired", "Sesi berakhir");
    }

    /** Mencabut sesi di server; kegagalan jaringan diabaikan. */
    public static void revoke(String accessToken) {
        new Thread(() -> {
            try {
                raw("POST", "/auth/v1/logout?scope=local", "application/json",
                        "{}".getBytes(StandardCharsets.UTF_8), null, accessToken);
            } catch (IOException ignored) {}
        }).start();
    }
}
```

Semua method jaringan harus dipanggil dari background thread; Activity dan Fragment sudah memakai `ExecutorService`. Untuk nilai dinamis di query string, pakai `URLEncoder.encode(v, "UTF-8")`. Kata kunci pencarian dikirim di body JSON, jadi tidak perlu di-encode.

**Cara uji:** lewat bab 10 dan 11.

## 16. Sesi, access token, refresh token, logout

**Tujuan:** token disimpan terenkripsi dengan Android Keystore (tersedia di minSdk 24).

**File baru:** `utils/TokenStore.java`

```java
package com.codeid.lostfoundkampus.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

class TokenStore {
    private static final String ALIAS = "lostfound_token_key";
    private final SharedPreferences prefs;

    TokenStore(Context c) {
        prefs = c.getSharedPreferences("lostfound_token", Context.MODE_PRIVATE);
    }

    private SecretKey key() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(ALIAS)) return (SecretKey) ks.getKey(ALIAS, null);
        KeyGenerator g = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build());
        return g.generateKey();
    }

    synchronized void save(JSONObject session) {
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, key());
            byte[] enc = c.doFinal(session.toString().getBytes(StandardCharsets.UTF_8));
            prefs.edit()
                    .putString("iv", Base64.encodeToString(c.getIV(), Base64.NO_WRAP))
                    .putString("data", Base64.encodeToString(enc, Base64.NO_WRAP))
                    .commit();
        } catch (Exception e) {
            throw new IllegalStateException("Gagal menyimpan sesi", e);
        }
    }

    synchronized JSONObject get() {
        String iv = prefs.getString("iv", null), data = prefs.getString("data", null);
        if (iv == null || data == null) return null;
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, key(),
                    new GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)));
            return new JSONObject(new String(
                    c.doFinal(Base64.decode(data, Base64.NO_WRAP)), StandardCharsets.UTF_8));
        } catch (Exception e) {
            return null;
        }
    }

    synchronized void clear() { prefs.edit().clear().commit(); }
}
```

**Ubah** `utils/SessionManager.java`:

```java
// Nama baru: preferensi lama menyimpan user_id sebagai int (getString akan crash)
private static final String PREF_NAME = "lostfound_session_v2";
private final TokenStore tokens; // di constructor: tokens = new TokenStore(context);

public void createSession(String userId, String nama, String idKampus, String noHp) {
    prefs.edit()
            .putBoolean(KEY_LOGGED_IN, true)
            .putString(KEY_USER_ID, userId)
            .putString(KEY_NAMA, nama)
            .putString(KEY_ID_KAMPUS, idKampus)
            .putString(KEY_NO_HP, noHp)
            .apply();
}

public boolean isLoggedIn() {
    return prefs.getBoolean(KEY_LOGGED_IN, false)
            && !getUserId().isEmpty() && tokens.get() != null;
}

public String getUserId() { return prefs.getString(KEY_USER_ID, ""); }

public void clearLocal() {
    prefs.edit().clear().apply();
    tokens.clear();
}

public void logout() {
    org.json.JSONObject s = tokens.get();
    clearLocal();
    if (s != null) SupabaseClient.revoke(s.optString("access_token"));
}
```

Keluarkan token dan sesi dari backup. Di `res/xml/backup_rules.xml`, dalam `<full-backup-content>`, dan di `res/xml/data_extraction_rules.xml`, dalam `<cloud-backup>` serta `<device-transfer>`:

```xml
<exclude domain="sharedpref" path="lostfound_token.xml" />
<exclude domain="sharedpref" path="lostfound_session_v2.xml" />
```

**Perubahan tipe ID (lakukan sekaligus agar bisa dikompilasi):**

| File | Perubahan |
|---|---|
| `models/Report.java` | `idPengguna` beserta getter/setter menjadi `String` |
| `ReportRepository` | parameter `userId` di `update`, `delete`, `updateStatus`, `getByUser` menjadi `String`; di `map()` pakai `o.optString("id_pengguna")` |
| `MyReportsFragment` | `String userId = ...getUserId();` |
| `AddEditReportActivity.loadExisting` | `if (!session.getUserId().equals(r.getIdPengguna()))` |
| `DetailReportActivity.bind` | `boolean isOwner = session.getUserId().equals(r.getIdPengguna());` |

Method laporan yang belum dimigrasi boleh sementara memakai `ApiClient` (bisa dikompilasi, tetapi belum berfungsi dengan akun baru).

**Cara uji:** tutup lalu buka aplikasi (tetap login); logout kembali ke Login. Untuk menguji refresh, turunkan sementara masa berlaku JWT di Auth settings ke 5 menit, tunggu 6 menit, muat daftar.

---

## 17. Tambah laporan

**Tujuan:** `insert` menjadi `POST /rest/v1/laporan`.
**File:** `database/ReportRepository.java`. Activity tidak berubah. Perlu bab 23.

```java
public long insert(Report r) {
    String foto = null;
    try {
        foto = ensureUploaded(r.getFotoBarang()); // gagal upload = gagal simpan
        JSONObject body = toJson(r, foto);
        body.put("id_pengguna", r.getIdPengguna());
        JSONArray res = new JSONArray(SupabaseClient.send(
                "POST", "/rest/v1/laporan", body, "return=representation"));
        ImageUtils.deleteImageFile(r.getFotoBarang()); // salinan lokal
        return res.getJSONObject(0).getLong("id_laporan");
    } catch (Exception e) {
        if (foto != null && !foto.equals(r.getFotoBarang())) deletePhoto(foto);
        return -1;
    }
}

private JSONObject toJson(Report r, String foto) throws JSONException {
    return new JSONObject()
            .put("jenis_laporan", r.getJenisLaporan())
            .put("nama_barang", r.getNamaBarang())
            .put("lokasi_temu", r.getLokasiTemu())
            .put("no_hp_pelapor", r.getNoHpPelapor())
            .put("deskripsi_barang", r.getDeskripsiBarang())
            .put("tanggal_kejadian", r.getTanggalKejadian())
            .put("foto_barang", foto == null ? JSONObject.NULL : foto);
}
```

**Cara uji:** tambah laporan dengan dan tanpa foto, lalu cek tabel `laporan`.

## 18. Edit, hapus, ubah status

**Tujuan:** memakai `PATCH` dan `DELETE` dengan filter `id_laporan`.

Penting: jika RLS menolak, Data API bisa membalas sukses dengan array kosong. Karena itu pakai `return=representation` dan periksa panjang array.

```java
public boolean update(Report r, String userId) {
    String foto = null;
    try {
        Report lama = getById(r.getId());
        if (lama == null || !userId.equals(lama.getIdPengguna())) return false;
        foto = ensureUploaded(r.getFotoBarang());
        JSONArray res = new JSONArray(SupabaseClient.send("PATCH",
                "/rest/v1/laporan?id_laporan=eq." + r.getId(),
                toJson(r, foto), "return=representation"));
        if (res.length() == 0) {
            if (foto != null && !foto.equals(lama.getFotoBarang())) deletePhoto(foto);
            return false;
        }
        if (lama.getFotoBarang() != null && !lama.getFotoBarang().equals(foto))
            deletePhoto(lama.getFotoBarang());
        return true;
    } catch (Exception e) {
        return false;
    }
}

public boolean updateStatus(int reportId, String userId, String status) {
    try {
        JSONObject body = new JSONObject().put("status_laporan", status);
        return new JSONArray(SupabaseClient.send("PATCH",
                "/rest/v1/laporan?id_laporan=eq." + reportId,
                body, "return=representation")).length() == 1;
    } catch (Exception e) {
        return false;
    }
}

public boolean delete(int reportId, String userId) {
    try {
        JSONArray res = new JSONArray(SupabaseClient.send("DELETE",
                "/rest/v1/laporan?id_laporan=eq." + reportId, null, "return=representation"));
        if (res.length() == 0) return false;
        JSONObject o = res.getJSONObject(0);
        if (!o.isNull("foto_barang")) deletePhoto(o.getString("foto_barang"));
        return true;
    } catch (Exception e) {
        return false;
    }
}
```

`userId` pada `updateStatus` dan `delete` dipertahankan agar pemanggil tidak berubah; pemeriksaan sebenarnya dilakukan RLS.

**Cara uji:** pemilik bisa edit, ganti foto, ubah status, hapus. Objek foto lama hilang dari bucket. Akun lain tidak melihat tombol, dan request manual dengan tokennya tidak mengubah apa pun.

## 19. Daftar laporan (Beranda)

**Tujuan:** `getAll` memanggil fungsi `cari_laporan`. **File:** `ReportRepository`. `HomeFragment` dan `ReportAdapter` tidak berubah.

```java
public List<Report> getAll(String jenisFilter) {
    return search("", jenisFilter);
}

private List<Report> parse(String json) throws JSONException {
    JSONArray arr = new JSONArray(json);
    List<Report> out = new ArrayList<>();
    for (int i = 0; i < arr.length(); i++) out.add(map(arr.getJSONObject(i)));
    return out;
}

// optString() mengubah JSON null menjadi teks "null", jadi cek isNull dulu
private static String str(JSONObject o, String key) {
    return o.isNull(key) ? null : o.optString(key);
}
```

Di `map()`, ganti semua `o.optString("...", null)` dengan `str(o, "...")`.

**Cara uji:** tab Semua, Hilang, Ditemukan menampilkan data terbaru dulu. Laporan tanpa foto memakai ikon bawaan.

Data API membatasi jumlah baris per respons (bawaan 1000). Jika data membesar, tambahkan paging.

## 20. Detail laporan

```java
public Report getById(int id) {
    try {
        List<Report> list = parse(SupabaseClient.send("GET",
                "/rest/v1/laporan?select=*&id_laporan=eq." + id, null, null));
        return list.isEmpty() ? null : list.get(0);
    } catch (Exception e) {
        return null;
    }
}
```

**File:** `ReportRepository`. **SQL:** tidak ada tambahan.
**Cara uji:** semua isian tampil, tombol Telepon/WhatsApp tetap berfungsi, tombol pemilik hanya muncul untuk pemilik.

## 21. Pencarian dan filter

```java
public List<Report> search(String keyword, String jenisFilter) {
    try {
        JSONObject body = new JSONObject()
                .put("p_jenis", jenisFilter == null || jenisFilter.isEmpty()
                        ? "SEMUA" : jenisFilter)
                .put("p_keyword", keyword == null ? "" : keyword.trim());
        return parse(SupabaseClient.send("POST", "/rest/v1/rpc/cari_laporan", body, null));
    } catch (IOException e) {
        SupabaseClient.showError(e);
        return new ArrayList<>();
    } catch (JSONException e) {
        return new ArrayList<>();
    }
}
```

`showError` ada di bab 24. **File:** `ReportRepository`; `SearchActivity` tidak berubah.
**Cara uji:** cari berdasarkan nama, lokasi, deskripsi; gabungkan dengan chip; coba karakter `%`, `'`, koma, dan kurung.

## 22. Laporan Saya

```java
public List<Report> getByUser(String userId) {
    try {
        return parse(SupabaseClient.send("GET",
                "/rest/v1/laporan?select=*&id_pengguna=eq." + userId
                        + "&order=tanggal_laporan.desc", null, null));
    } catch (IOException e) {
        SupabaseClient.showError(e);
        return new ArrayList<>();
    } catch (JSONException e) {
        return new ArrayList<>();
    }
}
```

**File:** `ReportRepository`, `MyReportsFragment` (tipe `String`).
**Cara uji:** akun A dan B masing-masing hanya melihat laporannya sendiri.

## 23. Upload dan tampilan foto

**Tujuan:** `ImageUtils.copyToPrivateStorage` (kompres JPEG) tetap dipakai. Yang berubah hanya pengiriman dan pengambilan.

Nilai `foto_barang`:
- diawali `/`: file lokal yang belum diupload;
- selain itu (bukan `http`): path objek di bucket.

Tambahkan di `ReportRepository`:

```java
private static final String BUCKET = "foto-barang";

private String ensureUploaded(String foto) throws IOException {
    if (foto == null || foto.isEmpty()) return null;
    if (!foto.startsWith("/")) return foto; // sudah di bucket
    File f = new File(foto);
    String path = new SessionManager(context).getUserId() + "/" + UUID.randomUUID() + ".jpg";
    byte[] data = new byte[(int) f.length()];
    try (DataInputStream in = new DataInputStream(new FileInputStream(f))) {
        in.readFully(data);
    }
    SupabaseClient.upload("/storage/v1/object/" + BUCKET + "/" + path, data, "image/jpeg");
    return path;
}

private void deletePhoto(String path) {
    try {
        SupabaseClient.send("DELETE", "/storage/v1/object/" + BUCKET + "/" + path, null, null);
    } catch (IOException ignored) {} // sisa file bisa dibersihkan lewat Dashboard
}
```

Simpan context di constructor: `private final Context context;` lalu `this.context = context.getApplicationContext();`.

Di `utils/ImageUtils.loadBitmap`, ganti seluruh blok `if (ApiClient.isRemote(path)) {...}` dengan:

```java
if (!path.startsWith("/")) {
    try {
        byte[] data = SupabaseClient.download(
                "/storage/v1/object/authenticated/foto-barang/" + path);
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, o);
        int s = 1;
        while (Math.max(o.outWidth, o.outHeight) / (s * 2) >= maxDim) s *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = s;
        return BitmapFactory.decodeByteArray(data, 0, data.length, o);
    } catch (IOException e) {
        return null;
    }
}
```

Di `deleteImageFile`, ganti kondisinya menjadi `if (path == null || !path.startsWith("/")) return;`.

Daftar mengunduh ulang foto setiap kali dimuat. Jika lambat, tambahkan `LruCache` dengan key `path + maxDim`.

**Cara uji:** foto dari kamera dan galeri muncul di HP lain yang login. Mengakses URL foto tanpa token harus gagal.

## 24. Error dan kondisi offline

**Tujuan:** pengguna bisa membedakan "kosong" dengan "gagal". Tidak ada mode offline; laporan butuh internet.

Tambahkan di `SupabaseClient`:

```java
public static void showError(IOException e) {
    String pesan = e instanceof SupabaseException
            ? "Server menolak permintaan (" + ((SupabaseException) e).status + ")"
            : "Tidak dapat terhubung ke server";
    new Handler(Looper.getMainLooper()).post(() ->
            Toast.makeText(app, pesan, Toast.LENGTH_SHORT).show());
}
```

| Kondisi | Penanganan |
|---|---|
| Tanpa internet/timeout | Toast koneksi; isian form tetap ada |
| 401 | Refresh sekali; jika refresh ditolak, kembali ke Login |
| 403 / kode `42501` | Cek `GRANT` dan policy |
| 409 / `23505` | Data ganda |
| 429 | Terlalu banyak percobaan; tunggu |
| 5xx | Coba lagi nanti; jangan hapus sesi |

Jangan mencatat password atau token ke Logcat. Jangan otomatis mengulang `POST` laporan karena bisa membuat data ganda.

Risiko crash yang sudah ada di kode: `HomeFragment` dan `MyReportsFragment` memanggil `requireContext()`/`requireActivity()` dari thread latar. Dengan jaringan internet yang lebih lambat, ambil `Context` sebelum `executor.execute` dan cek `isAdded()` di dalam callback UI.

## 25. Pengujian

Siapkan akun A, akun B, dan sebaiknya dua HP. Kolom "Hasil" diisi saat diuji.

| ID | Skenario | Diharapkan | Hasil |
|---|---|---|---|
| T01 | Daftar A dan B | Muncul di Auth dan `pengguna` | Belum diuji |
| T02 | Daftar NIM ganda | Ditolak | Belum diuji |
| T03 | Login benar/salah/offline | Tiga perilaku berbeda | Belum diuji |
| T04 | Buka ulang setelah > 1 jam | Tetap login | Belum diuji |
| T05 | Logout | Kembali ke Login | Belum diuji |
| T06 | Tambah laporan kamera/galeri/tanpa foto | Tersimpan | Belum diuji |
| T07 | Upload gagal (offline) | Laporan tidak tersimpan, form utuh | Belum diuji |
| T08 | B melihat laporan A | Data dan foto tampil | Belum diuji |
| T09 | Tab dan pencarian | Hasil sesuai, terurut | Belum diuji |
| T10 | A edit dan ganti foto | Berubah, foto lama terhapus | Belum diuji |
| T11 | Ubah status Hilang/Ditemukan | Sesuai jenis | Belum diuji |
| T12 | A hapus laporan | Baris dan foto hilang | Belum diuji |
| T13 | B `PATCH`/`DELETE` laporan A dengan tokennya | Array kosong, data utuh | Belum diuji |
| T14 | Request tanpa token ke `/rest/v1/laporan` | Ditolak | Belum diuji |
| T15 | Upload ke folder orang lain | Ditolak | Belum diuji |
| T16 | Android 7 (API 24) | `PATCH`, HTTPS, Keystore berjalan | Belum diuji |

## 26. Checklist

- [ ] Poin "perlu dikonfirmasi" sudah dicek
- [ ] Backup MySQL dan folder `uploads/`
- [ ] `schema.sql` (bab 8, 12, 13) dijalankan
- [ ] Security Advisor di Dashboard diperiksa
- [ ] Confirm email mati, domain alias diganti
- [ ] `local.properties` terisi dan tidak ikut commit
- [ ] `LostFoundApp`, `SupabaseClient`, `SupabaseException`, `TokenStore` dibuat
- [ ] Tipe ID diganti
- [ ] Semua method repository dimigrasi
- [ ] Aturan backup diperbarui
- [ ] T01–T16 lulus
- [ ] Kode PHP dihapus (bab 28)
- [ ] `dokumentasi.md`, `tutroial.md`, PRD diperbarui

## 27. Risiko, keterbatasan, solusi

| Risiko | Solusi |
|---|---|
| Orang mendaftar memakai NIM milik orang lain | Lihat verifikasi identitas di bawah |
| Lupa password | Admin mereset lewat proses terverifikasi (Admin API di server, bukan di aplikasi) |
| Nomor HP pelapor terlihat semua pengguna login | Memang dibutuhkan fitur kontak; tulis di catatan privasi |
| Pendaftaran massal oleh pihak luar | Rate limit, CAPTCHA, atau daftar putih NIM |
| Rate limit saat banyak orang memakai satu IP WiFi kampus | Uji sebelum demo, cek pengaturan Rate Limits |
| Foto masih ter-cache setelah logout | Masa token pendek; jika perlu, signed URL |
| Batas kuota atau project dijeda pada paket gratis | Cek ketentuan paket, buka project sebelum demo |
| File foto yatim jika koneksi putus | Bersihkan berkala |

**Verifikasi identitas untuk pemakaian nyata** (dari yang paling kuat):

1. SSO resmi kampus (SAML/OIDC), jika tersedia.
2. Verifikasi email resmi kampus saat pendaftaran (butuh SMTP dan Confirm email aktif).
3. Daftar NIM/NIP resmi ditambah kode aktivasi yang dibagikan petugas, diperiksa di server (Auth Hook atau Edge Function).
4. Persetujuan manual admin sebelum akun bisa membuat laporan.

Daftar putih NIM saja belum cukup karena NIM orang lain mudah diketahui.

## 28. Menghapus PHP, MySQL, XAMPP

Lakukan hanya setelah bab 25 lulus.

**Data lama (opsional):**
1. Ekspor `pengguna` dan `laporan` ke CSV serta salin folder `uploads/`.
2. Pengguna mendaftar ulang di Supabase, lalu buat pemetaan `id_pengguna` lama ke UUID baru lewat `id_kampus`.
3. Upload foto ke `<uuid>/<nama>.jpg`.
4. Impor laporan lewat SQL Editor atau script di komputer admin (boleh memakai secret key di sana, jangan di APK). `id_laporan` dibuat baru, `tanggal_laporan` lama diisi eksplisit.
5. Cocokkan jumlah baris dan foto.

**Kode:**
1. Hapus `utils/ApiClient.java` beserta semua import-nya.
2. Hapus `database/DatabaseHelper.java` dan `utils/PasswordUtils.java`.
3. Hapus `passwordHash` dan `salt` dari `User`, sesuaikan constructor.
4. Hapus `android:usesCleartextTraffic="true"` dari manifest.
5. Cari sisa referensi: `lostfound_api`, `192.168.`, `.php`.
6. Bangun ulang dan ulangi T01–T16.

**Server:** simpan backup, matikan Apache dan MySQL, baru hapus folder `lostfound_api` dan database `lostfound_db`.

---

## Referensi resmi

- API keys: https://supabase.com/docs/guides/getting-started/api-keys
- Password Auth: https://supabase.com/docs/guides/auth/passwords
- Sesi: https://supabase.com/docs/guides/auth/sessions
- Kode error Auth: https://supabase.com/docs/guides/auth/debugging/error-codes
- REST/Data API: https://supabase.com/docs/guides/api
- Database: https://supabase.com/docs/guides/database/overview
- Row Level Security: https://supabase.com/docs/guides/database/postgres/row-level-security
- Perubahan grant Data API: https://supabase.com/changelog/45329-breaking-change-tables-not-exposed-to-data-and-graphql-api-automatically
- Upload Storage: https://supabase.com/docs/guides/storage/uploads
- Akses Storage: https://supabase.com/docs/guides/storage/access-control
- Mengambil file privat: https://supabase.com/docs/guides/storage/serving/downloads
