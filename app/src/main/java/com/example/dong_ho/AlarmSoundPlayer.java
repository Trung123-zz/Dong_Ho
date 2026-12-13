package com.example.dong_ho;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.ByteArrayOutputStream;

public class AlarmSoundPlayer {

    public interface OnPlaybackFinishedListener {
        void onPlaybackFinished();
    }

    private static final String TAG = "AlarmSoundPlayer";
    private static final int SAMPLE_RATE = 22050;

    private MediaPlayer mediaPlayer;
    private AudioTrack audioTrack;
    private Thread synthThread;
    private volatile boolean isPlaying = false;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private OnPlaybackFinishedListener finishedListener;

    public void setOnPlaybackFinishedListener(OnPlaybackFinishedListener listener) {
        this.finishedListener = listener;
    }

    public synchronized void play(Context context, AlarmSound sound, boolean isLooping) {
        stop();
        if (sound == null) return;

        isPlaying = true;

        if (AlarmSound.TYPE_SYSTEM.equals(sound.getSoundType()) && sound.getUriString() != null) {
            playSystemSound(context, Uri.parse(sound.getUriString()), isLooping);
        } else {
            playBuiltInSound(sound.getId(), isLooping);
        }
    }

    private void playSystemSound(Context context, Uri uri, boolean isLooping) {
        try {
            mediaPlayer = new MediaPlayer();
            AudioAttributes attributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();

            mediaPlayer.setAudioAttributes(attributes);
            mediaPlayer.setDataSource(context, uri);
            mediaPlayer.setLooping(isLooping);

            mediaPlayer.setOnPreparedListener(mp -> {
                if (isPlaying) {
                    mp.start();
                }
            });

            mediaPlayer.setOnCompletionListener(mp -> {
                if (!isLooping) {
                    stop();
                    notifyFinished();
                }
            });

            mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                Log.e(TAG, "MediaPlayer error: " + what + ", " + extra);
                playBuiltInSound(AlarmSound.ID_CHIME, isLooping);
                return true;
            });

            mediaPlayer.prepareAsync();
        } catch (Exception e) {
            Log.e(TAG, "Error playing system sound", e);
            playBuiltInSound(AlarmSound.ID_CHIME, isLooping);
        }
    }

    private void playBuiltInSound(String soundId, boolean isLooping) {
        synthThread = new Thread(() -> {
            byte[] audioData = generateMelody(soundId);
            if (audioData == null || audioData.length == 0) {
                notifyFinished();
                return;
            }

            int minBufferSize = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
            );
            int bufferSize = Math.max(minBufferSize, Math.min(audioData.length, SAMPLE_RATE * 2));

            AudioAttributes attributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();

            AudioFormat format = new AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build();

            AudioTrack localTrack = null;
            try {
                localTrack = new AudioTrack.Builder()
                        .setAudioAttributes(attributes)
                        .setAudioFormat(format)
                        .setBufferSizeInBytes(bufferSize)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build();

                synchronized (AlarmSoundPlayer.this) {
                    if (!isPlaying) {
                        localTrack.release();
                        return;
                    }
                    audioTrack = localTrack;
                }

                localTrack.play();

                do {
                    int offset = 0;
                    while (offset < audioData.length && isPlaying) {
                        int chunk = Math.min(4096, audioData.length - offset);
                        int written = localTrack.write(audioData, offset, chunk);
                        if (written <= 0) break;
                        offset += written;
                    }
                    if (isLooping && isPlaying) {
                        try {
                            Thread.sleep(250);
                        } catch (InterruptedException e) {
                            break;
                        }
                    }
                } while (isLooping && isPlaying);

                boolean completedNaturally = isPlaying && !isLooping;
                synchronized (AlarmSoundPlayer.this) {
                    if (audioTrack == localTrack) {
                        try {
                            localTrack.stop();
                            localTrack.release();
                        } catch (Exception ignored) {
                        }
                        audioTrack = null;
                    }
                    if (completedNaturally) {
                        isPlaying = false;
                    }
                }
                if (completedNaturally) {
                    notifyFinished();
                }
            } catch (Exception e) {
                Log.e(TAG, "AudioTrack error", e);
                if (localTrack != null) {
                    try {
                        localTrack.release();
                    } catch (Exception ignored) {
                    }
                }
                notifyFinished();
            }
        });

        synthThread.start();
    }

    private void notifyFinished() {
        if (finishedListener != null) {
            mainHandler.post(() -> {
                if (finishedListener != null && !isPlaying) {
                    finishedListener.onPlaybackFinished();
                }
            });
        }
    }

    private byte[] generateMelody(String soundId) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        if (AlarmSound.ID_BEEP.equals(soundId)) {
            for (int r = 0; r < 2; r++) {
                appendTone(out, 1000, 110, 0.9);
                appendSilence(out, 60);
                appendTone(out, 1000, 110, 0.9);
                appendSilence(out, 450);
            }
        } else if (AlarmSound.ID_BELL.equals(soundId)) {
            for (int i = 0; i < 10; i++) {
                appendTone(out, 850, 45, 0.9);
                appendTone(out, 1180, 45, 0.9);
            }
            appendSilence(out, 350);
        } else if (AlarmSound.ID_ENERGY.equals(soundId)) {
            appendTone(out, 440, 120, 0.85);
            appendSilence(out, 30);
            appendTone(out, 554, 120, 0.85);
            appendSilence(out, 30);
            appendTone(out, 659, 120, 0.85);
            appendSilence(out, 30);
            appendTone(out, 880, 240, 0.9);
            appendSilence(out, 80);
            appendTone(out, 659, 120, 0.85);
            appendSilence(out, 30);
            appendTone(out, 880, 280, 0.9);
            appendSilence(out, 350);
        } else if (AlarmSound.ID_HARP.equals(soundId)) {
            int[] notes = {392, 494, 587, 784, 988, 784, 587};
            for (int n : notes) {
                appendTone(out, n, 190, 0.75);
                appendSilence(out, 20);
            }
            appendTone(out, 1175, 420, 0.8);
            appendSilence(out, 400);
        } else if (AlarmSound.ID_RADAR.equals(soundId)) {
            for (int r = 0; r < 3; r++) {
                appendTone(out, 740, 85, 0.88);
                appendSilence(out, 45);
                appendTone(out, 988, 85, 0.88);
                appendSilence(out, 45);
                appendTone(out, 1318, 130, 0.9);
                appendSilence(out, 260);
            }
        } else {
            // Morning Chime
            appendTone(out, 523, 210, 0.8);
            appendSilence(out, 25);
            appendTone(out, 659, 210, 0.8);
            appendSilence(out, 25);
            appendTone(out, 784, 230, 0.85);
            appendSilence(out, 25);
            appendTone(out, 988, 230, 0.85);
            appendSilence(out, 25);
            appendTone(out, 1046, 420, 0.9);
            appendSilence(out, 400);
        }

        return out.toByteArray();
    }

    private void appendTone(ByteArrayOutputStream out, int freqHz, int durationMs, double volume) {
        int numSamples = (durationMs * SAMPLE_RATE) / 1000;
        int rampSamples = Math.min(200, Math.max(1, numSamples / 4));

        for (int i = 0; i < numSamples; i++) {
            double angle = 2.0 * Math.PI * i / (SAMPLE_RATE / (double) freqHz);
            double sampleValue = Math.sin(angle) * 0.75 + Math.sin(2.0 * angle) * 0.25;

            double envelope;
            if (i < rampSamples) {
                envelope = (double) i / rampSamples;
            } else {
                envelope = 1.0 - 0.45 * ((double) (i - rampSamples) / Math.max(1, numSamples - rampSamples));
            }

            short sample = (short) (sampleValue * 32767.0 * volume * envelope);
            out.write(sample & 0xff);
            out.write((sample >> 8) & 0xff);
        }
    }

    private void appendSilence(ByteArrayOutputStream out, int durationMs) {
        int numSamples = (durationMs * SAMPLE_RATE) / 1000;
        for (int i = 0; i < numSamples * 2; i++) {
            out.write(0);
        }
    }

    public synchronized void stop() {
        isPlaying = false;

        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
                mediaPlayer.reset();
                mediaPlayer.release();
            } catch (Exception ignored) {
            }
            mediaPlayer = null;
        }

        if (audioTrack != null) {
            try {
                audioTrack.pause();
                audioTrack.flush();
                audioTrack.stop();
                audioTrack.release();
            } catch (Exception ignored) {
            }
            audioTrack = null;
        }

        if (synthThread != null) {
            try {
                synthThread.interrupt();
            } catch (Exception ignored) {
            }
            synthThread = null;
        }
    }

    public boolean isPlaying() {
        return isPlaying;
    }
}
