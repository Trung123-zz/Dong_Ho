package com.example.dong_ho;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

public class WorldClockFragment extends Fragment {

    private static final String PREFS_NAME = "clock_prefs";
    private static final String KEY_CITIES = "world_cities";

    private TextView tvLocalTime;
    private TextView tvLocalSeconds;
    private TextView tvLocalDate;
    private TextView tvLocalTimezone;
    private RecyclerView rvWorldClocks;
    private WorldClockAdapter adapter;
    private Handler handler;
    private Runnable timeUpdater;

    private final List<WorldClockItem> worldClocks = new ArrayList<>();
    private final List<WorldClockItem> allPresetCities = new ArrayList<>();
    private String lastMinuteRendered = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_world_clock, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvLocalTime = view.findViewById(R.id.tvLocalTime);
        tvLocalSeconds = view.findViewById(R.id.tvLocalSeconds);
        tvLocalDate = view.findViewById(R.id.tvLocalDate);
        tvLocalTimezone = view.findViewById(R.id.tvLocalTimezone);
        rvWorldClocks = view.findViewById(R.id.rvWorldClocks);
        FloatingActionButton fabAddCity = view.findViewById(R.id.fabAddCity);

        initPresetCities();
        loadSavedCities();

        adapter = new WorldClockAdapter(worldClocks, position -> {
            if (position >= 0 && position < worldClocks.size()) {
                WorldClockItem removed = worldClocks.remove(position);
                adapter.notifyItemRemoved(position);
                saveCities();
                Toast.makeText(getContext(), "Đã xóa " + removed.cityName, Toast.LENGTH_SHORT).show();
            }
        });

        rvWorldClocks.setLayoutManager(new LinearLayoutManager(getContext()));
        rvWorldClocks.setAdapter(adapter);

        fabAddCity.setOnClickListener(v -> showAddCityDialog());

        handler = new Handler(Looper.getMainLooper());
        timeUpdater = new Runnable() {
            @Override
            public void run() {
                updateTimes();
                handler.postDelayed(this, 1000);
            }
        };
    }

    private void initPresetCities() {
        allPresetCities.clear();
        allPresetCities.add(new WorldClockItem("Hà Nội", "Asia/Ho_Chi_Minh", "\uD83C\uDDFB\uD83C\uDDF3"));
        allPresetCities.add(new WorldClockItem("Tokyo", "Asia/Tokyo", "\uD83C\uDDEF\uD83C\uDDF5"));
        allPresetCities.add(new WorldClockItem("Seoul", "Asia/Seoul", "\uD83C\uDDF0\uD83C\uDDF7"));
        allPresetCities.add(new WorldClockItem("Singapore", "Asia/Singapore", "\uD83C\uDDF8\uD83C\uDDEC"));
        allPresetCities.add(new WorldClockItem("Bangkok", "Asia/Bangkok", "\uD83C\uDDF9\uD83C\uDDED"));
        allPresetCities.add(new WorldClockItem("London", "Europe/London", "\uD83C\uDDEC\uD83C\uDDE7"));
        allPresetCities.add(new WorldClockItem("Paris", "Europe/Paris", "\uD83C\uDDEB\uD83C\uDDF7"));
        allPresetCities.add(new WorldClockItem("Berlin", "Europe/Berlin", "\uD83C\uDDE9\uD83C\uDDEA"));
        allPresetCities.add(new WorldClockItem("New York", "America/New_York", "\uD83C\uDDFA\uD83C\uDDF8"));
        allPresetCities.add(new WorldClockItem("Los Angeles", "America/Los_Angeles", "\uD83C\uDDFA\uD83C\uDDF8"));
        allPresetCities.add(new WorldClockItem("Sydney", "Australia/Sydney", "\uD83C\uDDE6\uD83C\uDDFA"));
        allPresetCities.add(new WorldClockItem("Dubai", "Asia/Dubai", "\uD83C\uDDE6\uD83C\uDDEA"));
        allPresetCities.add(new WorldClockItem("Moscow", "Europe/Moscow", "\uD83C\uDDF7\uD83C\uDDFA"));
        allPresetCities.add(new WorldClockItem("Bắc Kinh", "Asia/Shanghai", "\uD83C\uDDE8\uD83C\uDDF3"));
        allPresetCities.add(new WorldClockItem("Đài Bắc", "Asia/Taipei", "\uD83C\uDDF9\uD83C\uDDFC"));
        allPresetCities.add(new WorldClockItem("Jakarta", "Asia/Jakarta", "\uD83C\uDDEE\uD83C\uDDE9"));
        allPresetCities.add(new WorldClockItem("New Delhi", "Asia/Kolkata", "\uD83C\uDDEE\uD83C\uDDF3"));
        allPresetCities.add(new WorldClockItem("Toronto", "America/Toronto", "\uD83C\uDDE8\uD83C\uDDE6"));
    }

    private void loadSavedCities() {
        worldClocks.clear();
        Context context = getContext();
        if (context != null) {
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String jsonStr = prefs.getString(KEY_CITIES, null);
            if (jsonStr != null) {
                try {
                    JSONArray array = new JSONArray(jsonStr);
                    for (int i = 0; i < array.length(); i++) {
                        JSONObject obj = array.getJSONObject(i);
                        worldClocks.add(new WorldClockItem(
                                obj.getString("cityName"),
                                obj.getString("timeZoneId"),
                                obj.getString("flag")
                        ));
                    }
                    return;
                } catch (Exception ignored) {
                }
            }
        }

        // Default cities on first launch
        worldClocks.add(new WorldClockItem("Hà Nội", "Asia/Ho_Chi_Minh", "\uD83C\uDDFB\uD83C\uDDF3"));
        worldClocks.add(new WorldClockItem("Tokyo", "Asia/Tokyo", "\uD83C\uDDEF\uD83C\uDDF5"));
        worldClocks.add(new WorldClockItem("Seoul", "Asia/Seoul", "\uD83C\uDDF0\uD83C\uDDF7"));
        worldClocks.add(new WorldClockItem("London", "Europe/London", "\uD83C\uDDEC\uD83C\uDDE7"));
        worldClocks.add(new WorldClockItem("Paris", "Europe/Paris", "\uD83C\uDDEB\uD83C\uDDF7"));
        worldClocks.add(new WorldClockItem("New York", "America/New_York", "\uD83C\uDDFA\uD83C\uDDF8"));
        worldClocks.add(new WorldClockItem("Sydney", "Australia/Sydney", "\uD83C\uDDE6\uD83C\uDDFA"));
    }

    private void saveCities() {
        Context context = getContext();
        if (context == null) return;
        try {
            JSONArray array = new JSONArray();
            for (WorldClockItem item : worldClocks) {
                JSONObject obj = new JSONObject();
                obj.put("cityName", item.cityName);
                obj.put("timeZoneId", item.timeZoneId);
                obj.put("flag", item.flag);
                array.put(obj);
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_CITIES, array.toString())
                    .apply();
        } catch (Exception ignored) {
        }
    }

    private void showAddCityDialog() {
        Context context = getContext();
        if (context == null) return;

        List<WorldClockItem> availableToAdd = new ArrayList<>();
        for (WorldClockItem preset : allPresetCities) {
            boolean alreadyExists = false;
            for (WorldClockItem current : worldClocks) {
                if (current.cityName.equals(preset.cityName)) {
                    alreadyExists = true;
                    break;
                }
            }
            if (!alreadyExists) {
                availableToAdd.add(preset);
            }
        }

        if (availableToAdd.isEmpty()) {
            Toast.makeText(context, "Bạn đã thêm tất cả thành phố có sẵn!", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] cityLabels = new String[availableToAdd.size()];
        SimpleDateFormat fmt = new SimpleDateFormat("HH:mm", Locale.getDefault());
        Date now = new Date();
        for (int i = 0; i < availableToAdd.size(); i++) {
            WorldClockItem c = availableToAdd.get(i);
            fmt.setTimeZone(TimeZone.getTimeZone(c.timeZoneId));
            cityLabels[i] = c.flag + "  " + c.cityName + " (" + fmt.format(now) + ")";
        }

        new MaterialAlertDialogBuilder(context)
                .setTitle("Thêm thành phố")
                .setItems(cityLabels, (dialog, which) -> {
                    WorldClockItem chosen = availableToAdd.get(which);
                    worldClocks.add(chosen);
                    adapter.notifyItemInserted(worldClocks.size() - 1);
                    saveCities();
                    Toast.makeText(context, "Đã thêm " + chosen.cityName, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Đóng", null)
                .show();
    }

    private void updateTimes() {
        Date now = new Date();

        SimpleDateFormat hmFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
        SimpleDateFormat secFormat = new SimpleDateFormat("ss", Locale.getDefault());
        SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, dd 'tháng' MM, yyyy", new Locale("vi", "VN"));

        String currentHm = hmFormat.format(now);
        tvLocalTime.setText(currentHm);
        tvLocalSeconds.setText(secFormat.format(now));
        tvLocalDate.setText(capitalizeFirst(dateFormat.format(now)));

        TimeZone localTz = TimeZone.getDefault();
        long offsetHours = TimeUnit.MILLISECONDS.toHours(localTz.getOffset(now.getTime()));
        String gmtSign = offsetHours >= 0 ? "+" : "";
        tvLocalTimezone.setText("GMT" + gmtSign + offsetHours);

        if (!currentHm.equals(lastMinuteRendered)) {
            lastMinuteRendered = currentHm;
            adapter.updateTime(now);
        }
    }

    private String capitalizeFirst(String text) {
        if (text == null || text.isEmpty()) return "";
        return text.substring(0, 1).toUpperCase(Locale.getDefault()) + text.substring(1);
    }

    @Override
    public void onResume() {
        super.onResume();
        lastMinuteRendered = "";
        handler.post(timeUpdater);
    }

    @Override
    public void onPause() {
        super.onPause();
        handler.removeCallbacks(timeUpdater);
    }

    public static class WorldClockItem {
        public final String cityName;
        public final String timeZoneId;
        public final String flag;

        public WorldClockItem(String cityName, String timeZoneId, String flag) {
            this.cityName = cityName;
            this.timeZoneId = timeZoneId;
            this.flag = flag;
        }
    }
}
