package com.example.dong_ho;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class AlarmService extends Service {

    public static final String ACTION_START_ALARM = "com.example.dong_ho.START_ALARM";
    public static final String ACTION_STOP_ALARM = "com.example.dong_ho.STOP_ALARM";
    public static final String ACTION_ALARM_STATE_CHANGED = "com.example.dong_ho.ALARM_STATE_CHANGED";

    public static final String EXTRA_ALARM_TIME = "extra_alarm_time";
    public static final String EXTRA_SOUND_ID = "extra_sound_id";
    public static final String EXTRA_SOUND_TITLE = "extra_sound_title";
    public static final String EXTRA_SOUND_TYPE = "extra_sound_type";
    public static final String EXTRA_SOUND_URI = "extra_sound_uri";

    private static final String CHANNEL_ID = "alarm_service_channel";
    private static final int NOTIFICATION_ID = 1001;

    private AlarmSoundPlayer soundPlayer;
    private Vibrator vibrator;
    private static volatile boolean isAlarmRunning = false;

    public static boolean isRunning() {
        return isAlarmRunning;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        soundPlayer = new AlarmSoundPlayer();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager vibratorManager = (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            if (vibratorManager != null) {
                vibrator = vibratorManager.getDefaultVibrator();
            }
        } else {
            vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        }

        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }

        String action = intent.getAction();
        if (ACTION_STOP_ALARM.equals(action)) {
            stopAlarm();
            stopSelf();
            return START_NOT_STICKY;
        }

        String alarmTime = intent.getStringExtra(EXTRA_ALARM_TIME);
        if (alarmTime == null) alarmTime = "Báo thức";

        String soundId = intent.getStringExtra(EXTRA_SOUND_ID);
        String soundTitle = intent.getStringExtra(EXTRA_SOUND_TITLE);
        String soundType = intent.getStringExtra(EXTRA_SOUND_TYPE);
        String soundUri = intent.getStringExtra(EXTRA_SOUND_URI);

        if (soundTitle == null || soundTitle.isEmpty()) {
            soundTitle = "Bình Minh";
        }

        isAlarmRunning = true;
        sendBroadcast(new Intent(ACTION_ALARM_STATE_CHANGED).setPackage(getPackageName()));

        Notification notification = buildAlarmNotification(alarmTime, soundTitle);
        startForeground(NOTIFICATION_ID, notification);

        AlarmSound sound = new AlarmSound(soundId, soundTitle, soundType, soundUri, "");
        soundPlayer.play(this, sound, true);

        startVibrating();

        return START_STICKY;
    }

    private void startVibrating() {
        if (vibrator == null) return;
        long[] pattern = {0, 800, 400, 800, 400};
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
        } else {
            vibrator.vibrate(pattern, 0);
        }
    }

    private void stopVibrating() {
        if (vibrator != null) {
            vibrator.cancel();
        }
    }

    private void stopAlarm() {
        isAlarmRunning = false;
        sendBroadcast(new Intent(ACTION_ALARM_STATE_CHANGED).setPackage(getPackageName()));
        if (soundPlayer != null) {
            soundPlayer.stop();
        }
        stopVibrating();
        stopForeground(STOP_FOREGROUND_REMOVE);
    }

    private Notification buildAlarmNotification(String time, String soundTitle) {
        Intent dismissIntent = new Intent(this, AlarmReceiver.class);
        dismissIntent.setAction(AlarmReceiver.ACTION_DISMISS_ALARM);
        PendingIntent dismissPendingIntent = PendingIntent.getBroadcast(
                this,
                0,
                dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Intent openAppIntent = new Intent(this, MainActivity.class);
        openAppIntent.putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_ALARM);
        openAppIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openAppPendingIntent = PendingIntent.getActivity(
                this,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_alarm)
                .setContentTitle("\u23F0 Báo thức: " + time)
                .setContentText("Nhạc chuông: " + soundTitle)
                .setContentIntent(openAppPendingIntent)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setOngoing(true)
                .setAutoCancel(false)
                .addAction(R.drawable.ic_stop, "TẮT BÁO THỨC", dismissPendingIntent)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Chuông Báo Thức",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Thông báo khi chuông báo thức reo");
            channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            channel.setSound(null, null);

            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    @Override
    public void onDestroy() {
        stopAlarm();
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
