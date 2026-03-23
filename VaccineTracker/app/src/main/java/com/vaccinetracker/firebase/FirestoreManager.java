package com.vaccinetracker.firebase;

import android.util.Log;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;
import com.vaccinetracker.models.Patient;
import com.vaccinetracker.models.Vaccine;
import com.vaccinetracker.utils.VaccineScheduleHelper;

import java.util.List;

public class FirestoreManager {
    private static final String TAG = "FirestoreManager";
    private static final String USERS_COL = "users";
    private static final String PATIENTS_COL = "patients";
    private static final String VACCINES_COL = "vaccines";
    private static final String TOKENS_COL = "tokens";

    private final FirebaseFirestore db;
    private static FirestoreManager instance;

    private FirestoreManager() {
        db = FirebaseFirestore.getInstance();
    }

    public static FirestoreManager getInstance() {
        if (instance == null) instance = new FirestoreManager();
        return instance;
    }

    // ---- Patient CRUD ----

    public interface OnCompleteListener {
        void onSuccess(String docId);
        void onFailure(Exception e);
    }

    public interface OnPatientsLoadedListener {
        void onLoaded(List<Patient> patients);
        void onError(Exception e);
    }

    public interface OnVaccinesLoadedListener {
        void onLoaded(List<Vaccine> vaccines);
        void onError(Exception e);
    }

    /**
     * Saves a new patient and auto-generates vaccine schedule as sub-collection.
     */
    public void addPatient(String uid, Patient patient, OnCompleteListener listener) {
        DocumentReference patRef = db.collection(USERS_COL)
                .document(uid)
                .collection(PATIENTS_COL)
                .document();

        patient.setId(patRef.getId());

        patRef.set(patient)
                .addOnSuccessListener(unused -> {
                    // Generate vaccine schedule
                    List<Vaccine> vaccines = VaccineScheduleHelper.generateSchedule(patient.getDobMillis());
                    saveVaccineSchedule(uid, patRef.getId(), vaccines,
                            () -> listener.onSuccess(patRef.getId()),
                            listener::onFailure);
                })
                .addOnFailureListener(listener::onFailure);
    }

    /**
     * Saves a batch of vaccines as sub-documents under the patient.
     */
    private void saveVaccineSchedule(String uid, String patientId, List<Vaccine> vaccines,
                                     Runnable onSuccess, java.util.function.Consumer<Exception> onError) {
        WriteBatch batch = db.batch();
        for (Vaccine v : vaccines) {
            DocumentReference vRef = db.collection(USERS_COL)
                    .document(uid)
                    .collection(PATIENTS_COL)
                    .document(patientId)
                    .collection(VACCINES_COL)
                    .document();
            v.setId(vRef.getId());
            batch.set(vRef, v);
        }
        batch.commit()
                .addOnSuccessListener(unused -> onSuccess.run())
                .addOnFailureListener(onError::accept);
    }

    /**
     * Real-time listener for patient list changes.
     */
    public ListenerRegistration listenToPatients(String uid, OnPatientsLoadedListener listener) {
        return db.collection(USERS_COL)
                .document(uid)
                .collection(PATIENTS_COL)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        listener.onError(e);
                        return;
                    }
                    if (snapshots != null) {
                        List<Patient> list = snapshots.toObjects(Patient.class);
                        // Re-attach Firestore ID (not auto-mapped)
                        for (int i = 0; i < list.size(); i++) {
                            list.get(i).setId(snapshots.getDocuments().get(i).getId());
                        }
                        listener.onLoaded(list);
                    }
                });
    }

    /**
     * Real-time listener for a patient's vaccine schedule.
     */
    public ListenerRegistration listenToVaccines(String uid, String patientId,
                                                  OnVaccinesLoadedListener listener) {
        return db.collection(USERS_COL)
                .document(uid)
                .collection(PATIENTS_COL)
                .document(patientId)
                .collection(VACCINES_COL)
                .orderBy("orderIndex")
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) { listener.onError(e); return; }
                    if (snapshots != null) {
                        List<Vaccine> list = snapshots.toObjects(Vaccine.class);
                        for (int i = 0; i < list.size(); i++) {
                            list.get(i).setId(snapshots.getDocuments().get(i).getId());
                        }
                        listener.onLoaded(list);
                    }
                });
    }

    /**
     * Marks a vaccine as taken from the Android app side.
     */
    public void markVaccineTaken(String uid, String patientId, String vaccineId,
                                  String takenDateStr, OnCompleteListener listener) {
        db.collection(USERS_COL)
                .document(uid)
                .collection(PATIENTS_COL)
                .document(patientId)
                .collection(VACCINES_COL)
                .document(vaccineId)
                .update("status", Vaccine.STATUS_TAKEN,
                        "takenDate", takenDateStr)
                .addOnSuccessListener(unused -> listener.onSuccess(vaccineId))
                .addOnFailureListener(listener::onFailure);
    }

    /**
     * Returns the top-level tokens collection path.
     */
    public Query getWaitingTokensQuery() {
        return db.collection(TOKENS_COL)
                .whereEqualTo("status", "waiting")
                .orderBy("generatedAt");
    }

    public FirebaseFirestore getDb() { return db; }
}
