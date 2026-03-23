package com.vaccinetracker.utils;

import com.vaccinetracker.models.Vaccine;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Generates the Indian National Immunization Schedule based on a child's date of birth.
 * Each vaccine due date is calculated by adding a fixed offset (in days) to the DOB.
 */
public class VaccineScheduleHelper {

    private static final SimpleDateFormat SDF = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    private static final SimpleDateFormat ISO = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    /** Vaccine entry: name, dose label, days-after-birth */
    private static final Object[][] SCHEDULE = {
        // {name, dose, days_from_birth}
        {"BCG",          "Single Dose",   0},
        {"OPV",          "Birth Dose",    0},
        {"Hepatitis B",  "Birth Dose",    0},
        {"OPV",          "1st Dose",     42},   // 6 weeks
        {"DPT",          "1st Dose",     42},
        {"Hepatitis B",  "2nd Dose",     42},
        {"IPV",          "1st Dose",     42},
        {"Rotavirus",    "1st Dose",     42},
        {"PCV",          "1st Dose",     42},
        {"OPV",          "2nd Dose",     70},   // 10 weeks
        {"DPT",          "2nd Dose",     70},
        {"Rotavirus",    "2nd Dose",     70},
        {"OPV",          "3rd Dose",     98},   // 14 weeks
        {"DPT",          "3rd Dose",     98},
        {"Hepatitis B",  "3rd Dose",     98},
        {"IPV",          "2nd Dose",     98},
        {"Rotavirus",    "3rd Dose",     98},
        {"PCV",          "2nd Dose",     98},
        {"OPV",          "Booster",     270},   // 9 months
        {"Measles",      "1st Dose",    270},
        {"Vitamin A",    "1st Dose",    270},
        {"DPT",          "Booster 1",   456},   // 15-18 months
        {"MMR",          "1st Dose",    456},
        {"OPV",          "Booster 2",   456},
        {"IPV",          "Booster",     456},
        {"PCV",          "Booster",     456},
        {"Typhoid",      "Single Dose", 730},   // 24 months (2 years)
        {"Vitamin A",    "2nd Dose",    730},
        {"MMR",          "2nd Dose",    912},   // ~30 months
        {"Varicella",    "1st Dose",    912},
        {"Vitamin A",    "3rd Dose",    912},
        {"DPT",          "Booster 2",  1825},   // 5 years
        {"OPV",          "Booster 3",  1825},
        {"MMR",          "3rd Dose",   1825},
        {"Typhoid",      "Booster",    1825},
        {"Varicella",    "2nd Dose",   1825},
        {"Td",           "Booster",    3650},   // 10 years
        {"Hepatitis A",  "1st Dose",    548},   // 18 months
        {"Hepatitis A",  "2nd Dose",    730},
    };

    /**
     * Generate a complete vaccine schedule list from a given DOB.
     * @param dobMillis Date of birth in milliseconds
     * @return List of Vaccine objects (sorted by due date)
     */
    public static List<Vaccine> generateSchedule(long dobMillis) {
        List<Vaccine> vaccines = new ArrayList<>();
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(dobMillis);

        for (int i = 0; i < SCHEDULE.length; i++) {
            String name     = (String) SCHEDULE[i][0];
            String dose     = (String) SCHEDULE[i][1];
            int daysOffset  = (int)    SCHEDULE[i][2];

            Calendar dueCal = Calendar.getInstance();
            dueCal.setTimeInMillis(dobMillis);
            dueCal.add(Calendar.DAY_OF_YEAR, daysOffset);

            long dueMillis     = dueCal.getTimeInMillis();
            String dueDateStr  = SDF.format(new Date(dueMillis));

            // Status: taken = false initially; overdue if due date passed
            String status;
            if (dueMillis < System.currentTimeMillis()) {
                status = Vaccine.STATUS_OVERDUE;
            } else {
                status = Vaccine.STATUS_PENDING;
            }

            Vaccine v = new Vaccine(name, dose, dueDateStr, dueMillis, i);
            v.setStatus(status);
            vaccines.add(v);
        }

        // Sort by due date
        vaccines.sort((a, b) -> Long.compare(a.getDueDateMillis(), b.getDueDateMillis()));
        return vaccines;
    }

    /**
     * Returns the next pending or overdue vaccine in the schedule.
     */
    public static Vaccine getNextVaccine(List<Vaccine> vaccines) {
        Vaccine earliest = null;
        for (Vaccine v : vaccines) {
            if (!v.isTaken()) {
                if (earliest == null || v.getDueDateMillis() < earliest.getDueDateMillis()) {
                    earliest = v;
                }
            }
        }
        return earliest;
    }

    /**
     * Returns a human-readable "X days" or "today" string for a due date.
     */
    public static String getDaysLabel(long dueDateMillis) {
        long now = System.currentTimeMillis();
        long diff = dueDateMillis - now;
        long days = diff / (1000 * 60 * 60 * 24);

        if (days < 0) {
            return Math.abs(days) + " days overdue";
        } else if (days == 0) {
            return "Today!";
        } else if (days == 1) {
            return "Tomorrow";
        } else {
            return days + " days left";
        }
    }
}
