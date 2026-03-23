package com.vaccinetracker.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.ListenerRegistration;
import com.vaccinetracker.R;
import com.vaccinetracker.adapters.VaccineAdapter;
import com.vaccinetracker.firebase.FirestoreManager;
import com.vaccinetracker.models.Patient;
import com.vaccinetracker.models.Vaccine;
import com.vaccinetracker.utils.VaccineScheduleHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class PatientProfileActivity extends AppCompatActivity {

    private VaccineAdapter vaccineAdapter;
    private FirestoreManager firestoreManager;
    private ListenerRegistration vaccinesListener;

    private String uid, patientId, patientName, dob, gender, bloodGroup, parentName, parentPhone;
    private long dobMillis;
    private List<Vaccine> currentVaccines;
    private Vaccine nextVaccine;

    private TextView tvName, tvDobAge, tvGender, tvBloodGroup, tvNextVaccine, tvInitials;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_patient_profile);

        uid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        // Get intent extras
        patientId   = getIntent().getStringExtra("patientId");
        patientName = getIntent().getStringExtra("patientName");
        dobMillis   = getIntent().getLongExtra("dobMillis", 0);
        gender      = getIntent().getStringExtra("gender");
        bloodGroup  = getIntent().getStringExtra("bloodGroup");
        parentName  = getIntent().getStringExtra("parentName");
        parentPhone = getIntent().getStringExtra("parentPhone");
        dob         = getIntent().getStringExtra("dob");

        firestoreManager = FirestoreManager.getInstance();

        // Bind views
        tvName       = findViewById(R.id.tv_name);
        tvDobAge     = findViewById(R.id.tv_dob_age);
        tvGender     = findViewById(R.id.tv_gender);
        tvBloodGroup = findViewById(R.id.tv_blood_group);
        tvNextVaccine = findViewById(R.id.tv_next_vaccine);
        tvInitials   = findViewById(R.id.tv_initials);
        TextView tvHeader = findViewById(R.id.tv_patient_name_header);

        // Populate header
        tvHeader.setText(patientName);
        tvName.setText(patientName);
        tvGender.setText(gender != null ? gender : "—");
        tvBloodGroup.setText(bloodGroup != null && !bloodGroup.isEmpty() ? bloodGroup : "—");

        // Initials
        String[] parts = patientName.trim().split("\\s+");
        String initials = parts.length >= 2
                ? String.valueOf(parts[0].charAt(0)) + parts[1].charAt(0)
                : String.valueOf(parts[0].charAt(0));
        tvInitials.setText(initials.toUpperCase());

        // DOB and Age
        long ageMs = System.currentTimeMillis() - dobMillis;
        long months = ageMs / (1000L * 60 * 60 * 24 * 30);
        String ageStr = months < 24 ? months + " months old" : (months / 12) + " years old";
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        tvDobAge.setText(sdf.format(new Date(dobMillis)) + "  •  " + ageStr);

        // Back button
        findViewById(R.id.iv_back).setOnClickListener(v -> finish());

        // QR button
        ImageView ivQr = findViewById(R.id.iv_qr_btn);
        ivQr.setOnClickListener(v -> openQRDisplay());

        // "Get Token" button on next-vaccine banner
        findViewById(R.id.btn_show_qr).setOnClickListener(v -> openQRDisplay());

        // RecyclerView
        RecyclerView rv = findViewById(R.id.rv_vaccines);
        rv.setLayoutManager(new LinearLayoutManager(this));
        vaccineAdapter = new VaccineAdapter(this, vaccine -> showMarkTakenDialog(vaccine));
        rv.setAdapter(vaccineAdapter);

        // Real-time vaccine listener
        vaccinesListener = firestoreManager.listenToVaccines(uid, patientId,
                new FirestoreManager.OnVaccinesLoadedListener() {
                    @Override
                    public void onLoaded(List<Vaccine> vaccines) {
                        currentVaccines = vaccines;
                        vaccineAdapter.setVaccines(vaccines);
                        updateNextVaccineBanner(vaccines);
                    }
                    @Override
                    public void onError(Exception e) {
                        Toast.makeText(PatientProfileActivity.this,
                                "Error loading vaccines", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void updateNextVaccineBanner(List<Vaccine> vaccines) {
        nextVaccine = VaccineScheduleHelper.getNextVaccine(vaccines);
        if (nextVaccine != null) {
            String label = nextVaccine.getVaccineName() + " — "
                    + VaccineScheduleHelper.getDaysLabel(nextVaccine.getDueDateMillis());
            tvNextVaccine.setText(label);
        } else {
            tvNextVaccine.setText("All vaccines up to date! ✓");
        }
    }

    private void showMarkTakenDialog(Vaccine vaccine) {
        new AlertDialog.Builder(this)
                .setTitle("Mark as Taken")
                .setMessage("Mark \"" + vaccine.getVaccineName() + " — " + vaccine.getDose()
                        + "\" as given today?")
                .setPositiveButton("Yes, Given", (d, w) -> {
                    String today = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                            .format(new Date());
                    firestoreManager.markVaccineTaken(uid, patientId, vaccine.getId(), today,
                            new FirestoreManager.OnCompleteListener() {
                                @Override public void onSuccess(String docId) {
                                    Toast.makeText(PatientProfileActivity.this,
                                            "Vaccine marked as taken!", Toast.LENGTH_SHORT).show();
                                }
                                @Override public void onFailure(Exception e) {
                                    Toast.makeText(PatientProfileActivity.this,
                                            "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openQRDisplay() {
        // Build patient object from intent data
        Patient patient = new Patient(patientName, dob, dobMillis, gender,
                parentName, parentPhone, bloodGroup, uid);
        patient.setId(patientId);

        Intent intent = new Intent(this, QRDisplayActivity.class);
        intent.putExtra("patientId",   patientId);
        intent.putExtra("patientName", patientName);
        intent.putExtra("dob",         dob);
        intent.putExtra("gender",      gender);
        intent.putExtra("bloodGroup",  bloodGroup);
        intent.putExtra("parentName",  parentName);
        intent.putExtra("parentPhone", parentPhone);
        intent.putExtra("dobMillis",   dobMillis);
        if (nextVaccine != null) {
            intent.putExtra("nextVaccineName",  nextVaccine.getVaccineName() + " — " + nextVaccine.getDose());
            intent.putExtra("nextVaccineDue",   nextVaccine.getDueDate());
            intent.putExtra("nextVaccineId",    nextVaccine.getId());
        }
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (vaccinesListener != null) vaccinesListener.remove();
    }
}
