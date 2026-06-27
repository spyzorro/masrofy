package com.mohamed.expenseguard;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQ_VOICE = 44;

    private final int BG = Color.rgb(246, 250, 248);
    private final int DARK = Color.rgb(15, 31, 42);
    private final int MUTED = Color.rgb(108, 121, 130);
    private final int PRIMARY = Color.rgb(15, 166, 122);
    private final int PRIMARY_DARK = Color.rgb(8, 110, 100);
    private final int ORANGE = Color.rgb(239, 145, 38);
    private final int BLUE = Color.rgb(51, 122, 255);
    private final int RED = Color.rgb(229, 75, 75);
    private final int PURPLE = Color.rgb(121, 91, 219);

    private ExpenseDbHelper db;
    private LinearLayout root;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        db = new ExpenseDbHelper(this);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        styleSystemBars();
        requestNeededPermissions();
        showHome();
    }

    private void styleSystemBars() {
        Window w = getWindow();
        if (Build.VERSION.SDK_INT >= 21) {
            w.setStatusBarColor(PRIMARY_DARK);
            w.setNavigationBarColor(BG);
        }
        if (Build.VERSION.SDK_INT >= 23) {
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }
    }

    private void requestNeededPermissions() {
        if (Build.VERSION.SDK_INT >= 23) {
            List<String> perms = new ArrayList<>();
            if (checkSelfPermission(Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED) perms.add(Manifest.permission.RECEIVE_SMS);
            if (checkSelfPermission(Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) perms.add(Manifest.permission.READ_SMS);
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) perms.add(Manifest.permission.RECORD_AUDIO);
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) perms.add(Manifest.permission.POST_NOTIFICATIONS);
            if (!perms.isEmpty()) requestPermissions(perms.toArray(new String[0]), 10);
        }
    }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void setup(String title) {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(BG);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(18), dp(18), dp(28));
        root.setGravity(Gravity.RIGHT);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        sv.addView(root, new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        setContentView(sv);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setGravity(Gravity.RIGHT);
        top.setPadding(0, dp(4), 0, dp(10));
        root.addView(top, matchWrap());

        LinearLayout titleRow = row();
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView menuIcon = text("☰", 28, true, DARK);
        menuIcon.setGravity(Gravity.CENTER);
        menuIcon.setClickable(true);
        menuIcon.setBackground(strokeBg(Color.WHITE, Color.rgb(224, 235, 231), 16, 1));
        if (Build.VERSION.SDK_INT >= 21) menuIcon.setElevation(dp(1));
        menuIcon.setOnClickListener(v -> openMainMenu());
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(50), dp(50));
        mlp.setMargins(dp(8), 0, 0, 0);
        titleRow.addView(menuIcon, mlp);

        TextView t = text(title, 26, true, DARK);
        t.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        titleRow.addView(t, new LinearLayout.LayoutParams(0, dp(54), 1));
        top.addView(titleRow, matchWrap());

        TextView sub = text("تحكم في ميزانيتك ومصاريفك من مكان واحد", 13, false, MUTED);
        sub.setGravity(Gravity.RIGHT);
        if ("مصروفي".equals(title)) top.addView(sub, matchWrap());
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams cardLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(8), 0, dp(12));
        return lp;
    }

    private TextView text(String s, int sp, boolean bold, int color) {
        TextView tv = new TextView(this);
        tv.setText(s == null ? "" : s);
        tv.setTextSize(sp);
        tv.setTextColor(color);
        tv.setGravity(Gravity.RIGHT);
        tv.setTextDirection(View.TEXT_DIRECTION_RTL);
        tv.setIncludeFontPadding(true);
        if (bold) tv.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return tv;
    }

    private TextView label(String text, int sp, boolean bold) {
        TextView tv = this.text(text, sp, bold, bold ? DARK : MUTED);
        tv.setPadding(dp(2), dp(4), dp(2), dp(4));
        return tv;
    }

    private GradientDrawable bg(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private GradientDrawable strokeBg(int color, int strokeColor, float radiusDp, int strokeDp) {
        GradientDrawable g = bg(color, radiusDp);
        g.setStroke(dp(strokeDp), strokeColor);
        return g;
    }

    private GradientDrawable gradient(int start, int end, float radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{start, end});
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private LinearLayout card() { return card(Color.WHITE); }

    private LinearLayout card(int color) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        c.setBackground(bg(color, 22));
        c.setLayoutParams(cardLp());
        if (Build.VERSION.SDK_INT >= 21) c.setElevation(dp(2));
        return c;
    }

    private Button btn(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(15);
        b.setTextColor(Color.WHITE);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setAllCaps(false);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(48));
        b.setPadding(dp(12), 0, dp(12), 0);
        b.setBackground(gradient(PRIMARY, PRIMARY_DARK, 16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        lp.setMargins(0, dp(6), 0, dp(6));
        b.setLayoutParams(lp);
        return b;
    }

    private Button softBtn(String text, int color) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(14);
        b.setTextColor(color);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setAllCaps(false);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(46));
        int pale = pale(color);
        b.setBackground(strokeBg(pale, lighten(color), 15, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50));
        lp.setMargins(0, dp(5), 0, dp(5));
        b.setLayoutParams(lp);
        return b;
    }

    private int pale(int color) {
        int r = Color.red(color), g = Color.green(color), b = Color.blue(color);
        return Color.rgb((int)(r * 0.12 + 255 * 0.88), (int)(g * 0.12 + 255 * 0.88), (int)(b * 0.12 + 255 * 0.88));
    }

    private int lighten(int color) {
        int r = Color.red(color), g = Color.green(color), b = Color.blue(color);
        return Color.rgb((int)(r * 0.28 + 255 * 0.72), (int)(g * 0.28 + 255 * 0.72), (int)(b * 0.28 + 255 * 0.72));
    }

    private TextView pill(String text, int color) {
        TextView p = this.text(text, 12, true, color);
        p.setGravity(Gravity.CENTER);
        p.setPadding(dp(10), dp(4), dp(10), dp(4));
        p.setBackground(bg(pale(color), 50));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(4), dp(4), 0, dp(4));
        p.setLayoutParams(lp);
        return p;
    }

    private void addHomeButton() {
        Button home = softBtn("← رجوع للرئيسية", PRIMARY_DARK);
        home.setOnClickListener(v -> showHome());
        root.addView(home);
    }

    private void openMainMenu() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), dp(8));
        final AlertDialog dialog = new AlertDialog.Builder(this).setTitle("القائمة").setView(box).create();

        Button home = softBtn("الرئيسية", PRIMARY_DARK);
        home.setOnClickListener(v -> { dialog.dismiss(); showHome(); });
        box.addView(home);

        Button budget = softBtn("تعديل الميزانية والمصروف", PRIMARY);
        budget.setOnClickListener(v -> { dialog.dismiss(); budgetAndSpentDialog(); });
        box.addView(budget);

        Button pendingBtn = softBtn("مراجعة الأونلاين والوارد", ORANGE);
        pendingBtn.setOnClickListener(v -> { dialog.dismiss(); showPending(); });
        box.addView(pendingBtn);

        Button debtsBtn = softBtn("المديونيات / فلوسي عند الناس", PURPLE);
        debtsBtn.setOnClickListener(v -> { dialog.dismiss(); showDebts(); });
        box.addView(debtsBtn);

        Button logBtn = softBtn("سجل العمليات", BLUE);
        logBtn.setOnClickListener(v -> { dialog.dismiss(); showLog(); });
        box.addView(logBtn);

        Button test = softBtn("اختبار / إدخال رسالة بنك يدويًا", MUTED);
        test.setOnClickListener(v -> { dialog.dismiss(); testMessageDialog(); });
        box.addView(test);

        Button notif = softBtn("تفعيل قراءة إشعارات البنك", PRIMARY_DARK);
        notif.setOnClickListener(v -> { dialog.dismiss(); startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); });
        box.addView(notif);

        dialog.show();
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER);
        r.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        return r;
    }

    private void addWeighted(LinearLayout row, View child, float weight, int margin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight);
        lp.setMargins(dp(margin), dp(4), dp(margin), dp(4));
        row.addView(child, lp);
    }

    private LinearLayout statCard(String icon, String title, String value, int color) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(12), dp(12), dp(12), dp(12));
        c.setGravity(Gravity.RIGHT);
        c.setBackground(bg(Color.WHITE, 20));
        if (Build.VERSION.SDK_INT >= 21) c.setElevation(dp(1));
        LinearLayout top = row();
        TextView ic = text(icon, 18, true, color);
        top.addView(ic, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        Space sp = new Space(this); top.addView(sp, new LinearLayout.LayoutParams(0, 1, 1));
        TextView tt = text(title, 12, false, MUTED); top.addView(tt);
        c.addView(top, matchWrap());
        c.addView(text(value, 17, true, DARK), matchWrap());
        return c;
    }

    private LinearLayout actionCard(String icon, String title, String subtitle, int color, View.OnClickListener click) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(12), dp(12), dp(12), dp(12));
        c.setGravity(Gravity.RIGHT);
        c.setClickable(true);
        c.setBackground(strokeBg(Color.WHITE, lighten(color), 20, 1));
        if (Build.VERSION.SDK_INT >= 21) c.setElevation(dp(1));
        c.setOnClickListener(click);
        TextView ic = text(icon, 23, true, color); ic.setGravity(Gravity.RIGHT); c.addView(ic, matchWrap());
        c.addView(text(title, 14, true, DARK), matchWrap());
        c.addView(text(subtitle, 11, false, MUTED), matchWrap());
        return c;
    }

    private String statusArabic(String status) {
        if ("CONFIRMED".equals(status)) return "تم الخصم";
        if ("PENDING_ONLINE".equals(status)) return "أونلاين للمراجعة";
        if ("PENDING_INCOMING".equals(status)) return "وارد للمراجعة";
        if ("SAVED_ONLY".equals(status)) return "حفظ فقط";
        return status;
    }

    private int statusColor(String status) {
        if ("CONFIRMED".equals(status)) return PRIMARY;
        if ("PENDING_ONLINE".equals(status)) return ORANGE;
        if ("PENDING_INCOMING".equals(status)) return BLUE;
        if ("SAVED_ONLY".equals(status)) return MUTED;
        return PURPLE;
    }

    private String debtStatusArabic(String status) {
        if ("PAID".equals(status)) return "تم السداد";
        if ("PARTIAL".equals(status)) return "سداد جزئي";
        return "لم يسدد";
    }

    private int debtStatusColor(String status) {
        if ("PAID".equals(status)) return PRIMARY;
        if ("PARTIAL".equals(status)) return ORANGE;
        return RED;
    }

    private void showHome() {
        setup("مصروفي");
        double budget = db.getBudget();
        double spent = db.getMonthlySpent();
        double remaining = budget - spent;
        double extraIncome = db.getExtraIncome();
        int pending = db.getPendingCount();
        double pendingTotal = db.getPendingTotal();
        double debts = db.getOpenDebtsTotal();
        double today = db.getTodaySpent();
        int count = db.getMonthlyExpenseCount();
        double progress = budget <= 0 ? 0 : spent / budget;

        LinearLayout hero = card();
        hero.setBackground(gradient(PRIMARY, PRIMARY_DARK, 26));
        hero.setPadding(dp(18), dp(18), dp(18), dp(18));
        hero.setClickable(true);
        hero.setOnClickListener(v -> budgetAndSpentDialog());
        hero.addView(text("المتبقي من ميزانية الشهر", 14, false, Color.rgb(222, 255, 246)), matchWrap());
        TextView rem = text(ExpenseDbHelper.money(remaining), 32, true, Color.WHITE);
        rem.setGravity(Gravity.RIGHT);
        hero.addView(rem, matchWrap());
        TextView spendLine = text("صرفت " + ExpenseDbHelper.money(spent) + " من " + ExpenseDbHelper.money(budget), 13, false, Color.rgb(220, 250, 242));
        hero.addView(spendLine, matchWrap());
        BudgetProgressView pv = new BudgetProgressView(this, progress, Color.argb(75, 255, 255, 255), Color.WHITE);
        LinearLayout.LayoutParams pvlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(10));
        pvlp.setMargins(0, dp(12), 0, dp(4));
        hero.addView(pv, pvlp);
        TextView hint = text(budget <= 0 ? "حدد ميزانية الشهر عشان يبدأ الحساب" : "استهلاك الميزانية: " + Math.round(Math.min(progress, 1) * 100) + "%", 12, false, Color.rgb(220, 250, 242));
        hero.addView(hint, matchWrap());
        TextView editHint = text("اضغط هنا لتعديل الميزانية أو إجمالي المصروف لو الفويس سجل مبلغ غلط", 12, true, Color.WHITE);
        editHint.setPadding(0, dp(8), 0, 0);
        hero.addView(editHint, matchWrap());
        root.addView(hero);

        LinearLayout stats1 = row();
        addWeighted(stats1, statCard("📌", "عمليات للمراجعة", String.valueOf(pending), ORANGE), 1, 4);
        addWeighted(stats1, statCard("💳", "مصروف اليوم", ExpenseDbHelper.money(today), BLUE), 1, 4);
        root.addView(stats1, matchWrap());

        LinearLayout stats2 = row();
        addWeighted(stats2, statCard("💰", "دخل إضافي منفصل", ExpenseDbHelper.money(extraIncome), PRIMARY), 1, 4);
        addWeighted(stats2, statCard("🤝", "فلوس عند الناس", ExpenseDbHelper.money(debts), PURPLE), 1, 4);
        root.addView(stats2, matchWrap());

        LinearLayout actions = card();
        actions.addView(text("إجراءات سريعة", 18, true, DARK), matchWrap());
        actions.addView(text("ضيف مصروف، زود الميزانية، أو راجع عمليات البنك بسرعة", 12, false, MUTED), matchWrap());
        LinearLayout ar1 = row();
        addWeighted(ar1, actionCard("✍️", "إضافة كتابة", "مصروف أو دخل أو تعديل", BLUE, v -> manualDialog()), 1, 4);
        addWeighted(ar1, actionCard("🎙️", "إضافة بالفويس", "قول: صرفت 20 ريال", PRIMARY, v -> startVoice()), 1, 4);
        actions.addView(ar1, matchWrap());
        LinearLayout ar2 = row();
        addWeighted(ar2, actionCard("➕", "زود الميزانية", "إضافة مبلغ للشهر", PRIMARY_DARK, v -> budgetDialog("زود الميزانية بمبلغ", 1)), 1, 4);
        addWeighted(ar2, actionCard("➖", "انقص الميزانية", "تقليل ميزانية الشهر", RED, v -> budgetDialog("انقص الميزانية بمبلغ", -1)), 1, 4);
        actions.addView(ar2, matchWrap());
        root.addView(actions);

        if (pending > 0) {
            LinearLayout pendingCard = card(pale(ORANGE));
            pendingCard.setBackground(strokeBg(pale(ORANGE), lighten(ORANGE), 22, 1));
            pendingCard.addView(text("عندك " + pending + " عملية محتاجة مراجعة", 18, true, ORANGE), matchWrap());
            pendingCard.addView(text("إجمالي تقريبي: " + ExpenseDbHelper.money(pendingTotal) + " — الأونلاين والوارد مش بيتخصموا غير بموافقتك", 12, false, DARK), matchWrap());
            Button review = btn("راجع العمليات الآن"); review.setOnClickListener(v -> showPending()); pendingCard.addView(review);
            root.addView(pendingCard);
        }

        LinearLayout chart = card();
        chart.addView(text("توزيع مصاريف الشهر", 18, true, DARK), matchWrap());
        chart.addView(text(count == 0 ? "لسه مفيش مصاريف مؤكدة الشهر ده" : count + " عملية مؤكدة خلال الشهر", 12, false, MUTED), matchWrap());
        CategoryChartView cv = new CategoryChartView(this, db.getSpendingByCategory(5));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(150));
        clp.setMargins(0, dp(10), 0, dp(4));
        chart.addView(cv, clp);
        root.addView(chart);

        LinearLayout menuHint = card(Color.WHITE);
        menuHint.setBackground(strokeBg(Color.WHITE, Color.rgb(224, 235, 231), 20, 1));
        menuHint.addView(text("القائمة اتنقلت فوق", 16, true, DARK), matchWrap());
        menuHint.addView(text("اضغط على زر ☰ فوق عشان تفتح الأقسام بدل الأيقونات اللي كانت تحت.", 12, false, MUTED), matchWrap());
        root.addView(menuHint);

        root.addView(text("شراء PoS والحوالة الصادرة يتخصموا تلقائيًا. شراء الإنترنت والوارد يدخلوا مراجعة فقط.", 12, false, MUTED));
    }

    private void budgetAndSpentDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(5), dp(20), dp(5));

        EditText budgetField = field("الميزانية الشهرية", String.valueOf(db.getBudget()));
        budgetField.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText spentField = field("إجمالي اللي اتصرف الشهر ده", String.valueOf(db.getMonthlySpent()));
        spentField.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        TextView note = text("استخدم الخانة دي لو الفويس أو رسالة بنك سجلت مبلغ غلط. التطبيق هيعمل عملية تصحيح عشان إجمالي المصروف يبقى الرقم اللي كتبته.", 12, false, MUTED);
        note.setPadding(0, dp(8), 0, dp(8));

        box.addView(label("الميزانية الشهرية", 13, true));
        box.addView(budgetField);
        box.addView(label("إجمالي المصروف الحالي", 13, true));
        box.addView(spentField);
        box.addView(note);

        new AlertDialog.Builder(this)
                .setTitle("تعديل الميزانية والمصروف")
                .setView(box)
                .setPositiveButton("حفظ", (d, w) -> {
                    double newBudget = parseAmount(budgetField.getText().toString());
                    double newSpent = parseAmount(spentField.getText().toString());
                    db.setBudget(newBudget);
                    db.adjustMonthlySpentTo(newSpent);
                    toast("تم التعديل");
                    showHome();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void budgetDialog(String title, int mode) {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setHint("اكتب المبلغ بالريال");
        input.setGravity(Gravity.RIGHT);
        input.setTextDirection(View.TEXT_DIRECTION_RTL);
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {
                    double amount = parseAmount(input.getText().toString());
                    if (amount <= 0) return;
                    if (mode == 0) db.setBudget(amount);
                    else if (mode == 1) db.addToBudget(amount);
                    else db.addToBudget(-amount);
                    String raw = title + " " + amount;
                    db.insertManual(mode == -1 ? "BUDGET_DECREASE" : mode == 1 ? "BUDGET_INCREASE" : "BUDGET_SET", "CONFIRMED", amount, title, 0, raw);
                    showHome();
                }).setNegativeButton("إلغاء", null).show();
    }

    private void manualDialog() {
        final EditText input = new EditText(this);
        input.setMinLines(3);
        input.setGravity(Gravity.RIGHT);
        input.setTextDirection(View.TEXT_DIRECTION_RTL);
        input.setHint("مثال: صرفت 25 ريال قهوة\nأو: زود الميزانية 500\nأو: دخل 200 سداد شغل");
        new AlertDialog.Builder(this)
                .setTitle("إضافة كتابة")
                .setView(input)
                .setPositiveButton("إضافة", (d, w) -> handleManualInput(input.getText().toString()))
                .setNegativeButton("إلغاء", null).show();
    }

    private void handleManualInput(String text) {
        MessageParser.ParsedTransaction tx = MessageParser.parseManualText(text, db.getBudget());
        if (tx == null) { toast("مش قادر أفهم المبلغ"); return; }
        if ("BUDGET_INCREASE".equals(tx.type)) db.addToBudget(tx.amount);
        else if ("BUDGET_DECREASE".equals(tx.type)) db.addToBudget(-tx.amount);
        db.insertParsed(tx);
        toast("تم التسجيل");
        showHome();
    }

    private void startVoice() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA");
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, "قول العملية: صرفت 20 ريال قهوة");
        try { startActivityForResult(i, REQ_VOICE); }
        catch (Exception e) { toast("محتاج تطبيق يدعم تحويل الصوت لنص على الجهاز"); }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_VOICE && resultCode == RESULT_OK && data != null) {
            ArrayList<String> res = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (res != null && !res.isEmpty()) handleManualInput(res.get(0));
        }
    }

    private void testMessageDialog() {
        final EditText input = new EditText(this);
        input.setMinLines(8);
        input.setGravity(Gravity.RIGHT);
        input.setTextDirection(View.TEXT_DIRECTION_RTL);
        input.setHint("الصق رسالة البنك هنا للاختبار");
        new AlertDialog.Builder(this)
                .setTitle("اختبار رسالة بنك")
                .setView(input)
                .setPositiveButton("تحليل وحفظ", (d, w) -> {
                    MessageParser.ParsedTransaction tx = MessageParser.parseBankMessage(input.getText().toString());
                    if (tx == null) { toast("الرسالة غير معروفة أو لا يوجد مبلغ"); return; }
                    long id = db.insertParsed(tx);
                    if (id == -1) toast("العملية مكررة وتم تجاهلها"); else toast("تم حفظ: " + tx.title);
                    showHome();
                })
                .setNegativeButton("إلغاء", null).show();
    }

    private void showPending() {
        setup("مراجعة العمليات"); addHomeButton();
        LinearLayout intro = card(pale(ORANGE));
        intro.setBackground(strokeBg(pale(ORANGE), lighten(ORANGE), 22, 1));
        intro.addView(text("الأونلاين والوارد مش بيتحسبوا غير بعد موافقتك", 16, true, ORANGE), matchWrap());
        intro.addView(text("اختار خصم، حفظ فقط، دخل إضافي، أو سداد دين حسب كل عملية.", 12, false, DARK), matchWrap());
        root.addView(intro);

        List<ExpenseDbHelper.Tx> list = db.getPending();
        if (list.isEmpty()) {
            LinearLayout empty = card();
            empty.addView(text("✅ مفيش عمليات معلقة حاليًا", 18, true, PRIMARY), matchWrap());
            empty.addView(text("أي شراء أونلاين أو حوالة واردة هتظهر هنا للمراجعة.", 13, false, MUTED), matchWrap());
            root.addView(empty);
        }
        for (ExpenseDbHelper.Tx tx : list) {
            LinearLayout c = card();
            LinearLayout top = row();
            top.addView(pill(statusArabic(tx.status), statusColor(tx.status)));
            Space sp = new Space(this); top.addView(sp, new LinearLayout.LayoutParams(0, 1, 1));
            top.addView(text(ExpenseDbHelper.money(tx.amount), 18, true, DARK));
            c.addView(top, matchWrap());
            c.addView(text(tx.title, 20, true, DARK), matchWrap());
            c.addView(text("التاريخ: " + ExpenseDbHelper.date(tx.dateMillis), 13, false, MUTED), matchWrap());
            if (tx.card != null && tx.card.length() > 0) c.addView(text("البطاقة / الحساب: " + tx.card, 13, false, MUTED), matchWrap());
            if (tx.extra != null && tx.extra.length() > 0) c.addView(text(tx.extra, 13, false, MUTED), matchWrap());
            if ("PENDING_ONLINE".equals(tx.status)) {
                Button approve = btn("خصم من الميزانية"); approve.setOnClickListener(v -> { db.approveOnline(tx.id); toast("تم الخصم"); showPending(); }); c.addView(approve);
                Button edit = softBtn("تعديل المبلغ ثم خصم", BLUE); edit.setOnClickListener(v -> editAmountThenApprove(tx)); c.addView(edit);
                Button save = softBtn("تجاهل / حفظ فقط", MUTED); save.setOnClickListener(v -> { db.saveOnly(tx.id); showPending(); }); c.addView(save);
            } else if ("PENDING_INCOMING".equals(tx.status)) {
                Button income = btn("تسجيل كدخل إضافي منفصل"); income.setOnClickListener(v -> { db.markExtraIncome(tx.id); toast("اتسجل دخل إضافي"); showPending(); }); c.addView(income);
                Button debt = softBtn("تسجيل كسداد دين", PURPLE); debt.setOnClickListener(v -> chooseDebtForPayment(tx)); c.addView(debt);
                Button save = softBtn("تجاهل / حفظ فقط", MUTED); save.setOnClickListener(v -> { db.saveOnly(tx.id); showPending(); }); c.addView(save);
            }
            root.addView(c);
        }
    }

    private void editAmountThenApprove(ExpenseDbHelper.Tx tx) {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setText(String.valueOf(tx.amount));
        input.setGravity(Gravity.RIGHT);
        new AlertDialog.Builder(this).setTitle("تعديل المبلغ")
                .setView(input)
                .setPositiveButton("خصم", (d, w) -> {
                    double a = parseAmount(input.getText().toString());
                    if (a > 0) { db.updateTransactionAmount(tx.id, a); db.approveOnline(tx.id); showPending(); }
                }).setNegativeButton("إلغاء", null).show();
    }

    private void chooseDebtForPayment(ExpenseDbHelper.Tx tx) {
        List<ExpenseDbHelper.Debt> debts = db.getDebts();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(10), dp(6), dp(10), dp(6));
        final AlertDialog dialog = new AlertDialog.Builder(this).setTitle("اختار الدين").setView(box).setNegativeButton("إلغاء", null).create();
        for (ExpenseDbHelper.Debt d : debts) {
            if ("PAID".equals(d.status)) continue;
            Button b = softBtn(d.name + " - المتبقي " + ExpenseDbHelper.money(d.amount - d.paid), PURPLE);
            b.setOnClickListener(v -> {
                db.addDebtPayment(d.id, tx.amount, "سداد من حوالة واردة", tx.id);
                db.markDebtPayment(tx.id);
                toast("تم تسجيل السداد");
                dialog.dismiss();
                showPending();
            });
            box.addView(b);
        }
        Button addNew = btn("إضافة شخص جديد بهذا المبلغ");
        addNew.setOnClickListener(v -> { dialog.dismiss(); addDebtDialog(tx.merchant, tx.amount); });
        box.addView(addNew);
        dialog.show();
    }

    private void showDebts() {
        setup("فلوسي عند الناس"); addHomeButton();
        LinearLayout hero = card();
        hero.setBackground(gradient(PURPLE, Color.rgb(92, 74, 168), 24));
        hero.addView(text("إجمالي المتبقي ليك", 14, false, Color.rgb(235, 231, 255)), matchWrap());
        hero.addView(text(ExpenseDbHelper.money(db.getOpenDebtsTotal()), 30, true, Color.WHITE), matchWrap());
        hero.addView(text("سجل الأشخاص، أرقام واتساب، فيسبوك، والدفعات الجزئية", 12, false, Color.rgb(235, 231, 255)), matchWrap());
        root.addView(hero);

        Button add = btn("إضافة شخص عليه فلوس"); add.setOnClickListener(v -> addDebtDialog("", 0)); root.addView(add);
        Button pay = softBtn("تسجيل دفعة من شخص", PRIMARY); pay.setOnClickListener(v -> manualDebtPaymentDialog()); root.addView(pay);

        List<ExpenseDbHelper.Debt> list = db.getDebts();
        if (list.isEmpty()) {
            LinearLayout empty = card();
            empty.addView(text("مفيش مديونيات مسجلة", 18, true, DARK), matchWrap());
            empty.addView(text("اضغط إضافة شخص وسجل الاسم والمبلغ ووسائل التواصل.", 13, false, MUTED), matchWrap());
            root.addView(empty);
        }
        for (ExpenseDbHelper.Debt d : list) {
            LinearLayout c = card();
            double remaining = d.amount - d.paid;
            LinearLayout top = row();
            TextView avatar = text(initials(d.name), 16, true, Color.WHITE);
            avatar.setGravity(Gravity.CENTER);
            avatar.setBackground(bg(debtStatusColor(d.status), 50));
            LinearLayout.LayoutParams avlp = new LinearLayout.LayoutParams(dp(42), dp(42));
            avlp.setMargins(dp(6), dp(2), 0, dp(2));
            top.addView(avatar, avlp);
            LinearLayout names = new LinearLayout(this); names.setOrientation(LinearLayout.VERTICAL); names.setGravity(Gravity.RIGHT);
            names.addView(text(d.name, 19, true, DARK), matchWrap());
            names.addView(text("المتبقي: " + ExpenseDbHelper.money(remaining), 13, false, MUTED), matchWrap());
            top.addView(names, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            top.addView(pill(debtStatusArabic(d.status), debtStatusColor(d.status)));
            c.addView(top, matchWrap());
            DebtProgressView dpv = new DebtProgressView(this, d.amount <= 0 ? 0 : d.paid / d.amount, pale(debtStatusColor(d.status)), debtStatusColor(d.status));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(9));
            dlp.setMargins(0, dp(10), 0, dp(6)); c.addView(dpv, dlp);
            c.addView(text("الأصل: " + ExpenseDbHelper.money(d.amount) + " | المدفوع: " + ExpenseDbHelper.money(d.paid), 13, false, MUTED), matchWrap());
            if (d.notes != null && d.notes.length() > 0) c.addView(text("ملاحظات: " + d.notes, 13, false, MUTED), matchWrap());
            if (d.whatsapp != null && d.whatsapp.trim().length() > 0) {
                Button w = softBtn("فتح واتساب", PRIMARY); w.setOnClickListener(v -> openUrl("https://wa.me/" + cleanPhone(d.whatsapp))); c.addView(w);
            }
            if (d.facebook != null && d.facebook.trim().length() > 0) {
                Button f = softBtn("فتح فيسبوك", BLUE); f.setOnClickListener(v -> openUrl(d.facebook)); c.addView(f);
            }
            root.addView(c);
        }
    }

    private String initials(String name) {
        if (name == null || name.trim().isEmpty()) return "؟";
        String[] parts = name.trim().split("\\s+");
        String s = parts[0].substring(0, 1);
        if (parts.length > 1) s += parts[1].substring(0, 1);
        return s;
    }

    private void addDebtDialog(String defaultName, double defaultAmount) {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dp(20), dp(5), dp(20), dp(5));
        EditText name = field("الاسم", defaultName);
        EditText amount = field("المبلغ", defaultAmount > 0 ? String.valueOf(defaultAmount) : ""); amount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText whatsapp = field("رقم واتساب اختياري", "");
        EditText facebook = field("رابط فيسبوك اختياري", "");
        EditText notes = field("ملاحظات", "");
        box.addView(name); box.addView(amount); box.addView(whatsapp); box.addView(facebook); box.addView(notes);
        new AlertDialog.Builder(this).setTitle("إضافة مديونية").setView(box)
                .setPositiveButton("حفظ", (d, w) -> {
                    double a = parseAmount(amount.getText().toString());
                    if (a > 0 && name.getText().toString().trim().length() > 0) {
                        db.addDebt(name.getText().toString().trim(), a, whatsapp.getText().toString(), facebook.getText().toString(), notes.getText().toString());
                        toast("تم حفظ المديونية"); showDebts();
                    }
                }).setNegativeButton("إلغاء", null).show();
    }

    private void manualDebtPaymentDialog() {
        List<ExpenseDbHelper.Debt> debts = db.getDebts();
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dp(10), dp(6), dp(10), dp(6));
        final AlertDialog dialog = new AlertDialog.Builder(this).setTitle("اختار الشخص").setView(box).setNegativeButton("إلغاء", null).create();
        for (ExpenseDbHelper.Debt debt : debts) {
            if ("PAID".equals(debt.status)) continue;
            Button b = softBtn(debt.name + " - المتبقي " + ExpenseDbHelper.money(debt.amount - debt.paid), PURPLE);
            b.setOnClickListener(v -> { dialog.dismiss(); debtPaymentAmountDialog(debt); });
            box.addView(b);
        }
        dialog.show();
    }

    private void debtPaymentAmountDialog(ExpenseDbHelper.Debt debt) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setHint("المبلغ المدفوع");
        input.setGravity(Gravity.RIGHT);
        new AlertDialog.Builder(this).setTitle("دفعة من " + debt.name).setView(input)
                .setPositiveButton("حفظ", (d, w) -> {
                    double a = parseAmount(input.getText().toString());
                    if (a > 0) { db.addDebtPayment(debt.id, a, "دفعة يدوية", -1); showDebts(); }
                }).setNegativeButton("إلغاء", null).show();
    }

    private EditText field(String hint, String value) {
        EditText e = new EditText(this);
        e.setHint(hint); e.setText(value); e.setGravity(Gravity.RIGHT); e.setTextDirection(View.TEXT_DIRECTION_RTL);
        e.setSingleLine(false);
        return e;
    }

    private void showLog() {
        setup("سجل العمليات"); addHomeButton();
        List<ExpenseDbHelper.Tx> txs = db.getRecent(200);
        if (txs.isEmpty()) {
            LinearLayout empty = card();
            empty.addView(text("لسه مفيش عمليات", 18, true, DARK), matchWrap());
            empty.addView(text("العمليات اللي بتتسجل من البنك أو يدويًا هتظهر هنا.", 13, false, MUTED), matchWrap());
            root.addView(empty);
        }
        for (ExpenseDbHelper.Tx tx : txs) {
            LinearLayout c = card();
            LinearLayout top = row();
            top.addView(pill(statusArabic(tx.status), statusColor(tx.status)));
            Space sp = new Space(this); top.addView(sp, new LinearLayout.LayoutParams(0, 1, 1));
            top.addView(text(ExpenseDbHelper.money(tx.amount), 17, true, DARK));
            c.addView(top, matchWrap());
            c.addView(text(tx.title, 18, true, DARK), matchWrap());
            c.addView(text("التصنيف: " + tx.category + " | " + ExpenseDbHelper.date(tx.dateMillis), 13, false, MUTED), matchWrap());
            c.addView(text(tx.affectsBudget == 1 ? "يؤثر على الميزانية" : "منفصل عن الميزانية", 13, false, tx.affectsBudget == 1 ? PRIMARY : MUTED), matchWrap());
            if (tx.card != null && tx.card.length() > 0) c.addView(text("آخر 4 أرقام: " + tx.card, 12, false, MUTED), matchWrap());
            Button edit = softBtn("تعديل العملية", BLUE);
            edit.setOnClickListener(v -> editTransactionDialog(tx));
            c.addView(edit);
            root.addView(c);
        }
    }

    private void editTransactionDialog(ExpenseDbHelper.Tx tx) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(5), dp(20), dp(5));

        EditText title = field("اسم العملية", tx.title == null ? "" : tx.title);
        EditText amount = field("المبلغ", String.valueOf(tx.amount));
        amount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        EditText category = field("التصنيف", tx.category == null ? "عام" : tx.category);
        CheckBox affects = new CheckBox(this);
        affects.setText("تؤثر على الميزانية الشهرية");
        affects.setTextSize(14);
        affects.setTextColor(DARK);
        affects.setGravity(Gravity.RIGHT);
        affects.setTextDirection(View.TEXT_DIRECTION_RTL);
        affects.setChecked(tx.affectsBudget == 1);

        box.addView(label("اسم العملية", 13, true));
        box.addView(title);
        box.addView(label("المبلغ", 13, true));
        box.addView(amount);
        box.addView(label("التصنيف", 13, true));
        box.addView(category);
        box.addView(affects);

        new AlertDialog.Builder(this)
                .setTitle("تعديل العملية")
                .setView(box)
                .setPositiveButton("حفظ", (d, w) -> {
                    double a = parseAmount(amount.getText().toString());
                    db.updateTransaction(tx.id, a, title.getText().toString(), category.getText().toString(), affects.isChecked() ? 1 : 0);
                    toast("تم تعديل العملية");
                    showLog();
                })
                .setNeutralButton("حذف", (d, w) -> {
                    db.deleteTransaction(tx.id);
                    toast("تم حذف العملية");
                    showLog();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void openUrl(String url) {
        if (url == null || url.trim().isEmpty()) return;
        if (!url.startsWith("http") && !url.startsWith("whatsapp")) url = "https://" + url;
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (Exception e) { toast("مش قادر أفتح الرابط"); }
    }

    private String cleanPhone(String p) {
        String s = p.replaceAll("[^0-9]", "");
        if (s.startsWith("0")) s = "966" + s.substring(1);
        return s;
    }

    private double parseAmount(String s) {
        try { return Double.parseDouble(s.trim().replace(",", ".")); } catch (Exception e) { return 0; }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    @Override public void onBackPressed() { showHome(); }

    public static class BudgetProgressView extends View {
        private final double progress;
        private final int bgColor;
        private final int fgColor;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        public BudgetProgressView(Activity ctx, double progress, int bgColor, int fgColor) {
            super(ctx); this.progress = Math.max(0, Math.min(1, progress)); this.bgColor = bgColor; this.fgColor = fgColor;
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float r = getHeight() / 2f;
            paint.setColor(bgColor);
            RectF full = new RectF(0, 0, getWidth(), getHeight());
            canvas.drawRoundRect(full, r, r, paint);
            paint.setColor(fgColor);
            RectF done = new RectF(0, 0, (float)(getWidth() * progress), getHeight());
            canvas.drawRoundRect(done, r, r, paint);
        }
    }

    public static class DebtProgressView extends BudgetProgressView {
        public DebtProgressView(Activity ctx, double progress, int bgColor, int fgColor) { super(ctx, progress, bgColor, fgColor); }
    }

    public class CategoryChartView extends View {
        private final List<ExpenseDbHelper.CatTotal> data;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int[] colors = new int[]{PRIMARY, BLUE, ORANGE, PURPLE, RED};
        public CategoryChartView(Activity ctx, List<ExpenseDbHelper.CatTotal> data) { super(ctx); this.data = data; }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            if (data == null || data.isEmpty()) {
                paint.setColor(Color.rgb(232, 239, 236));
                canvas.drawRoundRect(new RectF(0, dp(20), w, h - dp(20)), dp(18), dp(18), paint);
                paint.setColor(MUTED);
                paint.setTextSize(dp(13));
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("ابدأ تسجيل مصاريفك عشان يظهر الرسم", w / 2f, h / 2f, paint);
                return;
            }
            double max = 1;
            for (ExpenseDbHelper.CatTotal c : data) if (c.total > max) max = c.total;
            float itemH = h / Math.max(1, data.size());
            paint.setTextSize(dp(11));
            for (int i = 0; i < data.size(); i++) {
                ExpenseDbHelper.CatTotal ct = data.get(i);
                float y = i * itemH + dp(6);
                paint.setColor(MUTED);
                paint.setTextAlign(Paint.Align.RIGHT);
                canvas.drawText(ct.category, w - dp(4), y + dp(13), paint);
                paint.setTextAlign(Paint.Align.LEFT);
                canvas.drawText(String.format(Locale.US, "%.0f", ct.total), dp(4), y + dp(13), paint);
                float barTop = y + dp(22);
                float barH = dp(10);
                paint.setColor(Color.rgb(232, 239, 236));
                canvas.drawRoundRect(new RectF(0, barTop, w, barTop + barH), dp(8), dp(8), paint);
                paint.setColor(colors[i % colors.length]);
                float bw = (float)(w * Math.min(1, ct.total / max));
                canvas.drawRoundRect(new RectF(w - bw, barTop, w, barTop + barH), dp(8), dp(8), paint);
            }
        }
    }
}
