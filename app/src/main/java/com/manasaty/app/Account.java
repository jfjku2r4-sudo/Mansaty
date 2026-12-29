package com.manasaty.app;
import android.app.*;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.*;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.*;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.integration.android.*;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import java.util.*;
import java.text.SimpleDateFormat;

public class Account extends Activity {
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private LinearLayout box;
    private DocumentSnapshot me;

    @Override protected void onCreate(Bundle b) {
        setTheme(getSharedPreferences("p", 0).getBoolean("dark", false) ? android.R.style.Theme_DeviceDefault_NoActionBar : android.R.style.Theme_DeviceDefault_Light_NoActionBar);
        super.onCreate(b);
        page("جاري التحميل...");
        load();
    }
    private void page(String title) {
        timer.removeCallbacksAndMessages(null);
        ScrollView s = new ScrollView(this);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(40, 60, 40, 48);
        box.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
        s.addView(box);
        s.setFillViewport(true);
        s.setBackgroundColor(Ui.dark(this) ? 0xFF0F172A : 0xFFF8FAFC);
        setContentView(auth.getCurrentUser() == null ? s : Ui.frame(this, s, 1));
        if (title.equals("منصاتي") || title.startsWith("المدرس:") || title.startsWith("السكرتير")) Ui.header(box, title); else Ui.cardHeader(box, title);
        String face = me == null ? null : me.getString("photo");
        if (face != null && !face.isEmpty()) {
            android.graphics.drawable.Drawable d = Ui.avatar(this, face, 1).getDrawable();
            if (d instanceof android.graphics.drawable.BitmapDrawable) {
                androidx.core.graphics.drawable.RoundedBitmapDrawable round = androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
                    .create(getResources(), ((android.graphics.drawable.BitmapDrawable) d).getBitmap());
                round.setCircular(true); round.setBounds(0, 0, 110, 110);
                ((TextView) box.getChildAt(box.getChildCount() - 1)).setCompoundDrawables(null, null, round, null);
            }
        }
        box.setAlpha(0); box.animate().alpha(1).setDuration(350);
    }
    private String photo = "";
    private ImageView preview;
    private boolean saveNow;
    private void photoPicker(String current, boolean now) {
        photo = current == null ? "" : current; saveNow = now;
        preview = Ui.avatar(this, photo, 260);
        box.addView(preview);
        card("📷 اختار صورة", 0xFF64748B, 0xFF64748B, this::pick);
    }
    private void pick() { startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), 7); }
    private void text(String s, int size) {
        TextView v = new TextView(this); v.setText(s); v.setTextSize(size); v.setPadding(8, 12, 8, 12); box.addView(v);
    }
    private EditText input(String hint, int type) {
        EditText e = new EditText(this); e.setHint(hint); e.setInputType(type); e.setPadding(40, 36, 40, 36);
        e.setBackground(Ui.round(0x223B82F6, 0x227C3AED));
        TextView label = new TextView(this); label.setText(hint); label.setPadding(8, 12, 8, 0); box.addView(label);
        e.setBackground(outline()); Ui.add(box, e); return e;
    }
    private android.graphics.drawable.GradientDrawable outline() {
        android.graphics.drawable.GradientDrawable g = Ui.round(Ui.dark(this) ? 0xFF1E293B : 0xFFFFFFFF, Ui.dark(this) ? 0xFF1E293B : 0xFFFFFFFF);
        g.setStroke(2, 0x556366F1); return g;
    }
    private void card(String s, int from, int to, Runnable r) {
        TextView v = Ui.card(this, s, from, to);
        if (r != null) v.setOnClickListener(x -> r.run());
        Ui.add(box, v);
    }
    private void button(String s, Runnable r) { card(s, 0xFF2563EB, 0xFF7C3AED, r); }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    private void fail(Exception e) { toast("حصل خطأ: " + e.getMessage()); }
    private static String val(EditText e) { return e.getText().toString().trim(); }
    private String str(String k) { String v = me.getString(k); return v == null ? "" : v; }
    private final android.os.Handler timer = new android.os.Handler();
    private interface Pick { void on(int i); }
    private void choose(String title, List<String> items, Pick p) {
        if (items.isEmpty()) { toast("مفيش اختيارات لسه"); return; }
        new AlertDialog.Builder(this).setTitle(title).setItems(items.toArray(new String[0]), (d, i) -> p.on(i)).show();
    }

    private void load() {
        if (auth.getCurrentUser() == null) { login(); return; }
        String uid = auth.getUid();
        db.collection("admins").document(uid).get().addOnSuccessListener(a -> {
            if (a.exists()) { admin(); return; }
            db.collection("users").document(uid).get().addOnSuccessListener(d -> {
                me = d;
                if (!d.exists()) signup();
                else if ("student".equals(str("role"))) student();
                else if ("teacher".equals(str("role"))) teacher();
                else secretary();
            }).addOnFailureListener(this::offline);
        }).addOnFailureListener(this::offline);
    }
    private void offline(Exception e) {
        page("تعذر التحميل");
        text(String.valueOf(e.getMessage()), 16);
        button("حاول تاني", this::load);
        button("خروج", this::logout);
    }
    private void logout() { if (googleClient() != null) googleClient().signOut(); auth.signOut(); me = null; login(); }

    private void login() {
        page("منصاتي");
        TextView art = new TextView(this);
        art.setText("📄   ✨\n📚 🎓 🪴"); art.setTextSize(44); art.setGravity(android.view.Gravity.CENTER);
        art.setBackground(Ui.round(0x224F46E5, 0x227C3AED));
        Ui.add(box, art);
        title("تسجيل الدخول");
        EditText phone = new EditText(this);
        phone.setHint("رقم الهاتف"); phone.setInputType(InputType.TYPE_CLASS_PHONE);
        Ui.field(box, "📱", phone, null);
        EditText pass = new EditText(this);
        pass.setHint("كلمة السر (6 على الأقل)"); pass.setInputType(129);
        TextView eye = new TextView(this);
        eye.setText("👁"); eye.setTextSize(18);
        eye.setOnClickListener(v -> pass.setInputType(pass.getInputType() == 129 ? 145 : 129));
        Ui.field(box, "🔒", pass, eye);
        card("G   الدخول بحساب جوجل", 0xFF334155, 0xFF334155, this::google);
        card("نسيت كلمة السر؟", 0xFF64748B, 0xFF475569, () -> new AlertDialog.Builder(this).setTitle("استرجاع الدخول")
            .setMessage("لو ربطت حسابك بجوجل قبل كده، اضغط (الدخول بجوجل). لو لأ، كلم الدعم على واتساب.")
            .setPositiveButton("واتساب", (d, w) -> startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://wa.me/201224982634"))))
            .setNegativeButton("إغلاق", null).show());
        for (boolean isNew : new boolean[]{false, true})
            card(isNew ? "حساب جديد" : "دخول  ⎆", isNew ? 0xFF64748B : 0xFF2563EB, 0xFF7C3AED, () -> {
                String p = val(phone), w = val(pass);
                if (!p.matches("01[0-9]{9}") || w.length() < 6) { toast("اكتب رقم صحيح وكلمة سر من 6"); return; }
                String mail = p + "@manasaty.app";
                (isNew ? auth.createUserWithEmailAndPassword(mail, w) : auth.signInWithEmailAndPassword(mail, w))
                    .addOnSuccessListener(x -> load()).addOnFailureListener(this::fail);
            });
    }
    private void title(String s) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(24); t.setGravity(android.view.Gravity.CENTER); t.setPadding(0, 24, 0, 24);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        box.addView(t);
    }

    private void signup() {
        page("منصاتي");
        title("🎓\nاختار نوع الحساب");
        String[][] types = {{"student", "🎓", "طالب", "سجّل حضورك وتابع غيابك"}, {"teacher", "👨‍🏫", "مدرس", "نظّم مجموعاتك ومواعيدك"},
            {"secretary", "📋", "سكرتيرة", "سجّل الحضور مع المدرس"}};
        for (String[] t : types) {
            android.view.View r = Ui.row(this, t[1], t[2], t[3], null);
            r.setOnClickListener(v -> form(t[0]));
            Ui.add(box, r);
        }
        card("خروج / رجوع", 0xFF64748B, 0xFF475569, this::logout);
    }
    private static final String[] GRADES = {"أولى إعدادي", "تانية إعدادي", "تالتة إعدادي", "أولى ثانوي", "تانية ثانوي", "تالتة ثانوي"};
    private void form(String role) {
        page("بياناتك");
        boolean st = role.equals("student");
        EditText name = input(st ? "الاسم رباعي" : "الاسم", InputType.TYPE_CLASS_TEXT);
        EditText parent = st ? input("رقم ولي الأمر", InputType.TYPE_CLASS_PHONE) : null;
        photoPicker("", false);
        EditText subject = role.equals("teacher") ? input("التخصص (المادة)", InputType.TYPE_CLASS_TEXT) : null;
        List<String> mine = new ArrayList<>();
        if (!role.equals("secretary")) for (String g : GRADES) {
            CheckBox c = new CheckBox(this); c.setText(g); box.addView(c);
            c.setOnCheckedChangeListener((v, on) -> {
                if (!on) mine.remove(g);
                else { if (st) for (int i = 0; i < box.getChildCount(); i++) if (box.getChildAt(i) instanceof CheckBox && box.getChildAt(i) != v) ((CheckBox) box.getChildAt(i)).setChecked(false); mine.add(g); }
            });
        }
        String mail = auth.getCurrentUser().getEmail();
        EditText own = mail.endsWith("@manasaty.app") ? null : input("رقم تليفونك", InputType.TYPE_CLASS_PHONE);
        RadioGroup gender = new RadioGroup(this);
        gender.setOrientation(LinearLayout.HORIZONTAL);
        for (String g : new String[]{"ذكر", "أنثى"}) {
            RadioButton rb = new RadioButton(this);
            rb.setId(android.view.View.generateViewId()); rb.setText(g); rb.setPadding(16, 16, 48, 16);
            gender.addView(rb);
        }
        Ui.add(box, gender);
        Map<String, Object> m = new HashMap<>();
        m.put("role", role); m.put("approved", false); m.put("group", "");
        m.put("phone", mail.split("@")[0]);
        m.put("teacherId", role.equals("teacher") ? auth.getUid() : "");
        Runnable save = () -> {
            if (val(name).isEmpty() || st && (val(name).split("\\s+").length < 4 || !val(parent).matches("01[0-9]{9}"))) {
                toast(st ? "اكتب الاسم رباعي ورقم ولي أمر صحيح" : "اكتب الاسم"); return;
            }
            RadioButton picked = gender.findViewById(gender.getCheckedRadioButtonId());
            if (picked == null) { toast("اختار ذكر أو أنثى"); return; }
            m.put("gender", picked.getText().toString());
            if (own != null) {
                if (!val(own).matches("01[0-9]{9}")) { toast("اكتب رقم تليفون صحيح"); return; }
                m.put("phone", val(own));
            }
            if (!role.equals("secretary") && mine.isEmpty()) { toast("اختار الصف"); return; }
            if (subject != null) {
                if (val(subject).isEmpty()) { toast("اكتب تخصصك"); return; }
                m.put("subject", val(subject)); m.put("grades", mine);
            }
            if (st) m.put("grade", mine.get(0));
            m.put("name", val(name)); m.put("photo", photo);
            if (st) m.put("parent", val(parent));
            db.collection("users").document(auth.getUid()).set(m).addOnSuccessListener(x -> load()).addOnFailureListener(this::fail);
        };
        button("حفظ", save);
    }

    private void qr(String prefix) {
        try {
            ImageView v = new ImageView(this);
            v.setImageBitmap(new BarcodeEncoder().encodeBitmap(prefix + auth.getUid(), BarcodeFormat.QR_CODE, 700, 700));
            v.setBackground(Ui.round(0xFFFFFFFF, 0xFFFFFFFF)); v.setPadding(24, 24, 24, 24); v.setElevation(10);
            v.setAdjustViewBounds(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(640, 640);
            lp.gravity = android.view.Gravity.CENTER_HORIZONTAL; lp.setMargins(0, 16, 0, 24);
            box.addView(v, lp);
        } catch (Exception e) { fail(e); }
    }
    private static final String[] DAYS = {"الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"};
    private static String fmt(Calendar c, String f) { return new SimpleDateFormat(f, Locale.US).format(c.getTime()); }
    private static String today() { return fmt(Calendar.getInstance(), "yyyy-MM-dd"); }
    private static String now() { return fmt(Calendar.getInstance(), "HH:mm"); }
    private static int mins(String t) { String[] p = t.split(":"); return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]); }
    private static String span(int m) { return m / 60 + " ساعة و " + m % 60 + " دقيقة"; }
    private static boolean onDay(DocumentSnapshot g, Calendar c) {
        List<?> d = (List<?>) g.get("days");
        return d != null && d.contains((long) c.get(Calendar.DAY_OF_WEEK));
    }
    private static String schedule(DocumentSnapshot g) {
        List<?> d = (List<?>) g.get("days");
        if (d == null) return "بدون مواعيد";
        StringBuilder b = new StringBuilder();
        for (Object x : d) b.append(DAYS[((Long) x).intValue() - 1]).append(" ");
        return b + "\nمن " + g.getString("from") + " إلى " + g.getString("to");
    }
    private static List<?> present(DocumentSnapshot e) { List<?> p = (List<?>) e.get("present"); return p == null ? new ArrayList<>() : p; }

    private void student() {
        page("أهلاً " + str("name") + " 👋");
        db.collection("enrollments").whereEqualTo("studentId", auth.getUid()).get().addOnSuccessListener(q -> {
            text("📚 مدرسينك", 20);
            for (DocumentSnapshot e : q) {
                android.view.View r = Ui.row(this, "👨‍🏫", e.getString("teacherName"), e.getString("grade") + "\n" + (!"".equals(e.getString("group")) ? "✅ اضغط لنسبة الحضور"
                    : e.getString("wanted") != null && !e.getString("wanted").isEmpty() ? "⏳ مستني تأكيد المدرس" : "اضغط لاختيار المجموعة"), null);
                r.setOnClickListener(v -> { if ("".equals(e.getString("group"))) pickGroup(e.getReference(), e.getString("teacherId"), e.getString("grade")); else stats(e); });
                Ui.add(box, r);
            }
            TextView plus = new TextView(this); plus.setText("＋"); plus.setTextSize(26); plus.setTextColor(0xFF4F46E5);
            android.view.View add = Ui.row(this, "👩‍🏫", "إضافة مدرس جديد", null, plus);
            add.setOnClickListener(v -> addTeacher());
            Ui.add(box, add);
            text("وري الكود ده للمدرس أو السكرتيرة عند الحضور", 15);
            qr("S:");
            extras();
        }).addOnFailureListener(this::fail);
    }
    private void addTeacher() {
        if (str("grade").isEmpty()) {
            choose("صفك الدراسي", Arrays.asList(GRADES), i -> me.getReference().update("grade", GRADES[i])
                .addOnSuccessListener(x -> load()).addOnFailureListener(this::fail));
            return;
        }
        db.collection("users").whereEqualTo("role", "teacher").whereEqualTo("approved", true).get().addOnSuccessListener(q -> {
            Dialog sheet = new Dialog(this);
            sheet.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
            LinearLayout page = box, col = new LinearLayout(this), list = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL); col.setPadding(40, 32, 40, 32);
            list.setOrientation(LinearLayout.VERTICAL);
            box = col;
            title("اختر المدرس");
            EditText search = new EditText(this); search.setHint("ابحث");
            Ui.field(col, "🔍", search, null);
            ScrollView scroll = new ScrollView(this); scroll.addView(list);
            col.addView(scroll, new LinearLayout.LayoutParams(-1, 600));
            DocumentSnapshot[] picked = {null};
            List<RadioButton> radios = new ArrayList<>();
            for (DocumentSnapshot t : q) {
                List<?> taught = (List<?>) t.get("grades");
                if (taught == null || !taught.contains(str("grade"))) continue;
                RadioButton rb = new RadioButton(this);
                LinearLayout r = Ui.row(this, "", t.getString("name"), t.getString("subject"), rb);
                r.removeViewAt(0);
                r.addView(Ui.avatar(this, t.getString("photo"), 120), 0);
                android.view.View.OnClickListener on = v -> { for (RadioButton o : radios) o.setChecked(o == rb); picked[0] = t; };
                r.setOnClickListener(on); rb.setOnClickListener(on);
                radios.add(rb); r.setTag(t.getString("name")); Ui.add(list, r);
            }
            search.addTextChangedListener(new android.text.TextWatcher() {
                @Override public void beforeTextChanged(CharSequence c, int x, int y, int z) { }
                @Override public void afterTextChanged(android.text.Editable e) { }
                @Override public void onTextChanged(CharSequence c, int x, int y, int z) {
                    for (int i = 0; i < list.getChildCount(); i++) {
                        android.view.View r = list.getChildAt(i);
                        r.setVisibility(String.valueOf(r.getTag()).contains(c.toString().trim()) ? android.view.View.VISIBLE : android.view.View.GONE);
                    }
                }
            });
            button("تأكيد الاختيار", () -> {
                if (picked[0] == null) { toast("اختار مدرس"); return; }
                sheet.dismiss();
                enroll(picked[0]);
            });
            card("إلغاء", 0xFF64748B, 0xFF475569, sheet::dismiss);
            box = page;
            sheet.setContentView(col);
            sheet.show();
            sheet.getWindow().setLayout(-1, -2);
            sheet.getWindow().setGravity(android.view.Gravity.BOTTOM);
        }).addOnFailureListener(this::fail);
    }
    private void enroll(DocumentSnapshot t) {
            Map<String, Object> m = new HashMap<>();
            m.put("teacherId", t.getId()); m.put("teacherName", t.getString("name")); m.put("studentId", auth.getUid());
            m.put("name", str("name")); m.put("phone", str("phone")); m.put("parent", str("parent"));
            m.put("grade", str("grade")); m.put("group", ""); m.put("joined", ""); m.put("present", new ArrayList<>());
            db.collection("enrollments").document(t.getId() + "_" + auth.getUid()).set(m)
                .addOnSuccessListener(x -> { load(); pickGroup(db.collection("enrollments").document(t.getId() + "_" + auth.getUid()), t.getId(), str("grade")); })
                .addOnFailureListener(x -> toast("المدرس ده متضاف قبل كده"));
    }
    private void pickGroup(DocumentReference ref, String teacher, String grade) {
        db.collection("groups").whereEqualTo("teacherId", teacher).whereEqualTo("grade", grade).get().addOnSuccessListener(q -> {
            List<DocumentSnapshot> open = new ArrayList<>();
            List<String> names = new ArrayList<>();
            for (DocumentSnapshot g : q) if (g.getLong("count") < g.getLong("max")) { open.add(g); names.add(g.getString("name") + "\n" + schedule(g)); }
            choose("اختار المجموعة المناسبة", names, i -> ref.update("wanted", open.get(i).getId())
                .addOnSuccessListener(x -> load()).addOnFailureListener(this::fail));
        }).addOnFailureListener(this::fail);
    }
    private void requests(LinearLayout screen, LinearLayout into, QuerySnapshot groups) {
        db.collection("enrollments").whereEqualTo("teacherId", str("teacherId")).whereEqualTo("group", "").get().addOnSuccessListener(q -> {
            if (screen != box) return;
            for (DocumentSnapshot e : q) for (DocumentSnapshot g : groups) {
                if (!g.getId().equals(e.getString("wanted"))) continue;
                String info = e.getString("name") + "\n📱 " + e.getString("phone") + "\n👪 " + e.getString("parent") + "\n👥 " + g.getString("name");
                android.view.View r = Ui.row(this, "🆕", "طلب انضمام", info, null);
                r.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("طلب انضمام").setMessage(info)
                    .setPositiveButton("تأكيد", (d, w) -> confirm(e, g.getReference()))
                    .setNegativeButton("إلغاء الطلب", (d, w) -> e.getReference().update("wanted", "")
                        .addOnSuccessListener(x -> load()).addOnFailureListener(this::fail)).show());
                Ui.add(into, r);
            }
        }).addOnFailureListener(this::fail);
    }
    private void confirm(DocumentSnapshot e, DocumentReference group) {
        db.runTransaction(tx -> {
            DocumentSnapshot g = tx.get(group), now = tx.get(e.getReference());
            String old = now.getString("group");
            if (group.getId().equals(old) || g.getLong("count") >= g.getLong("max"))
                throw new FirebaseFirestoreException("المجموعة كملت أو الطالب فيها بالفعل", FirebaseFirestoreException.Code.ABORTED);
            DocumentReference from = "".equals(old) ? null : db.collection("groups").document(old);
            DocumentSnapshot before = from == null ? null : tx.get(from);
            tx.update(group, "count", g.getLong("count") + 1);
            if (before != null && before.exists()) tx.update(from, "count", before.getLong("count") - 1);
            tx.update(e.getReference(), "group", group.getId(), "joined", today(), "wanted", "");
            return null;
        }).addOnSuccessListener(x -> { toast("تم"); load(); }).addOnFailureListener(this::fail);
    }
    private void move(DocumentSnapshot e) {
        db.collection("groups").whereEqualTo("teacherId", str("teacherId")).whereEqualTo("grade", e.getString("grade")).get().addOnSuccessListener(q -> {
            List<DocumentSnapshot> open = new ArrayList<>();
            List<String> names = new ArrayList<>();
            for (DocumentSnapshot g : q) if (!g.getId().equals(e.getString("group"))) { open.add(g); names.add(g.getString("name") + " " + g.getLong("count") + "/" + g.getLong("max")); }
            choose("نقل " + e.getString("name"), names, i -> confirm(e, open.get(i).getReference()));
        }).addOnFailureListener(this::fail);
    }
    private void extras() {
        card("🖼 تغيير صورتي", 0xFF64748B, 0xFF475569, () -> { saveNow = true; pick(); });
        boolean linked = false;
        for (com.google.firebase.auth.UserInfo i : auth.getCurrentUser().getProviderData()) linked |= "google.com".equals(i.getProviderId());
        if (!linked) card("G  ربط حساب جوجل (لاسترجاع الدخول)", 0xFF64748B, 0xFF475569, this::google);
        card("خروج", 0xFFEF4444, 0xFFBE123C, this::logout);
    }
    private com.google.android.gms.auth.api.signin.GoogleSignInClient googleClient() {
        int id = getResources().getIdentifier("default_web_client_id", "string", getPackageName());
        if (id == 0) return null;
        return com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(this,
            new com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(id)).requestEmail().build());
    }
    private void google() {
        if (googleClient() == null) { toast("دخول جوجل لسه ما اتفعلش في Firebase"); return; }
        startActivityForResult(googleClient().getSignInIntent(), 9);
    }

    private void stats(DocumentSnapshot e) {
        if ("".equals(e.getString("group"))) { toast("لسه ما اتحددتلكش مجموعة"); return; }
        db.collection("groups").document(e.getString("group")).get().addOnSuccessListener(g -> {
            page(e.getString("teacherName"));
            List<?> p = present(e);
            List<String> missed = new ArrayList<>();
            int total = 0;
            Calendar c = Calendar.getInstance();
            for (int i = 0; i < 400 && fmt(c, "yyyy-MM-dd").compareTo(e.getString("joined")) >= 0; i++, c.add(Calendar.DATE, -1)) {
                String day = fmt(c, "yyyy-MM-dd");
                boolean came = p.contains(day);
                boolean done = onDay(g, c) && day.compareTo(e.getString("joined")) > 0
                    && (day.compareTo(today()) < 0 || now().compareTo(g.getString("to")) >= 0);
                if (came || done) total++;
                if (!came && done) missed.add(day);
            }
            int percent = total == 0 ? 100 : (total - missed.size()) * 100 / total;
            box.addView(Ui.ring(this, percent), new LinearLayout.LayoutParams(-1, 460));
            card(total == 0 ? "🚀 مستنيينك في أول محاضرة" : percent >= 90 ? "🏆 بطل! التزامك ممتاز" : percent >= 75 ? "💪 شغل جامد، كمّل" : "🌱 تقدر ترجع، احضر المحاضرة الجاية", 0xFFF59E0B, 0xFFEF4444, null);
            card("✅ حضرت: " + (total - missed.size()), 0xFF10B981, 0xFF059669, null);
            card("❌ غبت: " + missed.size() + (missed.isEmpty() ? "" : "\n" + String.join("\n", missed)), 0xFFEF4444, 0xFFBE123C, null);
            card("🗓 " + g.getString("name") + "\n" + schedule(g), 0xFF334155, 0xFF1E293B, null);
            button("رجوع", this::load);
        }).addOnFailureListener(this::fail);
    }

    private void teacher() {
        boolean ok = Boolean.TRUE.equals(me.getBoolean("approved"));
        if (ok) { dashboard("المدرس: " + str("name")); return; }
        page("المدرس: " + str("name"));
        card("🕒\n\nحسابك مستني موافقة الأدمن\nقيد المراجعة", 0xFFF59E0B, 0xFFEA580C, null);
        card("سيتم تفعيل حسابك بعد مراجعة البيانات", 0xFF334155, 0xFF334155, null);
        button("🔄 تحديث الحالة", this::load);
        button("خروج", this::logout);
    }
    private void secretary() {
        if (!str("teacherId").isEmpty()) { dashboard(secretaryWord(me) + ": " + str("name")); return; }
        page(secretaryWord(me) + ": " + str("name"));
        text("خلي المدرس يمسح الكود ده، أو يكتب الكود اللي تحته", 18); qr("K:");
        text(auth.getUid(), 15); ((TextView) box.getChildAt(box.getChildCount() - 1)).setTextIsSelectable(true);
        button("تحديث", this::load);
        button("خروج", this::logout);
    }
    private static String secretaryWord(DocumentSnapshot d) { return "أنثى".equals(d.getString("gender")) ? "السكرتيرة" : "السكرتير"; }
    private void secretaries(LinearLayout screen, LinearLayout into) {
        db.collection("users").whereEqualTo("role", "secretary").whereEqualTo("teacherId", auth.getUid()).get().addOnSuccessListener(q -> {
            if (screen != box) return;
            for (DocumentSnapshot s : q) {
                android.view.View r = Ui.row(this, "📋", s.getString("name"), secretaryWord(s) + " • اضغط للحذف", null);
                r.setOnClickListener(v -> confirmDelete("حذف " + s.getString("name") + " من فريقك؟", () ->
                    s.getReference().update("teacherId", "").addOnSuccessListener(x -> load()).addOnFailureListener(this::fail)));
                Ui.add(into, r);
            }
        }).addOnFailureListener(this::fail);
    }
    private void dashboard(String title) {
        db.collection("groups").whereEqualTo("teacherId", str("teacherId")).get().addOnSuccessListener(q -> {
            page(title);
            button("📷  مسح كود (تسجيل حضور)", this::scan);
            LinearLayout pending = new LinearLayout(this);
            pending.setOrientation(LinearLayout.VERTICAL);
            box.addView(pending);
            LinearLayout shown = box;
            requests(shown, pending, q);
            for (DocumentSnapshot g : q) {
                String status = "اضغط للتقرير";
                if (onDay(g, Calendar.getInstance())) {
                    int n = mins(now()), from = mins(g.getString("from")), to = mins(g.getString("to"));
                    status = n < from ? "⏳ تبدأ بعد " + span(from - n) : n < to ? "🟢 شغالة، باقي " + span(to - n) : "🔔 المحاضرة خلصت، اضغط للتقرير";
                }
                android.view.View r = Ui.row(this, "👥", g.getString("name") + " | " + g.getString("grade"),
                    "📅 " + schedule(g) + "\n👤 " + g.getLong("count") + "/" + g.getLong("max") + "\n" + status, null);
                r.setOnClickListener(v -> report(g));
                Ui.add(box, r);
            }
            boolean owner = "teacher".equals(str("role"));
            LinearLayout two = new LinearLayout(this);
            TextView fresh = Ui.card(this, "＋ مجموعة جديدة", 0xFF4F46E5, 0xFF7C3AED);
            fresh.setOnClickListener(v -> newGroup());
            LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, -2, 1); half.setMargins(8, 0, 8, 0);
            two.addView(fresh, half);
            {
                TextView grade = Ui.card(this, "＋ إضافة صف", 0xFF64748B, 0xFF475569);
                grade.setOnClickListener(v -> newGrade());
                two.addView(grade, half);
            }
            Ui.add(box, two);
            if (owner) {
                card("🔗 ربط سكرتيرة بالـ QR", 0xFF64748B, 0xFF475569, this::scan);
                EditText code = input("أو اكتب كود السكرتيرة", InputType.TYPE_CLASS_TEXT);
                button("ربط بالكود", () -> { if (val(code).matches("[A-Za-z0-9]+")) db.collection("users").document(val(code)).update("teacherId", auth.getUid())
                    .addOnSuccessListener(x -> toast("تم ربط السكرتيرة")).addOnFailureListener(this::fail); });
            }
            if (owner) {
                LinearLayout team = new LinearLayout(this); team.setOrientation(LinearLayout.VERTICAL); box.addView(team);
                secretaries(box, team);
            }
            extras();
            timer.postDelayed(() -> { if (!(getCurrentFocus() instanceof EditText)) load(); }, 60000);
        }).addOnFailureListener(this::fail);
    }
    private void newGrade() {
        page("صف جديد");
        for (String g : GRADES) button(g, () ->
            db.collection("users").document(str("teacherId")).update("grades", FieldValue.arrayUnion(g)).addOnSuccessListener(x -> load()).addOnFailureListener(this::fail));
        button("رجوع", this::load);
    }
    private void report(DocumentSnapshot g) {
        db.collection("enrollments").whereEqualTo("teacherId", str("teacherId")).whereEqualTo("group", g.getId()).get().addOnSuccessListener(q -> {
            page("تقرير " + g.getString("name"));
            List<DocumentSnapshot> absent = new ArrayList<>();
            int came = 0;
            for (DocumentSnapshot e : q) {
                if (present(e).contains(today())) came++;
                else if (today().compareTo(e.getString("joined")) > 0) absent.add(e);
            }
            card("✅ حضور النهارده: " + came, 0xFF10B981, 0xFF059669, null);
            for (DocumentSnapshot e : q) {
                android.view.View r = Ui.row(this, "👤", e.getString("name"), e.getString("phone") + " • اضغط للنقل", null);
                r.setOnClickListener(v -> move(e));
                Ui.add(box, r);
            }
            if (onDay(g, Calendar.getInstance()) && now().compareTo(g.getString("to")) >= 0) {
                card("❌ الغياب: " + absent.size(), 0xFFEF4444, 0xFFBE123C, null);
                for (DocumentSnapshot e : absent) card(e.getString("name") + "\n📞 ولي الأمر: " + e.getString("parent"), 0xFF334155, 0xFF1E293B,
                    () -> startActivity(new Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + e.getString("parent")))));
            } else text("الغياب بيظهر بعد ميعاد نهاية المحاضرة", 16);
            {
                button("✏️ تعديل المجموعة", () -> groupForm(g.getString("grade"), g));
                card("🗑 حذف المجموعة", 0xFFEF4444, 0xFFBE123C, () -> new AlertDialog.Builder(this)
                    .setMessage("تحذف " + g.getString("name") + "؟ الطلاب هيرجعوا بدون مجموعة")
                    .setPositiveButton("حذف", (d, w) -> {
                        WriteBatch batch = db.batch();
                        for (DocumentSnapshot e : q) batch.update(e.getReference(), "group", "", "joined", "");
                        batch.delete(g.getReference());
                        batch.commit().addOnSuccessListener(x -> load()).addOnFailureListener(this::fail);
                    }).setNegativeButton("إلغاء", null).show());
            }
            button("رجوع", this::load);
        }).addOnFailureListener(this::fail);
    }
    private void newGroup() {
        db.collection("users").document(str("teacherId")).get().addOnSuccessListener(t -> {
            List<String> grades = (List<String>) t.get("grades");
            choose("الصف", grades == null ? new ArrayList<>() : grades, i -> groupForm(grades.get(i), null));
        }).addOnFailureListener(this::fail);
    }
    private void groupForm(String grade, DocumentSnapshot old) {
                page("مجموعة " + grade);
                EditText name = input("اسم المجموعة", InputType.TYPE_CLASS_TEXT);
                EditText max = input("أقصى عدد", InputType.TYPE_CLASS_NUMBER);
                boolean[] sel = new boolean[7];
                String[] time = {"", ""};
                if (old != null) {
                    name.setText(old.getString("name")); max.setText(String.valueOf(old.getLong("max")));
                    for (int d = 0; d < 7; d++) { Calendar c = Calendar.getInstance(); c.set(Calendar.DAY_OF_WEEK, d + 1); sel[d] = onDay(old, c); }
                    if (old.getString("from") != null) { time[0] = old.getString("from"); time[1] = old.getString("to"); }
                }
                button("📅 أيام المجموعة", () -> new AlertDialog.Builder(this).setTitle("الأيام")
                    .setMultiChoiceItems(DAYS, sel, (d, w, on) -> sel[w] = on).setPositiveButton("تم", null).show());
                for (int k = 0; k < 2; k++) {
                    final int x = k;
                    button(x == 0 ? "🕐 من الساعة" : "🕔 إلى الساعة", () -> new TimePickerDialog(this, (v, h, m) -> {
                        time[x] = String.format(Locale.US, "%02d:%02d", h, m); toast(time[x]);
                    }, 16, 0, false).show());
                }
                button("حفظ", () -> {
                    List<Integer> days = new ArrayList<>();
                    for (int d = 0; d < 7; d++) if (sel[d]) days.add(d + 1);
                    if (val(name).isEmpty() || !val(max).matches("[1-9][0-9]{0,3}") || days.isEmpty()
                        || time[0].isEmpty() || time[1].compareTo(time[0]) <= 0) { toast("كمّل البيانات والمواعيد صح"); return; }
                    Map<String, Object> m = new HashMap<>();
                    m.put("name", val(name));
                    m.put("max", Integer.parseInt(val(max)));
                    m.put("days", days); m.put("from", time[0]); m.put("to", time[1]);
                    if (old != null && Integer.parseInt(val(max)) < old.getLong("count")) { toast("العدد أقل من الطلاب المسجلين"); return; }
                    if (old == null) { m.put("teacherId", str("teacherId")); m.put("grade", grade); m.put("count", 0); }
                    (old == null ? db.collection("groups").add(m) : old.getReference().update(m)).addOnSuccessListener(x -> load()).addOnFailureListener(this::fail);
                });
                button("رجوع", this::load);
    }
    private void scan() { new IntentIntegrator(this).setOrientationLocked(false).setBeepEnabled(true).initiateScan(); }
    @Override protected void onActivityResult(int rq, int rs, Intent data) {
        if (rq == 9) {
            try {
                com.google.firebase.auth.AuthCredential c = com.google.firebase.auth.GoogleAuthProvider.getCredential(
                    com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(data)
                        .getResult(com.google.android.gms.common.api.ApiException.class).getIdToken(), null);
                (auth.getCurrentUser() == null ? auth.signInWithCredential(c) : auth.getCurrentUser().linkWithCredential(c))
                    .addOnSuccessListener(x -> load()).addOnFailureListener(this::fail);
            } catch (com.google.android.gms.common.api.ApiException e) { toast("فشل دخول جوجل: " + e.getStatusCode()); }
            return;
        }
        if (rq == 7) {
            if (rs != RESULT_OK || data == null) return;
            try {
                photo = Ui.encode(this, data.getData());
                if (saveNow) me.getReference().update("photo", photo).addOnSuccessListener(x -> load()).addOnFailureListener(this::fail);
                else preview.setImageBitmap(((android.graphics.drawable.BitmapDrawable) Ui.avatar(this, photo, 1).getDrawable()).getBitmap());
            } catch (Exception e) { fail(e); }
            return;
        }
        IntentResult r = IntentIntegrator.parseActivityResult(rq, rs, data);
        if (r == null || r.getContents() == null) return;
        String code = r.getContents();
        if (!code.matches("[SK]:[A-Za-z0-9]+") || me == null) { toast("كود غير صحيح"); return; }
        String id = code.substring(2);
        if (code.startsWith("K:")) {
            db.collection("users").document(id).update("teacherId", auth.getUid())
                .addOnSuccessListener(x -> toast("تم ربط السكرتيرة")).addOnFailureListener(this::fail);
            return;
        }
        db.collection("enrollments").document(str("teacherId") + "_" + id).get().addOnSuccessListener(e -> {
            if (!e.exists()) toast("الطالب لازم يضيف المدرس من حسابه الأول");
            else if ("".equals(e.getString("group"))) assign(e);
            else db.collection("groups").document(e.getString("group")).get().addOnSuccessListener(g -> {
                if (!onDay(g, Calendar.getInstance()) || now().compareTo(g.getString("to")) >= 0
                    || mins(now()) < mins(g.getString("from")) - 30) { toast("مفيش محاضرة للمجموعة دي دلوقتي"); return; }
                e.getReference().update("present", FieldValue.arrayUnion(today()))
                    .addOnSuccessListener(x -> toast("✅ حضور " + e.getString("name"))).addOnFailureListener(this::fail);
            }).addOnFailureListener(this::fail);
        }).addOnFailureListener(this::fail);
    }
    private void assign(DocumentSnapshot e) {
        db.collection("groups").whereEqualTo("teacherId", str("teacherId")).whereEqualTo("grade", e.getString("grade")).get().addOnSuccessListener(q -> {
            List<DocumentSnapshot> open = new ArrayList<>();
            List<String> names = new ArrayList<>();
            for (DocumentSnapshot g : q) if (g.getLong("count") < g.getLong("max")) { open.add(g); names.add(g.getString("name") + " - " + schedule(g)); }
            choose("طالب جديد: " + e.getString("name"), names, i -> {
                DocumentSnapshot picked = open.get(i);
                db.runTransaction(tx -> {
                    DocumentSnapshot g = tx.get(picked.getReference());
                    if (g.getLong("count") >= g.getLong("max") || !"".equals(tx.get(e.getReference()).getString("group")))
                        throw new FirebaseFirestoreException("المجموعة كملت أو الطالب اتسجل", FirebaseFirestoreException.Code.ABORTED);
                    tx.update(g.getReference(), "count", g.getLong("count") + 1);
                    tx.update(e.getReference(), "group", g.getId(), "joined", today(), "wanted", "");
                    if (onDay(g, Calendar.getInstance()) && now().compareTo(g.getString("to")) < 0 && mins(now()) >= mins(g.getString("from")) - 30)
                        tx.update(e.getReference(), "present", FieldValue.arrayUnion(today()));
                    return null;
                }).addOnSuccessListener(x -> { toast("تم التسجيل"); load(); }).addOnFailureListener(this::fail);
            });
        }).addOnFailureListener(this::fail);
    }
    @Override protected void onDestroy() { timer.removeCallbacksAndMessages(null); super.onDestroy(); }
    private void platforms() {
        db.collection("platforms").get().addOnSuccessListener(q -> {
            if (q.isEmpty()) {
                String[][] base = {{"خالد صقر", "https://khaled-sakr.com/"}, {"إنجليشاوي", "https://www.mrenglishawy.com/ar/dashboard"},
                    {"محمد صلاح", "https://bassthalk.com/"}, {"فارس عناني", "https://faresanany.com/"}};
                WriteBatch batch = db.batch();
                for (String[] s : base) {
                    Map<String, Object> m = new HashMap<>(); m.put("name", s[0]); m.put("url", s[1]); m.put("photo", "");
                    batch.set(db.collection("platforms").document(), m);
                }
                batch.commit().addOnSuccessListener(x -> platforms()).addOnFailureListener(this::fail);
                return;
            }
            page("المنصات");
            button("➕ إضافة منصة", () -> platformForm(null));
            for (DocumentSnapshot d : q) card(d.getString("name") + "\n" + d.getString("url"), 0xFF334155, 0xFF334155, () -> platformForm(d));
            button("رجوع", this::load);
        }).addOnFailureListener(this::fail);
    }
    private void platformForm(DocumentSnapshot old) {
        page(old == null ? "منصة جديدة" : "تعديل المنصة");
        photoPicker(old == null ? "" : old.getString("photo"), false);
        EditText name = input("اسم المدرس", InputType.TYPE_CLASS_TEXT);
        EditText url = input("الرابط https://", InputType.TYPE_TEXT_VARIATION_URI | InputType.TYPE_CLASS_TEXT);
        if (old != null) { name.setText(old.getString("name")); url.setText(old.getString("url")); }
        button("حفظ", () -> {
            if (val(name).isEmpty() || !val(url).startsWith("https://")) { toast("اكتب الاسم ورابط يبدأ بـ https://"); return; }
            Map<String, Object> m = new HashMap<>(); m.put("name", val(name)); m.put("url", val(url)); m.put("photo", photo);
            DocumentReference ref = old == null ? db.collection("platforms").document() : old.getReference();
            ref.set(m).addOnSuccessListener(x -> platforms()).addOnFailureListener(this::fail);
        });
        if (old != null) card("🗑 حذف", 0xFFEF4444, 0xFFBE123C, () -> old.getReference().delete()
            .addOnSuccessListener(x -> platforms()).addOnFailureListener(this::fail));
        button("رجوع", this::platforms);
    }
    private void admin() {
        page("الأدمن");
        String[] names = {"👨‍🏫\n\nالمدرسين\nوالاشتراكات", "🤖\n\nإعدادات AI", "🎓\n\nالمستخدمين", "🌐\n\nالمنصات"};
        Runnable[] go = {this::teachers, this::aiSettings, this::students, this::platforms};
        LinearLayout row = null;
        for (int i = 0; i < 4; i++) {
            if (i % 2 == 0) { row = new LinearLayout(this); Ui.add(box, row); }
            final Runnable open = go[i];
            TextView square = Ui.card(this, names[i], 0xFF334155, 0xFF334155);
            square.setOnClickListener(v -> open.run());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 440, 1);
            lp.setMargins(14, 0, 14, 0);
            row.addView(square, lp);
        }
        card("خروج", 0xFFEF4444, 0xFFBE123C, this::logout);
    }
    private void confirmDelete(String message, Runnable yes) {
        new AlertDialog.Builder(this).setMessage(message).setPositiveButton("نعم", (d, w) -> yes.run()).setNegativeButton("لا", null).show();
    }
    private void teachers() {
        db.collection("users").whereEqualTo("role", "teacher").get().addOnSuccessListener(q -> {
            page("المدرسين والاشتراكات");
            for (DocumentSnapshot t : q) {
                boolean ok = Boolean.TRUE.equals(t.getBoolean("approved"));
                String name = t.getString("name");
                android.view.View r = Ui.row(this, ok ? "✅" : "⏳", name,
                    t.getString("phone") + "\n" + (t.getString("subject") == null ? "" : t.getString("subject")) + (ok ? "\nمشترك" : "\nطالب اشتراك"), null);
                r.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle(name)
                    .setPositiveButton(ok ? "إيقاف" : "موافقة", (d, w) -> t.getReference().update("approved", !ok)
                        .addOnSuccessListener(x -> teachers()).addOnFailureListener(this::fail))
                    .setNegativeButton(ok ? "حذف" : "رفض", (d, w) -> confirmDelete("متأكد؟ " + name, () ->
                        t.getReference().delete().addOnSuccessListener(x -> teachers()).addOnFailureListener(this::fail)))
                    .setNeutralButton("رجوع", null).show());
                Ui.add(box, r);
            }
            LinearLayout screen = box;
            db.collection("users").whereEqualTo("role", "secretary").get().addOnSuccessListener(all -> {
                if (screen != box) return;
                text("📋 السكرتارية", 20);
                for (DocumentSnapshot s : all) {
                    String boss = "غير مرتبط";
                    for (DocumentSnapshot t : q) if (t.getId().equals(s.getString("teacherId"))) boss = "مع " + t.getString("name");
                    android.view.View r = Ui.row(this, "📋", s.getString("name"), secretaryWord(s).substring(2) + " • " + s.getString("phone") + "\n" + boss, null);
                    r.setOnClickListener(v -> confirmDelete("حذف " + s.getString("name") + "؟", () ->
                        s.getReference().delete().addOnSuccessListener(x -> teachers()).addOnFailureListener(this::fail)));
                    Ui.add(box, r);
                }
                button("رجوع", this::load);
            }).addOnFailureListener(this::fail);
        }).addOnFailureListener(this::fail);
    }
    private void students() {
        db.collection("users").whereEqualTo("role", "student").get().addOnSuccessListener(q -> {
            page("الطلاب (" + q.size() + ")");
            for (DocumentSnapshot u : q) {
                android.view.View r = Ui.row(this, "🎓", u.getString("name"), u.getString("phone") + " • " + (u.getString("grade") == null ? "" : u.getString("grade")), null);
                r.setOnClickListener(v -> confirmDelete("حذف " + u.getString("name") + "؟", () ->
                    u.getReference().delete().addOnSuccessListener(x -> students()).addOnFailureListener(this::fail)));
                Ui.add(box, r);
            }
            button("رجوع", this::load);
        }).addOnFailureListener(this::fail);
    }
    private void aiSettings() {
        DocumentReference ref = db.collection("config").document("ai");
        ref.get().addOnSuccessListener(d -> {
            page("إعدادات AI");
            button("➕ إضافة مفتاح", () -> choose("النموذج", Arrays.asList("Gemini", "Groq"), i -> keyForm(i == 0 ? "gemini" : "groq")));
            for (String p : new String[]{"gemini", "groq"}) {
                List<?> keys = (List<?>) d.get(p);
                if (keys == null) continue;
                for (Object k : keys) {
                    String key = String.valueOf(k);
                    card(p + "  ••••" + key.substring(Math.max(0, key.length() - 4)), 0xFF334155, 0xFF334155, () ->
                        confirmDelete("حذف المفتاح ده؟", () -> ref.update(p, FieldValue.arrayRemove(key))
                            .addOnSuccessListener(x -> aiSettings()).addOnFailureListener(this::fail)));
                }
            }
            button("رجوع", this::load);
        }).addOnFailureListener(this::fail);
    }
    private void models(String p, String key, EditText into) {
        if (key.isEmpty()) { toast("اكتب المفتاح الأول"); return; }
        boolean gemini = p.equals("gemini");
        new Thread(() -> {
            List<String> names = new ArrayList<>();
            try {
                java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(gemini
                    ? "https://generativelanguage.googleapis.com/v1beta/models?pageSize=100"
                    : "https://api.groq.com/openai/v1/models").openConnection();
                c.setRequestProperty(gemini ? "x-goog-api-key" : "Authorization", (gemini ? "" : "Bearer ") + key);
                org.json.JSONArray all = new org.json.JSONObject(new Scanner(c.getInputStream(), "UTF-8").useDelimiter("\\A").next())
                    .getJSONArray(gemini ? "models" : "data");
                for (int i = 0; i < all.length(); i++) {
                    org.json.JSONObject m = all.getJSONObject(i);
                    if (!gemini) names.add(m.getString("id"));
                    else if (String.valueOf(m.opt("supportedGenerationMethods")).contains("generateContent"))
                        names.add(m.getString("name").replace("models/", ""));
                }
            } catch (Exception e) { names.clear(); }
            runOnUiThread(() -> {
                if (names.isEmpty()) toast("المفتاح غلط أو مفيش اتصال");
                else choose("الموديلات", names, i -> into.setText(names.get(i)));
            });
        }).start();
    }
    private void keyForm(String p) {
        page("مفتاح " + p);
        EditText key = input("API key", InputType.TYPE_CLASS_TEXT);
        EditText model = input("اسم النموذج", InputType.TYPE_CLASS_TEXT);
        button("📋 اختار من الموديلات", () -> models(p, val(key), model));
        button("حفظ", () -> {
            if (val(key).isEmpty()) return;
            Map<String, Object> m = new HashMap<>();
            m.put(p, FieldValue.arrayUnion(val(key)));
            if (!val(model).isEmpty()) m.put(p + "Model", val(model));
            db.collection("config").document("ai").set(m, SetOptions.merge()).addOnSuccessListener(x -> aiSettings()).addOnFailureListener(this::fail);
        });
        button("رجوع", this::aiSettings);
    }
}
