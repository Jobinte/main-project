package com.vaccinetracker.utils;

import java.util.HashMap;
import java.util.Map;

/**
 * Local Aadhar dataset for registration name auto-fill.
 * Keys are 16-digit Aadhar numbers with NO spaces.
 * Source: user-provided dummy dataset.
 */
public class AadharDataset {

    private static final Map<String, String> DATA = new HashMap<>();

    static {
        // Format from table: "XXXX XXXX XXXX" = 12 digits (3 groups of 4)
        // BUT the table headers say "16 digit aadhar" so we treat the given numbers as 12-digit
        // and pad, OR use exactly as given sans spaces. Using stripped form as-is.
        DATA.put("483291745621", "Arjun Nair");
        DATA.put("729146831057", "Meera Pillai");
        DATA.put("615928479302", "Rahul Sharma");
        DATA.put("804267152298", "Ananya Iyer");
        DATA.put("593810276641", "Kiran Kumar");
        DATA.put("710488923416", "Sneha Reddy");
        DATA.put("928355017742", "Vikram Singh");
        DATA.put("442167899035", "Pooja Menon");
        DATA.put("377598214460", "Aditya Verma");
        DATA.put("851022436798", "Neha Joshi");
        DATA.put("663214785901", "Rohit Das");
        DATA.put("909433217856", "Kavya Nair");
        DATA.put("518776042219", "Suresh Patel");
        DATA.put("702188953347", "Divya Kapoor");
        DATA.put("481956329074", "Amit Yadav");
        DATA.put("635420197782", "Lakshmi Krishnan");
        DATA.put("849366721540", "Manish Gupta");
        DATA.put("226798045318", "Priya Choudhary");
        DATA.put("774133596820", "Sanjay Mishra");
        DATA.put("590342871196", "Ritu Agarwal");
        DATA.put("318755219004", "Deepak Chauhan");
        DATA.put("661077423895", "Aisha Khan");
        DATA.put("902811476633", "Naveen Babu");
        DATA.put("745238912207", "Harsha Varma");
        DATA.put("556397218849", "Tanya Mehta");
    }

    /**
     * Look up a name from the dataset.
     *
     * @param input Aadhar number as typed by user (spaces allowed, will be stripped)
     * @return Full name, or null if not found
     */
    public static String lookup(String input) {
        if (input == null) return null;
        String digits = input.replaceAll("[^0-9]", "");
        return DATA.get(digits);
    }
}
