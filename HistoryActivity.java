package com.numberlookup.app;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    private HistoryStore store;
    private HistoryAdapter adapter;
    private TextView emptyText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        store = new HistoryStore(this);
        emptyText = findViewById(R.id.emptyText);

        adapter = new HistoryAdapter(this::showActions);
        RecyclerView rv = findViewById(R.id.recycler);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        TextInputEditText search = findViewById(R.id.searchInput);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                adapter.filter(s.toString());
                updateEmpty();
            }
        });

        refresh();
    }

    private void refresh() {
        adapter.setItems(store.all());
        updateEmpty();
    }

    private void updateEmpty() {
        emptyText.setVisibility(adapter.shownCount() == 0 ? View.VISIBLE : View.GONE);
    }

    private void showActions(final HistoryStore.Entry e) {
        final boolean hasName = !e.name.isEmpty();
        List<String> labels = new ArrayList<>();
        if (hasName) labels.add("Copy name");
        labels.add("Copy number");
        labels.add("Call (opens dialer)");
        if (hasName) labels.add("Save to contacts");
        labels.add("Delete");
        final String[] items = labels.toArray(new String[0]);

        new MaterialAlertDialogBuilder(this)
                .setTitle(hasName ? e.name : NumberUtil.pretty(e.number))
                .setItems(items, (d, which) -> {
                    String choice = items[which];
                    if (choice.equals("Copy name")) Actions.copy(this, "Name", e.name);
                    else if (choice.equals("Copy number")) Actions.copy(this, "Number", e.number);
                    else if (choice.startsWith("Call")) Actions.dial(this, e.number);
                    else if (choice.equals("Save to contacts")) Actions.saveContact(this, e.name, e.number);
                    else if (choice.equals("Delete")) {
                        store.delete(e);
                        refresh();
                    }
                })
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.history_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        } else if (id == R.id.action_export) {
            StringBuilder sb = new StringBuilder();
            DateFormat df = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
            for (HistoryStore.Entry e : store.all()) {
                sb.append(e.name.isEmpty() ? "(no name)" : e.name)
                        .append(" - ").append(e.number)
                        .append(" (").append(Prefs.label(e.network)).append(", ")
                        .append(df.format(new Date(e.time))).append(")\n");
            }
            if (sb.length() == 0) sb.append("No lookups yet");
            Actions.share(this, sb.toString());
            return true;
        } else if (id == R.id.action_clear) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Clear history?")
                    .setMessage("This removes every saved lookup from this phone.")
                    .setPositiveButton("Clear", (d, w) -> {
                        store.clear();
                        refresh();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
