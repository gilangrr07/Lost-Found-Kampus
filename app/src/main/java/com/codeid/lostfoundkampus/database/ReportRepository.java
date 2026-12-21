package com.codeid.lostfoundkampus.database;

import android.content.Context;

import com.codeid.lostfoundkampus.models.Report;
import com.codeid.lostfoundkampus.utils.ApiClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReportRepository {

    public ReportRepository(Context context) {
        // context tidak dipakai (data via API), disimpan agar kompatibel
    }

    public long insert(Report r) {
        try {
            String foto = ensureUploaded(r.getFotoBarang());
            JSONObject body = toJson(r);
            body.put("foto_barang", foto);
            JSONObject res = ApiClient.postJson("laporan_add.php", body);
            if (res.optBoolean("success", false)) return res.optLong("id_laporan", 1);
        } catch (Exception ignored) {}
        return -1;
    }

    public boolean update(Report r, int userId) {
        try {
            String foto = ensureUploaded(r.getFotoBarang());
            JSONObject body = toJson(r);
            body.put("id_laporan", r.getId());
            body.put("id_pengguna", userId);
            body.put("foto_barang", foto);
            JSONObject res = ApiClient.postJson("laporan_update.php", body);
            return res.optBoolean("success", false);
        } catch (Exception e) {
            return false;
        }
    }

    public boolean delete(int reportId, int userId) {
        try {
            JSONObject body = new JSONObject();
            body.put("id_laporan", reportId);
            body.put("id_pengguna", userId);
            JSONObject res = ApiClient.postJson("laporan_delete.php", body);
            return res.optBoolean("success", false);
        } catch (Exception e) {
            return false;
        }
    }

    public boolean updateStatus(int reportId, int userId, String status) {
        try {
            JSONObject body = new JSONObject();
            body.put("id_laporan", reportId);
            body.put("id_pengguna", userId);
            body.put("status_laporan", status);
            JSONObject res = ApiClient.postJson("laporan_update_status.php", body);
            return res.optBoolean("success", false);
        } catch (Exception e) {
            return false;
        }
    }

    public Report getById(int id) {
        try {
            JSONObject res = ApiClient.get("laporan_detail.php?id=" + id);
            if (res.optBoolean("success", false)) return map(res.getJSONObject("data"));
        } catch (Exception ignored) {}
        return null;
    }

    public List<Report> getAll(String jenisFilter) {
        String jenis = (jenisFilter == null || jenisFilter.isEmpty()) ? "SEMUA" : jenisFilter;
        return list("laporan_list.php?jenis=" + ApiClient.enc(jenis));
    }

    public List<Report> getByUser(int userId) {
        return list("laporan_list.php?id_pengguna=" + userId);
    }

    public List<Report> search(String keyword, String jenisFilter) {
        String jenis = (jenisFilter == null || jenisFilter.isEmpty()) ? "SEMUA" : jenisFilter;
        String q = keyword == null ? "" : keyword.trim();
        return list("laporan_list.php?jenis=" + ApiClient.enc(jenis) + "&q=" + ApiClient.enc(q));
    }

    private List<Report> list(String endpoint) {
        List<Report> out = new ArrayList<>();
        try {
            JSONObject res = ApiClient.get(endpoint);
            if (!res.optBoolean("success", false)) return out;
            JSONArray arr = res.optJSONArray("data");
            if (arr == null) return out;
            for (int i = 0; i < arr.length(); i++) out.add(map(arr.getJSONObject(i)));
        } catch (Exception ignored) {}
        return out;
    }

    private JSONObject toJson(Report r) throws Exception {
        JSONObject o = new JSONObject();
        o.put("jenis_laporan", r.getJenisLaporan());
        o.put("nama_barang", r.getNamaBarang());
        o.put("lokasi_temu", r.getLokasiTemu());
        o.put("no_hp_pelapor", r.getNoHpPelapor());
        o.put("deskripsi_barang", r.getDeskripsiBarang());
        o.put("tanggal_kejadian", r.getTanggalKejadian());
        o.put("tanggal_laporan", r.getTanggalLaporan());
        o.put("status_laporan", r.getStatusLaporan());
        o.put("foto_barang", r.getFotoBarang());
        o.put("id_pengguna", r.getIdPengguna());
        return o;
    }

    private Report map(JSONObject o) {
        Report r = new Report();
        r.setId(o.optInt("id_laporan"));
        r.setJenisLaporan(o.optString("jenis_laporan", null));
        r.setNamaBarang(o.optString("nama_barang", null));
        r.setLokasiTemu(o.optString("lokasi_temu", null));
        r.setNoHpPelapor(o.optString("no_hp_pelapor", null));
        r.setDeskripsiBarang(o.optString("deskripsi_barang", null));
        r.setTanggalKejadian(o.optString("tanggal_kejadian", null));
        r.setTanggalLaporan(o.optLong("tanggal_laporan", 0));
        r.setStatusLaporan(o.optString("status_laporan", null));
        r.setFotoBarang(o.optString("foto_barang", null));
        r.setIdPengguna(o.optInt("id_pengguna"));
        return r;
    }

    private String ensureUploaded(String foto) {
        if (foto == null || foto.isEmpty()) return foto;
        if (ApiClient.isRemote(foto)) return foto;
        File f = new File(foto);
        if (!f.exists()) return foto;
        try {
            Map<String, String> fields = new HashMap<>();
            JSONObject res = ApiClient.postMultipart("upload_foto.php", fields, "foto", f);
            if (res.optBoolean("success", false)) {
                String url = res.optString("url", null);
                if (url != null && !url.isEmpty()) return url;
            }
        } catch (Exception ignored) {}
        return foto; // fallback: kirim path lokal (tidak bisa dibuka antar perangkat)
    }
}
