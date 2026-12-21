package com.codeid.lostfoundkampus.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.codeid.lostfoundkampus.R;
import com.codeid.lostfoundkampus.activities.LoginActivity;
import com.codeid.lostfoundkampus.utils.SessionManager;
import com.google.android.material.button.MaterialButton;

public class InfoFragment extends Fragment {
    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_info, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SessionManager session = new SessionManager(requireContext());
        ((TextView) view.findViewById(R.id.tvNama)).setText(session.getNama());
        ((TextView) view.findViewById(R.id.tvIdKampus)).setText("ID Kampus: " + session.getIdKampus());
        ((TextView) view.findViewById(R.id.tvNoHp)).setText("No. HP: " + session.getNoHp());
        ((TextView) view.findViewById(R.id.tvVersion)).setText("Versi 1.0");

        ((MaterialButton) view.findViewById(R.id.btnLogout)).setOnClickListener(v -> {
            session.logout();
            Intent i = new Intent(requireContext(), LoginActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        });
    }
}
