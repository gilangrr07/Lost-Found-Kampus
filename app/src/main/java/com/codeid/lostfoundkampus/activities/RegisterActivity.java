package com.codeid.lostfoundkampus.activities;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.codeid.lostfoundkampus.R;
import com.codeid.lostfoundkampus.database.UserRepository;
import com.codeid.lostfoundkampus.utils.ValidationUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RegisterActivity extends AppCompatActivity {
    private TextInputEditText etIdKampus, etNama, etNoHp, etPassword, etKonfirmasi;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etIdKampus = findViewById(R.id.etIdKampus);
        etNama = findViewById(R.id.etNama);
        etNoHp = findViewById(R.id.etNoHp);
        etPassword = findViewById(R.id.etPassword);
        etKonfirmasi = findViewById(R.id.etKonfirmasi);
        MaterialButton btnRegister = findViewById(R.id.btnRegister);
        TextView tvGoLogin = findViewById(R.id.tvGoLogin);

        btnRegister.setOnClickListener(v -> doRegister());
        tvGoLogin.setOnClickListener(v -> finish());
    }

    private void doRegister() {
        String idKampus = text(etIdKampus);
        String nama = text(etNama);
        String noHp = text(etNoHp);
        String password = text(etPassword);
        String konfirmasi = text(etKonfirmasi);

        if (!ValidationUtils.isValidIdKampus(idKampus)) { etIdKampus.setError("ID Kampus wajib 5-20 huruf/angka"); return; }
        if (ValidationUtils.isEmpty(nama)) { etNama.setError("Nama lengkap wajib diisi"); return; }
        if (!ValidationUtils.isValidPhone(noHp)) { etNoHp.setError("Nomor HP tidak valid"); return; }
        if (password.length() < 6) { etPassword.setError("Password minimal 6 karakter"); return; }
        if (!password.equals(konfirmasi)) { etKonfirmasi.setError("Konfirmasi password tidak sama"); return; }

        executor.execute(() -> {
            UserRepository.RegisterResult result = new UserRepository(getApplicationContext()).register(idKampus, nama, noHp, password);
            runOnUiThread(() -> {
                Toast.makeText(this, result.message, Toast.LENGTH_SHORT).show();
                if (result.success) finish();
            });
        });
    }

    private String text(TextInputEditText et) { return et.getText() == null ? "" : et.getText().toString().trim(); }

    @Override
    protected void onDestroy() { super.onDestroy(); executor.shutdown(); }
}
