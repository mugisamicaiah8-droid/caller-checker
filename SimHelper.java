package com.numberlookup.app;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SimHelper {

    public static class Sim {
        public final int subId;
        public final int slot;
        public final String carrier;

        public Sim(int subId, int slot, String carrier) {
            this.subId = subId;
            this.slot = slot;
            this.carrier = carrier;
        }

        public String label() {
            return "SIM " + (slot + 1) + " (" + carrier + ")";
        }
    }

    public static List<Sim> list(Context c) {
        List<Sim> out = new ArrayList<>();
        if (ContextCompat.checkSelfPermission(c, Manifest.permission.READ_PHONE_STATE)
                != PackageManager.PERMISSION_GRANTED) {
            return out;
        }
        try {
            SubscriptionManager sm =
                    (SubscriptionManager) c.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE);
            if (sm == null) return out;
            List<SubscriptionInfo> infos = sm.getActiveSubscriptionInfoList();
            if (infos == null) return out;
            for (SubscriptionInfo i : infos) {
                CharSequence name = i.getCarrierName();
                out.add(new Sim(i.getSubscriptionId(), i.getSimSlotIndex(),
                        name == null ? "Unknown" : name.toString()));
            }
        } catch (SecurityException ignored) {
        }
        return out;
    }

    public static String networkOf(Sim s) {
        String n = s.carrier.toLowerCase(Locale.ROOT);
        if (n.contains("mtn")) return Prefs.MTN;
        if (n.contains("airtel")) return Prefs.AIRTEL;
        return null;
    }

    /** The SIM whose carrier matches the network, or null if none matches. */
    public static Sim pickFor(List<Sim> sims, String network) {
        for (Sim s : sims) {
            if (network.equals(networkOf(s))) return s;
        }
        return null;
    }
}
