package com.example.dong_ho;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.util.Log;

/**
 * Phát âm báo thức bằng MediaPlayer.
 *
 * Âm có sẵn nằm trong thư mục res/raw dưới dạng file .wav,
 * nhạc chuông hệ thống được phát từ Uri của thiết bị.
 */
public class AlarmSoundPlayer {

    public interface OnPlaybackFinishedListener {
        void onPlaybackFinished();
    }

    private static final String TAG = "AlarmSoundPlayer";

    private MediaPlayer mediaPlayer;
    private boolean isPlaying = false;
    private OnPlaybackFinishedListener finishedListener;

    public void setOnPlaybackFinishedListener(OnPlaybackFinishedListener listener) {
        this.finishedListener = listener;
    }

    public synchronized void play(Context context, AlarmSound sound, boolean isLooping) {
        stop();
        if (sound == null) {
            return;
        }
        playUri(context, resolveUri(context, sound), isLooping, true);
    }

    /** Âm hệ thống dùng Uri của máy; âm có sẵn trỏ tới file trong res/raw. */
    private Uri resolveUri(Context context, AlarmSound sound) {
        if (AlarmSound.TYPE_SYSTEM.equals(sound.getSoundType())
                && sound.getUriString() != null) {
            return Uri.parse(sound.getUriString());
        }
        return Uri.parse("android.resource://" + context.getPackageName()
                + "/" + rawResourceOf(sound.getId()));
    }

    private int rawResourceOf(String soundId) {
        if (AlarmSound.ID_RADAR.equals(soundId)) {
            return R.raw.alarm_radar;
        } else if (AlarmSound.ID_HARP.equals(soundId)) {
            return R.raw.alarm_harp;
        } else if (AlarmSound.ID_BEEP.equals(soundId)) {
            return R.raw.alarm_beep;
        } else if (AlarmSound.ID_BELL.equals(soundId)) {
            return R.raw.alarm_bell;
        } else if (AlarmSound.ID_ENERGY.equals(soundId)) {
            return R.raw.alarm_energy;
        }
        return R.raw.alarm_chime;
    }

    private synchronized void playUri(Context context, Uri uri,
                                      boolean isLooping, boolean allowFallback) {
        MediaPlayer player = new MediaPlayer();
        mediaPlayer = player;
        isPlaying = true;
        try {
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());
            player.setDataSource(context, uri);
            player.setLooping(isLooping);
            player.setOnPreparedListener(mp -> {
                synchronized (AlarmSoundPlayer.this) {
                    if (mediaPlayer == mp && isPlaying) {
                        mp.start();
                    }
                }
            });
            player.setOnCompletionListener(mp -> {
                if (!isLooping) {
                    stop();
                    notifyFinished();
                }
            });
            player.setOnErrorListener((mp, what, extra) -> {
                Log.e(TAG, "MediaPlayer error: " + what + ", " + extra);
                stop();
                if (allowFallback) {
                    // Không phát được âm đã chọn thì phát âm mặc định.
                    Uri fallback = Uri.parse("android.resource://"
                            + context.getPackageName() + "/" + R.raw.alarm_chime);
                    playUri(context, fallback, isLooping, false);
                } else {
                    notifyFinished();
                }
                return true;
            });
            player.prepareAsync();
        } catch (Exception e) {
            Log.e(TAG, "Cannot play alarm sound", e);
            stop();
            notifyFinished();
        }
    }

    private void notifyFinished() {
        if (finishedListener != null) {
            finishedListener.onPlaybackFinished();
        }
    }

    public synchronized void stop() {
        isPlaying = false;
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
            } catch (Exception ignored) {
            }
            mediaPlayer.reset();
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }

    public boolean isPlaying() {
        return isPlaying;
    }
}
