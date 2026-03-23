package com.vaccinetracker.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;
import com.vaccinetracker.R;
import com.vaccinetracker.adapters.PatientAdapter;
import com.vaccinetracker.firebase.FirestoreManager;
import com.vaccinetracker.models.Patient;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class HomeActivity extends AppCompatActivity {

    private PatientAdapter adapter;
    private FirestoreManager firestoreManager;
    private ListenerRegistration patientsListener;
    private String uid;
    private List<Patient> allPatients = new ArrayList<>();

    private TextView tvUsername, tvGreeting, tvTotal, tvDueSoon, tvOverdue;
    private EditText etSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        uid = user.getUid();
        firestoreManager = FirestoreManager.getInstance();

        // Views
        tvUsername  = findViewById(R.id.tv_username);
        tvGreeting  = findViewById(R.id.tv_greeting);
        tvTotal     = findViewById(R.id.tv_total_patients);
        tvDueSoon   = findViewById(R.id.tv_due_soon);
        tvOverdue   = findViewById(R.id.tv_overdue);
        etSearch    = findViewById(R.id.et_search);

        // Set greeting
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greet = hour < 12 ? "Good Morning," : hour < 17 ? "Good Afternoon," : "Good Evening,";
        tvGreeting.setText(greet);
        String displayName = user.getDisplayName();
        tvUsername.setText(displayName != null && !displayName.isEmpty() ? displayName : "Parent");

        // Profile menu
        findViewById(R.id.iv_profile).setOnClickListener(v -> showProfileMenu());

        // RecyclerView
        RecyclerView rv = findViewById(R.id.rv_patients);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PatientAdapter(this, patient -> {
            Intent intent = new Intent(this, PatientProfileActivity.class);
            intent.putExtra("patientId",    patient.getId());
            intent.putExtra("patientName",  patient.getName());
            intent.putExtra("dobMillis",    patient.getDobMillis());
            intent.putExtra("gender",       patient.getGender());
            intent.putExtra("bloodGroup",   patient.getBloodGroup());
            intent.putExtra("parentName",   patient.getParentName());
            intent.putExtra("parentPhone",  patient.getParentPhone());
            intent.putExtra("dob",          patient.getDob());
            startActivity(intent);
        });
        rv.setAdapter(adapter);

        // FAB
        ExtendedFloatingActionButton fab = findViewById(R.id.fab_add_patient);
        fab.setOnClickListener(v -> startActivity(new Intent(this, AddPatientActivity.class)));

        // Search
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { filterPatients(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });

        // Listen to patients
        patientsListener = firestoreManager.listenToPatients(uid, new FirestoreManager.OnPatientsLoadedListener() {
            @Override
            public void onLoaded(List<Patient> patients) {
                allPatients = patients;
                updateSummaryCards(patients);
                adapter.setPatients(patients);
                findViewById(R.id.layout_empty).setVisibility(patients.isEmpty() ?
                        android.view.View.VISIBLE : android.view.View.GONE);
                rv.setVisibility(patients.isEmpty() ?
                        android.view.View.GONE : android.view.View.VISIBLE);
            }
            @Override
            public void onError(Exception e) {}
        });
    }

    private void filterPatients(String query) {
        if (query.isEmpty()) {
            adapter.setPatients(allPatients);
            return;
        }
        List<Patient> filtered = new ArrayList<>();
        for (Patient p : allPatients) {
            if (p.getName().toLowerCase(Locale.getDefault())
                    .contains(query.toLowerCase(Locale.getDefault()))) {
                filtered.add(p);
            }
        }
        adapter.setPatients(filtered);
    }

    private void updateSummaryCards(List<Patient> patients) {
        tvTotal.setText(String.valueOf(patients.size()));
        // Detailed counts fetched from Firestore inline would be complex;
        // for now show patient count; individual next-vaccine logic is in PatientProfileActivity
        tvDueSoon.setText("—");
        tvOverdue.setText("—");
    }

    private void showProfileMenu() {
        new AlertDialog.Builder(this)
                .setTitle("Account")
                .setItems(new String[]{"📝 Send Feedback / Query", "Logout"}, (d, which) -> {
                    if (which == 0) {
                        startActivity(new Intent(this, FeedbackActivity.class));
                    } else {
                        FirebaseAuth.getInstance().signOut();
                        startActivity(new Intent(this, LoginActivity.class));
                        finishAffinity();
                    }
                })
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (patientsListener != null) patientsListener.remove();
    }
}
