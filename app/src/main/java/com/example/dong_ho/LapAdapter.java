package com.example.dong_ho;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

public class LapAdapter extends RecyclerView.Adapter<LapAdapter.ViewHolder> {

    public static class LapItem {
        public final int lapNumber;
        public final long splitMillis;
        public final long totalMillis;

        public LapItem(int lapNumber, long splitMillis, long totalMillis) {
            this.lapNumber = lapNumber;
            this.splitMillis = splitMillis;
            this.totalMillis = totalMillis;
        }
    }

    private final List<LapItem> laps;
    private long fastestSplit = Long.MAX_VALUE;
    private long slowestSplit = Long.MIN_VALUE;

    public LapAdapter(List<LapItem> laps) {
        this.laps = laps;
    }

    public void recalculateBounds() {
        fastestSplit = Long.MAX_VALUE;
        slowestSplit = Long.MIN_VALUE;
        if (laps.size() >= 2) {
            for (LapItem item : laps) {
                if (item.splitMillis < fastestSplit) fastestSplit = item.splitMillis;
                if (item.splitMillis > slowestSplit) slowestSplit = item.splitMillis;
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_lap, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        LapItem item = laps.get(position);

        holder.tvLapNumber.setText("Vòng " + item.lapNumber);
        holder.tvLapSplit.setText(formatMillis(item.splitMillis));
        holder.tvLapTotal.setText(formatMillis(item.totalMillis));

        int numColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.clock_text_primary);
        if (laps.size() >= 2 && fastestSplit != slowestSplit) {
            if (item.splitMillis == fastestSplit) {
                numColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.clock_lap_fastest);
            } else if (item.splitMillis == slowestSplit) {
                numColor = ContextCompat.getColor(holder.itemView.getContext(), R.color.clock_lap_slowest);
            }
        }
        holder.tvLapNumber.setTextColor(numColor);
        holder.tvLapSplit.setTextColor(numColor);
    }

    private String formatMillis(long millis) {
        int minutes = (int) (millis / 60000);
        int seconds = (int) ((millis % 60000) / 1000);
        int cs = (int) ((millis % 1000) / 10);
        return String.format(Locale.getDefault(), "%02d:%02d.%02d", minutes, seconds, cs);
    }

    @Override
    public int getItemCount() {
        return laps.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvLapNumber, tvLapSplit, tvLapTotal;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvLapNumber = itemView.findViewById(R.id.tvLapNumber);
            tvLapSplit = itemView.findViewById(R.id.tvLapSplit);
            tvLapTotal = itemView.findViewById(R.id.tvLapTotal);
        }
    }
}
