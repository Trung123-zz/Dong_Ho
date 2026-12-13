package com.example.dong_ho;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AlarmFragment extends Fragment {

    private static final String PREFS_NAME = "clock_prefs";
    private static final String KEY_ALARMS = "alarms_list";
    private static final String KEY_NEXT_ID = "alarms_next_id";

    private RecyclerView rvAlarms;
    private AlarmAdapter adapter;
    private final List<AlarmItem> alarmList = new ArrayList<>();
    private View cardRingingAlert;
    private View layoutEmptyAlarms;
    private TextView tvNextAlarmInfo;
    private final AlarmSoundPlayer previewPlayer = new AlarmSoundPlayer();

    private final BroadcastReceiver alarmStateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            checkActiveAlarmStatus();
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_alarm, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rvAlarms = view.findViewById(R.id.rvAlarms);
        FloatingActionButton fabAddAlarm = view.findViewById(R.id.fabAddAlarm);
        cardRingingAlert = view.findViewById(R.id.cardRingingAlert);
        layoutEmptyAlarms = view.findViewById(R.id.layoutEmptyAlarms);
        tvNextAlarmInfo = view.findViewById(R.id.tvNextAlarmInfo);
        MaterialButton btnStopActiveAlarm = view.findViewById(R.id.btnStopActiveAlarm);

        btnStopActiveAlarm.setOnClickListener(v -> stopActiveAlarmService());

        loadSavedAlarms();

        adapter = new AlarmAdapter(alarmList, new AlarmAdapter.OnAlarmActionListener() {
            @Override
            public void onToggle(int position, boolean isEnabled) {
                AlarmItem item = alarmList.get(position);
                item.isEnabled = isEnabled;
                if (isEnabled) {
                    scheduleAlarm(item);
                    Toast.makeText(getContext(), "Đã bật báo thức " + item.timeText, Toast.LENGTH_SHORT).show();
                } else {
                    cancelAlarm(item);
                    Toast.makeText(getContext(), "Đã tắt báo thức " + item.timeText, Toast.LENGTH_SHORT).show();
                }
                adapter.notifyItemChanged(position);
                saveAlarms();
                updateNextAlarmBanner();
            }

            @Override
            public void onDelete(int position) {
                AlarmItem removed = alarmList.get(position);
                cancelAlarm(removed);
                alarmList.remove(position);
                adapter.notifyItemRemoved(position);
                saveAlarms();
                updateEmptyAndBanner();
                Toast.makeText(getContext(), "Đã xóa báo thức", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onSoundClick(int position) {
                showSoundPickerDialogForAlarm(position);
            }

            @Override
            public void onTimeClick(int position) {
                showEditTimePicker(position);
            }
        });

        rvAlarms.setLayoutManager(new LinearLayoutManager(getContext()));
        rvAlarms.setAdapter(adapter);

        fabAddAlarm.setOnClickListener(v -> showNewAlarmTimePicker());

        updateEmptyAndBanner();
    }

    @Override
    public void onStart() {
        super.onStart();
        Context context = getContext();
        if (context != null) {
            IntentFilter filter = new IntentFilter(AlarmService.ACTION_ALARM_STATE_CHANGED);
            ContextCompat.registerReceiver(context, alarmStateReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED);
        }
    }

    @Override
    public void onStop() {
        super.onStop();
        Context context = getContext();
        if (context != null) {
            try {
                context.unregisterReceiver(alarmStateReceiver);
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        checkActiveAlarmStatus();
        updateNextAlarmBanner();
    }

    private void checkActiveAlarmStatus() {
        if (cardRingingAlert != null) {
            cardRingingAlert.setVisibility(AlarmService.isRunning() ? View.VISIBLE : View.GONE);
        }
    }

    private void stopActiveAlarmService() {
        Context context = getContext();
        if (context == null) return;

        Intent stopIntent = new Intent(context, AlarmService.class);
        stopIntent.setAction(AlarmService.ACTION_STOP_ALARM);
        context.startService(stopIntent);

        if (cardRingingAlert != null) {
            cardRingingAlert.setVisibility(View.GONE);
        }
        Toast.makeText(context, "Đã tắt chuông báo thức", Toast.LENGTH_SHORT).show();
    }

    private void showNewAlarmTimePicker() {
        Calendar now = Calendar.getInstance();
        int hour = now.get(Calendar.HOUR_OF_DAY);
        int minute = now.get(Calendar.MINUTE);

        TimePickerDialog dialog = new TimePickerDialog(getContext(), (view, hourOfDay, min) -> {
            String timeText = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, min);
            showNewAlarmSoundPicker(hourOfDay, min, timeText);
        }, hour, minute, true);

        dialog.setTitle("Đặt giờ báo thức");
        dialog.show();
    }

    private void showEditTimePicker(int position) {
        if (position < 0 || position >= alarmList.size()) return;
        AlarmItem item = alarmList.get(position);

        TimePickerDialog dialog = new TimePickerDialog(getContext(), (view, hourOfDay, min) -> {
            item.hour = hourOfDay;
            item.minute = min;
            item.timeText = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, min);
            item.isEnabled = true;
            scheduleAlarm(item);
            adapter.notifyItemChanged(position);
            saveAlarms();
            updateNextAlarmBanner();
            Toast.makeText(getContext(), "Đã cập nhật báo thức " + item.timeText, Toast.LENGTH_SHORT).show();
        }, item.hour, item.minute, true);

        dialog.setTitle("Sửa giờ báo thức");
        dialog.show();
    }

    private interface OnSoundConfirmedListener {
        void onSoundConfirmed(AlarmSound selectedSound);
    }

    private void showNewAlarmSoundPicker(int hour, int minute, String timeText) {
        showSoundPickerDialog(
                AlarmSound.ID_CHIME,
                "Lưu báo thức",
                chosenSound -> {
                    Context context = getContext();
                    if (context == null) return;
                    AlarmItem newAlarm = new AlarmItem(
                            generateNextAlarmId(context),
                            hour,
                            minute,
                            timeText,
                            true,
                            chosenSound.getId(),
                            chosenSound.getTitle(),
                            chosenSound.getSoundType(),
                            chosenSound.getUriString()
                    );
                    alarmList.add(newAlarm);
                    int newIndex = alarmList.size() - 1;
                    adapter.notifyItemInserted(newIndex);
                    scheduleAlarm(newAlarm);
                    saveAlarms();
                    updateEmptyAndBanner();
                    Toast.makeText(context, "Đã đặt báo thức " + timeText + " (" + chosenSound.getTitle() + ")", Toast.LENGTH_SHORT).show();
                }
        );
    }

    private void showSoundPickerDialogForAlarm(int position) {
        if (position < 0 || position >= alarmList.size()) return;
        AlarmItem item = alarmList.get(position);
        showSoundPickerDialog(
                item.soundId,
                "Cập nhật",
                chosenSound -> {
                    item.soundId = chosenSound.getId();
                    item.soundTitle = chosenSound.getTitle();
                    item.soundType = chosenSound.getSoundType();
                    item.soundUri = chosenSound.getUriString();

                    adapter.notifyItemChanged(position);
                    saveAlarms();
                    if (item.isEnabled) {
                        scheduleAlarm(item);
                    }
                    Toast.makeText(getContext(), "Đã đổi nhạc chuông: " + item.soundTitle, Toast.LENGTH_SHORT).show();
                }
        );
    }

    private void showSoundPickerDialog(String initialSoundId, String positiveButtonText, OnSoundConfirmedListener listener) {
        Context context = getContext();
        if (context == null) return;

        List<AlarmSound> sounds = AlarmSound.getAvailableSounds(context);
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_sound_picker, null);
        RecyclerView rvSoundChoices = dialogView.findViewById(R.id.rvSoundChoices);
        rvSoundChoices.setLayoutManager(new LinearLayoutManager(context));

        AlarmSound initialSound = sounds.get(0);
        for (AlarmSound s : sounds) {
            if (s.getId().equals(initialSoundId)) {
                initialSound = s;
                break;
            }
        }
        final AlarmSound[] chosenSound = {initialSound};

        final SoundPickerAdapter[] adapterRef = new SoundPickerAdapter[1];
        adapterRef[0] = new SoundPickerAdapter(sounds, chosenSound[0].getId(), new SoundPickerAdapter.OnSoundClickListener() {
            @Override
            public void onSoundSelected(AlarmSound sound) {
                chosenSound[0] = sound;
            }

            @Override
            public void onTogglePreview(AlarmSound sound, boolean isCurrentlyPlaying) {
                if (isCurrentlyPlaying) {
                    previewPlayer.stop();
                    adapterRef[0].setPreviewingSoundId(null);
                } else {
                    adapterRef[0].setPreviewingSoundId(sound.getId());
                    previewPlayer.play(context, sound, false);
                }
            }
        });
        previewPlayer.setOnPlaybackFinishedListener(() -> adapterRef[0].setPreviewingSoundId(null));

        rvSoundChoices.setAdapter(adapterRef[0]);

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setView(dialogView)
                .setPositiveButton(positiveButtonText, (d, which) -> {
                    previewPlayer.stop();
                    previewPlayer.setOnPlaybackFinishedListener(null);
                    if (listener != null) {
                        listener.onSoundConfirmed(chosenSound[0]);
                    }
                })
                .setNegativeButton("Hủy", (d, which) -> {
                    previewPlayer.stop();
                    previewPlayer.setOnPlaybackFinishedListener(null);
                })
                .setOnDismissListener(d -> {
                    previewPlayer.stop();
                    previewPlayer.setOnPlaybackFinishedListener(null);
                })
                .create();

        dialog.show();
    }

    private void updateEmptyAndBanner() {
        if (layoutEmptyAlarms != null) {
            layoutEmptyAlarms.setVisibility(alarmList.isEmpty() ? View.VISIBLE : View.GONE);
        }
        if (rvAlarms != null) {
            rvAlarms.setVisibility(alarmList.isEmpty() ? View.GONE : View.VISIBLE);
        }
        updateNextAlarmBanner();
    }

    private void updateNextAlarmBanner() {
        if (tvNextAlarmInfo == null) return;

        long now = System.currentTimeMillis();
        long minDiff = Long.MAX_VALUE;
        AlarmItem nextItem = null;

        for (AlarmItem item : alarmList) {
            if (!item.isEnabled) continue;
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, item.hour);
            cal.set(Calendar.MINUTE, item.minute);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            if (cal.getTimeInMillis() <= now) {
                cal.add(Calendar.DAY_OF_MONTH, 1);
            }
            long diff = cal.getTimeInMillis() - now;
            if (diff < minDiff) {
                minDiff = diff;
                nextItem = item;
            }
        }

        if (nextItem == null) {
            tvNextAlarmInfo.setText("Chưa có báo thức nào đang bật");
        } else {
            long totalMinutes = (minDiff + 59999) / 60000;
            long hours = totalMinutes / 60;
            long mins = totalMinutes % 60;
            if (hours > 0) {
                tvNextAlarmInfo.setText("Báo thức tiếp theo (" + nextItem.timeText + ") sau " + hours + " giờ " + mins + " phút");
            } else {
                tvNextAlarmInfo.setText("Báo thức tiếp theo (" + nextItem.timeText + ") sau " + mins + " phút");
            }
        }
    }

    private int generateNextAlarmId(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int id = prefs.getInt(KEY_NEXT_ID, 100);
        prefs.edit().putInt(KEY_NEXT_ID, id + 1).apply();
        return id;
    }

    private void loadSavedAlarms() {
        alarmList.clear();
        Context context = getContext();
        if (context == null) return;

        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String jsonStr = prefs.getString(KEY_ALARMS, null);
        if (jsonStr != null) {
            try {
                JSONArray array = new JSONArray(jsonStr);
                for (int i = 0; i < array.length(); i++) {
                    JSONObject obj = array.getJSONObject(i);
                    alarmList.add(new AlarmItem(
                            obj.getInt("id"),
                            obj.getInt("hour"),
                            obj.getInt("minute"),
                            obj.getString("timeText"),
                            obj.getBoolean("isEnabled"),
                            obj.optString("soundId", AlarmSound.ID_CHIME),
                            obj.optString("soundTitle", "Bình Minh (Morning Chime)"),
                            obj.optString("soundType", AlarmSound.TYPE_BUILTIN),
                            obj.isNull("soundUri") ? null : obj.optString("soundUri", null)
                    ));
                }
                return;
            } catch (Exception ignored) {
            }
        }

        // Sample alarms on very first launch (off by default)
        alarmList.add(new AlarmItem(1, 6, 30, "06:30", false,
                AlarmSound.ID_CHIME, "Bình Minh (Morning Chime)", AlarmSound.TYPE_BUILTIN, null));
        alarmList.add(new AlarmItem(2, 7, 0, "07:00", false,
                AlarmSound.ID_ENERGY, "Năng Lượng Sôi Động (Energy Beat)", AlarmSound.TYPE_BUILTIN, null));
        saveAlarms();
    }

    private void saveAlarms() {
        Context context = getContext();
        if (context == null) return;
        try {
            JSONArray array = new JSONArray();
            for (AlarmItem item : alarmList) {
                JSONObject obj = new JSONObject();
                obj.put("id", item.id);
                obj.put("hour", item.hour);
                obj.put("minute", item.minute);
                obj.put("timeText", item.timeText);
                obj.put("isEnabled", item.isEnabled);
                obj.put("soundId", item.soundId);
                obj.put("soundTitle", item.soundTitle);
                obj.put("soundType", item.soundType);
                obj.put("soundUri", item.soundUri);
                array.put(obj);
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_ALARMS, array.toString())
                    .apply();
        } catch (Exception ignored) {
        }
    }

    private void scheduleAlarm(AlarmItem item) {
        Context context = getContext();
        if (context == null) return;

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.setAction(AlarmReceiver.ACTION_TRIGGER_ALARM);
        intent.putExtra(AlarmService.EXTRA_ALARM_TIME, item.timeText);
        intent.putExtra(AlarmService.EXTRA_SOUND_ID, item.soundId);
        intent.putExtra(AlarmService.EXTRA_SOUND_TITLE, item.soundTitle);
        intent.putExtra(AlarmService.EXTRA_SOUND_TYPE, item.soundType);
        intent.putExtra(AlarmService.EXTRA_SOUND_URI, item.soundUri);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                item.id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, item.hour);
        calendar.set(Calendar.MINUTE, item.minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        if (calendar.before(Calendar.getInstance())) {
            calendar.add(Calendar.DAY_OF_MONTH, 1);
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                            calendar.getTimeInMillis(), pendingIntent);
                } else {
                    alarmManager.set(AlarmManager.RTC_WAKEUP,
                            calendar.getTimeInMillis(), pendingIntent);
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                        calendar.getTimeInMillis(), pendingIntent);
            }
        } catch (SecurityException e) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
        }
    }

    private void cancelAlarm(AlarmItem item) {
        Context context = getContext();
        if (context == null) return;

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.setAction(AlarmReceiver.ACTION_TRIGGER_ALARM);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                item.id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        alarmManager.cancel(pendingIntent);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        previewPlayer.stop();
        previewPlayer.setOnPlaybackFinishedListener(null);
    }

    public static class AlarmItem {
        public int id;
        public int hour;
        public int minute;
        public String timeText;
        public boolean isEnabled;
        public String soundId;
        public String soundTitle;
        public String soundType;
        public String soundUri;

        public AlarmItem(int id, int hour, int minute, String timeText, boolean isEnabled,
                         String soundId, String soundTitle, String soundType, String soundUri) {
            this.id = id;
            this.hour = hour;
            this.minute = minute;
            this.timeText = timeText;
            this.isEnabled = isEnabled;
            this.soundId = soundId;
            this.soundTitle = soundTitle;
            this.soundType = soundType;
            this.soundUri = soundUri;
        }
    }
}
