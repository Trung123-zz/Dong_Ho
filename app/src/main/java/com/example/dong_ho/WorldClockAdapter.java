package com.example.dong_ho;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class WorldClockAdapter extends RecyclerView.Adapter<WorldClockAdapter.ViewHolder> {

    public interface OnRemoveCityListener {
        void onRemoveCity(int position);
    }

    private final List<WorldClockFragment.WorldClockItem> items;
    private final OnRemoveCityListener removeListener;
    private Date currentTime = new Date();

    public WorldClockAdapter(List<WorldClockFragment.WorldClockItem> items, OnRemoveCityListener removeListener) {
        this.items = items;
        this.removeListener = removeListener;
    }

    public void updateTime(Date time) {
        this.currentTime = time;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_world_clock, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        WorldClockFragment.WorldClockItem item = items.get(position);

        TimeZone tz = TimeZone.getTimeZone(item.timeZoneId);
        TimeZone localTz = TimeZone.getDefault();

        long nowMillis = currentTime.getTime();
        long diffMillis = tz.getOffset(nowMillis) - localTz.getOffset(nowMillis);
        long diffMinutes = diffMillis / (60 * 1000);
        long diffHours = diffMinutes / 60;
        long remainMinutes = Math.abs(diffMinutes % 60);

        String diffText;
        if (diffMinutes == 0) {
            diffText = "Cùng múi giờ";
        } else {
            String aheadOrBehind = diffMinutes > 0 ? "Sớm hơn " : "Chậm hơn ";
            long absHours = Math.abs(diffHours);
            if (remainMinutes == 0) {
                diffText = aheadOrBehind + absHours + " giờ";
            } else {
                diffText = aheadOrBehind + absHours + "g" + remainMinutes + "p";
            }
        }

        // Compare day (Hôm nay / Hôm qua / Ngày mai)
        Calendar localCal = Calendar.getInstance(localTz);
        localCal.setTime(currentTime);
        Calendar cityCal = Calendar.getInstance(tz);
        cityCal.setTime(currentTime);

        int localDay = localCal.get(Calendar.YEAR) * 366 + localCal.get(Calendar.DAY_OF_YEAR);
        int cityDay = cityCal.get(Calendar.YEAR) * 366 + cityCal.get(Calendar.DAY_OF_YEAR);
        String dayLabel = "Hôm nay";
        if (cityDay > localDay) {
            dayLabel = "Ngày mai";
        } else if (cityDay < localDay) {
            dayLabel = "Hôm qua";
        }

        int cityHour = cityCal.get(Calendar.HOUR_OF_DAY);
        boolean isDaytime = cityHour >= 6 && cityHour < 18;

        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
        timeFormat.setTimeZone(tz);

        holder.tvFlag.setText(item.flag);
        holder.tvCityName.setText(item.cityName);
        holder.tvDayNight.setText(isDaytime ? "\u2600\uFE0F" : "\uD83C\uDF19");
        holder.tvTimeDiff.setText(dayLabel + " \u00B7 " + diffText);
        holder.tvCityTime.setText(timeFormat.format(currentTime));

        holder.btnRemoveCity.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (removeListener != null && pos != RecyclerView.NO_POSITION) {
                removeListener.onRemoveCity(pos);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvFlag, tvCityName, tvDayNight, tvTimeDiff, tvCityTime;
        ImageButton btnRemoveCity;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvFlag = itemView.findViewById(R.id.tvFlag);
            tvCityName = itemView.findViewById(R.id.tvCityName);
            tvDayNight = itemView.findViewById(R.id.tvDayNight);
            tvTimeDiff = itemView.findViewById(R.id.tvTimeDiff);
            tvCityTime = itemView.findViewById(R.id.tvCityTime);
            btnRemoveCity = itemView.findViewById(R.id.btnRemoveCity);
        }
    }
}
