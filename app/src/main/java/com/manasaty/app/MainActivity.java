package com.manasaty.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.webkit.*;
import android.widget.*;

public class MainActivity extends Activity {
    private final String[][] SITES = {
        {"خالد صقر", "https://khaled-sakr.com/", "Khaled Sakr"},
        {"إنجليشاوي", "https://www.mrenglishawy.com/ar/dashboard", "Englishawy"},
        {"محمد صلاح", "https://bassthalk.com/", "Mohamed Salah"},
        {"فارس عناني", "https://faresanany.com/", "Fares Anany"}
    };
    private WebView web;
    private View video;
    private WebChromeClient.CustomViewCallback videoDone;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, Account.class));
            finish();
            return;
        }
        int tab = getIntent().getIntExtra("tab", 0);
        if (tab == 2) showSettings();
        else if (tab == 3) showDeveloper();
        else { showHome(); checkUpdate(true); }
    }

    private boolean sub;
    private String t(String ar, String en) { return prefs().getBoolean("en", false) ? en : ar; }
    private android.content.SharedPreferences prefs() { return getSharedPreferences("p", 0); }
    private int fg() { return prefs().getBoolean("dark", false) ? 0xFFF1F5F9 : 0xFF0F172A; }
    private LinearLayout page(String name) {
        if (web != null) { web.destroy(); web = null; }
        boolean dark = prefs().getBoolean("dark", false);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(dark ? 0xFF0F172A : 0xFFF8FAFC);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(48, 80, 48, 48);
        box.setLayoutDirection(prefs().getBoolean("en", false) ? View.LAYOUT_DIRECTION_LTR : View.LAYOUT_DIRECTION_RTL);
        scroll.addView(box);
        Ui.header(box, name);
        box.setAlpha(0); box.animate().alpha(1).setDuration(350);
        setContentView(Ui.frame(this, scroll, name.equals(t("الإعدادات", "Settings")) ? 2 : name.equals(t("المطور", "Developer")) ? 3 : 0));
        return box;
    }
    private void button(LinearLayout box, String text, int color, Runnable action) {
        int c = color == 0xFF475569 || color == 0xFF2563EB || color == 0xFF059669 ? 0xFF334155 : color;
        TextView b = Ui.card(this, text, c, c);
        b.setOnClickListener(v -> action.run());
        Ui.add(box, b);
    }
    private void image(LinearLayout box, int res) {
        ImageView i = new ImageView(this);
        i.setImageResource(res);
        box.addView(i, new LinearLayout.LayoutParams(300, 300));
    }
    private void link(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (Exception e) { toast(t("تعذر فتح الرابط", "Cannot open link")); }
    }
    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_LONG).show(); }

    private void showHome() {
        sub = false;
        LinearLayout box = page(t("منصاتي", "My Platforms"));
        image(box, R.drawable.app_icon);
        EditText search = new EditText(this);
        search.setHint(t("🔍 ابحث عن مدرس", "🔍 Search")); search.setTextColor(fg()); search.setHintTextColor(0xFF94A3B8);
        search.setSingleLine(); search.setPadding(40, 36, 40, 36);
        search.setBackground(Ui.round(0x226366F1, 0x226366F1));
        Ui.add(box, search);
        final GridLayout grid = new GridLayout(this);
        grid.setColumnCount(2);
        box.addView(grid, new LinearLayout.LayoutParams(-1, -2));
        final java.util.List<String[]> list = new java.util.ArrayList<>();
        for (String[] x : SITES) list.add(new String[]{t(x[0], x[2]), x[1], ""});
        render(grid, list, "");
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b, int d) { }
            @Override public void onTextChanged(CharSequence c, int a, int b, int d) { render(grid, list, c.toString().trim()); }
            @Override public void afterTextChanged(android.text.Editable e) { }
        });
        com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("platforms").get().addOnSuccessListener(q -> {
            if (q.isEmpty()) return;
            list.clear();
            for (com.google.firebase.firestore.DocumentSnapshot d : q)
                list.add(new String[]{d.getString("name"), d.getString("url"), d.getString("photo")});
            render(grid, list, search.getText().toString().trim());
        });
    }
    private void render(GridLayout grid, java.util.List<String[]> list, String find) {
        grid.removeAllViews();
        for (final String[] s : list) {
            if (s[0] == null || s[1] == null || !s[0].toLowerCase().contains(find.toLowerCase())) continue;
            LinearLayout c = new LinearLayout(this);
            c.setOrientation(LinearLayout.VERTICAL); c.setGravity(Gravity.CENTER);
            c.setBackground(Ui.card(this, "", 0xFF334155, 0xFF334155).getBackground()); c.setElevation(6);
            c.addView(Ui.avatar(this, s[2], 190));
            TextView n = new TextView(this);
            n.setText(s[0]); n.setTextSize(17); n.setTextColor(fg()); n.setGravity(Gravity.CENTER); n.setPadding(8, 24, 8, 0);
            c.addView(n);
            c.setOnClickListener(v -> open(s[1]));
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
            lp.width = 0; lp.height = 390; lp.setMargins(14, 14, 14, 14);
            grid.addView(c, lp);
        }
    }
    private void row(LinearLayout box, String icon, String text, View end, Runnable action) {
        View r = Ui.row(this, icon, text, null, end);
        r.setOnClickListener(v -> action.run());
        Ui.add(box, r);
    }
    private TextView arrow() {
        TextView a = new TextView(this); a.setText("‹"); a.setTextSize(24); a.setTextColor(0xFF94A3B8); return a;
    }
    private void showSettings() {
        sub = true;
        LinearLayout box = page(t("الإعدادات", "Settings"));
        row(box, "🌐", t("اللغة / English", "Language / العربية"), arrow(), () -> flip("en"));
        Switch mode = new Switch(this);
        mode.setChecked(prefs().getBoolean("dark", false)); mode.setClickable(false);
        row(box, "🌙", t("الوضع الداكن / الفاتح", "Dark / Light mode"), mode, () -> flip("dark"));
        row(box, "🔄", t("البحث عن تحديث", "Check for update"), arrow(), () -> checkUpdate(false));
        row(box, "❓", t("مركز المساعدة والدعم", "Help and support"), arrow(), () -> link("https://wa.me/201224982634"));
    }
    private void flip(String key) {
        prefs().edit().putBoolean(key, !prefs().getBoolean(key, false)).apply();
        showSettings();
    }
    private void showDeveloper() {
        sub = true;
        LinearLayout box = page(t("المطور", "Developer"));
        ImageView photo = new ImageView(this);
        photo.setImageResource(R.drawable.developer); photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        photo.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, android.graphics.Outline o) { o.setOval(0, 0, v.getWidth(), v.getHeight()); }
        });
        photo.setClipToOutline(true); photo.setElevation(16);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(330, 330);
        lp.topMargin = -130;
        box.addView(photo, lp);
        TextView who = new TextView(this);
        who.setText(t("م. محمد عبد الله محمد احمد\nمطور التطبيق", "Eng. Mohammed Abdullah\nApp developer"));
        who.setTextSize(18); who.setTextColor(fg()); who.setGravity(Gravity.CENTER); who.setPadding(0, 24, 0, 24);
        box.addView(who);
        button(box, "ⓕ  Facebook", 0xFF1877F2, () -> link("https://www.facebook.com/share/1A3KmfMEGo/"));
        button(box, "✆  WhatsApp", 0xFF22C55E, () -> link("https://wa.me/201224982634"));
        TextView insta = Ui.card(this, "◎  Instagram", 0xFF7C3AED, 0xFFF97316);
        insta.setOnClickListener(v -> link("https://www.instagram.com/mohammed2751794"));
        Ui.add(box, insta);
    }
    private void checkUpdate(boolean silent) {
        final String repo = BuildConfig.REPO;
        new Thread(() -> {
            try {
                java.net.HttpURLConnection c = (java.net.HttpURLConnection)
                    new java.net.URL("https://api.github.com/repos/" + repo + "/releases/latest").openConnection();
                String json = new java.util.Scanner(c.getInputStream(), "UTF-8").useDelimiter("\\A").next();
                org.json.JSONObject release = new org.json.JSONObject(json);
                int latest = Integer.parseInt(release.getString("tag_name").substring(1));
                String notes = release.optString("body");
                runOnUiThread(() -> {
                    if (isFinishing()) return;
                    if (latest > BuildConfig.VERSION_CODE) new android.app.AlertDialog.Builder(this)
                        .setTitle(t("تحديث جديد 🎉", "New update 🎉")).setMessage(notes)
                        .setPositiveButton(t("تحديث الآن", "Update now"), (d, w) -> link("https://github.com/" + repo + "/releases/latest/download/app-release.apk"))
                        .setNegativeButton(t("بعدين", "Later"), null).show();
                    else if (!silent) toast(t("معاك آخر إصدار", "You are up to date"));
                });
            } catch (Exception e) { if (!silent) runOnUiThread(() -> toast(t("تعذر البحث عن تحديث", "Update check failed"))); }
        }).start();
    }

    private void open(String url) {
        web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if ("https".equals(u.getScheme()) || "http".equals(u.getScheme())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { }
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onShowCustomView(View v, CustomViewCallback c) {
                video = v; videoDone = c;
                ((ViewGroup) getWindow().getDecorView()).addView(v, new ViewGroup.LayoutParams(-1, -1));
            }
            @Override public void onHideCustomView() {
                if (video == null) return;
                ((ViewGroup) getWindow().getDecorView()).removeView(video);
                video = null;
                videoDone.onCustomViewHidden();
            }
        });
        setContentView(web);
        web.loadUrl(url);
    }

    @Override public void onBackPressed() {
        if (video != null) web.getWebChromeClient().onHideCustomView();
        else if (web != null && web.canGoBack()) web.goBack();
        else if (web != null) showHome();
        else if (sub) showHome();
        else super.onBackPressed();
    }
}
