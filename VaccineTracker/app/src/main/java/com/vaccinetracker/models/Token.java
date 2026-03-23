package com.vaccinetracker.models;

import com.google.firebase.Timestamp;

public class Token {
    public static final String STATUS_WAITING = "waiting";
    public static final String STATUS_DONE    = "done";

    private String id;
    private String patientId;
    private String patientName;
    private int tokenNumber;
    private Timestamp generatedAt;
    private String status;
    private String vaccineDetails;   // e.g. "DPT — 1st Dose"
    private String parentPhone;
    private String uid;

    public Token() {}

    // ---- Getters & Setters ----
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getPatientId() { return patientId; }
    public void setPatientId(String patientId) { this.patientId = patientId; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    public int getTokenNumber() { return tokenNumber; }
    public void setTokenNumber(int tokenNumber) { this.tokenNumber = tokenNumber; }

    public Timestamp getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(Timestamp generatedAt) { this.generatedAt = generatedAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getVaccineDetails() { return vaccineDetails; }
    public void setVaccineDetails(String vaccineDetails) { this.vaccineDetails = vaccineDetails; }

    public String getParentPhone() { return parentPhone; }
    public void setParentPhone(String parentPhone) { this.parentPhone = parentPhone; }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }
}
