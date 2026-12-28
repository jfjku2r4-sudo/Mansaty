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
