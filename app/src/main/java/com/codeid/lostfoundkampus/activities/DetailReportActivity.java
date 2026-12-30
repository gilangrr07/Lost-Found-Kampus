package com.codeid.lostfoundkampus.activities;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.codeid.lostfoundkampus.R;
import com.codeid.lostfoundkampus.database.ReportRepository;
import com.codeid.lostfoundkampus.models.Report;
import com.codeid.lostfoundkampus.utils.ContactUtils;
import com.codeid.lostfoundkampus.utils.DateUtils;
import com.codeid.lostfoundkampus.utils.ImageUtils;
import com.codeid.lostfoundkampus.utils.SessionManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DetailReportActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "report_id";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private ReportRepository repo;
    private SessionManager session;
    private Report report;
    private int reportId;

    private ImageView ivFoto;
    private TextView tvJenis, tvStatus, tvNama, tvLokasi, tvTanggal, tvNoHp, tvDeskripsi;
    private View layoutOwnerActions;
    private MaterialButton btnHubungi, btnEdit, btnStatus, btnHapus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail_report);
        repo = new ReportRepository(this);
        session = new SessionManager(this);
        reportId = getIntent().getIntExtra(EXTRA_ID, -1);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        ivFoto = findViewById(R.id.ivFoto);
        tvJenis = findViewById(R.id.tvJenis);
        tvStatus = findViewById(R.id.tvStatus);
        tvNama = findViewById(R.id.tvNama);
        tvLokasi = findViewById(R.id.tvLokasi);
        tvTanggal = findViewById(R.id.tvTanggal);
        tvNoHp = findViewById(R.id.tvNoHp);
        tvDeskripsi = findViewById(R.id.tvDeskripsi);
        layoutOwnerActions = findViewById(R.id.layoutOwnerActions);
        btnHubungi = findViewById(R.id.btnHubungi);
        btnEdit = findViewById(R.id.btnEdit);
        btnStatus = findViewById(R.id.btnStatus);
        btnHapus = findViewById(R.id.btnHapus);

        btnHubungi.setOnClickListener(v -> showContactDialog());
        btnEdit.setOnClickListener(v -> {
            Intent i = new Intent(this, AddEditReportActivity.class);
            i.putExtra(AddEditReportActivity.EXTRA_ID, reportId);
            startActivity(i);
        });
        btnStatus.setOnClickListener(v -> changeStatus());
        btnHapus.setOnClickListener(v -> confirmDelete());
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        executor.execute(() -> {
            Report r = repo.getById(reportId);
            runOnUiThread(() -> {
                if (r == null) { Toast.makeText(this, "Laporan tidak ditemukan", Toast.LENGTH_SHORT).show(); finish(); return; }
                report = r;
                bind(r);
            });
        });
    }

    private void bind(Report r) {
        tvNama.setText(r.getNamaBarang());
        tvLokasi.setText("Lokasi: " + r.getLokasiTemu());
        tvTanggal.setText("Tanggal kejadian: " + DateUtils.formatDisplay(r.getTanggalKejadian()));
        tvNoHp.setText("Kontak pelapor: " + r.getNoHpPelapor());
        tvDeskripsi.setText(ValidationUtilsSafe(r.getDeskripsiBarang()));

        boolean isHilang = Report.JENIS_HILANG.equals(r.getJenisLaporan());
        tvJenis.setText(isHilang ? "Hilang" : "Ditemukan");
        tvJenis.setTextColor(Color.parseColor(isHilang ? "#B91C1C" : "#15803D"));
        tvJenis.getBackground().setTint(Color.parseColor(isHilang ? "#FEE2E2" : "#DCFCE7"));

        String status = r.getStatusLaporan() == null ? Report.STATUS_AKTIF : r.getStatusLaporan();
        String label; String bg; String fg;
        if (Report.STATUS_DIKEMBALIKAN.equals(status)) { label = "Dikembalikan"; bg = "#DBEAFE"; fg = "#1D4ED8"; }
        else if (Report.STATUS_DITEMUKAN.equals(status)) { label = "Ditemukan"; bg = "#DCFCE7"; fg = "#15803D"; }
        else { label = "Aktif"; bg = "#F1F5F9"; fg = "#475569"; }
        tvStatus.setText(label);
        tvStatus.setTextColor(Color.parseColor(fg));
        tvStatus.getBackground().setTint(Color.parseColor(bg));

        boolean isOwner = r.getIdPengguna().equals(session.getUserId());
        layoutOwnerActions.setVisibility(isOwner ? View.VISIBLE : View.GONE);
        btnHapus.setVisibility(isOwner ? View.VISIBLE : View.GONE);

        // status button label
        if (Report.JENIS_HILANG.equals(r.getJenisLaporan()) && !Report.STATUS_DITEMUKAN.equals(status)) {
            btnStatus.setText("Tandai Ditemukan");
            btnStatus.setVisibility(isOwner ? View.VISIBLE : View.GONE);
        } else if (Report.JENIS_DITEMUKAN.equals(r.getJenisLaporan()) && !Report.STATUS_DIKEMBALIKAN.equals(status)) {
            btnStatus.setText("Tandai Dikembalikan");
            btnStatus.setVisibility(isOwner ? View.VISIBLE : View.GONE);
        } else {
            btnStatus.setVisibility(View.GONE);
        }

        String path = r.getFotoBarang();
        if (path != null && !path.isEmpty()) {
            executor.execute(() -> {
                Bitmap bmp = ImageUtils.loadBitmap(path, 1000);
                runOnUiThread(() -> { if (bmp != null) ivFoto.setImageBitmap(bmp); else ivFoto.setImageResource(android.R.drawable.ic_menu_report_image); });
            });
        } else {
            ivFoto.setImageResource(android.R.drawable.ic_menu_gallery);
        }
    }

    private String ValidationUtilsSafe(String s) {
        return (s == null || s.trim().isEmpty()) ? "-" : s.trim();
    }

    private void showContactDialog() {
        if (report == null) return;
        String[] options = {"Telepon", "WhatsApp"};
        new AlertDialog.Builder(this)
                .setTitle("Hubungi Pelapor")
                .setItems(options, (d, which) -> {
                    if (which == 0) ContactUtils.dialPhone(this, report.getNoHpPelapor());
                    else ContactUtils.openWhatsApp(this, report.getNoHpPelapor());
                }).show();
    }

    private void changeStatus() {
        if (report == null) return;
        String newStatus;
        if (Report.JENIS_HILANG.equals(report.getJenisLaporan())) newStatus = Report.STATUS_DITEMUKAN;
        else newStatus = Report.STATUS_DIKEMBALIKAN;

        executor.execute(() -> {
            boolean ok = repo.updateStatus(reportId, session.getUserId(), newStatus);
            runOnUiThread(() -> {
                if (ok) { Toast.makeText(this, "Status diperbarui", Toast.LENGTH_SHORT).show(); load(); }
                else Toast.makeText(this, "Gagal memperbarui status", Toast.LENGTH_SHORT).show();
            });
        });
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Hapus Laporan")
                .setMessage("Yakin ingin menghapus laporan ini?")
                .setPositiveButton("Hapus", (d, w) -> doDelete())
                .setNegativeButton("Batal", null)
                .show();
    }

    private void doDelete() {
        final String photo = report != null ? report.getFotoBarang() : null;
        executor.execute(() -> {
            boolean ok = repo.delete(reportId, session.getUserId());
            if (ok) ImageUtils.deleteImageFile(photo);
            runOnUiThread(() -> {
                if (ok) { Toast.makeText(this, "Laporan dihapus", Toast.LENGTH_SHORT).show(); finish(); }
                else Toast.makeText(this, "Gagal menghapus laporan", Toast.LENGTH_SHORT).show();
            });
        });
    }

    @Override
    protected void onDestroy() { super.onDestroy(); executor.shutdown(); }
}
