package com.lu.controlcenter;

import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

class MusicCard extends LinearLayout {
    private final ImageView art, play;
    private final TextView title, artist;
    private String player = "com.spotify.music";
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            refresh();
            postDelayed(this, 700);
        }
    };

    MusicCard(Context c, IntConsumer onKey, Consumer<String> onOpen) {
        super(c);
        setOrientation(VERTICAL);
        setPadding(dp(10), dp(12), dp(10), dp(6));

        LinearLayout top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER_VERTICAL);
        art = new ImageView(c);
        art.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable box = new GradientDrawable();
        box.setColor(0x33FFFFFF);
        box.setCornerRadius(dp(10));
        art.setBackground(box);
        art.setClipToOutline(true);
        top.addView(art, new LayoutParams(dp(48), dp(48)));

        LinearLayout text = new LinearLayout(c);
        text.setOrientation(VERTICAL);
        text.setPadding(dp(8), 0, 0, 0);
        title = line(c, 13, Color.WHITE);
        artist = line(c, 11, 0xB3FFFFFF);
        text.addView(title);
        text.addView(artist);
        top.addView(text, new LayoutParams(0, -2, 1));
        top.setOnClickListener(v -> onOpen.accept(player));
        addView(top, new LayoutParams(-1, 0, 1));

        LinearLayout controls = new LinearLayout(c);
        controls.setGravity(Gravity.CENTER);
        button(c, controls, R.drawable.ic_prev, KeyEvent.KEYCODE_MEDIA_PREVIOUS, onKey);
        play = button(c, controls, R.drawable.ic_play, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, onKey);
        button(c, controls, R.drawable.ic_next, KeyEvent.KEYCODE_MEDIA_NEXT, onKey);
        addView(controls, new LayoutParams(-1, dp(56)));
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView line(Context c, int size, int color) {
        TextView t = new TextView(c);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    private ImageView button(Context c, LinearLayout row, int icon, int key, IntConsumer onKey) {
        ImageView b = new ImageView(c);
        b.setImageResource(icon);
        b.setPadding(dp(10), dp(14), dp(10), dp(14));
        b.setOnClickListener(v -> onKey.accept(key));
        row.addView(b, new LayoutParams(0, -1, 1));
        return b;
    }

    private void refresh() {
        MediaController media = null;
        try {
            MediaSessionManager m = getContext().getSystemService(MediaSessionManager.class);
            List<MediaController> list = m.getActiveSessions(
                    new ComponentName(getContext(), MediaAccess.class));
            if (!list.isEmpty()) media = list.get(0);
        } catch (SecurityException e) {
            show("Izin belum aktif", "Buka app, tombol 4", null, false);
            return;
        }
        if (media == null) {
            show("Belum ada lagu", "Tap buat buka Spotify", null, false);
            return;
        }
        player = media.getPackageName();
        MediaMetadata d = media.getMetadata();
        PlaybackState state = media.getPlaybackState();
        boolean playing = state != null && state.getState() == PlaybackState.STATE_PLAYING;
        if (d == null) {
            show("Lagu tanpa info", "", null, playing);
            return;
        }
        Bitmap cover = d.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (cover == null) cover = d.getBitmap(MediaMetadata.METADATA_KEY_ART);
        show(d.getText(MediaMetadata.METADATA_KEY_TITLE),
                d.getText(MediaMetadata.METADATA_KEY_ARTIST), cover, playing);
    }

    private void show(CharSequence t, CharSequence a, Bitmap cover, boolean playing) {
        title.setText(t);
        artist.setText(a);
        art.setImageBitmap(cover);
        play.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        tick.run();
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(tick);
        super.onDetachedFromWindow();
    }
}
