package com.israelarbov.dailytasks;

import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class DailyTasksWidgetService extends RemoteViewsService {

    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new DailyTasksRemoteViewsFactory(this.getApplicationContext());
    }

    private static class WidgetTaskRow {
        final String text;
        final String tag;
        final int dotResId;

        WidgetTaskRow(String text, String tag, int dotResId) {
            this.text = text;
            this.tag = tag;
            this.dotResId = dotResId;
        }
    }

    private static class DailyTasksRemoteViewsFactory implements RemoteViewsFactory {
        private final Context context;
        private final List<WidgetTaskRow> rows = new ArrayList<>();

        DailyTasksRemoteViewsFactory(Context context) {
            this.context = context;
        }

        @Override
        public void onCreate() {
            loadTasks();
        }

        @Override
        public void onDataSetChanged() {
            loadTasks();
        }

        private void loadTasks() {
            rows.clear();
            String json = StorageHelper.loadAndRolloverStateJson(context);
            int todayIdx = StorageHelper.getTodayDayIndex();
            String[] dayShortNames = {"ראשון", "שני", "שלישי", "רביעי", "חמישי", "שישי", "מוצ\"ש"};

            try {
                JSONObject root = new JSONObject(json);
                JSONObject daysObj = root.optJSONObject("days");

                // 1. Today's tasks first
                if (daysObj != null) {
                    JSONArray todayArr = daysObj.optJSONArray(String.valueOf(todayIdx));
                    if (todayArr != null) {
                        for (int i = 0; i < todayArr.length(); i++) {
                            JSONObject t = todayArr.getJSONObject(i);
                            String text = t.optString("text", "");
                            boolean carried = t.optBoolean("carriedOver", false);
                            int dot = carried ? R.drawable.dot_peach : R.drawable.dot_blue;
                            String tag = carried ? "מאתמול" : "";
                            if (!text.isEmpty()) {
                                rows.add(new WidgetTaskRow(text, tag, dot));
                            }
                        }
                    }

                    // 2. Upcoming days in chronological order
                    for (int offset = 1; offset < 7; offset++) {
                        int d = (todayIdx + offset) % 7;
                        JSONArray arr = daysObj.optJSONArray(String.valueOf(d));
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject t = arr.getJSONObject(i);
                                String text = t.optString("text", "");
                                if (!text.isEmpty()) {
                                    rows.add(new WidgetTaskRow(text, dayShortNames[d], R.drawable.dot_blue));
                                }
                            }
                        }
                    }
                }

                // 3. General categories
                JSONArray catsArr = root.optJSONArray("categories");
                if (catsArr != null) {
                    for (int c = 0; c < catsArr.length(); c++) {
                        JSONObject cat = catsArr.getJSONObject(c);
                        String catTitle = cat.optString("title", "כללי");
                        JSONArray tasks = cat.optJSONArray("tasks");
                        if (tasks != null) {
                            for (int i = 0; i < tasks.length(); i++) {
                                JSONObject t = tasks.getJSONObject(i);
                                String text = t.optString("text", "");
                                if (!text.isEmpty()) {
                                    rows.add(new WidgetTaskRow(text, catTitle, R.drawable.dot_mint));
                                }
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }

        @Override
        public void onDestroy() {
            rows.clear();
        }

        @Override
        public int getCount() {
            return rows.size();
        }

        @Override
        public RemoteViews getViewAt(int position) {
            if (position < 0 || position >= rows.size()) {
                return null;
            }
            WidgetTaskRow row = rows.get(position);
            RemoteViews rv = new RemoteViews(context.getPackageName(), R.layout.widget_task_item);
            rv.setTextViewText(R.id.widget_item_text, row.text);
            rv.setTextViewText(R.id.widget_item_tag, row.tag);
            rv.setImageViewResource(R.id.widget_item_dot, row.dotResId);

            Intent fillIntent = new Intent();
            rv.setOnClickFillInIntent(R.id.widget_item_root, fillIntent);
            return rv;
        }

        @Override
        public RemoteViews getLoadingView() {
            return null;
        }

        @Override
        public int getViewTypeCount() {
            return 1;
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public boolean hasStableIds() {
            return false;
        }
    }
}
