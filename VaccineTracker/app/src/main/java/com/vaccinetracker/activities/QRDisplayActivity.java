package com.vaccinetracker.activities;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.vaccinetracker.R;
import com.vaccinetracker.models.Patient;
import com.vaccinetracker.models.Vaccine;
import com.vaccinetracker.utils.QRCodeHelper;

public class QRDisplayActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qr_display);

        String uid         = FirebaseAuth.getInstance().getCurrentUser().getUid();
        String patientId   = getIntent().getStringExtra("patientId");
        String patientName = getIntent().getStringExtra("patientName");
        String dob         = getIntent().getStringExtra("dob");
        String gender      = getIntent().getStringExtra("gender");
        String bloodGroup  = getIntent().getStringExtra("bloodGroup");
        String parentName  = getIntent().getStringExtra("parentName");
        String parentPhone = getIntent().getStringExtra("parentPhone");
        long   dobMillis   = getIntent().getLongExtra("dobMillis", 0);

        String nextVaccineName = getIntent().getStringExtra("nextVaccineName");
        String nextVaccineDue  = getIntent().getStringExtra("nextVaccineDue");
        String nextVaccineId   = getIntent().getStringExtra("nextVaccineId");

        // Build patient and vaccine objects
        Patient patient = new Patient(patientName, dob, dobMillis, gender,
                parentName, parentPhone, bloodGroup, uid);
        patient.setId(patientId);

        Vaccine nextVaccine = null;
        if (nextVaccineName != null) {
            nextVaccine = new Vaccine();
            nextVaccine.setVaccineName(nextVaccineName);
            nextVaccine.setDueDate(nextVaccineDue);
            nextVaccine.setId(nextVaccineId);
        }

        // Populate UI
        TextView tvPatientName = findViewById(R.id.tv_patient_name_qr);
        TextView tvVaccineInfo  = findViewById(R.id.tv_vaccine_qr);
        ImageView ivQr          = findViewById(R.id.iv_qr_code);

        tvPatientName.setText(patientName);
        tvVaccineInfo.setText(nextVaccineName != null ? "Next: " + nextVaccineName : "All vaccines up to date");

        // Generate QR
        Bitmap qrBitmap = QRCodeHelper.generateQRCode(patient, nextVaccine, uid);
        if (qrBitmap != null) {
            ivQr.setImageBitmap(qrBitmap);
        } else {
            Toast.makeText(this, "Error generating QR code", Toast.LENGTH_SHORT).show();
        }

        // Back
        findViewById(R.id.iv_back).setOnClickListener(v -> finish());
    }
}
