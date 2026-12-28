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
        {"خالد صقر", "https://khaled-sakr.com/"},
        {"إنجليشاوي", "https://www.mrenglishawy.com/ar/dashboard"},
        {"محمد صلاح", "https://bassthalk.com/"},
        {"فارس عناني", "https://faresanany.com/"}
    };
    private WebView web;
    private View video;
    private WebChromeClient.CustomViewCallback videoDone;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        showHome();
    }

    private void showHome() {
        if (web != null) { web.destroy(); web = null; }
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(48, 48, 48, 48);
        TextView title = new TextView(this);
        title.setText("اختار المدرس");
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);
        box.addView(title);
        for (final String[] s : SITES) {
            Button btn = new Button(this);
            btn.setText(s[0]);
            btn.setTextSize(20);
            btn.setOnClickListener(v -> open(s[1]));
            box.addView(btn, new LinearLayout.LayoutParams(-1, -2));
        }
        setContentView(box);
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
        else super.onBackPressed();
    }
}
