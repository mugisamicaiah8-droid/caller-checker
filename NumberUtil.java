package com.numberlookup.app;

public class NumberUtil {

    /** Returns a Uganda local number like 0772123456, or null if the input is not valid. */
    public static String toLocal(String input) {
        if (input == null) return null;
        String d = input.replaceAll("[^0-9]", "");
        if (d.startsWith("256") && d.length() == 12) {
            d = "0" + d.substring(3);
        } else if (d.length() == 9 && !d.startsWith("0")) {
            d = "0" + d;
        }
        if (d.length() == 10 && d.startsWith("0")) return d;
        return null;
    }

    public static String toIntl(String local) {
        return "256" + local.substring(1);
    }

    public static String pretty(String local) {
        if (local == null || local.length() != 10) return local;
        return local.substring(0, 4) + " " + local.substring(4, 7) + " " + local.substring(7);
    }

    /** Guess the network from the number prefix. Returns Prefs.MTN, Prefs.AIRTEL or null. */
    public static String detectNetwork(String local) {
        if (local == null || local.length() < 3) return null;
        String p = local.substring(0, 3);
        if (p.equals("077") || p.equals("078") || p.equals("076")) return Prefs.MTN;
        if (p.equals("070") || p.equals("075") || p.equals("074")) return Prefs.AIRTEL;
        return null;
    }
}
