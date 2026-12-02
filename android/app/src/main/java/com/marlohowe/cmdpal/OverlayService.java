package com.marlohowe.cmdpal;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.ActivityNotFoundException;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class OverlayService extends Service {
    static final String ACTION_START = "com.marlohowe.cmdpal.START";
    static final String ACTION_STOP = "com.marlohowe.cmdpal.STOP";
    private static final String CHANNEL_ID = "floating_launcher";
    private static final int NOTIFICATION_ID = 41;

    private WindowManager windowManager;
    private WindowManager.LayoutParams windowParams;
    private LinearLayout panel;
    private EditText queryInput;
    private LinearLayout results;
    private TextView calculation;
    private int overlayTextColor;
    private int overlayMutedColor;
    private int overlayBackgroundColor;
    private boolean expanded;
    private List<LauncherApp> installedApps;

    @Override
    public void onCreate() {
        super.onCreate();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        installedApps = loadApps();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Grant overlay access to start CMD Pal.", Toast.LENGTH_LONG).show();
            stopSelf();
            return START_NOT_STICKY;
        }
        startAsForeground();
        if (panel == null) {
            createOverlay();
        }
        return START_NOT_STICKY;
    }

    private void startAsForeground() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL_ID, "Floating launcher", NotificationManager.IMPORTANCE_LOW));
        }
        Intent stopIntent = new Intent(this, OverlayService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent stopAction = PendingIntent.getService(this, 0, stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID) : new Notification.Builder(this);
        builder.setSmallIcon(android.R.drawable.ic_menu_search)
                .setContentTitle("CMD Pal is running")
                .setContentText("Tap Stop to dismiss the floating launcher.")
                .setOngoing(true)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopAction);
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, builder.build(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID, builder.build());
        }
    }

    private void createOverlay() {
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int width = Math.min(dp(330), screenWidth - dp(24));
        windowParams = new WindowManager.LayoutParams(
                width,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        windowParams.gravity = Gravity.TOP | Gravity.END;
        windowParams.x = dp(12);
        windowParams.y = dp(120);
        renderOverlay();
        try {
            windowManager.addView(panel, windowParams);
        } catch (WindowManager.BadTokenException exception) {
            stopSelf();
        }
    }

    private void renderOverlay() {
        queryInput = null;
        results = null;
        calculation = null;
        boolean light = Prefs.lightTheme(this);
        overlayTextColor = light ? Color.rgb(28, 35, 46) : Color.WHITE;
        overlayMutedColor = light ? Color.rgb(83, 97, 116) : 0xFFD8E1EF;
        overlayBackgroundColor = light ? 0xE9F4F6FA : 0xD91A202B;
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(12), dp(10), dp(12), dp(12));
        GradientDrawable background = new GradientDrawable();
        background.setColor(overlayBackgroundColor);
        background.setCornerRadius(dp(20));
        background.setStroke(dp(1), 0x806F829E);
        panel.setBackground(background);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = text("CMD PAL", 15, overlayTextColor);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setOnTouchListener(new DragHandler());
        header.addView(title, new LinearLayout.LayoutParams(0, dp(42), 1));

        Button toggle = button(expanded ? "−" : "⌕");
        toggle.setOnClickListener(view -> toggleExpanded());
        header.addView(toggle);
        Button close = button("×");
        close.setOnClickListener(view -> stopSelf());
        header.addView(close);
        panel.addView(header);

        if (!expanded) {
            TextView hint = text("Tap ⌕ to open • drag title to move", 12, overlayMutedColor);
            hint.setGravity(Gravity.CENTER);
            panel.addView(hint);
            return;
        }

        queryInput = new EditText(this);
        queryInput.setSingleLine(true);
        queryInput.setHint("Find an app or enter a calculation");
        queryInput.setTextColor(overlayTextColor);
        queryInput.setHintTextColor(overlayMutedColor);
        queryInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        queryInput.setBackgroundColor(light ? 0x223F4A5C : 0x553F4A5C);
        queryInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence value, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence value, int start, int before, int count) {
                renderResults(value.toString());
            }

            @Override
            public void afterTextChanged(android.text.Editable value) {
            }
        });
        panel.addView(queryInput, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));

        LinearLayout actions = new LinearLayout(this);
        Button search = button("Web search");
        search.setOnClickListener(view -> searchWeb());
        actions.addView(search, new LinearLayout.LayoutParams(0, dp(42), 1));
        Button calculate = button("Calculate");
        calculate.setOnClickListener(view -> calculate());
        actions.addView(calculate, new LinearLayout.LayoutParams(0, dp(42), 1));
        panel.addView(actions);

        calculation = text("", 14, light ? Color.rgb(32, 112, 62) : 0xFFBCE6C9);
        panel.addView(calculation);

        ScrollView scroll = new ScrollView(this);
        results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(results);
        panel.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(250)));
        renderResults("");
    }

    private void toggleExpanded() {
        setExpanded(!expanded);
    }

    private void setExpanded(boolean value) {
        expanded = value;
        if (expanded) {
            windowParams.flags &= ~WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        } else {
            windowParams.flags |= WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        }
        if (panel != null && panel.isAttachedToWindow()) {
            windowManager.removeView(panel);
        }
        renderOverlay();
        try {
            windowManager.addView(panel, windowParams);
        } catch (WindowManager.BadTokenException exception) {
            stopSelf();
        }
    }

    private void renderResults(String query) {
        if (results == null) {
            return;
        }
        results.removeAllViews();
        String normalized = query.trim().toLowerCase(Locale.ROOT);
        Set<String> favorites = Prefs.favorites(this);
        List<LauncherApp> matching = new ArrayList<>();
        for (LauncherApp app : installedApps) {
            if (normalized.isEmpty()
                    || app.label.toLowerCase(Locale.ROOT).contains(normalized)) {
                matching.add(app);
            }
        }
        if (normalized.isEmpty()) {
            List<String> recentOrder = Prefs.recents(this);
            matching.sort(Comparator
                    .comparing((LauncherApp app) -> !favorites.contains(app.packageName))
                    .thenComparingInt(app -> {
                        int index = recentOrder.indexOf(app.packageName);
                        return index < 0 ? Integer.MAX_VALUE : index;
                    })
                    .thenComparing(app -> app.label.toLowerCase(Locale.ROOT)));
        }

        TextView appsHeading = text("Apps", 13, overlayMutedColor);
        results.addView(appsHeading);
        for (LauncherApp app : matching) {
            addAppRow(app, favorites.contains(app.packageName));
        }
        if (matching.isEmpty()) {
            TextView empty = text("No matching apps", 14, overlayMutedColor);
            results.addView(empty);
        }

        List<WebShortcut> shortcuts = Prefs.shortcuts(this);
        if (!shortcuts.isEmpty()) {
            results.addView(text("Shortcuts", 13, 0xFFB9C4D5));
            for (WebShortcut shortcut : shortcuts) {
                if (normalized.isEmpty() || shortcut.label.toLowerCase(Locale.ROOT).contains(normalized)) {
                    Button item = button(shortcut.label);
                    item.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                    item.setOnClickListener(view -> openUrl(shortcut.url));
                    results.addView(item);
                }
            }
        }
    }

    private void addAppRow(LauncherApp app, boolean favorite) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(this);
        icon.setImageDrawable(app.icon);
        icon.setContentDescription(app.label);
        row.addView(icon, new LinearLayout.LayoutParams(dp(36), dp(36)));

        TextView name = text(app.label, 14, overlayTextColor);
        name.setPadding(dp(8), dp(6), dp(4), dp(6));
        name.setOnClickListener(view -> launchApp(app));
        row.addView(name, new LinearLayout.LayoutParams(0, dp(46), 1));

        Button star = button(favorite ? "★" : "☆");
        star.setContentDescription(favorite ? "Remove " + app.label + " from favorites"
                : "Add " + app.label + " to favorites");
        star.setOnClickListener(view -> {
            Prefs.setFavorite(this, app.packageName, !favorite);
            renderResults(queryInput.getText().toString());
        });
        row.addView(star);
        results.addView(row);
    }

    private void launchApp(LauncherApp app) {
        Intent launch = getPackageManager().getLaunchIntentForPackage(app.packageName);
        if (launch == null) {
            Toast.makeText(this, "This app cannot be opened.", Toast.LENGTH_SHORT).show();
            return;
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Prefs.addRecent(this, app.packageName);
        startActivity(launch);
        setExpanded(false);
    }

    private void searchWeb() {
        String query = queryInput.getText().toString().trim();
        if (query.isEmpty()) {
            Toast.makeText(this, "Enter a search term first.", Toast.LENGTH_SHORT).show();
            return;
        }
        openUrl("https://www.google.com/search?q=" + Uri.encode(query));
    }

    private void calculate() {
        try {
            double result = Calculator.evaluate(queryInput.getText().toString());
            calculation.setText("= " + result);
        } catch (IllegalArgumentException exception) {
            calculation.setText(exception.getMessage());
        }
    }

    private void openUrl(String url) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
            setExpanded(false);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, "No browser is available.", Toast.LENGTH_SHORT).show();
        }
    }

    private List<LauncherApp> loadApps() {
        Intent launcherIntent = new Intent(Intent.ACTION_MAIN);
        launcherIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> activities;
        if (Build.VERSION.SDK_INT >= 33) {
            activities = getPackageManager().queryIntentActivities(
                    launcherIntent, PackageManager.ResolveInfoFlags.of(0));
        } else {
            activities = getPackageManager().queryIntentActivities(launcherIntent, 0);
        }
        List<LauncherApp> apps = new ArrayList<>();
        for (ResolveInfo info : activities) {
            String packageName = info.activityInfo.packageName;
            if (!getPackageName().equals(packageName)) {
                apps.add(new LauncherApp(info.loadLabel(getPackageManager()).toString(),
                        packageName, info.loadIcon(getPackageManager())));
            }
        }
        Collections.sort(apps, Comparator.comparing(app -> app.label.toLowerCase(Locale.ROOT)));
        return apps;
    }

    private Button button(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(13);
        button.setMinHeight(dp(38));
        button.setMinimumHeight(dp(38));
        return button;
    }

    private TextView text(String value, int size, int color) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        return text;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onDestroy() {
        if (panel != null && panel.isAttachedToWindow()) {
            windowManager.removeView(panel);
        }
        panel = null;
        stopForeground(true);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private final class DragHandler implements View.OnTouchListener {
        private int initialX;
        private int initialY;
        private float startX;
        private float startY;

        @Override
        public boolean onTouch(View view, MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                initialX = windowParams.x;
                initialY = windowParams.y;
                startX = event.getRawX();
                startY = event.getRawY();
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_MOVE) {
                windowParams.x = initialX + Math.round(startX - event.getRawX());
                windowParams.y = initialY + Math.round(event.getRawY() - startY);
                windowManager.updateViewLayout(panel, windowParams);
                return true;
            }
            return event.getAction() == MotionEvent.ACTION_UP;
        }
    }

    private static final class LauncherApp {
        final String label;
        final String packageName;
        final android.graphics.drawable.Drawable icon;

        LauncherApp(String label, String packageName, android.graphics.drawable.Drawable icon) {
            this.label = label;
            this.packageName = packageName;
            this.icon = icon;
        }
    }
}
