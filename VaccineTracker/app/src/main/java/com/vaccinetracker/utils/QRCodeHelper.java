package com.vaccinetracker.utils;

import android.graphics.Bitmap;
import android.graphics.Color;

import com.google.gson.Gson;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.vaccinetracker.models.Patient;
import com.vaccinetracker.models.Vaccine;

import java.util.HashMap;
import java.util.Map;

public class QRCodeHelper {

    private static final int QR_SIZE = 512; // pixels

    /**
     * Generates a QR code bitmap encoding patient + next vaccine info as JSON.
     */
    public static Bitmap generateQRCode(Patient patient, Vaccine nextVaccine, String uid) {
        // Build payload JSON
        Map<String, String> payload = new HashMap<>();
        payload.put("uid",           uid);
        payload.put("patientId",     patient.getId());
        payload.put("patientName",   patient.getName());
        payload.put("dob",           patient.getDob());
        payload.put("gender",        patient.getGender());
        payload.put("bloodGroup",    patient.getBloodGroup());
        payload.put("parentName",    patient.getParentName());
        payload.put("parentPhone",   patient.getParentPhone());

        if (nextVaccine != null) {
            payload.put("nextVaccine",   nextVaccine.getVaccineName() + " — " + nextVaccine.getDose());
            payload.put("nextVaccineDue", nextVaccine.getDueDate());
            payload.put("vaccineId",      nextVaccine.getId() != null ? nextVaccine.getId() : "");
        }

        String json = new Gson().toJson(payload);

        // Encode hints
        Map<EncodeHintType, Object> hints = new HashMap<>();
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H);
        hints.put(EncodeHintType.MARGIN, 2);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");

        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix bitMatrix = writer.encode(json, BarcodeFormat.QR_CODE, QR_SIZE, QR_SIZE, hints);

            Bitmap bmp = Bitmap.createBitmap(QR_SIZE, QR_SIZE, Bitmap.Config.RGB_565);
            for (int x = 0; x < QR_SIZE; x++) {
                for (int y = 0; y < QR_SIZE; y++) {
                    bmp.setPixel(x, y, bitMatrix.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }
            return bmp;
        } catch (WriterException e) {
            e.printStackTrace();
            return null;
        }
    }
}
