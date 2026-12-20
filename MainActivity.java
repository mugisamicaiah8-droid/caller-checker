package com.numberlookup.app;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private TextInputLayout inputLayout;
    private TextInputEditText numberInput;
    private MaterialButtonToggleGroup networkToggle;
    private MaterialButton lookupButton, btnCopy, btnCall, btnSave, btnShare, btnRefresh;
    private LinearProgressIndicator progress;
    private TextView statusText, networkHint, resultName, resultNumber, resultMeta, rawToggle, rawText;
    private MaterialCardView resultCard;

    private Prefs prefs;
    private HistoryStore history;

    private String lastName = "";
    private String lastNumber = "";
    private String pendingNumber = "";
    private boolean busy = false;

    private final ActivityResultLauncher<String[]> permLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
                        == PackageManager.PERMISSION_GRANTED) {
                    startLookup();
                } else {
                    statusText.setText("Phone permission is needed to run USSD codes.");
                }
            });

    private final ActivityResultLauncher<Intent> contactLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) return;
                Uri uri = result.getData().getData();
                if (uri == null) return;
                try (Cursor c = getContentResolver().query(uri,
                        new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER}, null, null, null)) {
                    if (c != null && c.moveToFirst()) numberInput.setText(c.getString(0));
                } catch (Exception ignored) {
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        prefs = new Prefs(this);
        history = new HistoryStore(this);

        inputLayout = findViewById(R.id.inputLayout);
        numberInput = findViewById(R.id.numberInput);
        networkToggle = findViewById(R.id.networkToggle);
        lookupButton = findViewById(R.id.lookupButton);
        progress = findViewById(R.id.progress);
        statusText = findViewById(R.id.statusText);
        networkHint = findViewById(R.id.networkHint);
        resultCard = findViewById(R.id.resultCard);
        resultName = findViewById(R.id.resultName);
        resultNumber = findViewById(R.id.resultNumber);
        resultMeta = findViewById(R.id.resultMeta);
        rawToggle = findViewById(R.id.rawToggle);
        rawText = findViewById(R.id.rawText);
        btnCopy = findViewById(R.id.btnCopy);
        btnCall = findViewById(R.id.btnCall);
        btnSave = findViewById(R.id.btnSave);
        btnShare = findViewById(R.id.btnShare);
        btnRefresh = findViewById(R.id.btnRefresh);

        networkToggle.check(R.id.btnAuto);

        lookupButton.setOnClickListener(v -> onLookupClicked(false));
        btnRefresh.setOnClickListener(v -> onLookupClicked(true));
        numberInput.setOnEditorActionListener((v, actionId, e) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                onLookupClicked(false);
                return true;
            }
            return false;
        });
        numberInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                inputLayout.setError(null);
                updateHint(s.toString());
            }
        });

        inputLayout.setEndIconOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI);
            contactLauncher.launch(i);
        });

        findViewById(R.id.btnPaste).setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip() != null
                    && cm.getPrimaryClip().getItemCount() > 0) {
                ClipData.Item item = cm.getPrimaryClip().getItemAt(0);
                CharSequence t = item.coerceToText(this);
                if (t != null) numberInput.setText(t.toString().trim());
            }
        });

        btnCopy.setOnClickListener(v -> Actions.copy(this, "Name", lastName));
        btnCall.setOnClickListener(v -> Actions.dial(this, lastNumber));
        btnSave.setOnClickListener(v -> Actions.saveContact(this, lastName, lastNumber));
        btnShare.setOnClickListener(v -> Actions.share(this, lastName + "\n" + lastNumber));
        rawToggle.setOnClickListener(v -> {
            boolean show = rawText.getVisibility() != View.VISIBLE;
            rawText.setVisibility(show ? View.VISIBLE : View.GONE);
            rawToggle.setText(show ? "Hide raw reply" : "Show raw reply");
        });

        if (!prefs.disclaimerAccepted()) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Use responsibly")
                    .setMessage("This app asks your mobile money provider for the name registered on a number, "
                            + "the same screen you see before sending money. Use it only for numbers you have a "
                            + "genuine reason to check. Looking people up in bulk or to harass them is not "
                            + "acceptable and may break your provider's terms and Uganda's data protection law.\n\n"
                            + "The app stops before the PIN screen and never enters or stores your PIN.")
                    .setCancelable(false)
                    .setPositiveButton("I understand", (d, w) -> prefs.setDisclaimerAccepted())
                    .setNegativeButton("Exit", (d, w) -> finish())
                    .show();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_history) {
            startActivity(new Intent(this, HistoryActivity.class));
            return true;
        } else if (id == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void updateHint(String text) {
        String local = NumberUtil.toLocal(text);
        if (local == null) {
            networkHint.setText("");
            return;
        }
        String net = NumberUtil.detectNetwork(local);
        networkHint.setText(net == null ? "Network not recognised" : "Looks like an " + Prefs.label(net) + " number");
    }

    private String selectedNetwork() {
        int id = networkToggle.getCheckedButtonId();
        if (id == R.id.btnMtn) return Prefs.MTN;
        if (id == R.id.btnAirtel) return Prefs.AIRTEL;
        return null;
    }

    private void onLookupClicked(boolean forceFresh) {
        if (busy) return;
        String local = NumberUtil.toLocal(String.valueOf(numberInput.getText()));
        if (local == null) {
            inputLayout.setError("Enter a valid Uganda number, e.g. 0772123456");
            return;
        }
        inputLayout.setError(null);
        pendingNumber = local;

        if (!forceFresh && prefs.useCache()) {
            HistoryStore.Entry cached = history.latestFor(local);
            if (cached != null) {
                statusText.setText("");
                showResult(cached.name, local, cached.network, cached.raw, true, cached.time);
                return;
            }
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
                != PackageManager.PERMISSION_GRANTED) {
            permLauncher.launch(new String[]{Manifest.permission.CALL_PHONE, Manifest.permission.READ_PHONE_STATE});
            return;
        }
        startLookup();
    }

    private void startLookup() {
        final String number = pendingNumber;

        String net = selectedNetwork();
        if (net == null) net = NumberUtil.detectNetwork(number);
        List<SimHelper.Sim> sims = SimHelper.list(this);
        if (net == null) {
            String fromSim = sims.isEmpty() ? null : SimHelper.networkOf(sims.get(0));
            net = fromSim != null ? fromSim : Prefs.MTN;
        }
        final String network = net;

        SimHelper.Sim sim = SimHelper.pickFor(sims, network);
        String note = "";
        if (sim == null && !sims.isEmpty()) {
            sim = sims.get(0);
            note = " (no " + Prefs.label(network) + " SIM found, using " + sim.label() + ")";
        }
        final SimHelper.Sim useSim = sim;

        setBusy(true, "Asking " + Prefs.label(network) + "..." + note);
        resultCard.setVisibility(View.GONE);

        UssdEngine.Callback cb = new UssdEngine.Callback() {
            @Override
            public void onResult(String message) {
                long now = System.currentTimeMillis();
                String name = NameParser.parse(message, prefs.customRegex());
                history.add(new HistoryStore.Entry(number, name == null ? "" : name, network, message, now));
                setBusy(false, "");
                showResult(name, number, network, message, false, now);
            }

            @Override
            public void onError(String error) {
                setBusy(false, "");
                showError(error);
            }
        };

        String amount = prefs.amount();
        if (Prefs.MODE_GUIDED.equals(prefs.getMode())) {
            List<String> steps = new ArrayList<>();
            for (String line : prefs.steps(network).split("\n")) {
                String t = fill(line.trim(), number, amount);
                if (!t.isEmpty()) steps.add(t);
            }
            UssdEngine.guided(this, useSim, fill(prefs.startCode(network).trim(), number, amount), steps, cb);
        } else {
            UssdEngine.direct(this, useSim, fill(prefs.directTemplate(network).trim(), number, amount), cb);
        }
    }

    private static String fill(String template, String number, String amount) {
        return template
                .replace("{number}", number)
                .replace("{intl}", NumberUtil.toIntl(number))
                .replace("{amount}", amount);
    }

    private void setBusy(boolean b, String status) {
        busy = b;
        lookupButton.setEnabled(!b);
        progress.setVisibility(b ? View.VISIBLE : View.GONE);
        statusText.setText(status);
    }

    private void showResult(String name, String number, String net, String raw, boolean cached, long time) {
        boolean found = name != null && !name.isEmpty();
        lastName = found ? name : "";
        lastNumber = number;

        resultCard.setVisibility(View.VISIBLE);
        resultName.setText(found ? name : "No name found");
        resultNumber.setText(NumberUtil.pretty(number));
        String when = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(time));
        resultMeta.setText(Prefs.label(net) + " | " + when + (cached ? " | saved result" : ""));

        btnCopy.setEnabled(found);
        btnSave.setEnabled(found);
        btnShare.setEnabled(found);
        btnRefresh.setVisibility(cached ? View.VISIBLE : View.GONE);

        rawText.setText(raw == null || raw.isEmpty() ? "(no raw reply stored)" : raw);
        rawText.setVisibility(View.GONE);
        rawToggle.setText("Show raw reply");

        if (!found) {
            statusText.setText("The reply had no name I could recognise. Open the raw reply, or edit the "
                    + "name pattern and menu steps in Settings.");
        }
    }

    private void showError(String error) {
        if (UssdEngine.ERR_ACCESSIBILITY.equals(error)) {
            statusText.setText("Guided mode needs the accessibility service turned on.");
            Snackbar.make(findViewById(android.R.id.content), "Turn on Owner Lookup in Accessibility",
                            Snackbar.LENGTH_LONG)
                    .setAction("Open", v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                    .show();
        } else {
            statusText.setText(error);
        }
    }
}
