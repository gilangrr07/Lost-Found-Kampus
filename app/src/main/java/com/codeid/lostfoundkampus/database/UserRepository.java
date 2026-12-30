package com.codeid.lostfoundkampus.database;

import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import java.util.Locale;

import com.codeid.lostfoundkampus.BuildConfig;
import com.codeid.lostfoundkampus.R;
import com.codeid.lostfoundkampus.activities.LoginActivity;
import com.codeid.lostfoundkampus.models.User;
import com.codeid.lostfoundkampus.utils.SupabaseClient;
import com.codeid.lostfoundkampus.utils.SupabaseException;

import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONArray;

import java.io.IOException;

public class UserRepository {

    private static final String DOMAIN = "mhs.domain-anda.id"; // ganti sesuai project

    private static String alias(String idKampus) {
        return idKampus.trim().toLowerCase(Locale.ROOT) + "@" + DOMAIN;
    }

    public UserRepository(Context context) {
    }

    public static class RegisterResult {
        public final boolean success;
        public final String message;
        public RegisterResult(boolean success, String message) { this.success = success; this.message = message; }
    }

    /** null = ID/password salah. IOException = masalah jaringan/server. */
    public User login(String idKampus, String password) throws IOException {
        if (idKampus.trim().isEmpty()) return null;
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

    public User getById(int id) {
        // Tidak dipakai; data user disimpan di SessionManager
        return null;
    }
}