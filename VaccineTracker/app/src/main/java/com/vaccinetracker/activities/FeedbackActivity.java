package com.vaccinetracker.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.vaccinetracker.R;

import java.util.HashMap;
import java.util.Map;

public class FeedbackActivity extends AppCompatActivity {

    private TextInputLayout tilSubject, tilMessage;
    private TextInputEditText etSubject, etMessage;
    private MaterialButton btnSend;
    private ProgressBar pbFeedback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_feedback);

        tilSubject   = findViewById(R.id.til_subject);
        tilMessage   = findViewById(R.id.til_message);
        etSubject    = findViewById(R.id.et_subject);
        etMessage    = findViewById(R.id.et_message);
        btnSend      = findViewById(R.id.btn_send_feedback);
        pbFeedback   = findViewById(R.id.pb_feedback);

        findViewById(R.id.iv_back_feedback).setOnClickListener(v -> finish());
        btnSend.setOnClickListener(v -> sendFeedback());
    }

    private void sendFeedback() {
        String subject = etSubject.getText().toString().trim();
        String message = etMessage.getText().toString().trim();

        tilSubject.setError(null);
        tilMessage.setError(null);

        if (TextUtils.isEmpty(subject)) {
            tilSubject.setError("Enter a subject");
            return;
        }
        if (TextUtils.isEmpty(message)) {
            tilMessage.setError("Enter your message");
            return;
        }

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        Map<String, Object> feedback = new HashMap<>();
        feedback.put("uid",          user.getUid());
        feedback.put("userEmail",    user.getEmail() != null ? user.getEmail() : "");
        feedback.put("userName",     user.getDisplayName() != null ? user.getDisplayName() : "");
        feedback.put("subject",      subject);
        feedback.put("message",      message);
        feedback.put("status",       "unread");
        feedback.put("submittedAt",  com.google.firebase.Timestamp.now());

        FirebaseFirestore.getInstance()
                .collection("feedback")
                .add(feedback)
                .addOnSuccessListener(ref -> {
                    Toast.makeText(this,
                            "Thank you! Your feedback has been sent.", Toast.LENGTH_LONG).show();
                    etSubject.setText("");
                    etMessage.setText("");
                    setLoading(false);
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    setLoading(false);
                });
    }

    private void setLoading(boolean loading) {
        pbFeedback.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSend.setEnabled(!loading);
    }
}
