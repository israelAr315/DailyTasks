package com.israelarbov.dailytasks;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class StorageHelper {
    public static final String PREFS_NAME = "DailyTasksPrefs";
    public static final String KEY_STATE_JSON = "state_json";

    public static String getTodayDateKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public static String getTodayHebrewName() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        int dow = cal.get(java.util.Calendar.DAY_OF_WEEK);
        switch (dow) {
            case java.util.Calendar.SUNDAY: return "יום ראשון";
            case java.util.Calendar.MONDAY: return "יום שני";
            case java.util.Calendar.TUESDAY: return "יום שלישי";
            case java.util.Calendar.WEDNESDAY: return "יום רביעי";
            case java.util.Calendar.THURSDAY: return "יום חמישי";
            case java.util.Calendar.FRIDAY: return "יום שישי";
            case java.util.Calendar.SATURDAY: return "מוצ\"ש";
            default: return "";
        }
    }

    public static int getTodayDayIndex() {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        return cal.get(java.util.Calendar.DAY_OF_WEEK) - 1; // 0 = Sunday ... 6 = Saturday
    }

    public static void saveStateJson(Context context, String json) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_STATE_JSON, json).apply();
    }

    public static String loadAndRolloverStateJson(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY_STATE_JSON, "");
        String todayKey = getTodayDateKey();
        int todayIdx = getTodayDayIndex();

        if (raw == null || raw.trim().isEmpty()) {
            return createEmptyStateJson(todayKey);
        }

        try {
            JSONObject root = new JSONObject(raw);
            String lastDate = root.optString("lastDate", todayKey);
            JSONObject daysObj = root.optJSONObject("days");
            if (daysObj == null) {
                daysObj = new JSONObject();
                root.put("days", daysObj);
            }
            JSONArray catsArr = root.optJSONArray("categories");
            if (catsArr == null) {
                catsArr = new JSONArray();
                root.put("categories", catsArr);
            }

            if (!todayKey.equals(lastDate)) {
                // Midnight rollover: collect uncompleted tasks from other days into todayIdx
                JSONArray todayTasks = daysObj.optJSONArray(String.valueOf(todayIdx));
                if (todayTasks == null) {
                    todayTasks = new JSONArray();
                }

                for (int d = 0; d < 7; d++) {
                    if (d == todayIdx) continue;
                    String dKey = String.valueOf(d);
                    JSONArray arr = daysObj.optJSONArray(dKey);
                    if (arr != null && arr.length() > 0) {
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject task = arr.getJSONObject(i);
                            task.put("carriedOver", true);
                            todayTasks.put(task);
                        }
                    }
                    daysObj.remove(dKey);
                }

                if (todayTasks.length() > 0) {
                    daysObj.put(String.valueOf(todayIdx), todayTasks);
                } else {
                    daysObj.remove(String.valueOf(todayIdx));
                }

                root.put("lastDate", todayKey);
                String updated = root.toString();
                saveStateJson(context, updated);
                return updated;
            }

            return root.toString();
        } catch (Exception e) {
            return createEmptyStateJson(todayKey);
        }
    }

    private static String createEmptyStateJson(String todayKey) {
        try {
            JSONObject root = new JSONObject();
            root.put("lastDate", todayKey);
            root.put("days", new JSONObject());
            root.put("categories", new JSONArray());
            return root.toString();
        } catch (Exception e) {
            return "{\"lastDate\":\"" + todayKey + "\",\"days\":{},\"categories\":[]}";
        }
    }
}
