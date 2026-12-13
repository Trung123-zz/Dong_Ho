package com.example.dong_ho;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import androidx.core.content.ContextCompat;

public class AlarmReceiver extends BroadcastReceiver {

    public static final String ACTION_TRIGGER_ALARM = "com.example.dong_ho.TRIGGER_ALARM";
    public static final String ACTION_DISMISS_ALARM = "com.example.dong_ho.DISMISS_ALARM";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;

        String action = intent.getAction();

        if (ACTION_DISMISS_ALARM.equals(action)) {
            // Dismiss alarm button clicked
            Intent stopIntent = new Intent(context, AlarmService.class);
            stopIntent.setAction(AlarmService.ACTION_STOP_ALARM);
            context.startService(stopIntent);

            NotificationManager notificationManager =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (notificationManager != null) {
                notificationManager.cancelAll();
            }
            return;
        }

        // Alarm trigger event
        String alarmTime = intent.getStringExtra(AlarmService.EXTRA_ALARM_TIME);
        String soundId = intent.getStringExtra(AlarmService.EXTRA_SOUND_ID);
        String soundTitle = intent.getStringExtra(AlarmService.EXTRA_SOUND_TITLE);
        String soundType = intent.getStringExtra(AlarmService.EXTRA_SOUND_TYPE);
        String soundUri = intent.getStringExtra(AlarmService.EXTRA_SOUND_URI);

        Intent serviceIntent = new Intent(context, AlarmService.class);
        serviceIntent.setAction(AlarmService.ACTION_START_ALARM);
        serviceIntent.putExtra(AlarmService.EXTRA_ALARM_TIME, alarmTime);
        serviceIntent.putExtra(AlarmService.EXTRA_SOUND_ID, soundId);
        serviceIntent.putExtra(AlarmService.EXTRA_SOUND_TITLE, soundTitle);
        serviceIntent.putExtra(AlarmService.EXTRA_SOUND_TYPE, soundType);
        serviceIntent.putExtra(AlarmService.EXTRA_SOUND_URI, soundUri);

        try {
            ContextCompat.startForegroundService(context, serviceIntent);
        } catch (Exception e) {
            Log.e("AlarmReceiver", "Failed to start AlarmService foreground", e);
            try {
                context.startService(serviceIntent);
            } catch (Exception ex) {
                Log.e("AlarmReceiver", "Failed to start AlarmService fallback", ex);
            }
        }
    }
}
