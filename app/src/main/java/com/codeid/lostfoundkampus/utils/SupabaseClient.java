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
            c.setRequestMethod(method);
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

    /** synchronized: refresh token hanya boleh dipakai bergantial. */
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