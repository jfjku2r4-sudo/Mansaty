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
        v.setText(s); v.setTextSize(17); v.setGravity(Gravity.CENTER);
        v.setPadding(40, 40, 40, 40); v.setTextColor(0xFFFFFFFF);
        GradientDrawable g = round(from, to);
        if (from == 0xFF334155) {
            g = round(dark(a) ? 0xFF1E293B : 0xFFFFFFFF, dark(a) ? 0xFF1E293B : 0xFFFFFFFF);
            g.setStroke(2, 0x33808080); v.setTextColor(dark(a) ? 0xFFF1F5F9 : 0xFF0F172A); v.setElevation(6);
        } else if (from == 0xFF64748B) {
            g = round(0, 0); g.setStroke(3, 0xFF6366F1); v.setTextColor(0xFF6366F1);
        }
        v.setBackground(g);
        return v;
    }
    static void header(LinearLayout box, String title) {
        Activity a = (Activity) box.getContext();
        TextView v = new TextView(a);
        v.setText(title + " ✨"); v.setTextSize(24); v.setTextColor(0xFFFFFFFF); v.setGravity(Gravity.CENTER);
        v.setTypeface(null, android.graphics.Typeface.BOLD); v.setPadding(40, 90, 40, 90);
        GradientDrawable g = round(0xFF4F46E5, 0xFF7C3AED);
        g.setCornerRadii(new float[]{0, 0, 0, 0, 70, 70, 70, 70});
        v.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(-box.getPaddingLeft(), -box.getPaddingTop(), -box.getPaddingRight(), 32);
        box.addView(v, lp);
    }
    static ImageView avatar(Activity a, String b64, int size) {
        ImageView v = new ImageView(a);
        v.setScaleType(ImageView.ScaleType.CENTER_CROP);
        v.setBackgroundColor(0x336366F1);
        if (b64 != null && !b64.isEmpty()) try {
            byte[] x = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
            v.setImageBitmap(android.graphics.BitmapFactory.decodeByteArray(x, 0, x.length));
        } catch (IllegalArgumentException e) { v.setImageResource(R.drawable.app_icon); }
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, android.graphics.Outline o) { o.setOval(0, 0, view.getWidth(), view.getHeight()); }
        });
        v.setClipToOutline(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        v.setLayoutParams(lp);
        return v;
    }
    static String encode(Activity a, android.net.Uri uri) throws java.io.IOException {
        android.graphics.Bitmap b;
        if (android.os.Build.VERSION.SDK_INT >= 28) b = android.graphics.ImageDecoder.decodeBitmap(
            android.graphics.ImageDecoder.createSource(a.getContentResolver(), uri), (d, info, src) -> {
                d.setAllocator(android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE);
                d.setTargetSampleSize(Math.max(1, Math.max(info.getSize().getWidth(), info.getSize().getHeight()) / 600));
            });
        else b = android.provider.MediaStore.Images.Media.getBitmap(a.getContentResolver(), uri);
        float k = Math.min(1f, 256f / Math.max(b.getWidth(), b.getHeight()));
        b = android.graphics.Bitmap.createScaledBitmap(b, Math.max(1, (int) (b.getWidth() * k)), Math.max(1, (int) (b.getHeight() * k)), true);
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 75, out);
        return android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP);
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
