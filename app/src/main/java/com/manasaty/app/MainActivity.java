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
        TextView h = new TextView(this);
        h.setText(name); h.setTextSize(28); h.setTextColor(fg()); h.setGravity(Gravity.CENTER);
        h.setPadding(0, 0, 0, 32);
        box.addView(h);
        setContentView(Ui.frame(this, scroll, name.equals(t("الإعدادات", "Settings")) ? 2 : name.equals(t("المطور", "Developer")) ? 3 : 0));
        return box;
    }
    private void button(LinearLayout box, String text, int color, Runnable action) {
        Button b = new Button(this);
        b.setText(text); b.setTextSize(18); b.setTextColor(0xFFFFFFFF); b.setAllCaps(false);
        b.setBackground(Ui.round(color, color == 0xFF2563EB ? 0xFF7C3AED : color));
        b.setPadding(32, 40, 32, 40);
        b.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 14, 0, 14);
        box.addView(b, lp);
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
        for (final String[] s : SITES) button(box, "🎓  " + t(s[0], s[2]), 0xFF2563EB, () -> open(s[1]));
    }
    private void showSettings() {
        sub = true;
        LinearLayout box = page(t("الإعدادات", "Settings"));
        button(box, t("English", "العربية"), 0xFF2563EB, () -> flip("en"));
        button(box, t("الوضع الداكن / الفاتح", "Dark / Light mode"), 0xFF475569, () -> flip("dark"));
        button(box, t("البحث عن تحديث", "Check for update"), 0xFF059669, () -> checkUpdate(false));
    }
    private void flip(String key) {
        prefs().edit().putBoolean(key, !prefs().getBoolean(key, false)).apply();
        showSettings();
    }
    private void showDeveloper() {
        sub = true;
        LinearLayout box = page(t("المطور", "Developer"));
        image(box, R.drawable.developer);
        button(box, "Facebook", 0xFF1877F2, () -> link("https://www.facebook.com/share/1A3KmfMEGo/"));
        button(box, "WhatsApp", 0xFF16A34A, () -> link("https://wa.me/201224982634"));
        button(box, "Instagram", 0xFFC13584, () -> link("https://www.instagram.com/mohammed2751794"));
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
