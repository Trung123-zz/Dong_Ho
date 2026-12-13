package com.example.dong_ho;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StopwatchFragment extends Fragment {

    private TextView tvStopwatchMain;
    private TextView tvStopwatchMs;
    private TextView tvCurrentLapTime;
    private MaterialButton btnStartPause, btnLap, btnReset;
    private RecyclerView rvLaps;

    private Handler handler;
    private long startTime = 0L;
    private long elapsedTime = 0L;
    private long pauseOffset = 0L;
    private long lastLapTotal = 0L;
    private boolean isRunning = false;

    private final List<LapAdapter.LapItem> lapList = new ArrayList<>();
    private LapAdapter lapAdapter;
    private int lapCount = 0;

    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            elapsedTime = SystemClock.elapsedRealtime() - startTime;
            updateDisplay(elapsedTime);
            handler.postDelayed(this, 16);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_stopwatch, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvStopwatchMain = view.findViewById(R.id.tvStopwatchMain);
        tvStopwatchMs = view.findViewById(R.id.tvStopwatchMs);
        tvCurrentLapTime = view.findViewById(R.id.tvCurrentLapTime);
        btnStartPause = view.findViewById(R.id.btnStartPause);
        btnLap = view.findViewById(R.id.btnLap);
        btnReset = view.findViewById(R.id.btnReset);
        rvLaps = view.findViewById(R.id.rvLaps);

        handler = new Handler(Looper.getMainLooper());

        lapAdapter = new LapAdapter(lapList);
        rvLaps.setLayoutManager(new LinearLayoutManager(getContext()));
        rvLaps.setAdapter(lapAdapter);

        btnStartPause.setOnClickListener(v -> {
            if (isRunning) {
                pauseStopwatch();
            } else {
                startStopwatch();
            }
        });

        btnLap.setOnClickListener(v -> {
            if (isRunning) {
                recordLap();
            }
        });

        btnReset.setOnClickListener(v -> resetStopwatch());

        updateDisplay(0);
        updateButtonStates();
    }

    private void startStopwatch() {
        startTime = SystemClock.elapsedRealtime() - pauseOffset;
        handler.post(timerRunnable);
        isRunning = true;
        btnStartPause.setText("Dừng");
        btnStartPause.setIconResource(R.drawable.ic_pause);
        updateButtonStates();
    }

    private void pauseStopwatch() {
        handler.removeCallbacks(timerRunnable);
        pauseOffset = elapsedTime;
        isRunning = false;
        btnStartPause.setText("Tiếp tục");
        btnStartPause.setIconResource(R.drawable.ic_play);
        updateButtonStates();
    }

    private void resetStopwatch() {
        handler.removeCallbacks(timerRunnable);
        isRunning = false;
        startTime = 0L;
        elapsedTime = 0L;
        pauseOffset = 0L;
        lastLapTotal = 0L;
        lapCount = 0;
        lapList.clear();
        lapAdapter.recalculateBounds();
        updateDisplay(0);
        btnStartPause.setText("Bắt đầu");
        btnStartPause.setIconResource(R.drawable.ic_play);
        updateButtonStates();
    }

    private void recordLap() {
        lapCount++;
        long split = elapsedTime - lastLapTotal;
        lastLapTotal = elapsedTime;

        lapList.add(0, new LapAdapter.LapItem(lapCount, split, elapsedTime));
        lapAdapter.recalculateBounds();
        rvLaps.scrollToPosition(0);
    }

    private void updateDisplay(long timeInMillis) {
        int minutes = (int) (timeInMillis / 60000);
        int seconds = (int) ((timeInMillis % 60000) / 1000);
        int cs = (int) ((timeInMillis % 1000) / 10);

        tvStopwatchMain.setText(String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds));
        tvStopwatchMs.setText(String.format(Locale.getDefault(), ".%02d", cs));

        long currentLap = Math.max(0, timeInMillis - lastLapTotal);
        int lapMin = (int) (currentLap / 60000);
        int lapSec = (int) ((currentLap % 60000) / 1000);
        int lapCs = (int) ((currentLap % 1000) / 10);
        tvCurrentLapTime.setText(String.format(Locale.getDefault(), "Vòng hiện tại: %02d:%02d.%02d", lapMin, lapSec, lapCs));
    }

    private void updateButtonStates() {
        boolean hasTime = elapsedTime > 0 || !lapList.isEmpty();
        btnLap.setEnabled(isRunning);
        btnReset.setEnabled(hasTime);
        btnLap.setAlpha(isRunning ? 1f : 0.45f);
        btnReset.setAlpha(hasTime ? 1f : 0.45f);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacks(timerRunnable);
    }
}
