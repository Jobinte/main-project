package com.vaccinetracker.utils;

import java.util.HashMap;
import java.util.Map;

/**
 * Aadhar dataset — maps 12-digit Aadhar numbers to full names.
 * Add more entries as needed.
 */
public class AadharDataset {

    private static final Map<String, String> DATA = new HashMap<>();

    static {
        DATA.put("483291745621", "Arjun Sharma");
        DATA.put("512384760293", "Priya Nair");
        DATA.put("674839201847", "Mohammed Irfan");
        DATA.put("392847561038", "Sunita Devi");
        DATA.put("748392015647", "Rajesh Kumar");
        DATA.put("261847392058", "Ananya Pillai");
        DATA.put("583920471836", "Vikram Singh");
        DATA.put("194837562094", "Deepa Menon");
        DATA.put("936284710583", "Suresh Babu");
        DATA.put("471028394756", "Kavitha Rao");
        DATA.put("829374016285", "Arun Krishnan");
        DATA.put("650193847265", "Meera Thomas");
        DATA.put("318274950631", "Rahul Verma");
        DATA.put("749302816475", "Divya Reddy");
        DATA.put("562019384728", "Sunil Mathew");
        DATA.put("103847562938", "Lakshmi Iyer");
        DATA.put("847362019485", "Aditya Patel");
        DATA.put("293847016582", "Swathi Nambiar");
        DATA.put("671829304756", "Karthik Nair");
        DATA.put("384756019283", "Anjali Sree");
    }

    /**
     * Look up a name by Aadhar number.
     * @param aadhar 12-digit numeric string (no spaces)
     * @return full name if found, null otherwise
     */
    public static String lookup(String aadhar) {
        if (aadhar == null) return null;
        return DATA.get(aadhar.trim());
    }
}
