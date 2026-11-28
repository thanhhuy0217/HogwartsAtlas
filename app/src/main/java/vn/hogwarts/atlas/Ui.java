package vn.hogwarts.atlas;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
    final Context context;
    Ui(Context context) { this.context = context; }
    int dp(float value) { return Math.round(value * context.getResources().getDisplayMetrics().density); }
    TextView text(String s, int sp, int color, boolean bold) {
        TextView v = new TextView(context);
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER_VERTICAL);
        if (bold) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return v;
    }
    void pad(android.view.View v, int l, int t, int r, int b) {
        v.setPadding(dp(l), dp(t), dp(r), dp(b));
    }
    void icon(TextView view, int resource, int color, int size) {
        android.graphics.drawable.Drawable d = context.getDrawable(resource).mutate();
        d.setTint(color);
        d.setBounds(0, 0, dp(size), dp(size));
        view.setCompoundDrawables(d, null, null, null);
        view.setCompoundDrawablePadding(dp(6));
    }
    android.widget.ImageButton iconButton(int resource, String tag, String label, int color) {
        android.widget.ImageButton b = new android.widget.ImageButton(context);
        b.setImageResource(resource);
        b.setColorFilter(color);
        b.setTag(tag);
        b.setContentDescription(label);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x32677390), shape(0, 12, 0), null));
        return b;
    }
    LinearLayout column() {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        return box;
    }
    LinearLayout row() {
        LinearLayout box = new LinearLayout(context);
        box.setGravity(Gravity.CENTER_VERTICAL);
        return box;
    }
    LinearLayout.LayoutParams flex() { return new LinearLayout.LayoutParams(0, -2, 1); }
    GradientDrawable shape(int color, int radius, int border) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        if (border != 0) g.setStroke(dp(1), border);
        return g;
    }
    TextView button(String text, String tag, int fg, int bg, int border) {
        TextView v = text(text, 13, fg, true);
        v.setTag(tag);
        v.setGravity(Gravity.CENTER);
        v.setMinHeight(dp(40));
        pad(v, 12, 0, 12, 0);
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x3066988b), shape(bg, 12, border), null));
        v.setFocusable(true);
        return v;
    }
}

