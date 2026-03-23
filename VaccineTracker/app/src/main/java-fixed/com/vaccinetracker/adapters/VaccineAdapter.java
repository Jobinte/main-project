package com.vaccinetracker.adapters;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.vaccinetracker.R;
import com.vaccinetracker.models.Vaccine;

import java.util.ArrayList;
import java.util.List;

public class VaccineAdapter extends RecyclerView.Adapter<VaccineAdapter.ViewHolder> {

    public interface OnVaccineClickListener {
        void onClick(Vaccine vaccine);
    }

    private final Context context;
    private List<Vaccine> vaccines;
    private final OnVaccineClickListener listener;

    public VaccineAdapter(Context context, OnVaccineClickListener listener) {
        this.context = context;
        this.listener = listener;
        this.vaccines = new ArrayList<>();
    }

    public void setVaccines(List<Vaccine> vaccines) {
        this.vaccines = vaccines;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_vaccine, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Vaccine v = vaccines.get(position);
        h.tvVaccineName.setText(v.getVaccineName());
        h.tvDose.setText(v.getDose());
        h.tvDueDate.setText("Due: " + v.getDueDate());

        // Status badge styling
        switch (v.getStatus()) {
            case Vaccine.STATUS_TAKEN:
                h.tvStatus.setText("✓ Given");
                h.tvStatus.setBackgroundColor(Color.parseColor("#00C853"));
                h.viewDot.setBackgroundColor(Color.parseColor("#00C853"));
                break;
            case Vaccine.STATUS_OVERDUE:
                h.tvStatus.setText("⚠ Overdue");
                h.tvStatus.setBackgroundColor(Color.parseColor("#D50000"));
                h.viewDot.setBackgroundColor(Color.parseColor("#D50000"));
                break;
            default: // pending
                h.tvStatus.setText("⏰ Pending");
                h.tvStatus.setBackgroundColor(Color.parseColor("#FF6D00"));
                h.viewDot.setBackgroundColor(Color.parseColor("#1565C0"));
                break;
        }

        // Only allow clicking if vaccine is not yet taken
        if (!v.isTaken()) {
            h.itemView.setOnClickListener(view -> listener.onClick(v));
        } else {
            h.itemView.setOnClickListener(null);
        }
    }

    @Override
    public int getItemCount() { return vaccines.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvVaccineName, tvDose, tvDueDate, tvStatus;
        View viewDot;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvVaccineName = itemView.findViewById(R.id.tv_vaccine_name);
            tvDose        = itemView.findViewById(R.id.tv_dose);
            tvDueDate     = itemView.findViewById(R.id.tv_due_date);
            tvStatus      = itemView.findViewById(R.id.tv_status);
            viewDot       = itemView.findViewById(R.id.view_dot);
        }
    }
}
