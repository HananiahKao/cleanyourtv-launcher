package com.cleanyourtv.launcher;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

// Full-screen list of every launcher-eligible app on the device. Selecting a row
// toggles whether it appears on the home grid; order there is the order apps were
// checked here, tracked by AppConfig.
public class AppPickerActivity extends Activity {

    static class Entry {
        String packageName;
        String label;
        Drawable icon;
    }

    private List<Entry> entries;
    private Adapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_app_picker);

        entries = loadEntries();
        adapter = new Adapter();

        ListView listView = findViewById(R.id.appList);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((parent, view, position, id) -> {
            Entry entry = entries.get(position);
            boolean nowSelected = AppConfig.toggle(this, entry.packageName);
            ImageView checkmark = view.findViewById(R.id.checkmark);
            checkmark.setVisibility(nowSelected ? View.VISIBLE : View.INVISIBLE);
        });

        findViewById(R.id.pillDone).setOnClickListener(v -> finish());
    }

    private List<Entry> loadEntries() {
        PackageManager pm = getPackageManager();
        Intent leanback = new Intent(Intent.ACTION_MAIN);
        leanback.addCategory("android.intent.category.LEANBACK_LAUNCHER");
        List<ResolveInfo> resolved = pm.queryIntentActivities(leanback, 0);

        List<Entry> result = new ArrayList<>();
        for (ResolveInfo ri : resolved) {
            ApplicationInfo appInfo = ri.activityInfo.applicationInfo;
            if (appInfo.packageName.equals(getPackageName())) continue;
            Entry entry = new Entry();
            entry.packageName = appInfo.packageName;
            entry.label = ri.loadLabel(pm).toString();
            entry.icon = ri.loadIcon(pm);
            result.add(entry);
        }
        Collections.sort(result, Comparator.comparing(e -> e.label.toLowerCase()));
        return result;
    }

    private class Adapter extends BaseAdapter {
        @Override
        public int getCount() {
            return entries.size();
        }

        @Override
        public Object getItem(int position) {
            return entries.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View view = convertView != null ? convertView
                    : LayoutInflater.from(AppPickerActivity.this).inflate(R.layout.app_picker_item, parent, false);

            Entry entry = entries.get(position);
            ((ImageView) view.findViewById(R.id.icon)).setImageDrawable(entry.icon);
            ((TextView) view.findViewById(R.id.label)).setText(entry.label);

            boolean selected = AppConfig.loadSelected(AppPickerActivity.this).contains(entry.packageName);
            view.findViewById(R.id.checkmark).setVisibility(selected ? View.VISIBLE : View.INVISIBLE);

            return view;
        }
    }
}
