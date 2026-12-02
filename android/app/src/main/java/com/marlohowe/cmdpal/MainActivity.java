package com.marlohowe.cmdpal;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class MainActivity extends Activity {
    private TextView permissionStatus;
    private boolean lastLightTheme;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (permissionStatus == null || lastLightTheme != Prefs.lightTheme(this)) {
            render();
        } else {
            updatePermissionStatus();
        }
    }

    private void render() {
        boolean light = Prefs.lightTheme(this);
        lastLightTheme = light;
        int background = light ? Color.rgb(244, 246, 250) : Color.rgb(21, 26, 34);
        int foreground = light ? Color.rgb(28, 35, 46) : Color.WHITE;
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.setPadding(dp(24), dp(40), dp(24), dp(24));
        page.setBackgroundColor(background);

        TextView title = new TextView(this);
        title.setText("CMD Pal");
        title.setTextColor(foreground);
        title.setTextSize(30);
        title.setGravity(Gravity.CENTER);
        page.addView(title, matchWrap());

        TextView intro = new TextView(this);
        intro.setText("A small floating launcher for your phone.");
        intro.setTextColor(foreground);
        intro.setTextSize(16);
        intro.setGravity(Gravity.CENTER);
        intro.setPadding(0, dp(8), 0, dp(28));
        page.addView(intro, matchWrap());

        permissionStatus = new TextView(this);
        permissionStatus.setTextColor(foreground);
        permissionStatus.setTextSize(15);
        permissionStatus.setPadding(dp(16), dp(14), dp(16), dp(14));
        page.addView(permissionStatus, matchWrap());

        Button permissionButton = new Button(this);
        permissionButton.setText("Grant overlay access");
        permissionButton.setOnClickListener(view -> openOverlaySettings());
        page.addView(permissionButton, matchWrap());

        Button startButton = new Button(this);
        startButton.setText("Start floating launcher");
        startButton.setOnClickListener(view -> startOverlay());
        page.addView(startButton, marginParams());

        Button stopButton = new Button(this);
        stopButton.setText("Stop floating launcher");
        stopButton.setOnClickListener(view -> stopOverlay());
        page.addView(stopButton, marginParams());

        Button settingsButton = new Button(this);
        settingsButton.setText("Settings and shortcuts");
        settingsButton.setOnClickListener(view -> startActivity(new Intent(this, SettingsActivity.class)));
        page.addView(settingsButton, marginParams());

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
        updatePermissionStatus();
    }

    private void updatePermissionStatus() {
        boolean granted = Settings.canDrawOverlays(this);
        permissionStatus.setText(granted
                ? "Overlay access is on. The launcher only runs when you start it."
                : "Overlay access is off. Android will ask you to allow CMD Pal to display over other apps.");
    }

    private void openOverlaySettings() {
        Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()));
        startActivity(intent);
    }

    private void startOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            openOverlaySettings();
            return;
        }
        Intent intent = new Intent(this, OverlayService.class);
        intent.setAction(OverlayService.ACTION_START);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    private void stopOverlay() {
        Intent intent = new Intent(this, OverlayService.class);
        intent.setAction(OverlayService.ACTION_STOP);
        startService(intent);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams marginParams() {
        LinearLayout.LayoutParams params = matchWrap();
        params.topMargin = dp(8);
        return params;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
