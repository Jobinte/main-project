package com.vaccinetracker.models;

import com.google.firebase.Timestamp;

public class Vaccine {
    // Status constants
    public static final String STATUS_TAKEN    = "taken";
    public static final String STATUS_PENDING  = "pending";
    public static final String STATUS_OVERDUE  = "overdue";

    private String id;
    private String vaccineName;
    private String dose;          // e.g. "1st Dose", "Booster"
    private String dueDate;       // ISO date string "2024-07-15"
    private long dueDateMillis;
    private String takenDate;     // null if not taken
    private String status;        // "taken" | "pending" | "overdue"
    private String notes;
    private int orderIndex;       // for sorting

    public Vaccine() {}            // Required for Firestore

    public Vaccine(String vaccineName, String dose, String dueDate, long dueDateMillis, int orderIndex) {
        this.vaccineName = vaccineName;
        this.dose = dose;
        this.dueDate = dueDate;
        this.dueDateMillis = dueDateMillis;
        this.orderIndex = orderIndex;
        this.status = dueDateMillis <= System.currentTimeMillis() ? STATUS_OVERDUE : STATUS_PENDING;
        this.takenDate = null;
        this.notes = "";
    }

    // ---- Getters & Setters ----
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getVaccineName() { return vaccineName; }
    public void setVaccineName(String vaccineName) { this.vaccineName = vaccineName; }

    public String getDose() { return dose; }
    public void setDose(String dose) { this.dose = dose; }

    public String getDueDate() { return dueDate; }
    public void setDueDate(String dueDate) { this.dueDate = dueDate; }

    public long getDueDateMillis() { return dueDateMillis; }
    public void setDueDateMillis(long dueDateMillis) { this.dueDateMillis = dueDateMillis; }

    public String getTakenDate() { return takenDate; }
    public void setTakenDate(String takenDate) { this.takenDate = takenDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public int getOrderIndex() { return orderIndex; }
    public void setOrderIndex(int orderIndex) { this.orderIndex = orderIndex; }

    public boolean isTaken() { return STATUS_TAKEN.equals(status); }
    public boolean isPending() { return STATUS_PENDING.equals(status); }
    public boolean isOverdue() { return STATUS_OVERDUE.equals(status); }
}
