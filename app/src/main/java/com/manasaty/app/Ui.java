package com.manasaty.app;
import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

class Ui {
    static boolean dark(Activity a) { return a.getSharedPreferences("p", 0).getBoolean("dark", false); }
    static GradientDrawable round(int from, int to) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{from, to});
        g.setCornerRadius(44);
        return g;
    }
    static void add(LinearLayout box, View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 14, 0, 14);
        box.addView(v, lp);
    }
    static TextView card(Activity a, String s, int from, int to) {
        TextView v = new TextView(a);
        v.setText(s); v.setTextColor(0xFFFFFFFF); v.setTextSize(17); v.setGravity(Gravity.CENTER);
        v.setPadding(40, 44, 40, 44); v.setBackground(round(from, to)); v.setElevation(12);
        return v;
    }
    static View hero(Activity a, String title) {
        TextView v = card(a, "✨ " + title, 0xFF0F172A, 0xFF6D28D9);
        v.setTextSize(26); v.setTypeface(null, android.graphics.Typeface.BOLD); v.setPadding(40, 90, 40, 90);
        return v;
    }
    static View ring(Activity a, final int percent) {
        return new View(a) {
            @Override protected void onDraw(android.graphics.Canvas c) {
                android.graphics.Paint p = new android.graphics.Paint(1);
                float x = getWidth() / 2f, y = getHeight() / 2f, r = 180;
                p.setStyle(android.graphics.Paint.Style.STROKE); p.setStrokeWidth(44); p.setColor(0x33808080);
                c.drawCircle(x, y, r, p);
                p.setStrokeCap(android.graphics.Paint.Cap.ROUND); p.setColor(percent >= 75 ? 0xFF10B981 : 0xFFF59E0B);
                c.drawArc(x - r, y - r, x + r, y + r, -90, percent * 3.6f, false, p);
                p.setStyle(android.graphics.Paint.Style.FILL); p.setTextSize(90); p.setTextAlign(android.graphics.Paint.Align.CENTER);
                c.drawText(percent + "%", x, y + 32, p);
            }
        };
    }
    static View frame(Activity a, View content, int selected) {
        boolean en = a.getSharedPreferences("p", 0).getBoolean("en", false);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(dark(a) ? 0xFF0F172A : 0xFFF8FAFC);
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout bar = new LinearLayout(a);
        bar.setBackgroundColor(dark(a) ? 0xFF1E293B : 0xFFFFFFFF);
        bar.setElevation(24);
        String[] names = en ? new String[]{"🎓\nPlatforms", "👤\nAccount", "⚙️\nSettings", "💻\nDeveloper"}
            : new String[]{"🎓\nالمنصات", "👤\nحسابي", "⚙️\nالإعدادات", "💻\nالمطور"};
        for (int i = 0; i < 4; i++) {
            final int tab = i;
            TextView v = new TextView(a);
            v.setText(names[i]); v.setGravity(Gravity.CENTER); v.setTextSize(13); v.setPadding(0, 18, 0, 18);
            v.setTextColor(i == selected ? 0xFF3B82F6 : 0xFF94A3B8);
            v.setOnClickListener(x -> {
                if (tab == selected) return;
                a.startActivity(new Intent(a, tab == 1 ? Account.class : MainActivity.class).putExtra("tab", tab));
                a.finish();
            });
            bar.addView(v, new LinearLayout.LayoutParams(0, -2, 1));
        }
        root.addView(bar);
        return root;
    }
}
