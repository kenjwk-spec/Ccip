package com.lu.controlcenter;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.Drawable;

/** Latar kaca: isi tembus pandang, kilau di atas, garis tepi tipis. */
class Glass {
    static Drawable make(int tint, float radius, float density) {
        GradientDrawable base = new GradientDrawable();
        base.setColor(tint);
        base.setCornerRadius(radius);
        GradientDrawable shine = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0x55FFFFFF, Color.TRANSPARENT, 0x22FFFFFF});
        shine.setCornerRadius(radius);
        shine.setStroke(Math.max(1, Math.round(density)), 0x66FFFFFF);
        return new LayerDrawable(new Drawable[]{base, shine});
    }
}
