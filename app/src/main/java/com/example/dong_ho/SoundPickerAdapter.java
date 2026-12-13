package com.example.dong_ho;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.List;

public class SoundPickerAdapter extends RecyclerView.Adapter<SoundPickerAdapter.ViewHolder> {

    private final List<AlarmSound> sounds;
    private String selectedSoundId;
    private String previewingSoundId = null;
    private final OnSoundClickListener listener;

    public interface OnSoundClickListener {
        void onSoundSelected(AlarmSound sound);
        void onTogglePreview(AlarmSound sound, boolean isCurrentlyPlaying);
    }

    public SoundPickerAdapter(List<AlarmSound> sounds, String initialSelectedId, OnSoundClickListener listener) {
        this.sounds = sounds;
        this.selectedSoundId = initialSelectedId;
        this.listener = listener;
    }

    public void setSelectedSoundId(String soundId) {
        this.selectedSoundId = soundId;
        notifyDataSetChanged();
    }

    public void setPreviewingSoundId(String soundId) {
        this.previewingSoundId = soundId;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_sound_choice, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AlarmSound sound = sounds.get(position);

        holder.tvSoundTitle.setText(sound.getTitle());
        holder.tvSoundDesc.setText(sound.getDescription());

        boolean isSelected = sound.getId().equals(selectedSoundId);
        holder.rbSoundSelected.setChecked(isSelected);

        boolean isPreviewing = sound.getId().equals(previewingSoundId);
        holder.btnPreviewSound.setIconResource(isPreviewing ? R.drawable.ic_stop : R.drawable.ic_play);

        holder.itemView.setOnClickListener(v -> {
            selectedSoundId = sound.getId();
            notifyDataSetChanged();
            if (listener != null) {
                listener.onSoundSelected(sound);
            }
        });

        holder.btnPreviewSound.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTogglePreview(sound, isPreviewing);
            }
        });
    }

    @Override
    public int getItemCount() {
        return sounds.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        RadioButton rbSoundSelected;
        TextView tvSoundTitle;
        TextView tvSoundDesc;
        MaterialButton btnPreviewSound;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            rbSoundSelected = itemView.findViewById(R.id.rbSoundSelected);
            tvSoundTitle = itemView.findViewById(R.id.tvSoundTitle);
            tvSoundDesc = itemView.findViewById(R.id.tvSoundDesc);
            btnPreviewSound = itemView.findViewById(R.id.btnPreviewSound);
        }
    }
}
