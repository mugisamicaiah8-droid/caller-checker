package com.numberlookup.app;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;

public class SettingsActivity extends AppCompatActivity {

    private Prefs prefs;
    private String currentNet = Prefs.MTN;

    private MaterialButtonToggleGroup toggleMode, toggleNet;
    private TextInputEditText editStart, editDirect, editSteps, editAmount, editRegex;
    private SwitchMaterial switchCache;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        prefs = new Prefs(this);

        toggleMode = findViewById(R.id.toggleMode);
        toggleNet = findViewById(R.id.toggleNet);
        editStart = findViewById(R.id.editStart);
        editDirect = findViewById(R.id.editDirect);
        editSteps = findViewById(R.id.editSteps);
        editAmount = findViewById(R.id.editAmount);
        editRegex = findViewById(R.id.editRegex);
        switchCache = findViewById(R.id.switchCache);

        toggleMode.check(Prefs.MODE_GUIDED.equals(prefs.getMode()) ? R.id.btnGuided : R.id.btnDirect);
        editAmount.setText(prefs.amount());
        editRegex.setText(prefs.customRegex());
        switchCache.setChecked(prefs.useCache());

        toggleNet.check(R.id.btnNetMtn);
        loadNetwork(currentNet);
        toggleNet.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            saveNetwork();
            currentNet = checkedId == R.id.btnNetAirtel ? Prefs.AIRTEL : Prefs.MTN;
            loadNetwork(currentNet);
        });

        findViewById(R.id.btnAccessibility).setOnClickListener(
                v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        findViewById(R.id.btnSave).setOnClickListener(v -> {
            saveAll();
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnReset).setOnClickListener(v -> {
            prefs.resetNetwork(currentNet);
            loadNetwork(currentNet);
            Toast.makeText(this, "Reset " + Prefs.label(currentNet), Toast.LENGTH_SHORT).show();
        });
    }

    private void loadNetwork(String net) {
        editStart.setText(prefs.startCode(net));
        editDirect.setText(prefs.directTemplate(net));
        editSteps.setText(prefs.steps(net));
    }

    private void saveNetwork() {
        prefs.setNetwork(currentNet,
                String.valueOf(editStart.getText()).trim(),
                String.valueOf(editDirect.getText()).trim(),
                String.valueOf(editSteps.getText()));
    }

    private void saveAll() {
        saveNetwork();
        prefs.setMode(toggleMode.getCheckedButtonId() == R.id.btnGuided ? Prefs.MODE_GUIDED : Prefs.MODE_DIRECT);
        String amount = String.valueOf(editAmount.getText()).trim();
        prefs.setAmount(amount.isEmpty() ? "1000" : amount);
        prefs.setCustomRegex(String.valueOf(editRegex.getText()).trim());
        prefs.setUseCache(switchCache.isChecked());
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveAll();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
