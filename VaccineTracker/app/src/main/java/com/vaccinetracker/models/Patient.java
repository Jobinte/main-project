package com.vaccinetracker.models;

import com.google.firebase.Timestamp;

public class Patient {
    private String id;
    private String name;
    private String dob;          // ISO date string e.g. "2023-01-15"
    private long dobMillis;      // epoch ms for calculations
    private String gender;
    private String parentName;
    private String parentPhone;
    private String bloodGroup;
    private Timestamp createdAt;
    private String uid;          // Firebase Auth UID of parent

    public Patient() {}           // Required for Firestore

    public Patient(String name, String dob, long dobMillis, String gender,
                   String parentName, String parentPhone, String bloodGroup, String uid) {
        this.name = name;
        this.dob = dob;
        this.dobMillis = dobMillis;
        this.gender = gender;
        this.parentName = parentName;
        this.parentPhone = parentPhone;
        this.bloodGroup = bloodGroup;
        this.uid = uid;
        this.createdAt = Timestamp.now();
    }

    // ---- Getters & Setters ----
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDob() { return dob; }
    public void setDob(String dob) { this.dob = dob; }

    public long getDobMillis() { return dobMillis; }
    public void setDobMillis(long dobMillis) { this.dobMillis = dobMillis; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getParentName() { return parentName; }
    public void setParentName(String parentName) { this.parentName = parentName; }

    public String getParentPhone() { return parentPhone; }
    public void setParentPhone(String parentPhone) { this.parentPhone = parentPhone; }

    public String getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(String bloodGroup) { this.bloodGroup = bloodGroup; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    /** Returns initials for the avatar circle */
    public String getInitials() {
        if (name == null || name.isEmpty()) return "?";
        String[] parts = name.trim().split("\\s+");
        if (parts.length >= 2) {
            return String.valueOf(parts[0].charAt(0)).toUpperCase()
                    + String.valueOf(parts[1].charAt(0)).toUpperCase();
        }
        return String.valueOf(parts[0].charAt(0)).toUpperCase();
    }
}
