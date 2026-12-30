package com.codeid.lostfoundkampus.database;

import android.content.Context;
import android.util.Log;

import com.codeid.lostfoundkampus.R;
import com.codeid.lostfoundkampus.models.Report;
import com.codeid.lostfoundkampus.utils.ImageUtils;
import com.codeid.lostfoundkampus.utils.SupabaseClient;
import com.codeid.lostfoundkampus.utils.SupabaseException;
import com.codeid.lostfoundkampus.utils.SessionManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ReportRepository {

    private static final String BUCKET = "foto-barang";
    private final Context context;
    private final SessionManager session;

    public ReportRepository(Context context) {
        this.context = context.getApplicationContext();
        this.session = new SessionManager(context);
    }

    public long insert(Report r) {
        String foto = null;
        try {
            foto = ensureUploaded(r.getFotoBarang()); // gagal upload = gagal simpan
            JSONObject body = toJson(r, foto);
            body.put("id_pengguna", r.getIdPengguna());
            JSONArray res = new JSONArray(SupabaseClient.send(
                    "POST", "/rest/v1/laporan", body, "return=representation"));
            ImageUtils.deleteImageFile(r.getFotoBarang()); // salinan lokal
            if (res.length() > 0) return res.getJSONObject(0).getLong("id_laporan");
        } catch (Exception e) {
            if (foto != null && !foto.equals(r.getFotoBarang())) deletePhoto(foto);
            Log.e("ReportRepository", "Insert gagal", e);
            return -1;
        }
        return -1;
    }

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

    public boolean updateStatus(int reportId, String userId, String status) {
        try {
            JSONObject body = new JSONObject().put("status_laporan", status);
            JSONArray res = new JSONArray(SupabaseClient.send("PATCH",
                    "/rest/v1/laporan?id_laporan=eq." + reportId,
                    body, "return=representation"));
            return res.length() == 1;
        } catch (Exception e) {
            return false;
        }
    }

    public Report getById(int id) {
        try {
            List<Report> list = parse(SupabaseClient.send("GET",
                    "/rest/v1/laporan?select=*&id_laporan=eq." + id, null, null));
            return list.isEmpty() ? null : list.get(0);
        } catch (Exception e) {
            return null;
        }
    }

    public List<Report> getAll(String jenisFilter) {
        return search("", jenisFilter);
    }

    private List<Report> parse(String json) {
        try {
            JSONArray arr = new JSONArray(json);
            List<Report> out = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) out.add(map(arr.getJSONObject(i)));
            return out;
        } catch (JSONException e) {
            return new ArrayList<>();
        }
    }

    // optString() mengubah JSON null menjadi teks "null", jadi cek isNull dulu
    private static String str(JSONObject o, String key) {
        return o.isNull(key) ? null : o.optString(key);
    }

    public List<Report> getByUser(String userId) {
        try {
            return parse(SupabaseClient.send("GET",
                    "/rest/v1/laporan?select=*&id_pengguna=eq." + userId
                            + "&order=tanggal_laporan.desc", null, null));
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    public List<Report> search(String keyword, String jenisFilter) {
        try {
            JSONObject body = new JSONObject()
                    .put("p_jenis", jenisFilter == null || jenisFilter.isEmpty()
                            ? "SEMUA" : jenisFilter)
                    .put("p_keyword", keyword == null ? "" : keyword.trim());
            return parse(SupabaseClient.send("POST", "/rest/v1/rpc/cari_laporan", body, null));
        } catch (Exception e) {
            return new ArrayList<>();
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

    private Report map(JSONObject o) {
        Report r = new Report();
        r.setId(o.optInt("id_laporan"));
        r.setJenisLaporan(o.optString("jenis_laporan", null));
        r.setNamaBarang(str(o, "nama_barang"));
        r.setLokasiTemu(str(o, "lokasi_temu"));
        r.setNoHpPelapor(str(o, "no_hp_pelapor"));
        r.setDeskripsiBarang(str(o, "deskripsi_barang"));
        r.setTanggalKejadian(str(o, "tanggal_kejadian"));
        r.setTanggalLaporan(o.optLong("tanggal_laporan", 0));
        r.setStatusLaporan(str(o, "status_laporan"));
        r.setFotoBarang(str(o, "foto_barang"));
        r.setIdPengguna(str(o, "id_pengguna"));
        return r;
    }

    private String ensureUploaded(String foto) throws IOException {
        if (foto == null || foto.isEmpty()) return null;
        if (!foto.startsWith("/")) return foto; // sudah di bucket
        String userId = session.getUserId();
        File f = new File(foto);
        String path = userId + "/" + java.util.UUID.randomUUID() + ".jpg";
        byte[] data = new byte[(int) f.length()];
        try (java.io.DataInputStream in = new java.io.DataInputStream(new java.io.FileInputStream(f))) {
            in.readFully(data);
        }
        SupabaseClient.upload("/storage/v1/object/" + BUCKET + "/" + path, data, "image/jpeg");
        return path;
    }

    private void deletePhoto(String path) {
        try {
            SupabaseClient.send("DELETE", "/storage/v1/object/" + BUCKET + "/" + path, null, null);
        } catch (IOException ignored) {}
    }
}
