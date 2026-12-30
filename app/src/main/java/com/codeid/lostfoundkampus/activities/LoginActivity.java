package com.codeid.lostfoundkampus.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;

import androidx.appcompat.app.AppCompatActivity;

import com.codeid.lostfoundkampus.R;
import com.codeid.lostfoundkampus.database.UserRepository;
import com.codeid.lostfoundkampus.models.User;
import com.codeid.lostfoundkampus.utils.SessionManager;
import com.codeid.lostfoundkampus.utils.ValidationUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LoginActivity extends AppCompatActivity {
    private TextInputEditText etIdKampus, etPassword;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etIdKampus = findViewById(R.id.etIdKampus);
        etPassword = findViewById(R.id.etPassword);
        MaterialButton btnLogin = findViewById(R.id.btnLogin);
        TextView tvGoRegister = findViewById(R.id.tvGoRegister);

        btnLogin.setOnClickListener(v -> doLogin());
        tvGoRegister.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void doLogin() {
        String idKampus = text(etIdKampus);
        String password = text(etPassword);
        if (ValidationUtils.isEmpty(idKampus)) { etIdKampus.setError("ID Kampus wajib diisi"); return; }
        if (ValidationUtils.isEmpty(password)) { etPassword.setError("Password wajib diisi"); return; }

        executor.execute(() -> {
            try {
                User user = new UserRepository(getApplicationContext()).login(idKampus, password);
                runOnUiThread(() -> {
                    if (user == null) {
                        Toast.makeText(this, "ID Kampus atau password salah", Toast.LENGTH_SHORT).show();
                    } else {
                        new SessionManager(this).createSession(user.getId(), user.getNamaLengkap(), user.getIdKampus(), user.getNoHp());
                        Intent i = new Intent(this, MainActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(i);
                        finish();
                    }
                });
            } catch (IOException e) {
                runOnUiThread(() -> Toast.makeText(this, "Tidak dapat terhubung ke server", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private String text(TextInputEditText et) { return et.getText() == null ? "" : et.getText().toString().trim(); }

    @Override
    protected void onDestroy() { super.onDestroy(); executor.shutdown(); }
}
