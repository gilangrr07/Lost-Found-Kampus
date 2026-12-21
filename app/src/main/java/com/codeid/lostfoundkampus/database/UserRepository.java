package com.codeid.lostfoundkampus.database;

import android.content.Context;

import com.codeid.lostfoundkampus.models.User;
import com.codeid.lostfoundkampus.utils.ApiClient;

import org.json.JSONObject;

public class UserRepository {

    public UserRepository(Context context) {
        // context tidak dipakai (data via API), disimpan agar kompatibel
    }

    public static class RegisterResult {
        public final boolean success;
        public final String message;
        public RegisterResult(boolean success, String message) { this.success = success; this.message = message; }
    }

    public RegisterResult register(String idKampus, String nama, String noHp, String password) {
        try {
            JSONObject body = new JSONObject();
            body.put("id_kampus", idKampus.trim());
            body.put("nama_lengkap", nama.trim());
            body.put("no_hp", noHp.trim());
            body.put("password", password);
            JSONObject res = ApiClient.postJson("register.php", body);
            return new RegisterResult(res.optBoolean("success", false), res.optString("message", "Registrasi gagal"));
        } catch (Exception e) {
            return new RegisterResult(false, "Tidak dapat terhubung ke server");
        }
    }

    public User login(String idKampus, String password) {
        try {
            JSONObject body = new JSONObject();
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
        } catch (Exception e) {
            return null;
        }
    }

    public User getById(int id) {
        // Tidak dipakai; data user disimpan di SessionManager
        return null;
    }
}
