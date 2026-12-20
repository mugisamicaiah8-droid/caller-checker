package com.numberlookup.app;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    public static final String MTN = "MTN";
    public static final String AIRTEL = "AIRTEL";
    public static final String MODE_DIRECT = "direct";
    public static final String MODE_GUIDED = "guided";

    private final SharedPreferences sp;

    public Prefs(Context c) {
        sp = c.getSharedPreferences("lookup_prefs", Context.MODE_PRIVATE);
    }

    public static String label(String net) {
        if (AIRTEL.equals(net)) return "Airtel";
        if (MTN.equals(net)) return "MTN";
        return "Unknown";
    }

    public String getMode() { return sp.getString("mode", MODE_DIRECT); }
    public void setMode(String m) { sp.edit().putString("mode", m).apply(); }

    public String amount() { return sp.getString("amount", "1000"); }
    public void setAmount(String a) { sp.edit().putString("amount", a).apply(); }

    public boolean useCache() { return sp.getBoolean("cache", true); }
    public void setUseCache(boolean b) { sp.edit().putBoolean("cache", b).apply(); }

    public String customRegex() { return sp.getString("regex", ""); }
    public void setCustomRegex(String r) { sp.edit().putString("regex", r).apply(); }

    public boolean disclaimerAccepted() { return sp.getBoolean("disclaimer", false); }
    public void setDisclaimerAccepted() { sp.edit().putBoolean("disclaimer", true).apply(); }

    public String startCode(String net) { return sp.getString(net + "_start", defStart(net)); }
    public String directTemplate(String net) { return sp.getString(net + "_direct", defDirect(net)); }
    public String steps(String net) { return sp.getString(net + "_steps", defSteps(net)); }

    public void setNetwork(String net, String start, String direct, String steps) {
        sp.edit()
                .putString(net + "_start", start)
                .putString(net + "_direct", direct)
                .putString(net + "_steps", steps)
                .apply();
    }

    public void resetNetwork(String net) {
        sp.edit()
                .remove(net + "_start")
                .remove(net + "_direct")
                .remove(net + "_steps")
                .apply();
    }

    public static String defStart(String net) { return AIRTEL.equals(net) ? "*185#" : "*165#"; }

    public static String defDirect(String net) {
        return AIRTEL.equals(net) ? "*185*1*1*{number}*{amount}#" : "*165*1*1*{number}*{amount}#";
    }

    public static String defSteps(String net) { return "1\n1\n{number}\n{amount}"; }
}
