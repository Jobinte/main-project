package com.vaccinetracker.adapters;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.vaccinetracker.R;
import com.vaccinetracker.models.Patient;
import com.vaccinetracker.utils.VaccineScheduleHelper;

import java.util.ArrayList;
import java.util.List;

public class PatientAdapter extends RecyclerView.Adapter<PatientAdapter.ViewHolder> {

    public interface OnPatientClickListener {
        void onClick(Patient patient);
    }

    private final Context context;
    private List<Patient> patients;
    private final OnPatientClickListener listener;

    public PatientAdapter(Context context, OnPatientClickListener listener) {
        this.context = context;
        this.listener = listener;
        this.patients = new ArrayList<>();
    }

    public void setPatients(List<Patient> patients) {
        this.patients = patients;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_patient, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Patient p = patients.get(position);
        h.tvInitials.setText(p.getInitials());
        h.tvName.setText(p.getName());

        // Age
        long ageMs = System.currentTimeMillis() - p.getDobMillis();
        long months = ageMs / (1000L * 60 * 60 * 24 * 30);
        if (months < 24) {
            h.tvAge.setText(months + " months old");
        } else {
            h.tvAge.setText((months / 12) + " years old");
        }

        // The next vaccine text is filled in when vaccine list is loaded separately.
        // We keep a placeholder; HomeActivity sets it after loading.
        h.tvNextVaccine.setText("Loading schedule...");
        h.tvStatus.setText("View");

        h.itemView.setOnClickListener(v -> listener.onClick(p));
    }

    @Override
    public int getItemCount() { return patients.size(); }

    /** Update the "next vaccine" label on an item after vaccines load */
    public void updateNextVaccine(int position, String nextLabel) {
        if (position < patients.size()) {
            notifyItemChanged(position); // triggers re-bind; caller should store label
        }
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvInitials, tvName, tvAge, tvNextVaccine, tvStatus;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvInitials    = itemView.findViewById(R.id.tv_initials);
            tvName        = itemView.findViewById(R.id.tv_name);
            tvAge         = itemView.findViewById(R.id.tv_age);
            tvNextVaccine = itemView.findViewById(R.id.tv_next_vaccine);
            tvStatus      = itemView.findViewById(R.id.tv_status);
        }
    }
}
