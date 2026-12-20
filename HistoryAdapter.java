package com.numberlookup.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.VH> {

    public interface Listener {
        void onItemClick(HistoryStore.Entry entry);
    }

    private final List<HistoryStore.Entry> all = new ArrayList<>();
    private final List<HistoryStore.Entry> shown = new ArrayList<>();
    private final Listener listener;
    private String query = "";

    public HistoryAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<HistoryStore.Entry> items) {
        all.clear();
        all.addAll(items);
        applyFilter();
    }

    public void filter(String q) {
        query = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        applyFilter();
    }

    public int shownCount() {
        return shown.size();
    }

    private void applyFilter() {
        shown.clear();
        for (HistoryStore.Entry e : all) {
            if (query.isEmpty()
                    || e.name.toLowerCase(Locale.ROOT).contains(query)
                    || e.number.contains(query)) {
                shown.add(e);
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_history, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final HistoryStore.Entry e = shown.get(position);
        h.name.setText(e.name.isEmpty() ? "No name found" : e.name);
        String when = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(e.time));
        h.sub.setText(NumberUtil.pretty(e.number) + " | " + Prefs.label(e.network) + " | " + when);
        h.itemView.setOnClickListener(v -> listener.onItemClick(e));
    }

    @Override
    public int getItemCount() {
        return shown.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView sub;

        VH(View v) {
            super(v);
            name = v.findViewById(R.id.itemName);
            sub = v.findViewById(R.id.itemSub);
        }
    }
}
