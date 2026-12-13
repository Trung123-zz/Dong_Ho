package com.example.dong_ho;

import android.content.Context;
import android.database.Cursor;
import android.media.RingtoneManager;
import android.net.Uri;

import java.util.ArrayList;
import java.util.List;

public class AlarmSound {

    public static final String TYPE_BUILTIN = "BUILTIN";
    public static final String TYPE_SYSTEM = "SYSTEM";

    // Built-in sound IDs
    public static final String ID_CHIME = "builtin_chime";
    public static final String ID_BEEP = "builtin_beep";
    public static final String ID_BELL = "builtin_bell";
    public static final String ID_ENERGY = "builtin_energy";
    public static final String ID_HARP = "builtin_harp";
    public static final String ID_RADAR = "builtin_radar";

    // System default IDs
    public static final String ID_DEFAULT_ALARM = "sys_default_alarm";
    public static final String ID_DEFAULT_NOTIFICATION = "sys_default_notif";
    public static final String ID_DEFAULT_RINGTONE = "sys_default_ringtone";

    private final String id;
    private final String title;
    private final String soundType;
    private final String uriString;
    private final String description;

    public AlarmSound(String id, String title, String soundType, String uriString, String description) {
        this.id = id;
        this.title = title;
        this.soundType = soundType;
        this.uriString = uriString;
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getSoundType() {
        return soundType;
    }

    public String getUriString() {
        return uriString;
    }

    public String getDescription() {
        return description;
    }

    public static List<AlarmSound> getAvailableSounds(Context context) {
        List<AlarmSound> list = new ArrayList<>();

        list.add(new AlarmSound(
                ID_CHIME,
                "Bình Minh (Morning Chime)",
                TYPE_BUILTIN,
                null,
                "Giai điệu chuông du dương, nhẹ nhàng"
        ));
        list.add(new AlarmSound(
                ID_RADAR,
                "Sóng Radar (Radar Pulse)",
                TYPE_BUILTIN,
                null,
                "Nhịp điệu báo thức hiện đại, rõ ràng"
        ));
        list.add(new AlarmSound(
                ID_HARP,
                "Đàn Hạc Êm Dịu (Soft Harp)",
                TYPE_BUILTIN,
                null,
                "Hợp âm nhẹ nhàng đánh thức tự nhiên"
        ));
        list.add(new AlarmSound(
                ID_BEEP,
                "Bíp Kỹ Thuật Số (Digital Beep)",
                TYPE_BUILTIN,
                null,
                "Âm bíp đồng hồ điện tử quen thuộc"
        ));
        list.add(new AlarmSound(
                ID_BELL,
                "Chuông Cổ Điển (Classic Bell)",
                TYPE_BUILTIN,
                null,
                "Tiếng chuông reng dồn dập đánh thức nhanh"
        ));
        list.add(new AlarmSound(
                ID_ENERGY,
                "Năng Lượng Sôi Động (Energy Beat)",
                TYPE_BUILTIN,
                null,
                "Tiết tấu vui tươi tràn đầy năng lượng"
        ));

        Uri defAlarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (defAlarmUri != null) {
            list.add(new AlarmSound(
                    ID_DEFAULT_ALARM,
                    "Chuông Báo Thức Mặc Định",
                    TYPE_SYSTEM,
                    defAlarmUri.toString(),
                    "Âm báo thức mặc định của thiết bị"
            ));
        }

        Uri defNotifUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        if (defNotifUri != null) {
            list.add(new AlarmSound(
                    ID_DEFAULT_NOTIFICATION,
                    "Chuông Thông Báo Hệ Thống",
                    TYPE_SYSTEM,
                    defNotifUri.toString(),
                    "Âm thông báo mặc định của thiết bị"
            ));
        }

        Uri defRingUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
        if (defRingUri != null) {
            list.add(new AlarmSound(
                    ID_DEFAULT_RINGTONE,
                    "Nhạc Chuông Điện Thoại",
                    TYPE_SYSTEM,
                    defRingUri.toString(),
                    "Nhạc chuông cuộc gọi của thiết bị"
            ));
        }

        try {
            RingtoneManager ringtoneManager = new RingtoneManager(context);
            ringtoneManager.setType(RingtoneManager.TYPE_ALARM);
            Cursor cursor = ringtoneManager.getCursor();
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    String title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX);
                    Uri uri = ringtoneManager.getRingtoneUri(cursor.getPosition());
                    if (uri != null && title != null) {
                        list.add(new AlarmSound(
                                "sys_alarm_" + cursor.getPosition(),
                                title,
                                TYPE_SYSTEM,
                                uri.toString(),
                                "Nhạc chuông có sẵn trên máy"
                        ));
                    }
                }
            }
        } catch (Exception ignored) {
        }

        return list;
    }
}
