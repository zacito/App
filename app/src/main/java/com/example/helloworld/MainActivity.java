package com.example.helloworld;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private ShortcutStore store;
    private GridLayout grid;
    private float density;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setTitle("Launcher");

        density = getResources().getDisplayMetrics().density;
        store = new ShortcutStore(this);
        grid = findViewById(R.id.grid);

        View root = findViewById(R.id.root);
        int basePad = Math.round(16 * density);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(basePad + bars.left, basePad + bars.top,
                    basePad + bars.right, basePad + bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        findViewById(R.id.add_site_button).setOnClickListener(v -> siteDialog(-1));
        findViewById(R.id.add_app_button).setOnClickListener(v -> appPicker());
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildGrid();
    }

    private void buildGrid() {
        grid.removeAllViews();
        List<ShortcutStore.Shortcut> items = store.shortcuts();
        for (int i = 0; i < items.size(); i++) {
            final int index = i;
            ShortcutStore.Shortcut s = items.get(i);

            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER);
            tile.setBackgroundResource(R.drawable.tile_bg);
            int pad = Math.round(8 * density);
            tile.setPadding(pad, pad, pad, pad);

            TextView name = new TextView(this);
            name.setText(s.name);
            name.setTextSize(16);
            name.setGravity(Gravity.CENTER);
            name.setMaxLines(2);

            TextView sub = new TextView(this);
            sub.setText(s.isSite() ? hostOf(s.target) : "app");
            sub.setTextSize(11);
            sub.setTextColor(0xFF888888);
            sub.setGravity(Gravity.CENTER);
            sub.setMaxLines(1);

            tile.addView(name);
            tile.addView(sub);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = Math.round(96 * density);
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            int margin = Math.round(6 * density);
            params.setMargins(margin, margin, margin, margin);
            tile.setLayoutParams(params);

            tile.setOnClickListener(v -> open(s));
            tile.setOnLongClickListener(v -> {
                tileMenu(index);
                return true;
            });

            grid.addView(tile);
        }
    }

    private String hostOf(String url) {
        String host = Uri.parse(url).getHost();
        return host == null ? url : host;
    }

    private void open(ShortcutStore.Shortcut s) {
        try {
            if (s.isSite()) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(s.target)));
            } else {
                Intent launch = getPackageManager().getLaunchIntentForPackage(s.target);
                if (launch == null) {
                    Toast.makeText(this, s.name + " isn't installed anymore",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                startActivity(launch);
            }
        } catch (Exception e) {
            Toast.makeText(this, "Couldn't open " + s.name, Toast.LENGTH_SHORT).show();
        }
    }

    private void tileMenu(final int index) {
        ShortcutStore.Shortcut s = store.shortcuts().get(index);
        String[] options = {"Edit", "Move earlier", "Move later", "Delete"};
        new AlertDialog.Builder(this)
                .setTitle(s.name)
                .setItems(options, (d, which) -> {
                    List<ShortcutStore.Shortcut> items = store.shortcuts();
                    switch (which) {
                        case 0:
                            if (s.isSite()) siteDialog(index);
                            else renameDialog(index);
                            break;
                        case 1:
                            if (index > 0) {
                                Collections.swap(items, index, index - 1);
                                store.save();
                                buildGrid();
                            }
                            break;
                        case 2:
                            if (index < items.size() - 1) {
                                Collections.swap(items, index, index + 1);
                                store.save();
                                buildGrid();
                            }
                            break;
                        case 3:
                            items.remove(index);
                            store.save();
                            buildGrid();
                            break;
                    }
                })
                .show();
    }

    private LinearLayout dialogBox(EditText... fields) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * density);
        box.setPadding(pad, Math.round(8 * density), pad, 0);
        for (EditText f : fields) box.addView(f);
        return box;
    }

    private void siteDialog(final int index) {
        boolean editing = index >= 0;
        EditText nameField = new EditText(this);
        nameField.setHint("Name");
        EditText urlField = new EditText(this);
        urlField.setHint("Site address (e.g. kscmn.com)");
        if (editing) {
            ShortcutStore.Shortcut s = store.shortcuts().get(index);
            nameField.setText(s.name);
            urlField.setText(s.target);
        }
        new AlertDialog.Builder(this)
                .setTitle(editing ? "Edit site" : "Add site")
                .setView(dialogBox(nameField, urlField))
                .setPositiveButton(editing ? "Save" : "Add", (d, w) -> {
                    String name = nameField.getText().toString().trim();
                    String url = urlField.getText().toString().trim();
                    if (name.isEmpty() || url.isEmpty()) {
                        Toast.makeText(this, "Name and address are both needed",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (!url.contains("://")) url = "https://" + url;
                    if (editing) {
                        ShortcutStore.Shortcut s = store.shortcuts().get(index);
                        s.name = name;
                        s.target = url;
                    } else {
                        store.shortcuts().add(
                                new ShortcutStore.Shortcut(name, "site", url));
                    }
                    store.save();
                    buildGrid();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void renameDialog(final int index) {
        EditText nameField = new EditText(this);
        nameField.setHint("Name");
        nameField.setText(store.shortcuts().get(index).name);
        new AlertDialog.Builder(this)
                .setTitle("Rename")
                .setView(dialogBox(nameField))
                .setPositiveButton("Save", (d, w) -> {
                    String name = nameField.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(this, "Name can't be empty",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    store.shortcuts().get(index).name = name;
                    store.save();
                    buildGrid();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void appPicker() {
        PackageManager pm = getPackageManager();
        Intent query = new Intent(Intent.ACTION_MAIN);
        query.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> found = pm.queryIntentActivities(query, 0);

        final List<String> labels = new ArrayList<>();
        final List<String> packages = new ArrayList<>();
        for (ResolveInfo info : found) {
            String pkg = info.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            labels.add(info.loadLabel(pm).toString());
            packages.add(pkg);
        }
        // Sort by label, keeping packages aligned.
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < labels.size(); i++) order.add(i);
        Collections.sort(order, (a, b) ->
                labels.get(a).compareToIgnoreCase(labels.get(b)));
        final String[] sortedLabels = new String[labels.size()];
        final String[] sortedPackages = new String[packages.size()];
        for (int i = 0; i < order.size(); i++) {
            sortedLabels[i] = labels.get(order.get(i));
            sortedPackages[i] = packages.get(order.get(i));
        }

        new AlertDialog.Builder(this)
                .setTitle("Add app")
                .setItems(sortedLabels, (d, which) -> {
                    store.shortcuts().add(new ShortcutStore.Shortcut(
                            sortedLabels[which], "app", sortedPackages[which]));
                    store.save();
                    buildGrid();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
