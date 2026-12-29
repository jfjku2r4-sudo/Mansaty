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
    private JSONArray history = new JSONArray();
    private String system = "أنت مساعد دراسي، رد بلغة المستخدم.";
    private long chatId = System.currentTimeMillis();
    private LinearLayout chat;
    private String provider = "gemini";
    private ImageView logo;

    @Override protected void onCreate(Bundle b) {
        setTheme(Ui.dark(this) ? android.R.style.Theme_DeviceDefault_NoActionBar : android.R.style.Theme_DeviceDefault_Light_NoActionBar);
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 24, 32, 0);
        root.setBackgroundColor(Ui.dark(this) ? 0xFF0F172A : 0xFFF8FAFC);
        TextView model = Ui.card(this, "✨ Gemini  ▾", 0xFF4F46E5, 0xFF7C3AED);
        model.setPadding(40, 28, 40, 28);
        model.setOnClickListener(v -> {
            provider = provider.equals("gemini") ? "groq" : "gemini";
            model.setText("✨ " + (provider.equals("gemini") ? "Gemini" : "Groq") + "  ▾");
        });
        root.addView(model);
        logo = new ImageView(this);
        logo.setImageResource(R.drawable.app_icon);
        logo.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        logo.setBackground(Ui.round(0, 0)); logo.setClipToOutline(true);
        logo.setOnClickListener(v -> menu());
        root.addView(logo, new LinearLayout.LayoutParams(360, 360));
        ((LinearLayout.LayoutParams) logo.getLayoutParams()).gravity = Gravity.CENTER_HORIZONTAL;
        ((LinearLayout.LayoutParams) logo.getLayoutParams()).topMargin = 120;
        ScrollView scroll = new ScrollView(this);
        chat = new LinearLayout(this);
        chat.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(chat);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout bar = new LinearLayout(this);
        EditText ask = new EditText(this);
        ask.setHint("اسأل أي حاجة...");
        ask.setBackground(Ui.round(0x226366F1, 0x227C3AED)); ask.setPadding(44, 32, 44, 32); ask.setMaxLines(4);
        bar.setGravity(Gravity.CENTER_VERTICAL); bar.setPadding(0, 16, 0, 16);
        bar.addView(ask, new LinearLayout.LayoutParams(0, -2, 1));
        TextView send = Ui.card(this, "➤", 0xFF4F46E5, 0xFF7C3AED);
        send.setPadding(40, 28, 40, 28);
        send.setOnClickListener(v -> {
            String q = ask.getText().toString().trim();
            if (q.isEmpty()) return;
            ask.setText("");
            shrink();
            bubble(q, true);
            send.setEnabled(false);
            request(q, answer -> {
                send.setEnabled(true);
                if (answer == null) return;
                bubble(answer, false);
                try {
                    history.put(new JSONObject().put("mine", true).put("text", q)).put(new JSONObject().put("mine", false).put("text", answer));
                    save();
                } catch (JSONException e) { toast("تعذر الحفظ"); }
            });
        });
        bar.addView(send);
        root.addView(bar);
        setContentView(Ui.frame(this, root, 4));
    }

    private void toast(String t) { Toast.makeText(this, t, Toast.LENGTH_LONG).show(); }
    private void shrink() {
        LinearLayout.LayoutParams small = new LinearLayout.LayoutParams(110, 110);
        small.gravity = Gravity.END;
        logo.setLayoutParams(small);
    }
    private void request(String q, java.util.function.Consumer<String> done) {
        FirebaseFirestore.getInstance().collection("config").document("ai").get()
            .addOnSuccessListener(d -> new Thread(() -> {
                String answer = null, error = null;
                try { answer = call((List<?>) d.get(provider), d.getString(provider + "Model"), q); }
                catch (Exception e) { error = e.getMessage(); }
                final String a = answer, problem = error;
                runOnUiThread(() -> { if (problem != null) toast(problem); done.accept(a); });
            }).start())
            .addOnFailureListener(e -> { toast("تعذر الاتصال"); done.accept(null); });
    }
    private String call(List<?> keys, String name, String q) throws Exception {
        if (keys == null || keys.isEmpty()) throw new Exception("الأدمن لسه ما ضافش مفتاح للنموذج ده");
        boolean gemini = provider.equals("gemini");
        if (name == null || name.isEmpty()) name = gemini ? "gemini-flash-latest" : "openai/gpt-oss-120b";
        JSONArray msgs = new JSONArray();
        if (!gemini) msgs.put(msg("system", system, false));
        for (int i = 0; i < history.length(); i++) {
            JSONObject h = history.getJSONObject(i);
            msgs.put(msg(h.getBoolean("mine") ? "user" : gemini ? "model" : "assistant", h.getString("text"), gemini));
        }
        msgs.put(msg("user", q, gemini));
        JSONObject body = gemini
            ? new JSONObject().put("contents", msgs).put("system_instruction", new JSONObject().put("parts", new JSONArray().put(new JSONObject().put("text", system))))
            : new JSONObject().put("model", name).put("messages", msgs);
        SharedPreferences p = getSharedPreferences("p", 0);
        int start = p.getInt("key_" + provider, 0);
        String error = "";
        for (int n = 0; n < keys.size(); n++) {
            int i = (start + n) % keys.size();
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(gemini
                    ? "https://generativelanguage.googleapis.com/v1beta/models/" + name + ":generateContent"
                    : "https://api.groq.com/openai/v1/chat/completions").openConnection();
                c.setRequestProperty(gemini ? "x-goog-api-key" : "Authorization", (gemini ? "" : "Bearer ") + keys.get(i));
                c.setRequestProperty("Content-Type", "application/json");
                c.setDoOutput(true);
                c.getOutputStream().write(body.toString().getBytes("UTF-8"));
                if (c.getResponseCode() != 200) { error = "خطأ " + c.getResponseCode(); continue; }
                JSONObject r = new JSONObject(new Scanner(c.getInputStream(), "UTF-8").useDelimiter("\\A").next());
                String a = gemini
                    ? r.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
                    : r.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
                p.edit().putInt("key_" + provider, i).apply();
                return a;
            } catch (Exception e) { error = e.getMessage(); }
        }
        throw new Exception("كل المفاتيح فشلت: " + error);
    }
    private JSONObject msg(String role, String text, boolean gemini) throws JSONException {
        JSONObject m = new JSONObject().put("role", role);
        return gemini ? m.put("parts", new JSONArray().put(new JSONObject().put("text", text))) : m.put("content", text);
    }

    private JSONArray stored(String key) {
        try { return new JSONArray(getSharedPreferences("p", 0).getString(key + uid(), "[]")); }
        catch (JSONException e) { return new JSONArray(); }
    }
    private void store(String key, JSONArray a) { getSharedPreferences("p", 0).edit().putString(key + uid(), a.toString()).apply(); }
    private String uid() { return com.google.firebase.auth.FirebaseAuth.getInstance().getUid(); }
    private void save() throws JSONException {
        JSONArray old = stored("chats"), next = new JSONArray();
        next.put(new JSONObject().put("id", chatId).put("title", history.getJSONObject(0).getString("text")).put("system", system).put("turns", history));
        for (int i = 0; i < old.length() && next.length() < 30; i++)
            if (old.getJSONObject(i).getLong("id") != chatId) next.put(old.getJSONObject(i));
        store("chats", next);
    }
    private void pick(String title, String[] items, java.util.function.IntConsumer on) {
        if (items.length == 0) { toast("لسه مفيش حاجة"); return; }
        Dialog sheet = new Dialog(this);
        sheet.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL); list.setPadding(32, 32, 32, 32);
        for (int n = 0; n < items.length; n++) {
            int index = n;
            android.view.View r = Ui.row(this, "✦", items[n], null, null);
            r.setOnClickListener(v -> { sheet.dismiss(); on.accept(index); });
            Ui.add(list, r);
        }
        ScrollView scroll = new ScrollView(this); scroll.addView(list);
        sheet.setContentView(scroll); sheet.show();
        sheet.getWindow().setLayout(-1, -2); sheet.getWindow().setGravity(Gravity.BOTTOM);
    }
    private String[] titles(JSONArray a, String field) {
        String[] out = new String[a.length()];
        for (int i = 0; i < out.length; i++) out[i] = a.optJSONObject(i).optString(field);
        return out;
    }
    private void menu() {
        pick("AI", new String[]{"💎 إنشاء جيم", "📂 الجيمز", "💬 محادثة جديدة", "🕘 السجل", "📝 إنشاء اختبار"}, i -> {
            if (i == 0) newGem();
            else if (i == 1) {
                JSONArray gems = stored("gems");
                pick("الجيمز", titles(gems, "name"), g -> start(new JSONArray(), gems.optJSONObject(g).optString("system"), System.currentTimeMillis()));
            } else if (i == 2) recreate();
            else if (i == 3) {
                JSONArray chats = stored("chats");
                pick("السجل", titles(chats, "title"), c -> {
                    JSONObject o = chats.optJSONObject(c);
                    start(o.optJSONArray("turns"), o.optString("system"), o.optLong("id"));
                });
            } else quizForm();
        });
    }
    private void start(JSONArray turns, String sys, long id) {
        history = turns; system = sys; chatId = id;
        chat.removeAllViews(); shrink();
        for (int i = 0; i < turns.length(); i++) bubble(turns.optJSONObject(i).optString("text"), turns.optJSONObject(i).optBoolean("mine"));
    }
    private LinearLayout form(EditText... fields) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL); l.setPadding(48, 16, 48, 0);
        for (EditText f : fields) l.addView(f);
        return l;
    }
    private EditText field(String hint) { EditText e = new EditText(this); e.setHint(hint); return e; }
    private void newGem() {
        EditText name = field("اسم الجيم");
        String[] kinds = {"المواد", "الدراسة", "البرمجة"};
        Spinner kind = new Spinner(this);
        kind.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, kinds));
        LinearLayout l = form(name); l.addView(kind);
        new AlertDialog.Builder(this).setTitle("جيم جديد").setView(l).setPositiveButton("إنشاء", (d, w) -> {
            String n = name.getText().toString().trim();
            if (n.isEmpty()) { toast("اكتب الاسم"); return; }
            String sys = "اسمك " + n + " ومتخصص في " + kind.getSelectedItem() + ". رد بلغة المستخدم.";
            try { store("gems", stored("gems").put(new JSONObject().put("name", n).put("system", sys))); }
            catch (JSONException e) { toast("تعذر الحفظ"); }
            start(new JSONArray(), sys, System.currentTimeMillis());
        }).show();
    }
    private void quizForm() {
        EditText lesson = field("اسم الدرس"), grade = field("الصف"), count = field("عدد الأسئلة (لحد 20)");
        count.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        CheckBox hints = new CheckBox(this); hints.setText("عايز تلميحات");
        LinearLayout l = form(lesson, grade, count); l.addView(hints);
        new AlertDialog.Builder(this).setTitle("اختبار جديد").setView(l).setPositiveButton("اعمل الاختبار", (d, w) -> {
            String title = lesson.getText().toString().trim(), n = count.getText().toString();
            if (title.isEmpty() || !n.matches("[1-9]|1[0-9]|20")) { toast("اكتب الدرس وعدد من 1 لـ 20"); return; }
            shrink();
            bubble("📝 اختبار: " + title, true);
            toast("بجهز الأسئلة...");
            request("اعمل " + n + " أسئلة اختيار من متعدد عن درس " + title + " للصف " + grade.getText()
                + ". رد بـ JSON فقط: [{\"q\":\"\",\"options\":[\"\",\"\",\"\",\"\"],\"answer\":0,\"why\":\"شرح الصح وليه الباقي غلط\",\"hint\":\"\"}]",
                a -> { if (a != null) quiz(a, hints.isChecked()); });
        }).show();
    }
    private void quiz(String raw, boolean hints) {
        try {
            JSONArray all = new JSONArray(raw.substring(raw.indexOf('['), raw.lastIndexOf(']') + 1));
            for (int n = 0; n < all.length(); n++) {
                JSONObject q = all.getJSONObject(n);
                bubble((n + 1) + ". " + q.getString("q"), false);
                if (hints) {
                    Button h = new Button(this); h.setText("💡 تلميح");
                    String hint = q.optString("hint");
                    h.setOnClickListener(v -> h.setText(hint));
                    chat.addView(h);
                }
                JSONArray options = q.getJSONArray("options");
                int right = q.getInt("answer");
                String why = q.optString("why"), correct = options.getString(right);
                List<TextView> views = new ArrayList<>();
                TextView explain = new TextView(this);
                for (int i = 0; i < options.length(); i++) {
                    TextView o = Ui.card(this, options.getString(i), 0xFF334155, 0xFF334155);
                    int me = i;
                    o.setOnClickListener(v -> {
                        for (TextView x : views) x.setEnabled(false);
                        int color = me == right ? 0xFF059669 : 0xFFDC2626;
                        o.setBackground(Ui.round(color, color)); o.setTextColor(0xFFFFFFFF);
                        explain.setText((me == right ? "✅ صح\n" : "❌ غلط، الصح: " + correct + "\n") + why);
                    });
                    views.add(o); Ui.add(chat, o);
                }
                explain.setTextSize(15); explain.setPadding(24, 8, 24, 24);
                chat.addView(explain);
            }
        } catch (Exception e) { toast("الاختبار ما اتعملش صح، جرب تاني"); }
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
            LinearLayout.LayoutParams side = (LinearLayout.LayoutParams) t.getLayoutParams();
            side.width = code ? -1 : -2; side.gravity = mine ? Gravity.START : Gravity.END;
            side.setMarginStart(mine || code ? 0 : 60); side.setMarginEnd(mine && !code ? 60 : 0);
            if (code) {
                Button copy = new Button(this);
                copy.setText("📋 نسخ الكود");
                copy.setOnClickListener(v -> ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("code", s)));
                chat.addView(copy);
            }
        }
    }
}
