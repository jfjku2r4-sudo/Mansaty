package com.manasaty.app;
import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import com.google.firebase.firestore.FirebaseFirestore;
import java.net.*;
import java.util.*;
import org.json.*;

public class Ai extends Activity {
    private final JSONArray history = new JSONArray();
    private LinearLayout chat;
    private String provider = "gemini";
    private ImageView logo;

    @Override protected void onCreate(Bundle b) {
        setTheme(Ui.dark(this) ? android.R.style.Theme_DeviceDefault_NoActionBar : android.R.style.Theme_DeviceDefault_Light_NoActionBar);
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 24, 32, 0);
        Button model = new Button(this);
        model.setText("النموذج: Gemini");
        model.setOnClickListener(v -> {
            provider = provider.equals("gemini") ? "groq" : "gemini";
            model.setText("النموذج: " + (provider.equals("gemini") ? "Gemini" : "Groq"));
        });
        root.addView(model);
        logo = new ImageView(this);
        logo.setImageResource(R.drawable.app_icon);
        logo.setOnClickListener(v -> new AlertDialog.Builder(this).setItems(new String[]{"محادثة جديدة"}, (d, i) -> recreate()).show());
        root.addView(logo, new LinearLayout.LayoutParams(-1, 360));
        ScrollView scroll = new ScrollView(this);
        chat = new LinearLayout(this);
        chat.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(chat);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout bar = new LinearLayout(this);
        EditText ask = new EditText(this);
        ask.setHint("اكتب سؤالك...");
        bar.addView(ask, new LinearLayout.LayoutParams(0, -2, 1));
        Button send = new Button(this);
        send.setText("إرسال");
        send.setOnClickListener(v -> {
            String q = ask.getText().toString().trim();
            if (q.isEmpty()) return;
            ask.setText("");
            LinearLayout.LayoutParams small = new LinearLayout.LayoutParams(110, 110);
            small.gravity = Gravity.END;
            logo.setLayoutParams(small);
            bubble(q, true);
            send.setEnabled(false);
            FirebaseFirestore.getInstance().collection("config").document("ai").get()
                .addOnSuccessListener(d -> new Thread(() -> {
                    String answer = call((List<?>) d.get(provider), d.getString(provider + "Model"), q);
                    runOnUiThread(() -> { bubble(answer, false); send.setEnabled(true); scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN)); });
                }).start())
                .addOnFailureListener(e -> { bubble("تعذر الاتصال", false); send.setEnabled(true); });
        });
        bar.addView(send);
        root.addView(bar);
        setContentView(Ui.frame(this, root, 4));
    }

    private String call(List<?> keys, String name, String q) {
        if (keys == null || keys.isEmpty()) return "الأدمن لسه ما ضافش مفتاح للنموذج ده";
        boolean gemini = provider.equals("gemini");
        SharedPreferences p = getSharedPreferences("p", 0);
        int start = p.getInt("key_" + provider, 0);
        String error = "";
        for (int n = 0; n < keys.size(); n++) {
            int i = (start + n) % keys.size();
            try {
                if (name == null || name.isEmpty()) name = gemini ? "gemini-flash-latest" : "openai/gpt-oss-120b";
                JSONObject body = new JSONObject();
                JSONArray msgs = new JSONArray(history.toString());
                msgs.put(msg("user", q, gemini));
                if (gemini) body.put("contents", msgs);
                else body.put("model", name).put("messages", msgs);
                HttpURLConnection c = (HttpURLConnection) new URL(gemini
                    ? "https://generativelanguage.googleapis.com/v1beta/models/" + name + ":generateContent"
                    : "https://api.groq.com/openai/v1/chat/completions").openConnection();
                c.setRequestProperty(gemini ? "x-goog-api-key" : "Authorization", (gemini ? "" : "Bearer ") + keys.get(i));
                c.setRequestProperty("Content-Type", "application/json");
                c.setDoOutput(true);
                c.getOutputStream().write(body.toString().getBytes("UTF-8"));
                int code = c.getResponseCode();
                if (code != 200) { error = "خطأ " + code; continue; }
                JSONObject r = new JSONObject(new Scanner(c.getInputStream(), "UTF-8").useDelimiter("\\A").next());
                String a = gemini
                    ? r.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
                    : r.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
                history.put(msg("user", q, gemini)).put(msg(gemini ? "model" : "assistant", a, gemini));
                p.edit().putInt("key_" + provider, i).apply();
                return a;
            } catch (Exception e) { error = e.getMessage(); }
        }
        return "كل المفاتيح فشلت: " + error;
    }

    private JSONObject msg(String role, String text, boolean gemini) throws JSONException {
        JSONObject m = new JSONObject().put("role", role);
        return gemini ? m.put("parts", new JSONArray().put(new JSONObject().put("text", text))) : m.put("content", text);
    }

    private void bubble(String text, boolean mine) {
        String[] parts = text.split("```");
        for (int i = 0; i < parts.length; i++) {
            boolean code = i % 2 == 1;
            String s = code ? parts[i].replaceFirst("^[\\w+#-]*\\n", "") : parts[i].trim();
            if (s.isEmpty()) continue;
            TextView t = new TextView(this);
            t.setText(s); t.setTextSize(16); t.setTextIsSelectable(true); t.setPadding(32, 24, 32, 24);
            t.setTextColor(code || mine ? 0xFFFFFFFF : Ui.dark(this) ? 0xFFF1F5F9 : 0xFF0F172A);
            int color = code ? 0xFF111827 : mine ? 0xFF4F46E5 : 0x226366F1;
            t.setBackground(Ui.round(color, color));
            if (code) { t.setTypeface(android.graphics.Typeface.MONOSPACE); t.setTextDirection(View.TEXT_DIRECTION_LTR); }
            Ui.add(chat, t);
            if (code) {
                Button copy = new Button(this);
                copy.setText("📋 نسخ الكود");
                copy.setOnClickListener(v -> ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("code", s)));
                chat.addView(copy);
            }
        }
    }
}
