package com.lu.controlcenter;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;
import java.util.function.IntConsumer;

/** Slider tegak ala iPhone. */
class VSlider extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Drawable icon;
    private final IntConsumer onChange;
    private final int max;
    private int value;

    VSlider(Context c, int iconId, int max, int value, IntConsumer onChange) {
        super(c);
        this.icon = c.getDrawable(iconId).mutate();
        this.max = max;
        this.value = value;
        this.onChange = onChange;
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), r = w * 0.32f;
        Path clip = new Path();
        clip.addRoundRect(0, 0, w, h, r, r, Path.Direction.CW);
        c.save();
        c.clipPath(clip);
        c.drawColor(0x33FFFFFF);
        paint.setColor(0xD9FFFFFF);
        float top = h - h * value / max;
        c.drawRect(0, top, w, h, paint);
        c.restore();
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(getResources().getDisplayMetrics().density);
        paint.setColor(0x66FFFFFF);
        c.drawRoundRect(0, 0, w, h, r, r, paint);
        paint.setStyle(Paint.Style.FILL);
        int s = (int) (w * 0.4f);
        int x = (int) (w - s) / 2, y = (int) (h - s * 1.6f);
        icon.setBounds(x, y, x + s, y + s);
        icon.setTint(top < y + s / 2f ? 0xFF1C1C1E : 0xFFFFFFFF);
        icon.draw(c);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float f = 1 - e.getY() / getHeight();
        value = Math.round(Math.max(0, Math.min(1, f)) * max);
        onChange.accept(value);
        invalidate();
        return true;
    }
}
