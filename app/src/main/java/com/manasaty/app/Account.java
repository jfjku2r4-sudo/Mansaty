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

public class Account extends Activity {
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private LinearLayout box;
    private DocumentSnapshot me;

    @Override protected void onCreate(Bundle b) {
        setTheme(getSharedPreferences("p", 0).getBoolean("dark", false) ? android.R.style.Theme_DeviceDefault_NoActionBar : android.R.style.Theme_DeviceDefault_Light_NoActionBar);
        super.onCreate(b);
        load();
    }
    private void page(String title) {
        ScrollView s = new ScrollView(this);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 80, 48, 48);
        s.addView(box);
        box.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
        s.setFillViewport(true);
        s.setBackgroundColor(Ui.dark(this) ? 0xFF0F172A : 0xFFF8FAFC);
        setContentView(auth.getCurrentUser() == null ? s : Ui.frame(this, s, 1));
        text(title, 26);
    }
    private void text(String s, int size) {
        TextView v = new TextView(this); v.setText(s); v.setTextSize(size); v.setPadding(0, 12, 0, 12); box.addView(v);
    }
    private EditText input(String hint, int type) {
        EditText e = new EditText(this); e.setHint(hint); e.setInputType(type); box.addView(e); return e;
    }
    private void button(String s, Runnable r) {
        Button b = new Button(this); b.setText(s); b.setOnClickListener(v -> r.run());
        b.setTextSize(17); b.setTextColor(0xFFFFFFFF); b.setAllCaps(false);
        b.setBackground(Ui.round(0xFF2563EB, 0xFF7C3AED));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, 14, 0, 14);
        box.addView(b, lp);
    }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    private void fail(Exception e) { toast("حصل خطأ: " + e.getMessage()); }
    private static String val(EditText e) { return e.getText().toString().trim(); }
    private String str(String k) { String v = me.getString(k); return v == null ? "" : v; }
    private interface Pick { void on(int i); }
    private void choose(String title, List<String> items, Pick p) {
        if (items.isEmpty()) { toast("مفيش اختيارات لسه"); return; }
        new AlertDialog.Builder(this).setTitle(title).setItems(items.toArray(new String[0]), (d, i) -> p.on(i)).show();
    }

    private void load() {
        if (auth.getCurrentUser() == null) { login(); return; }
        String uid = auth.getUid();
        page("جاري التحميل...");
        button("خروج", this::logout);
        db.collection("admins").document(uid).get().addOnSuccessListener(a -> {
            if (a.exists()) { admin(); return; }
            db.collection("users").document(uid).get().addOnSuccessListener(d -> {
                me = d;
                if (!d.exists()) signup();
                else if ("student".equals(str("role"))) student();
                else if ("teacher".equals(str("role"))) teacher();
                else secretary();
            }).addOnFailureListener(this::fail);
        }).addOnFailureListener(this::fail);
    }
    private void logout() { auth.signOut(); login(); }

    private void login() {
        page("تسجيل الدخول");
        EditText phone = input("رقم الهاتف", InputType.TYPE_CLASS_PHONE);
        EditText pass = input("كلمة السر (6 على الأقل)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        for (boolean isNew : new boolean[]{false, true})
            button(isNew ? "حساب جديد" : "دخول", () -> {
                String p = val(phone), w = val(pass);
                if (!p.matches("01[0-9]{9}") || w.length() < 6) { toast("اكتب رقم صحيح وكلمة سر من 6"); return; }
                String mail = p + "@manasaty.app";
                (isNew ? auth.createUserWithEmailAndPassword(mail, w) : auth.signInWithEmailAndPassword(mail, w))
                    .addOnSuccessListener(x -> load()).addOnFailureListener(this::fail);
            });
    }

    private void signup() {
        page("اختار نوع الحساب");
        button("طالب", () -> form("student"));
        button("مدرس", () -> form("teacher"));
        button("سكرتيرة", () -> form("secretary"));
        button("خروج", this::logout);
    }
    private void form(String role) {
        page("بياناتك");
        boolean st = role.equals("student");
        EditText name = input(st ? "الاسم رباعي" : "الاسم", InputType.TYPE_CLASS_TEXT);
        EditText parent = st ? input("رقم ولي الأمر", InputType.TYPE_CLASS_PHONE) : null;
        Map<String, Object> m = new HashMap<>();
        m.put("role", role); m.put("approved", false); m.put("group", "");
        m.put("phone", auth.getCurrentUser().getEmail().split("@")[0]);
        m.put("teacherId", role.equals("teacher") ? auth.getUid() : "");
        Runnable save = () -> {
            if (st && !m.containsKey("grade")) { toast("اختار المدرس والصف الأول"); return; }
            if (val(name).isEmpty() || st && (val(name).split("\\s+").length < 4 || !val(parent).matches("01[0-9]{9}"))) {
                toast(st ? "اكتب الاسم رباعي ورقم ولي أمر صحيح" : "اكتب الاسم"); return;
            }
            m.put("name", val(name));
            if (st) m.put("parent", val(parent));
            db.collection("users").document(auth.getUid()).set(m).addOnSuccessListener(x -> load()).addOnFailureListener(this::fail);
        };
        if (st) button("اختار المدرس والصف", () ->
            db.collection("users").whereEqualTo("role", "teacher").whereEqualTo("approved", true).get().addOnSuccessListener(q -> {
                List<String> names = new ArrayList<>();
                for (DocumentSnapshot d : q) names.add(d.getString("name"));
                choose("المدرس", names, i -> {
                    DocumentSnapshot t = q.getDocuments().get(i);
                    List<String> grades = (List<String>) t.get("grades");
                    choose("الصف", grades == null ? new ArrayList<>() : grades, g -> {
                        m.put("teacherId", t.getId()); m.put("grade", grades.get(g));
                        toast(names.get(i) + " - " + grades.get(g));
                    });
                });
            }).addOnFailureListener(this::fail));
        button("حفظ", save);
    }

    private void qr() {
        try {
            ImageView v = new ImageView(this);
            v.setImageBitmap(new BarcodeEncoder().encodeBitmap(auth.getUid(), BarcodeFormat.QR_CODE, 700, 700));
            box.addView(v);
        } catch (Exception e) { fail(e); }
    }
    private void student() {
        page(str("name"));
        text(str("grade") + (str("group").isEmpty() ? "\nوري الكود للمدرس أو السكرتيرة" : "\nتم تسجيلك في مجموعة"), 18);
        qr();
        button("تحديث", this::load);
        button("خروج", this::logout);
    }
    private void teacher() {
        page("المدرس: " + str("name"));
        if (!Boolean.TRUE.equals(me.getBoolean("approved"))) text("حسابك مستني موافقة الأدمن", 18);
        else {
            EditText grade = input("صف جديد (مثلاً: تالتة ثانوي)", InputType.TYPE_CLASS_TEXT);
            button("إضافة الصف", () -> { if (!val(grade).isEmpty())
                me.getReference().update("grades", FieldValue.arrayUnion(val(grade))).addOnSuccessListener(x -> load()).addOnFailureListener(this::fail); });
            staffButtons();
            button("مسح كود السكرتيرة لربطها", this::scan);
        }
        button("تحديث", this::load);
        button("خروج", this::logout);
    }
    private void secretary() {
        page("السكرتيرة: " + str("name"));
        if (str("teacherId").isEmpty()) { text("خلي المدرس يمسح الكود ده", 18); qr(); }
        else staffButtons();
        button("تحديث", this::load);
        button("خروج", this::logout);
    }
    private void staffButtons() {
        button("المجموعات", this::groups);
        button("مجموعة جديدة", this::newGroup);
        button("مسح كود طالب", this::scan);
    }
    private void groups() {
        db.collection("groups").whereEqualTo("teacherId", str("teacherId")).get().addOnSuccessListener(q -> {
            page("المجموعات");
            for (DocumentSnapshot g : q) {
                button(g.getString("name") + " | " + g.getString("grade") + " | " + g.getLong("count") + "/" + g.getLong("max"), () ->
                    db.collection("users").whereEqualTo("teacherId", str("teacherId")).whereEqualTo("group", g.getId()).get().addOnSuccessListener(s -> {
                        List<String> l = new ArrayList<>();
                        for (DocumentSnapshot d : s) l.add(d.getString("name") + "\n" + d.getString("phone") + " / ولي الأمر " + d.getString("parent"));
                        choose("الطلاب", l, i -> { });
                    }).addOnFailureListener(this::fail));
            }
            button("رجوع", this::load);
        }).addOnFailureListener(this::fail);
    }
    private void newGroup() {
        db.collection("users").document(str("teacherId")).get().addOnSuccessListener(t -> {
            List<String> grades = (List<String>) t.get("grades");
            choose("الصف", grades == null ? new ArrayList<>() : grades, i -> {
                page("مجموعة جديدة - " + grades.get(i));
                EditText name = input("اسم المجموعة والميعاد", InputType.TYPE_CLASS_TEXT);
                EditText max = input("أقصى عدد", InputType.TYPE_CLASS_NUMBER);
                button("حفظ", () -> {
                    if (val(name).isEmpty() || !val(max).matches("[1-9][0-9]{0,3}")) { toast("كمّل البيانات"); return; }
                    Map<String, Object> m = new HashMap<>();
                    m.put("teacherId", str("teacherId")); m.put("grade", grades.get(i)); m.put("name", val(name));
                    m.put("max", Integer.parseInt(val(max))); m.put("count", 0);
                    db.collection("groups").add(m).addOnSuccessListener(x -> load()).addOnFailureListener(this::fail);
                });
                button("رجوع", this::load);
            });
        }).addOnFailureListener(this::fail);
    }
    private void scan() { new IntentIntegrator(this).setOrientationLocked(false).setBeepEnabled(false).initiateScan(); }
    @Override protected void onActivityResult(int rq, int rs, Intent data) {
        IntentResult r = IntentIntegrator.parseActivityResult(rq, rs, data);
        if (r == null || r.getContents() == null) return;
        String id = r.getContents();
        if (!id.matches("[A-Za-z0-9]+")) { toast("كود غير صحيح"); return; }
        DocumentReference ref = db.collection("users").document(id);
        ref.get().addOnSuccessListener(s -> {
            if ("secretary".equals(s.getString("role")) && "teacher".equals(str("role")))
                ref.update("teacherId", auth.getUid()).addOnSuccessListener(x -> toast("تم ربط " + s.getString("name"))).addOnFailureListener(this::fail);
            else if ("student".equals(s.getString("role"))) assign(s);
            else toast("الكود ده مش مناسب");
        }).addOnFailureListener(e -> toast("مش مسموح: الطالب ده مسجل مع مدرس تاني"));
    }
    private void assign(DocumentSnapshot s) {
        if (!"".equals(s.getString("group"))) { toast(s.getString("name") + " متسجل في مجموعة بالفعل"); return; }
        db.collection("groups").whereEqualTo("teacherId", str("teacherId")).whereEqualTo("grade", s.getString("grade")).get().addOnSuccessListener(q -> {
            List<DocumentSnapshot> open = new ArrayList<>();
            List<String> names = new ArrayList<>();
            for (DocumentSnapshot g : q) if (g.getLong("count") < g.getLong("max")) { open.add(g); names.add(g.getString("name")); }
            choose("طالب جديد: " + s.getString("name"), names, i -> {
                DocumentReference g = open.get(i).getReference();
                db.runTransaction(tx -> {
                    DocumentSnapshot fresh = tx.get(g);
                    if (fresh.getLong("count") >= fresh.getLong("max") || !"".equals(tx.get(s.getReference()).getString("group")))
                        throw new FirebaseFirestoreException("المجموعة كملت أو الطالب اتسجل", FirebaseFirestoreException.Code.ABORTED);
                    tx.update(g, "count", fresh.getLong("count") + 1);
                    tx.update(s.getReference(), "group", g.getId());
                    return null;
                }).addOnSuccessListener(x -> toast("تم التسجيل")).addOnFailureListener(this::fail);
            });
        }).addOnFailureListener(this::fail);
    }
    private void admin() {
        page("الأدمن");
        db.collection("users").whereEqualTo("role", "teacher").get().addOnSuccessListener(q -> {
            for (DocumentSnapshot t : q) {
                boolean ok = Boolean.TRUE.equals(t.getBoolean("approved"));
                button(t.getString("name") + " - " + t.getString("phone") + (ok ? " ✓ (إيقاف)" : " (موافقة)"), () ->
                    t.getReference().update("approved", !ok).addOnSuccessListener(x -> load()).addOnFailureListener(this::fail));
            }
            button("خروج", this::logout);
        }).addOnFailureListener(this::fail);
    }
}
