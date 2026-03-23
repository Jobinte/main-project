package com.vaccinetracker.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.vaccinetracker.R;
import com.vaccinetracker.utils.AadharDataset;

import java.util.regex.Pattern;

public class RegisterActivity extends AppCompatActivity {

    // Regex patterns
    private static final Pattern GMAIL_PATTERN =
            Pattern.compile("^[a-zA-Z0-9._%+\\-]+@gmail\\.com$");
    private static final Pattern ALPHANUMERIC_PATTERN =
            Pattern.compile("^[a-zA-Z0-9]{6,}$");
    private static final Pattern MOBILE_PATTERN =
            Pattern.compile("^[0-9]{10}$");

    private FirebaseAuth mAuth;

    private TextInputLayout tilAadhar, tilName, tilMobile, tilEmail, tilPassword, tilConfirm;
    private TextInputEditText etAadhar, etName, etMobile, etEmail, etPassword, etConfirm;
    private MaterialButton btnRegister;
    private ProgressBar pbRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        mAuth        = FirebaseAuth.getInstance();

        tilAadhar    = findViewById(R.id.til_aadhar);
        tilName      = findViewById(R.id.til_name);
        tilMobile    = findViewById(R.id.til_mobile);
        tilEmail     = findViewById(R.id.til_email);
        tilPassword  = findViewById(R.id.til_password);
        tilConfirm   = findViewById(R.id.til_confirm_password);

        etAadhar     = findViewById(R.id.et_aadhar);
        etName       = findViewById(R.id.et_name);
        etMobile     = findViewById(R.id.et_mobile);
        etEmail      = findViewById(R.id.et_email);
        etPassword   = findViewById(R.id.et_password);
        etConfirm    = findViewById(R.id.et_confirm_password);

        btnRegister  = findViewById(R.id.btn_register);
        pbRegister   = findViewById(R.id.pb_register);

        btnRegister.setOnClickListener(v -> register());
        findViewById(R.id.tv_login).setOnClickListener(v -> finish());

        // --- Aadhar TextWatcher: auto-fill name when 12 digits are entered ---
        etAadhar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                String digits = s.toString().replaceAll("[^0-9]", "");
                tilAadhar.setError(null);
                if (digits.length() == 12) {
                    String foundName = AadharDataset.lookup(digits);
                    if (foundName != null) {
                        etName.setText(foundName);
                        tilAadhar.setError(null);
                        tilName.setError(null);
                    } else {
                        etName.setText("");
                        tilAadhar.setError("Aadhar number not found in records");
                    }
                } else {
                    etName.setText("");
                }
            }
        });
    }

    private void register() {
        String aadhar   = etAadhar.getText().toString().trim().replaceAll("\\s", "");
        String name     = etName.getText().toString().trim();
        String mobile   = etMobile.getText().toString().trim();
        String email    = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirm  = etConfirm.getText().toString();

        // Clear errors
        tilAadhar.setError(null); tilName.setError(null); tilMobile.setError(null);
        tilEmail.setError(null);  tilPassword.setError(null); tilConfirm.setError(null);

        // --- Aadhar validation ---
        if (aadhar.length() != 12) {
            tilAadhar.setError("Enter a valid 12-digit Aadhar number (e.g. 4832 9174 5621)");
            return;
        }
        String resolvedName = AadharDataset.lookup(aadhar);
        if (resolvedName == null) {
            tilAadhar.setError("Aadhar number not found in records");
            return;
        }

        // --- Name must be auto-filled ---
        if (TextUtils.isEmpty(name)) {
            tilName.setError("Name could not be fetched — check Aadhar number");
            return;
        }

        // --- Mobile validation ---
        if (!MOBILE_PATTERN.matcher(mobile).matches()) {
            tilMobile.setError("Enter a valid 10-digit mobile number");
            return;
        }

        // --- Gmail validation ---
        if (!GMAIL_PATTERN.matcher(email).matches()) {
            tilEmail.setError("Must be a valid Gmail address (e.g. user@gmail.com)");
            return;
        }

        // --- Password validation ---
        if (!ALPHANUMERIC_PATTERN.matcher(password).matches()) {
            tilPassword.setError("Password must be alphanumeric (letters & numbers only, min 6 chars)");
            return;
        }

        // --- Confirm password ---
        if (!password.equals(confirm)) {
            tilConfirm.setError("Passwords do not match");
            return;
        }

        setLoading(true);
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    // Update display name
                    result.getUser().updateProfile(
                            new com.google.firebase.auth.UserProfileChangeRequest.Builder()
                                    .setDisplayName(name).build());
                    startActivity(new Intent(this, HomeActivity.class));
                    finishAffinity();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
                    setLoading(false);
                });
    }

    private void setLoading(boolean loading) {
        pbRegister.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnRegister.setEnabled(!loading);
    }
}
