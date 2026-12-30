package com.codeid.lostfoundkampus.activities;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.codeid.lostfoundkampus.R;
import com.codeid.lostfoundkampus.database.ReportRepository;
import com.codeid.lostfoundkampus.models.Report;
import com.codeid.lostfoundkampus.utils.DateUtils;
import com.codeid.lostfoundkampus.utils.ImageUtils;
import com.codeid.lostfoundkampus.utils.SessionManager;
import com.codeid.lostfoundkampus.utils.ValidationUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.util.Calendar;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AddEditReportActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "report_id";

    private RadioGroup rgJenis; private RadioButton rbHilang, rbDitemukan;
    private TextInputEditText etNama, etLokasi, etNoHp, etDeskripsi, etTanggal;
    private ImageView ivPreview;
    private MaterialButton btnSimpan;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private SessionManager session;
    private ReportRepository repo;

    private int editId = -1;
    private Report existing;
    private Uri cameraUri;
    private String currentPhotoPath; // path tersimpan
    private String oldPhotoPath;

    private final ActivityResultLauncher<Uri> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), success -> {
                if (Boolean.TRUE.equals(success) && cameraUri != null) {
                    handlePickedUri(cameraUri);
                }
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> pickMedia = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) handlePickedUri(uri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_report);
        session = new SessionManager(this);
        repo = new ReportRepository(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        rgJenis = findViewById(R.id.rgJenis);
        rbHilang = findViewById(R.id.rbHilang);
        rbDitemukan = findViewById(R.id.rbDitemukan);
        etNama = findViewById(R.id.etNamaBarang);
        etLokasi = findViewById(R.id.etLokasi);
        etNoHp = findViewById(R.id.etNoHp);
        etDeskripsi = findViewById(R.id.etDeskripsi);
        etTanggal = findViewById(R.id.etTanggal);
        ivPreview = findViewById(R.id.ivPreview);
        btnSimpan = findViewById(R.id.btnSimpan);
        MaterialButton btnKamera = findViewById(R.id.btnKamera);
        MaterialButton btnGaleri = findViewById(R.id.btnGaleri);

        etNoHp.setText(session.getNoHp());
        etTanggal.setText(DateUtils.todayIso());
        etTanggal.setOnClickListener(v -> showDatePicker());

        btnKamera.setOnClickListener(v -> launchCamera());
        btnGaleri.setOnClickListener(v -> pickMedia.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build()));
        btnSimpan.setOnClickListener(v -> save());

        editId = getIntent().getIntExtra(EXTRA_ID, -1);
        if (editId != -1) {
            toolbar.setTitle(R.string.edit_laporan);
            btnSimpan.setText(R.string.simpan_perubahan);
            loadExisting();
        } else {
            rbHilang.setChecked(true);
        }
    }

    private void loadExisting() {
        executor.execute(() -> {
            Report r = repo.getById(editId);
            runOnUiThread(() -> {
                if (r == null) { Toast.makeText(this, "Laporan tidak ditemukan", Toast.LENGTH_SHORT).show(); finish(); return; }
                if (!r.getIdPengguna().equals(session.getUserId())) { Toast.makeText(this, "Anda tidak berhak mengubah laporan ini", Toast.LENGTH_SHORT).show(); finish(); return; }
                existing = r;
                oldPhotoPath = r.getFotoBarang();
                currentPhotoPath = r.getFotoBarang();
                if (Report.JENIS_DITEMUKAN.equals(r.getJenisLaporan())) rbDitemukan.setChecked(true); else rbHilang.setChecked(true);
                etNama.setText(r.getNamaBarang());
                etLokasi.setText(r.getLokasiTemu());
                etNoHp.setText(r.getNoHpPelapor());
                etDeskripsi.setText(r.getDeskripsiBarang());
                etTanggal.setText(r.getTanggalKejadian());
                loadPreview(currentPhotoPath);
            });
        });
    }

    private void showDatePicker() {
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(this, (view, y, m, d) -> {
            String mm = String.format("%02d", m + 1);
            String dd = String.format("%02d", d);
            etTanggal.setText(y + "-" + mm + "-" + dd);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void launchCamera() {
        try {
            File dir = getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES);
            if (dir == null) dir = getCacheDir();
            File file = File.createTempFile("capture_", ".jpg", dir);
            cameraUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
            cameraLauncher.launch(cameraUri);
        } catch (Exception e) {
            Toast.makeText(this, "Gagal membuka kamera", Toast.LENGTH_SHORT).show();
        }
    }

    private void handlePickedUri(Uri uri) {
        executor.execute(() -> {
            String path = ImageUtils.copyToPrivateStorage(getApplicationContext(), uri);
            runOnUiThread(() -> {
                if (path == null) {
                    Toast.makeText(this, "Gagal memproses foto", Toast.LENGTH_SHORT).show();
                } else {
                    currentPhotoPath = path;
                    loadPreview(path);
                }
            });
        });
    }

    private void loadPreview(String path) {
        if (path == null) return;
        executor.execute(() -> {
            Bitmap bmp = ImageUtils.loadBitmap(path, 800);
            runOnUiThread(() -> { if (bmp != null) ivPreview.setImageBitmap(bmp); });
        });
    }

    private void save() {
        String nama = text(etNama);
        String lokasi = text(etLokasi);
        String noHp = text(etNoHp);
        String deskripsi = text(etDeskripsi);
        String tanggal = text(etTanggal);

        if (rgJenis.getCheckedRadioButtonId() == -1) { Toast.makeText(this, "Pilih jenis laporan", Toast.LENGTH_SHORT).show(); return; }
        if (ValidationUtils.isEmpty(nama)) { etNama.setError("Nama barang wajib diisi"); return; }
        if (ValidationUtils.isEmpty(lokasi)) { etLokasi.setError("Lokasi wajib diisi"); return; }
        if (!ValidationUtils.isValidPhone(noHp)) { etNoHp.setError("Nomor HP tidak valid"); return; }
        if (ValidationUtils.isEmpty(tanggal)) { etTanggal.setError("Tanggal wajib dipilih"); return; }

        String jenis = rbDitemukan.isChecked() ? Report.JENIS_DITEMUKAN : Report.JENIS_HILANG;
        if (currentPhotoPath == null) {
            Toast.makeText(this, "Foto membantu identifikasi barang", Toast.LENGTH_SHORT).show();
        }

        btnSimpan.setEnabled(false);
        executor.execute(() -> {
            boolean ok;
            if (editId == -1) {
                Report r = new Report();
                r.setJenisLaporan(jenis);
                r.setNamaBarang(nama); r.setLokasiTemu(lokasi); r.setNoHpPelapor(noHp);
                r.setDeskripsiBarang(deskripsi); r.setTanggalKejadian(tanggal);
                r.setTanggalLaporan(System.currentTimeMillis());
                r.setStatusLaporan(Report.STATUS_AKTIF);
                r.setFotoBarang(currentPhotoPath);
                r.setIdPengguna(session.getUserId());
                ok = repo.insert(r) != -1;
            } else {
                existing.setJenisLaporan(jenis);
                existing.setNamaBarang(nama); existing.setLokasiTemu(lokasi); existing.setNoHpPelapor(noHp);
                existing.setDeskripsiBarang(deskripsi); existing.setTanggalKejadian(tanggal);
                existing.setFotoBarang(currentPhotoPath);
                ok = repo.update(existing, session.getUserId());
                if (ok && oldPhotoPath != null && !oldPhotoPath.equals(currentPhotoPath)) {
                    ImageUtils.deleteImageFile(oldPhotoPath);
                }
            }
            runOnUiThread(() -> {
                btnSimpan.setEnabled(true);
                if (ok) {
                    Toast.makeText(this, "Laporan berhasil disimpan", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(this, "Laporan gagal disimpan, coba lagi", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private String text(TextInputEditText et) { return et.getText() == null ? "" : et.getText().toString().trim(); }

    @Override
    protected void onDestroy() { super.onDestroy(); executor.shutdown(); }
}
