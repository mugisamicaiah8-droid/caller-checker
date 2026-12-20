package com.numberlookup.app;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.telecom.PhoneAccountHandle;
import android.telecom.TelecomManager;
import android.telephony.TelephonyManager;

import androidx.core.content.ContextCompat;

import java.util.List;

/** Two ways to run a USSD code: direct (one string) or guided (step by step). */
public class UssdEngine {

    public static final String ERR_ACCESSIBILITY = "ERR_ACCESSIBILITY";

    public interface Callback {
        void onResult(String message);

        void onError(String error);
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    /** Sends one USSD string through the system API and returns the first reply. */
    public static void direct(Context ctx, SimHelper.Sim sim, String code, final Callback cb) {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.CALL_PHONE)
                != PackageManager.PERMISSION_GRANTED) {
            cb.onError("Phone permission is needed to run USSD codes.");
            return;
        }
        if (!code.startsWith("*") || !code.endsWith("#")) {
            cb.onError("The direct code must start with * and end with #. Check Settings.");
            return;
        }
        TelephonyManager tm = (TelephonyManager) ctx.getSystemService(Context.TELEPHONY_SERVICE);
        if (tm == null) {
            cb.onError("This device has no telephony service.");
            return;
        }
        if (sim != null) tm = tm.createForSubscriptionId(sim.subId);

        final boolean[] done = {false};
        final Runnable timeout = () -> {
            if (!done[0]) {
                done[0] = true;
                cb.onError("Timed out waiting for the network reply.");
            }
        };
        MAIN.postDelayed(timeout, 30000);

        try {
            tm.sendUssdRequest(code, new TelephonyManager.UssdResponseCallback() {
                @Override
                public void onReceiveUssdResponse(TelephonyManager t, String request, CharSequence response) {
                    if (done[0]) return;
                    done[0] = true;
                    MAIN.removeCallbacks(timeout);
                    cb.onResult(response == null ? "" : response.toString());
                }

                @Override
                public void onReceiveUssdResponseFailed(TelephonyManager t, String request, int failureCode) {
                    if (done[0]) return;
                    done[0] = true;
                    MAIN.removeCallbacks(timeout);
                    String why = failureCode == TelephonyManager.USSD_ERROR_SERVICE_UNAVAIL
                            ? "The USSD service is unavailable. Check your signal."
                            : "The network rejected the code (error " + failureCode
                            + "). Try Guided mode or check the code in Settings.";
                    cb.onError(why);
                }
            }, MAIN);
        } catch (SecurityException e) {
            done[0] = true;
            MAIN.removeCallbacks(timeout);
            cb.onError("Permission denied while sending the USSD request.");
        }
    }

    /** Dials the start code and lets the accessibility service answer each menu. */
    public static void guided(Context ctx, SimHelper.Sim sim, String startCode, List<String> steps, Callback cb) {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.CALL_PHONE)
                != PackageManager.PERMISSION_GRANTED) {
            cb.onError("Phone permission is needed to run USSD codes.");
            return;
        }
        if (!accessibilityEnabled(ctx)) {
            cb.onError(ERR_ACCESSIBILITY);
            return;
        }
        UssdAccessibilityService.begin(steps, cb);

        Intent i = new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(startCode)));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        attachSim(ctx, i, sim);
        try {
            ctx.startActivity(i);
        } catch (Exception e) {
            UssdAccessibilityService.cancelActive();
            cb.onError("Could not start the USSD session: " + e.getMessage());
        }
    }

    private static void attachSim(Context ctx, Intent i, SimHelper.Sim sim) {
        if (sim == null) return;
        try {
            TelecomManager tel = (TelecomManager) ctx.getSystemService(Context.TELECOM_SERVICE);
            if (tel == null) return;
            List<PhoneAccountHandle> accounts = tel.getCallCapablePhoneAccounts();
            if (accounts == null || accounts.isEmpty()) return;
            PhoneAccountHandle chosen = null;
            for (PhoneAccountHandle h : accounts) {
                if (String.valueOf(sim.subId).equals(h.getId())) {
                    chosen = h;
                    break;
                }
            }
            if (chosen == null && sim.slot >= 0 && sim.slot < accounts.size()) {
                chosen = accounts.get(sim.slot);
            }
            if (chosen != null) i.putExtra(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, chosen);
        } catch (SecurityException ignored) {
        }
    }

    public static boolean accessibilityEnabled(Context ctx) {
        String enabled = Settings.Secure.getString(ctx.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null) return false;
        ComponentName cn = new ComponentName(ctx, UssdAccessibilityService.class);
        return enabled.contains(cn.flattenToString()) || enabled.contains(cn.flattenToShortString());
    }
}
