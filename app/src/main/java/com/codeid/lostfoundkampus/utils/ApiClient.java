package com.codeid.lostfoundkampus.utils;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Map;

public class ApiClient {
    // Emulator: 10.0.2.2, HP fisik (satu WiFi): ganti ke IP PC, mis. http://192.168.1.5/lostfound_api/
    public static final String BASE_URL = "http://192.168.1.26/lostfound_api/";

    public static JSONObject postJson(String endpoint, JSONObject body) throws IOException, JSONException {
        HttpURLConnection conn = (HttpURLConnection) new URL(BASE_URL + endpoint).openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(15000);
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        conn.setRequestProperty("Accept", "application/json");
        conn.setDoOutput(true);
        try (OutputStream os = conn.getOutputStream();
             BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(os, "UTF-8"))) {
            writer.write(body.toString());
        }
        return readResponse(conn);
    }

    public static JSONObject get(String endpointWithQuery) throws IOException, JSONException {
        HttpURLConnection conn = (HttpURLConnection) new URL(BASE_URL + endpointWithQuery).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(15000);
        conn.setRequestProperty("Accept", "application/json");
        return readResponse(conn);
    }

    public static JSONObject postMultipart(String endpoint, Map<String, String> fields, String fileField, File file) throws IOException, JSONException {
        String boundary = "----LostFound" + System.currentTimeMillis();
        HttpURLConnection conn = (HttpURLConnection) new URL(BASE_URL + endpoint).openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(20000);
        conn.setReadTimeout(30000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
        conn.setRequestProperty("Accept", "application/json");

        try (DataOutputStream dos = new DataOutputStream(conn.getOutputStream())) {
            if (fields != null) {
                for (Map.Entry<String, String> e : fields.entrySet()) {
                    dos.writeBytes("--" + boundary + "\r\n");
                    dos.writeBytes("Content-Disposition: form-data; name=\"" + e.getKey() + "\"\r\n\r\n");
                    dos.write(e.getValue().getBytes("UTF-8"));
                    dos.writeBytes("\r\n");
                }
            }
            if (file != null && file.exists()) {
                String mime = guessMime(file.getName());
                dos.writeBytes("--" + boundary + "\r\n");
                dos.writeBytes("Content-Disposition: form-data; name=\"" + fileField + "\"; filename=\"" + file.getName() + "\"\r\n");
                dos.writeBytes("Content-Type: " + mime + "\r\n\r\n");
                try (FileInputStream fis = new FileInputStream(file)) {
                    byte[] buf = new byte[8192];
                    int len;
                    while ((len = fis.read(buf)) != -1) dos.write(buf, 0, len);
                }
                dos.writeBytes("\r\n");
            }
            dos.writeBytes("--" + boundary + "--\r\n");
        }
        return readResponse(conn);
    }

    private static JSONObject readResponse(HttpURLConnection conn) throws IOException, JSONException {
        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        StringBuilder sb = new StringBuilder();
        if (is != null) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
            }
        }
        conn.disconnect();
        String body = sb.toString().trim();
        if (body.isEmpty()) body = "{\"success\":false,\"message\":\"Respons kosong dari server\"}";
        return new JSONObject(body);
    }

    public static String enc(String v) {
        try { return URLEncoder.encode(v == null ? "" : v, "UTF-8"); }
        catch (Exception e) { return ""; }
    }

    public static Bitmap downloadBitmap(String urlStr) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            conn.connect();
            try (InputStream is = conn.getInputStream()) {
                return BitmapFactory.decodeStream(is);
            }
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String guessMime(String name) {
        String n = name.toLowerCase();
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".webp")) return "image/webp";
        return "image/jpeg";
    }

    public static boolean isRemote(String path) {
        return path != null && (path.startsWith("http://") || path.startsWith("https://"));
    }
}
