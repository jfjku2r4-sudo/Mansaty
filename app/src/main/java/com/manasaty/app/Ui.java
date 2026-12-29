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
    static android.graphics.drawable.Drawable icon(Activity a, String name, int size) {
        String b64 = Icons.get(name);
        if (b64 == null) return null;
        byte[] x = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
        androidx.core.graphics.drawable.RoundedBitmapDrawable d = androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
            .create(a.getResources(), android.graphics.BitmapFactory.decodeByteArray(x, 0, x.length));
        d.setCornerRadius(24); d.setBounds(0, 0, size, size);
        return d;
    }
    private static final String[][] MARKS = {{"📷", "scan"}, {"＋ مجموعة", "newgroup"}, {"➕ مجموعة", "newgroup"}, {"＋ إضافة صف", "addclass"},
        {"🔗", "link"}, {"خروج", "logout"}, {"🔄", "refresh"}, {"حفظ", "save"}, {"ⓕ", "facebook"}, {"✆", "whatsapp"}, {"◎", "instagram"},
        {"👨‍🏫\n", "teacher"}, {"🤖\n", "dev"}, {"🎓\n", "student"}, {"🌐\n", "nav_platforms"}, {"🕒", "approval"}};
    static void decorate(TextView v, String s) {
        for (String[] m : MARKS) {
            if (!s.startsWith(m[0])) continue;
            boolean big = s.contains("\n");
            android.graphics.drawable.Drawable d = icon((Activity) v.getContext(), m[1], big ? 150 : 72);
            String rest = s.startsWith("خروج") || s.startsWith("حفظ") ? s : s.substring(m[0].length()).trim();
            v.setText(rest); v.setCompoundDrawablePadding(20);
            if (big) v.setCompoundDrawables(null, d, null, null);
            else v.setCompoundDrawables(null, null, d, null);
            return;
        }
    }
    static void add(LinearLayout box, View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 14, 0, 14);
        box.setClipToPadding(false);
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
        decorate(v, s);
        return v;
    }
    static void cardHeader(LinearLayout box, String title) {
        TextView v = card((Activity) box.getContext(), "✨ " + title, 0xFF12123A, 0xFF7C3AED);
        v.setTextSize(22); v.setTypeface(null, android.graphics.Typeface.BOLD); v.setPadding(40, 70, 40, 70);
        add(box, v);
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
    static LinearLayout row(Activity a, String icon, String title, String sub, View end) {
        boolean d = dark(a);
        LinearLayout r = new LinearLayout(a);
        r.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(36, 36, 36, 36); r.setElevation(8);
        GradientDrawable g = new GradientDrawable();
        g.setColor(d ? 0xFF1E293B : 0xFFFFFFFF); g.setCornerRadius(32); g.setStroke(2, 0x226366F1);
        r.setBackground(g);
        TextView i = new TextView(a);
        i.setText(icon); i.setTextSize(22); i.setGravity(Gravity.CENTER); i.setBackground(round(0x226366F1, 0x227C3AED));
        String[][] rows = {{"🎓", "student"}, {"👨‍🏫", "teacher"}, {"📋", "secretary"}, {"👩‍🏫", "addteacher"}, {"👥", "newgroup"},
            {"🌐", "lang"}, {"🌙", "dark"}, {"🔄", "update"}};
        for (String[] m : rows) if (m[0].equals(icon)) { i.setText(""); i.setBackground(icon(a, m[1], 120)); }
        r.addView(i, new LinearLayout.LayoutParams(120, 120));
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL); col.setPadding(36, 0, 36, 0);
        for (String s : new String[]{title, sub}) {
            if (s == null) continue;
            TextView t = new TextView(a);
            boolean main = col.getChildCount() == 0;
            t.setText(s); t.setTextSize(main ? 17 : 13);
            t.setTextColor(main ? (d ? 0xFFF1F5F9 : 0xFF0F172A) : 0xFF94A3B8);
            if (main) t.setTypeface(null, android.graphics.Typeface.BOLD);
            col.addView(t);
        }
        r.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        if (end != null) r.addView(end);
        return r;
    }
    static void field(LinearLayout box, String icon, EditText e, View end) {
        Activity a = (Activity) box.getContext();
        LinearLayout r = new LinearLayout(a);
        r.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); r.setGravity(Gravity.CENTER_VERTICAL); r.setPadding(36, 12, 36, 12);
        GradientDrawable g = new GradientDrawable();
        g.setColor(dark(a) ? 0xFF1E293B : 0xFFFFFFFF); g.setCornerRadius(28); g.setStroke(2, 0x556366F1);
        r.setBackground(g);
        TextView i = new TextView(a); i.setText(icon); i.setTextSize(18); r.addView(i);
        e.setBackground(null); e.setTextDirection(View.TEXT_DIRECTION_RTL);
        r.addView(e, new LinearLayout.LayoutParams(0, -2, 1));
        if (end != null) r.addView(end);
        add(box, r);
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
        a.getWindow().setStatusBarColor(0xFF4F46E5);
        a.getWindow().getDecorView().setSystemUiVisibility(0);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(dark(a) ? 0xFF0F172A : 0xFFF8FAFC);
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout bar = new LinearLayout(a);
        bar.setBackgroundColor(dark(a) ? 0xFF1E293B : 0xFFFFFFFF);
        bar.setElevation(24);
        String[] names = en ? new String[]{"🎓\nPlatforms", "👤\nAccount", "⚙️\nSettings", "💻\nDeveloper", "🤖\nAI"}
            : new String[]{"🎓\nالمنصات", "👤\nحسابي", "⚙️\nالإعدادات", "💻\nالمطور", "🤖\nAI"};
        for (int i = 0; i < 5; i++) {
            final int tab = i;
            TextView v = new TextView(a);
            v.setText(names[i].substring(names[i].indexOf('\n') + 1)); v.setGravity(Gravity.CENTER); v.setTextSize(13); v.setPadding(0, 18, 0, 18);
            String[] ids = {"nav_platforms", "nav_account", "nav_settings", "nav_dev", "qr"};
            if (i < 4) v.setCompoundDrawables(null, icon(a, ids[i], 72), null, null);
            else v.setCompoundDrawables(null, icon(a, "update", 72), null, null);
            v.setAlpha(i == selected ? 1f : 0.55f);
            v.setTextColor(i == selected ? 0xFF3B82F6 : 0xFF94A3B8);
            v.setOnClickListener(x -> {
                if (tab == selected) return;
                a.startActivity(new Intent(a, tab == 4 ? Ai.class : tab == 1 ? Account.class : MainActivity.class).putExtra("tab", tab));
                a.finish();
            });
            bar.addView(v, new LinearLayout.LayoutParams(0, -2, 1));
        }
        root.addView(bar);
        return root;
    }
}
