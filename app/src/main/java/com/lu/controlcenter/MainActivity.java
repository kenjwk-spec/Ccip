package com.lu.controlcenter;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 200, 48, 48);
        add(root, "1. Aktifkan layanan aksesibilitas",
                new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        add(root, "2. Izinkan ubah brightness",
                new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        Uri.parse("package:" + getPackageName())));
        add(root, "3. Izinkan mode Fokus dan Senyap",
                new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
        add(root, "4. Izinkan baca info lagu",
                new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        setContentView(root);
    }

    private void add(LinearLayout root, String text, Intent i) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setOnClickListener(v -> startActivity(i));
        root.addView(btn);
    }
}
