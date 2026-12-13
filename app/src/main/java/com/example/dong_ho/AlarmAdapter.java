package com.example.dong_ho;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.List;

public class AlarmAdapter extends RecyclerView.Adapter<AlarmAdapter.ViewHolder> {

    private final List<AlarmFragment.AlarmItem> items;
    private final OnAlarmActionListener listener;

    public interface OnAlarmActionListener {
        void onToggle(int position, boolean isEnabled);
        void onDelete(int position);
        void onSoundClick(int position);
        void onTimeClick(int position);
    }

    public AlarmAdapter(List<AlarmFragment.AlarmItem> items, OnAlarmActionListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_alarm, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AlarmFragment.AlarmItem item = items.get(position);

        holder.tvAlarmTime.setText(item.timeText);
        holder.tvAlarmSound.setText(item.soundTitle != null ? item.soundTitle : "Bình Minh");

        int timeColor = ContextCompat.getColor(holder.itemView.getContext(),
                item.isEnabled ? R.color.clock_text_primary : R.color.clock_text_secondary);
        holder.tvAlarmTime.setTextColor(timeColor);
        holder.tvAlarmStatus.setText(item.isEnabled ? "Đang bật \u00B7 Nhấn giờ để sửa" : "Đã tắt \u00B7 Nhấn giờ để sửa");

        holder.switchAlarm.setOnCheckedChangeListener(null);
        holder.switchAlarm.setChecked(item.isEnabled);

        holder.switchAlarm.setOnCheckedChangeListener((buttonView, isChecked) -> {
            int pos = holder.getAdapterPosition();
            if (listener != null && pos != RecyclerView.NO_POSITION) {
                listener.onToggle(pos, isChecked);
            }
        });

        holder.btnDelete.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (listener != null && pos != RecyclerView.NO_POSITION) {
                listener.onDelete(pos);
            }
        });

        holder.layoutSoundPicker.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (listener != null && pos != RecyclerView.NO_POSITION) {
                listener.onSoundClick(pos);
            }
        });

        holder.tvAlarmTime.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (listener != null && pos != RecyclerView.NO_POSITION) {
                listener.onTimeClick(pos);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvAlarmTime;
        TextView tvAlarmStatus;
        TextView tvAlarmSound;
        View layoutSoundPicker;
        MaterialSwitch switchAlarm;
        ImageButton btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAlarmTime = itemView.findViewById(R.id.tvAlarmTime);
            tvAlarmStatus = itemView.findViewById(R.id.tvAlarmStatus);
            tvAlarmSound = itemView.findViewById(R.id.tvAlarmSound);
            layoutSoundPicker = itemView.findViewById(R.id.layoutSoundPicker);
            switchAlarm = itemView.findViewById(R.id.switchAlarm);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
