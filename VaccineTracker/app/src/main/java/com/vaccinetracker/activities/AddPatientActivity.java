package com.vaccinetracker.activities;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.vaccinetracker.R;
import com.vaccinetracker.firebase.FirestoreManager;
import com.vaccinetracker.models.Patient;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class AddPatientActivity extends AppCompatActivity {

    private TextInputEditText etChildName, etDob, etBloodGroup, etParentName, etParentPhone;
    private TextInputLayout tilChildName, tilDob, tilBloodGroup, tilParentName, tilParentPhone;
    private RadioGroup rgGender;
    private MaterialButton btnSave;
    private ProgressBar pbSave;

    private long selectedDobMillis = -1;
    private final SimpleDateFormat displaySdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
    private final SimpleDateFormat isoSdf     = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_patient);

        // Bind views
        tilChildName   = findViewById(R.id.til_child_name);
        tilDob         = findViewById(R.id.til_dob);
        tilBloodGroup  = findViewById(R.id.til_blood_group);
        tilParentName  = findViewById(R.id.til_parent_name);
        tilParentPhone = findViewById(R.id.til_parent_phone);
        etChildName    = findViewById(R.id.et_child_name);
        etDob          = findViewById(R.id.et_dob);
        etBloodGroup   = findViewById(R.id.et_blood_group);
        etParentName   = findViewById(R.id.et_parent_name);
        etParentPhone  = findViewById(R.id.et_parent_phone);
        rgGender       = findViewById(R.id.rg_gender);
        btnSave        = findViewById(R.id.btn_save_patient);
        pbSave         = findViewById(R.id.pb_save);

        // Back button
        findViewById(R.id.iv_back).setOnClickListener(v -> finish());

        // Date picker
        etDob.setOnClickListener(v -> showDatePicker());
        tilDob.setEndIconOnClickListener(v -> showDatePicker());

        // Save
        btnSave.setOnClickListener(v -> savePatient());
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        DatePickerDialog dialog = new DatePickerDialog(this,
                (view, year, month, day) -> {
                    Calendar selected = Calendar.getInstance();
                    selected.set(year, month, day, 0, 0, 0);
                    selected.set(Calendar.MILLISECOND, 0);
                    selectedDobMillis = selected.getTimeInMillis();
                    etDob.setText(displaySdf.format(new Date(selectedDobMillis)));
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.show();
    }

    private void savePatient() {
        String name        = etChildName.getText().toString().trim();
        String bloodGroup  = etBloodGroup.getText().toString().trim();
        String parentName  = etParentName.getText().toString().trim();
        String parentPhone = etParentPhone.getText().toString().trim();

        // Validation
        tilChildName.setError(null); tilDob.setError(null);
        if (TextUtils.isEmpty(name))  { tilChildName.setError("Enter child's name"); return; }
        if (selectedDobMillis < 0)    { tilDob.setError("Select date of birth"); return; }

        // Gender
        String gender = "Not specified";
        int genderId = rgGender.getCheckedRadioButtonId();
        if (genderId == R.id.rb_male)   gender = "Boy";
        else if (genderId == R.id.rb_female) gender = "Girl";
        else if (genderId == R.id.rb_other)  gender = "Other";

        String dobIso = isoSdf.format(new Date(selectedDobMillis));
        String uid    = FirebaseAuth.getInstance().getCurrentUser().getUid();

        Patient patient = new Patient(name, dobIso, selectedDobMillis, gender,
                parentName, parentPhone, bloodGroup, uid);

        setLoading(true);
        FirestoreManager.getInstance().addPatient(uid, patient, new FirestoreManager.OnCompleteListener() {
            @Override
            public void onSuccess(String docId) {
                Toast.makeText(AddPatientActivity.this,
                        "Patient added! Vaccine schedule created.", Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(AddPatientActivity.this,
                        "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                setLoading(false);
            }
        });
    }

    private void setLoading(boolean loading) {
        pbSave.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSave.setEnabled(!loading);
    }
}
