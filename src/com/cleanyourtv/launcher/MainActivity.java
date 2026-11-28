package com.cleanyourtv.launcher;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.media.tv.TvContract;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ArrayAdapter;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class MainActivity extends Activity {

    // Ambient background tint per app, shown as a soft glow behind the focused tile.
    private static final java.util.Map<String, Integer> ACCENT_COLORS = new java.util.HashMap<>();
    static {
        ACCENT_COLORS.put("com.google.android.youtube.tv", 0xFFFF3B30);
        ACCENT_COLORS.put("com.android.tv.settings", 0xFF5AC8FA);
        ACCENT_COLORS.put("com.termux", 0xFF34C759);
    }
    private static final int AMBIENT_ALPHA = 70; // out of 255; kept subtle over black

    private GridLayout appGridLayout;
    private TextView greeting;
    private TextView pillWifi;
    private View root;
    private GradientDrawable ambientGlow;
    private int currentAmbientColor = Color.BLACK;

    static class AppEntry {
        String packageName;
        String activityName;
        String label;
        Drawable icon;
        boolean isConfigTile;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        root = findViewById(R.id.root);
        appGridLayout = findViewById(R.id.appGridLayout);
        greeting = findViewById(R.id.greeting);
        pillWifi = findViewById(R.id.pillWifi);

        greeting.setText(greetingForNow());

        setupAmbientBackground();
        setupTopBar();
    }

    @Override
    protected void onResume() {
        super.onResume();
        greeting.setText(greetingForNow());
        updateWifiLabel();
        setupGrid();
        if (appGridLayout.getChildCount() > 0) {
            appGridLayout.getChildAt(0).requestFocus();
        }
    }

    // ---- Ambient background ----

    private void setupAmbientBackground() {
        int screenWidthPx = getResources().getDisplayMetrics().widthPixels;

        ambientGlow = new GradientDrawable();
        ambientGlow.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        ambientGlow.setGradientRadius(screenWidthPx * 0.7f);
        ambientGlow.setGradientCenter(0.5f, 0.62f);
        ambientGlow.setColors(new int[]{withAlpha(currentAmbientColor, AMBIENT_ALPHA), Color.TRANSPARENT});

        LayerDrawable layered = new LayerDrawable(new Drawable[]{new ColorDrawable(Color.BLACK), ambientGlow});
        root.setBackground(layered);
    }

    private int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    private void updateAmbientColor(int targetColor) {
        if (targetColor == currentAmbientColor) return;
        final int fromArgb = withAlpha(currentAmbientColor, AMBIENT_ALPHA);
        final int toArgb = withAlpha(targetColor, AMBIENT_ALPHA);
        ValueAnimator animator = ValueAnimator.ofObject(new ArgbEvaluator(), fromArgb, toArgb);
        animator.setDuration(300);
        animator.addUpdateListener(animation -> {
            int animated = (int) animation.getAnimatedValue();
            ambientGlow.setColors(new int[]{animated, Color.TRANSPARENT});
        });
        animator.start();
        currentAmbientColor = targetColor;
    }

    private String greetingForNow() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour < 12) return "Good morning";
        if (hour < 18) return "Good afternoon";
        return "Good evening";
    }

    // ---- Top bar ----

    private void setupTopBar() {
        TextView pillInputs = findViewById(R.id.pillInputs);
        TextView pillSettings = findViewById(R.id.pillSettings);

        // Prevent left/right from the ends of the top bar falling through elsewhere.
        pillInputs.setNextFocusLeftId(pillInputs.getId());
        pillSettings.setNextFocusRightId(pillSettings.getId());

        pillInputs.setOnClickListener(v -> showInputsDropdown(pillInputs));
        pillWifi.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)));
        pillSettings.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_SETTINGS)));

        updateWifiLabel();
    }

    private void updateWifiLabel() {
        try {
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
            WifiInfo info = wm != null ? wm.getConnectionInfo() : null;
            String ssid = info != null ? info.getSSID() : null;
            if (ssid != null && !ssid.contains("<unknown ssid>") && !ssid.equals("0x")) {
                pillWifi.setText(ssid.replace("\"", ""));
            } else {
                pillWifi.setText("Wi-Fi");
            }
        } catch (Exception e) {
            pillWifi.setText("Wi-Fi");
        }
    }

    private void showInputsDropdown(View anchor) {
        TvInputManager tvInputManager = (TvInputManager) getSystemService(TV_INPUT_SERVICE);
        List<TvInputInfo> inputs = tvInputManager != null ? tvInputManager.getTvInputList() : new ArrayList<>();
        List<String> names = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (TvInputInfo info : inputs) {
            names.add(info.loadLabel(this).toString());
            ids.add(info.getId());
        }
        names.add("Live TV");
        ids.add(null);

        ListView listView = new ListView(this);
        listView.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, names));
        listView.setBackgroundColor(0xEE1A1A1D);

        PopupWindow popup = new PopupWindow(listView, 400, ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popup.setOutsideTouchable(true);
        listView.setOnItemClickListener((parent, view, position, id) -> {
            String inputId = ids.get(position);
            popup.dismiss();
            if (inputId != null) {
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW,
                            TvContract.buildChannelUriForPassthroughInput(inputId));
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(this, "No app can switch to that input", Toast.LENGTH_SHORT).show();
                }
            }
        });
        popup.showAsDropDown(anchor, 0, 16);
    }

    // ---- Grid ----

    private void setupGrid() {
        PackageManager pm = getPackageManager();
        Intent leanback = new Intent(Intent.ACTION_MAIN);
        leanback.addCategory("android.intent.category.LEANBACK_LAUNCHER");
        List<ResolveInfo> resolved = pm.queryIntentActivities(leanback, 0);

        List<AppEntry> ordered = new ArrayList<>();
        for (String pkg : AppConfig.loadSelected(this)) {
            for (ResolveInfo ri : resolved) {
                ApplicationInfo appInfo = ri.activityInfo.applicationInfo;
                if (!appInfo.packageName.equals(pkg)) continue;
                AppEntry entry = new AppEntry();
                entry.packageName = appInfo.packageName;
                entry.activityName = ri.activityInfo.name;
                entry.label = ri.loadLabel(pm).toString();
                entry.icon = ri.loadIcon(pm);
                ordered.add(entry);
                break;
            }
        }

        AppEntry configTile = new AppEntry();
        configTile.isConfigTile = true;
        configTile.label = "Add apps";
        configTile.icon = getDrawable(R.drawable.ic_add_apps);
        ordered.add(configTile);

        appGridLayout.removeAllViews();
        int margin = (int) (20 * getResources().getDisplayMetrics().density);
        for (final AppEntry entry : ordered) {
            View tile = LayoutInflater.from(this).inflate(R.layout.grid_item, appGridLayout, false);
            ImageView icon = tile.findViewById(R.id.icon);
            TextView label = tile.findViewById(R.id.label);
            icon.setImageDrawable(entry.icon);
            roundIconCorners(icon);
            label.setText(entry.label);

            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.setMargins(margin, margin, margin, margin);
            tile.setLayoutParams(lp);

            tile.setOnClickListener(v -> {
                if (entry.isConfigTile) {
                    startActivity(new Intent(this, AppPickerActivity.class));
                } else {
                    launchApp(entry);
                }
            });
            tile.setOnFocusChangeListener((v, hasFocus) -> {
                animateFocus(v, hasFocus);
                if (hasFocus) {
                    Integer accent = ACCENT_COLORS.get(entry.packageName);
                    updateAmbientColor(accent != null ? accent : Color.BLACK);
                }
            });

            appGridLayout.addView(tile);
        }
    }

    // Rounded to sit concentric with the tile's own 22dp corner radius, so every
    // icon reads the same regardless of whether its source art is square (YouTube,
    // Termux) or already inset with transparent padding (Settings).
    private static final float ICON_CORNER_RADIUS_DP = 16f;

    private void roundIconCorners(ImageView icon) {
        final float radiusPx = ICON_CORNER_RADIUS_DP * getResources().getDisplayMetrics().density;
        icon.setClipToOutline(true);
        icon.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radiusPx);
            }
        });
    }

    private void animateFocus(View v, boolean focused) {
        float scale = focused ? 1.12f : 1f;
        v.animate().scaleX(scale).scaleY(scale).setDuration(150)
                .setInterpolator(new AccelerateDecelerateInterpolator()).start();
    }

    private void launchApp(AppEntry entry) {
        Intent intent = new Intent();
        intent.setClassName(entry.packageName, entry.activityName);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Couldn't open " + entry.label, Toast.LENGTH_SHORT).show();
        }
    }
}
