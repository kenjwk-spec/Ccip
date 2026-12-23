package com.lu.controlcenter;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.app.NotificationManager;
import android.content.Intent;
import android.provider.AlarmClock;
import android.provider.MediaStore;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

public class PanelService extends AccessibilityService {
    private WindowManager wm;
    private View left, right, panel;
    private CameraManager camera;
    private AudioManager audio;
    private String torchId;
    private View torchTile;
    private NotificationManager notif;
    private boolean torchOn;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final CameraManager.TorchCallback torch = new CameraManager.TorchCallback() {
        @Override
        public void onTorchModeChanged(String id, boolean on) {
            if (!id.equals(torchId)) return;
            torchOn = on;
            if (torchTile != null) paintTile(torchTile, on);
        }
    };

    @Override
    protected void onServiceConnected() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        camera = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        notif = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        try {
            for (String id : camera.getCameraIdList()) {
                Boolean flash = camera.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (Boolean.TRUE.equals(flash)) { torchId = id; break; }
            }
        } catch (Exception ignored) { }
        camera.registerTorchCallback(torch, handler);
        left = strip(Gravity.LEFT, () -> performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS));
        right = strip(Gravity.RIGHT, this::showPanel);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private WindowManager.LayoutParams params(int w, int h) {
        return new WindowManager.LayoutParams(w, h,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
    }

    private View strip(int side, Runnable action) {
        View v = new View(this);
        v.setOnTouchListener(new View.OnTouchListener() {
            float startY;
            boolean fired;
            @Override
            public boolean onTouch(View view, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    startY = e.getRawY();
                    fired = false;
                } else if (e.getAction() == MotionEvent.ACTION_MOVE
                        && !fired && e.getRawY() - startY > dp(30)) {
                    fired = true;
                    action.run();
                }
                return true;
            }
        });
        int half = getResources().getDisplayMetrics().widthPixels / 2;
        WindowManager.LayoutParams p = params(half, dp(32));
        p.gravity = Gravity.TOP | side;
        wm.addView(v, p);
        return v;
    }

    private Drawable glass(int tint, float radius) {
        return Glass.make(tint, radius, getResources().getDisplayMetrics().density);
    }

    private void showPanel() {
        if (panel != null) return;
        FrameLayout bg = new FrameLayout(this);
        bg.setBackgroundColor(0x40000000);
        bg.setOnClickListener(v -> hidePanel());

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(12), dp(12), dp(12));
        box.setBackground(glass(0x26FFFFFF, dp(34)));
        box.setClickable(true);

        View[] net = {
            tile(R.drawable.ic_wifi, "Wi-Fi", false, v -> open(Settings.Panel.ACTION_WIFI)),
            tile(R.drawable.ic_data, "Data", false, v -> open(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)),
            tile(R.drawable.ic_bt, "Bluetooth", false, v -> open(Settings.ACTION_BLUETOOTH_SETTINGS)),
            tile(R.drawable.ic_plane, "Pesawat", false, v -> open(Settings.ACTION_AIRPLANE_MODE_SETTINGS))};
        torchTile = tile(R.drawable.ic_torch, "Senter", torchOn, v -> toggleTorch());
        boolean auto = Settings.System.getInt(getContentResolver(),
                Settings.System.ACCELEROMETER_ROTATION, 1) == 1;
        boolean dnd = notif.getCurrentInterruptionFilter()
                != NotificationManager.INTERRUPTION_FILTER_ALL;
        boolean silent = audio.getRingerMode() != AudioManager.RINGER_MODE_NORMAL;
        View[] quick = {torchTile,
            tile(R.drawable.ic_rotate, "Kunci putar", !auto, v -> toggleRotation(v, !v.isSelected())),
            tile(R.drawable.ic_dnd, "Fokus", dnd, v -> toggleDnd(v, !v.isSelected())),
            tile(R.drawable.ic_silent, "Senyap", silent, v -> toggleSilent(v, !v.isSelected()))};
        net[0].setBackground(glass(0xCC0A84FF, dp(30)));
        net[1].setBackground(glass(0xCC30D158, dp(30)));
        net[2].setBackground(glass(0xCC0A84FF, dp(30)));
        LinearLayout docks = new LinearLayout(this);
        add(docks, dock(net), 1);
        add(docks, dock(quick), 1);
        box.addView(docks, new LinearLayout.LayoutParams(-1, dp(148)));

        LinearLayout middle = new LinearLayout(this);
        int now = Settings.System.getInt(getContentResolver(),
                Settings.System.SCREEN_BRIGHTNESS, 128);
        add(middle, new VSlider(this, R.drawable.ic_sun, 255, now, this::setBrightness), 1);
        add(middle, new VSlider(this, R.drawable.ic_volume,
                audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC),
                audio.getStreamVolume(AudioManager.STREAM_MUSIC),
                p -> audio.setStreamVolume(AudioManager.STREAM_MUSIC, p, 0)), 1);
        MusicCard music = new MusicCard(this, this::media, this::openPlayer);
        music.setBackground(glass(0x2EFFFFFF, dp(30)));
        add(middle, music, 2);
        box.addView(middle, new LinearLayout.LayoutParams(-1, dp(150)));

        row(box,
            tile(R.drawable.ic_camera, "Kamera", false,
                v -> launch(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))),
            tile(R.drawable.ic_alarm, "Alarm", false,
                v -> launch(new Intent(AlarmClock.ACTION_SHOW_ALARMS))),
            tile(R.drawable.ic_timer, "Timer", false,
                v -> launch(new Intent(AlarmClock.ACTION_SHOW_TIMERS))),
            tile(R.drawable.ic_calc, "Kalkulator", false,
                v -> launch(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN,
                        Intent.CATEGORY_APP_CALCULATOR))));
        row(box,
            tile(R.drawable.ic_shot, "Screenshot", false, v -> {
                hidePanel();
                handler.postDelayed(() -> performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT), 400);
            }),
            tile(R.drawable.ic_lock, "Kunci layar", false,
                v -> { hidePanel(); performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN); }),
            tile(R.drawable.ic_power, "Daya", false,
                v -> { hidePanel(); performGlobalAction(GLOBAL_ACTION_POWER_DIALOG); }),
            tile(R.drawable.ic_settings, "Setelan", false, v -> open(Settings.ACTION_SETTINGS)));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(320),
                FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.RIGHT);
        lp.setMargins(dp(10), dp(36), dp(10), dp(10));
        bg.addView(scroll, lp);
        panel = bg;
        WindowManager.LayoutParams full = params(-1, -1);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (wm.isCrossWindowBlurEnabled()) {
                full.flags |= WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
                full.setBlurBehindRadius(dp(30));
            } else {
                bg.setBackgroundColor(0xCC10141C);
            }
        } else {
            bg.setBackgroundColor(0xCC10141C);
        }
        wm.addView(bg, full);
        scroll.setTranslationY(-dp(600));
        scroll.animate().translationY(0).setDuration(220).start();
    }

    private View tile(int icon, String label, boolean on, View.OnClickListener l) {
        ImageView b = new ImageView(this);
        b.setImageResource(icon);
        b.setContentDescription(label);
        b.setPadding(dp(17), dp(17), dp(17), dp(17));
        paintTile(b, on);
        b.setOnClickListener(l);
        return b;
    }

    private void paintTile(View v, boolean on) {
        v.setSelected(on);
        v.setBackground(glass(on ? 0xCC0A84FF : 0x33FFFFFF, dp(30)));
    }

    private void row(LinearLayout box, View... tiles) {
        LinearLayout r = new LinearLayout(this);
        for (View t : tiles) {
            FrameLayout cell = new FrameLayout(this);
            cell.addView(t, new FrameLayout.LayoutParams(dp(60), dp(60), Gravity.CENTER));
            r.addView(cell, new LinearLayout.LayoutParams(0, dp(72), 1));
        }
        box.addView(r);
    }

    private View dock(View[] tiles) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setBackground(glass(0x2EFFFFFF, dp(30)));
        for (int i = 0; i < tiles.length; i += 2) {
            LinearLayout r = new LinearLayout(this);
            r.setGravity(Gravity.CENTER);
            for (int j = i; j < i + 2; j++) {
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(54), dp(54));
                p.setMargins(dp(4), dp(4), dp(4), dp(4));
                tiles[j].setPadding(dp(15), dp(15), dp(15), dp(15));
                r.addView(tiles[j], p);
            }
            card.addView(r);
        }
        return card;
    }

    private void add(LinearLayout r, View v, int weight) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, weight);
        p.setMargins(dp(6), dp(6), dp(6), dp(6));
        r.addView(v, p);
    }

    private void setBrightness(int p) {
        if (!Settings.System.canWrite(this)) return;
        Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
        Settings.System.putInt(getContentResolver(),
                Settings.System.SCREEN_BRIGHTNESS, Math.max(1, p));
    }

    private void toggleRotation(View v, boolean lock) {
        if (!Settings.System.canWrite(this)) {
            toast("Izinkan ubah setelan sistem dulu di app");
            return;
        }
        Settings.System.putInt(getContentResolver(),
                Settings.System.ACCELEROMETER_ROTATION, lock ? 0 : 1);
        paintTile(v, lock);
    }

    private void toggleDnd(View v, boolean on) {
        if (!notif.isNotificationPolicyAccessGranted()) {
            open(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
            return;
        }
        notif.setInterruptionFilter(on ? NotificationManager.INTERRUPTION_FILTER_PRIORITY
                : NotificationManager.INTERRUPTION_FILTER_ALL);
        paintTile(v, on);
    }

    private void toggleSilent(View v, boolean on) {
        if (!notif.isNotificationPolicyAccessGranted()) {
            open(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
            return;
        }
        audio.setRingerMode(on ? AudioManager.RINGER_MODE_SILENT
                : AudioManager.RINGER_MODE_NORMAL);
        paintTile(v, on);
    }

    private void openPlayer(String pkg) {
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) toast("Aplikasinya nggak ketemu");
        else launch(i);
    }

    private void launch(Intent i) {
        hidePanel();
        try {
            startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            toast("Aplikasinya nggak ketemu");
        }
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private void toggleTorch() {
        try {
            if (torchId != null) camera.setTorchMode(torchId, !torchOn);
        } catch (Exception e) {
            Toast.makeText(this, "Senter lagi dipakai", Toast.LENGTH_SHORT).show();
        }
    }

    private void media(int key) {
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
    }

    private void open(String action) {
        hidePanel();
        startActivity(new Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private void hidePanel() {
        if (panel != null) { wm.removeView(panel); panel = null; torchTile = null; }
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }

    @Override
    public void onDestroy() {
        if (wm != null) {
            hidePanel();
            if (left != null) wm.removeView(left);
            if (right != null) wm.removeView(right);
            camera.unregisterTorchCallback(torch);
        }
        super.onDestroy();
    }
}
