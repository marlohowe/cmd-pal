package com.marlohowe.cmdpal;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public final class SettingsActivity extends Activity {
    private LinearLayout page;
    private LinearLayout shortcutList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        render();
    }

    private void render() {
        boolean light = Prefs.lightTheme(this);
        int foreground = light ? Color.rgb(28, 35, 46) : Color.WHITE;
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(28), dp(20), dp(20));
        page.setBackgroundColor(light ? Color.rgb(244, 246, 250) : Color.rgb(21, 26, 34));

        TextView title = new TextView(this);
        title.setText("CMD Pal settings");
        title.setTextColor(foreground);
        title.setTextSize(26);
        title.setPadding(0, 0, 0, dp(12));
        page.addView(title);

        Button themeButton = new Button(this);
        themeButton.setText(light ? "Use dark appearance" : "Use light appearance");
        themeButton.setOnClickListener(view -> {
            Prefs.setLightTheme(this, !Prefs.lightTheme(this));
            render();
        });
        page.addView(themeButton);

        TextView uiHeading = new TextView(this);
        uiHeading.setText("Launcher appearance");
        uiHeading.setTextColor(foreground);
        uiHeading.setTextSize(20);
        uiHeading.setPadding(0, dp(22), 0, dp(8));
        page.addView(uiHeading);

        Switch compactSwitch = new Switch(this);
        compactSwitch.setText("Compact floating button");
        compactSwitch.setTextColor(foreground);
        compactSwitch.setChecked(Prefs.compactOverlay(this));
        compactSwitch.setOnCheckedChangeListener((button, checked) ->
                Prefs.setCompactOverlay(this, checked));
        page.addView(compactSwitch);

        TextView compactDescription = settingDescription(
                "Use a small pill while collapsed. Turn this off for a wider launcher.");
        page.addView(compactDescription);

        addSliderSetting(page, foreground, "Launcher size",
                "Smaller values make the floating panel and its controls smaller.",
                Prefs.overlayScale(this), 65, 120, "%", value -> Prefs.setOverlayScale(this, value));
        addSliderSetting(page, foreground, "Panel opacity",
                "Choose how transparent the floating panel looks.",
                Prefs.overlayOpacity(this), 35, 100, "%", value -> Prefs.setOverlayOpacity(this, value));

        TextView searchHeading = new TextView(this);
        searchHeading.setText("Web search provider");
        searchHeading.setTextColor(foreground);
        searchHeading.setTextSize(16);
        searchHeading.setPadding(0, dp(14), 0, dp(4));
        page.addView(searchHeading);

        Spinner searchProvider = new Spinner(this);
        String[] providerLabels = {"Google", "DuckDuckGo", "Bing"};
        String[] providerKeys = {"google", "duckduckgo", "bing"};
        android.widget.ArrayAdapter<String> providerAdapter = new android.widget.ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, providerLabels);
        providerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        searchProvider.setAdapter(providerAdapter);
        int selectedProvider = 0;
        String savedProvider = Prefs.searchProvider(this);
        for (int index = 0; index < providerKeys.length; index++) {
            if (providerKeys[index].equals(savedProvider)) {
                selectedProvider = index;
                break;
            }
        }
        searchProvider.setSelection(selectedProvider);
        searchProvider.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent,
                                       android.view.View view, int position, long id) {
                Prefs.setSearchProvider(SettingsActivity.this, providerKeys[position]);
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });
        page.addView(searchProvider);

        TextView shortcutHeading = new TextView(this);
        shortcutHeading.setText("Web shortcuts");
        shortcutHeading.setTextColor(foreground);
        shortcutHeading.setTextSize(20);
        shortcutHeading.setPadding(0, dp(24), 0, dp(8));
        page.addView(shortcutHeading);

        EditText labelInput = new EditText(this);
        labelInput.setSingleLine(true);
        labelInput.setHint("Shortcut name");
        page.addView(labelInput);
        EditText urlInput = new EditText(this);
        urlInput.setSingleLine(true);
        urlInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        urlInput.setHint("https://example.com");
        page.addView(urlInput);
        Button addShortcut = new Button(this);
        addShortcut.setText("Add shortcut");
        addShortcut.setOnClickListener(view -> addShortcut(labelInput, urlInput));
        page.addView(addShortcut);

        shortcutList = new LinearLayout(this);
        shortcutList.setOrientation(LinearLayout.VERTICAL);
        page.addView(shortcutList);
        renderShortcuts();

        TextView privacyNote = new TextView(this);
        privacyNote.setText("CMD Pal only lists apps with launcher icons. It does not start on boot or request contacts, files, location, or other broad access.");
        privacyNote.setTextColor(foreground);
        privacyNote.setTextSize(14);
        privacyNote.setPadding(0, dp(20), 0, dp(12));
        page.addView(privacyNote);

        Button clearHistory = new Button(this);
        clearHistory.setText("Clear recent apps");
        clearHistory.setOnClickListener(view -> {
            Prefs.clearRecents(this);
            Toast.makeText(this, "Recent apps cleared", Toast.LENGTH_SHORT).show();
        });
        page.addView(clearHistory);
        Button clearFavorites = new Button(this);
        clearFavorites.setText("Clear favorites");
        clearFavorites.setOnClickListener(view -> {
            Prefs.clearFavorites(this);
            Toast.makeText(this, "Favorites cleared", Toast.LENGTH_SHORT).show();
        });
        page.addView(clearFavorites);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
    }

    private void addSliderSetting(LinearLayout parent, int foreground, String title,
                                  String description, int initialValue, int minimum, int maximum,
                                  String suffix, java.util.function.IntConsumer onSave) {
        TextView label = new TextView(this);
        label.setText(title + ": " + initialValue + suffix);
        label.setTextColor(foreground);
        label.setTextSize(16);
        label.setPadding(0, dp(14), 0, 0);
        parent.addView(label);

        TextView helper = settingDescription(description);
        parent.addView(helper);

        SeekBar slider = new SeekBar(this);
        slider.setMax(maximum - minimum);
        slider.setProgress(Math.max(0, Math.min(slider.getMax(), initialValue - minimum)));
        slider.setContentDescription(title);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                label.setText(title + ": " + (minimum + progress) + suffix);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                onSave.accept(minimum + seekBar.getProgress());
            }
        });
        parent.addView(slider);
    }

    private TextView settingDescription(String description) {
        TextView helper = new TextView(this);
        helper.setText(description);
        helper.setTextColor(Prefs.lightTheme(this)
                ? Color.rgb(83, 97, 116) : Color.rgb(190, 201, 218));
        helper.setTextSize(13);
        helper.setPadding(0, dp(2), 0, dp(4));
        return helper;
    }

    private void addShortcut(EditText labelInput, EditText urlInput) {
        String label = labelInput.getText().toString().trim();
        String url = urlInput.getText().toString().trim();
        Uri parsed = Uri.parse(url);
        String scheme = parsed.getScheme();
        if (label.isEmpty() || parsed.getHost() == null
                || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) {
            Toast.makeText(this, "Enter a name and a valid http or https URL.", Toast.LENGTH_LONG).show();
            return;
        }
        List<WebShortcut> shortcuts = Prefs.shortcuts(this);
        shortcuts.add(new WebShortcut(label, parsed.toString()));
        Prefs.saveShortcuts(this, shortcuts);
        labelInput.setText("");
        urlInput.setText("");
        renderShortcuts();
    }

    private void renderShortcuts() {
        shortcutList.removeAllViews();
        List<WebShortcut> shortcuts = Prefs.shortcuts(this);
        for (int index = 0; index < shortcuts.size(); index++) {
            final int itemIndex = index;
            WebShortcut shortcut = shortcuts.get(index);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setOrientation(LinearLayout.HORIZONTAL);

            TextView description = new TextView(this);
            description.setText(shortcut.label + "\n" + shortcut.url);
            description.setTextColor(Prefs.lightTheme(this)
                    ? Color.rgb(28, 35, 46) : Color.WHITE);
            description.setTextSize(14);
            row.addView(description, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            Button remove = new Button(this);
            remove.setText("Remove");
            remove.setOnClickListener(view -> {
                List<WebShortcut> current = new ArrayList<>(Prefs.shortcuts(this));
                if (itemIndex < current.size()) {
                    current.remove(itemIndex);
                    Prefs.saveShortcuts(this, current);
                    renderShortcuts();
                }
            });
            row.addView(remove);
            shortcutList.addView(row);
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
