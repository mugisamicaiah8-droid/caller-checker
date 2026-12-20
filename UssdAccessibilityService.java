package com.numberlookup.app;

import android.accessibilityservice.AccessibilityService;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Only does anything while a lookup session is active. It reads the USSD dialog shown by the
 * phone app, types the next answer, and when the menu runs out (or a PIN prompt appears) it
 * reads the text and presses Cancel. It never types anything on a PIN screen.
 */
public class UssdAccessibilityService extends AccessibilityService {

    private static final long SESSION_TIMEOUT_MS = 45000;
    private static final long SETTLE_DELAY_MS = 700;
    private static final Pattern PIN_PROMPT =
            Pattern.compile("\\b(pin|password|passcode)\\b", Pattern.CASE_INSENSITIVE);
    private static final List<String> POSITIVE =
            Arrays.asList("send", "ok", "reply", "submit", "yes", "continue");
    private static final List<String> NEGATIVE =
            Arrays.asList("cancel", "dismiss", "close", "no", "exit");

    private static final Handler HANDLER = new Handler(Looper.getMainLooper());

    private static class Session {
        final List<String> steps;
        final UssdEngine.Callback callback;
        int index = 0;
        String lastHandled = null;

        Session(List<String> steps, UssdEngine.Callback callback) {
            this.steps = steps;
            this.callback = callback;
        }
    }

    private static Session session;
    private static Runnable timeoutRunnable;

    private final Runnable processRunnable = this::process;

    static void begin(List<String> steps, UssdEngine.Callback cb) {
        if (session != null) finish(session, null, "Cancelled by a new lookup.");
        final Session s = new Session(steps, cb);
        session = s;
        timeoutRunnable = () -> finish(s, null, "Timed out waiting for the network reply.");
        HANDLER.postDelayed(timeoutRunnable, SESSION_TIMEOUT_MS);
    }

    static void cancelActive() {
        session = null;
        if (timeoutRunnable != null) HANDLER.removeCallbacks(timeoutRunnable);
        timeoutRunnable = null;
    }

    private static void finish(Session s, String message, String error) {
        if (session != s) return;
        cancelActive();
        if (error != null) s.callback.onError(error);
        else s.callback.onResult(message);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (session == null || event == null) return;
        CharSequence pkg = event.getPackageName();
        if (pkg == null || !isPhonePackage(pkg.toString())) return;
        HANDLER.removeCallbacks(processRunnable);
        HANDLER.postDelayed(processRunnable, SETTLE_DELAY_MS);
    }

    @Override
    public void onInterrupt() {
    }

    private static boolean isPhonePackage(String p) {
        String l = p.toLowerCase(Locale.ROOT);
        return l.contains("phone") || l.contains("telecom") || l.contains("dialer") || l.contains("incallui");
    }

    private void process() {
        Session s = session;
        if (s == null) return;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        CharSequence rootPkg = root.getPackageName();
        if (rootPkg == null || !isPhonePackage(rootPkg.toString())) return;

        StringBuilder msg = new StringBuilder();
        List<AccessibilityNodeInfo> edits = new ArrayList<>();
        List<AccessibilityNodeInfo> buttons = new ArrayList<>();
        collect(root, msg, edits, buttons);

        String message = msg.toString().trim();
        // "USSD code running..." has no buttons yet: wait for the real dialog.
        if (message.isEmpty() || buttons.isEmpty()) return;
        if (message.equals(s.lastHandled)) return;

        boolean pinPrompt = PIN_PROMPT.matcher(message).find();

        if (!pinPrompt && s.index < s.steps.size() && !edits.isEmpty()) {
            String value = s.steps.get(s.index++);
            s.lastHandled = message;
            setText(edits.get(0), value);
            AccessibilityNodeInfo send = findButton(buttons, POSITIVE);
            if (send == null) send = buttons.get(buttons.size() - 1);
            send.performAction(AccessibilityNodeInfo.ACTION_CLICK);
            return;
        }

        // Final screen: read it, then close it without sending anything.
        s.lastHandled = message;
        AccessibilityNodeInfo dismiss = findButton(buttons, NEGATIVE);
        if (dismiss != null) {
            dismiss.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        } else if (!pinPrompt) {
            buttons.get(0).performAction(AccessibilityNodeInfo.ACTION_CLICK);
        } else {
            performGlobalAction(GLOBAL_ACTION_BACK);
        }
        finish(s, message, null);
    }

    private void collect(AccessibilityNodeInfo n, StringBuilder msg,
                         List<AccessibilityNodeInfo> edits, List<AccessibilityNodeInfo> buttons) {
        if (n == null) return;
        CharSequence cls = n.getClassName();
        String c = cls == null ? "" : cls.toString();
        if (c.contains("EditText")) {
            edits.add(n);
        } else if (c.contains("Button")) {
            buttons.add(n);
        } else if (c.contains("TextView") && n.getText() != null) {
            msg.append(n.getText()).append('\n');
        }
        for (int i = 0; i < n.getChildCount(); i++) {
            collect(n.getChild(i), msg, edits, buttons);
        }
    }

    private AccessibilityNodeInfo findButton(List<AccessibilityNodeInfo> buttons, List<String> keys) {
        for (AccessibilityNodeInfo b : buttons) {
            CharSequence t = b.getText();
            if (t == null) continue;
            String l = t.toString().trim().toLowerCase(Locale.ROOT);
            if (keys.contains(l)) return b;
        }
        return null;
    }

    private void setText(AccessibilityNodeInfo node, String value) {
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value);
        node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
    }
}
