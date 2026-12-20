package com.numberlookup.app;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.ContactsContract;
import android.widget.Toast;

public class Actions {

    public static void copy(Context c, String label, String text) {
        ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null) return;
        cm.setPrimaryClip(ClipData.newPlainText(label, text));
        Toast.makeText(c, "Copied", Toast.LENGTH_SHORT).show();
    }

    /** Opens the dialer with the number filled in. The user still has to press call. */
    public static void dial(Context c, String number) {
        start(c, new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + number)));
    }

    public static void saveContact(Context c, String name, String number) {
        Intent i = new Intent(ContactsContract.Intents.Insert.ACTION);
        i.setType(ContactsContract.RawContacts.CONTENT_TYPE);
        i.putExtra(ContactsContract.Intents.Insert.NAME, name);
        i.putExtra(ContactsContract.Intents.Insert.PHONE, number);
        start(c, i);
    }

    public static void share(Context c, String text) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, text);
        start(c, Intent.createChooser(i, "Share"));
    }

    private static void start(Context c, Intent i) {
        try {
            c.startActivity(i);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(c, "No app available for that action", Toast.LENGTH_SHORT).show();
        }
    }
}
